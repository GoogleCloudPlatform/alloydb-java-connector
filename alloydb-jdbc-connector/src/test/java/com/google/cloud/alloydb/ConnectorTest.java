/*
 * Copyright 2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.cloud.alloydb;

import static com.google.common.truth.Truth.assertThat;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.assertThrows;

import com.google.cloud.alloydb.v1alpha.InstanceName;
import com.google.common.util.concurrent.ListeningScheduledExecutorService;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.rpc.Code;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.security.KeyPair;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.SSLException;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

public class ConnectorTest {

  private static final String INSTANCE_NAME =
      "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>";
  private static final String SERVER_MESSAGE = "HELLO";
  private static final String ERROR_MESSAGE_NOT_FOUND = "Resource 'instance' was not found";
  private static final String USER_AGENT = "unit tests";
  private static final String ERROR_MESSAGE_MDX_FAILED = "metadata exchange rejected";

  static ListeningScheduledExecutorService defaultExecutor;
  private static FakeSslServer sslServer;

  /** Every connector a test builds, so that {@link #after} closes it. */
  private final List<Connector> connectors = new ArrayList<>();

  @BeforeClass
  public static void beforeClass() throws Exception {
    defaultExecutor = MoreExecutors.listeningDecorator(Executors.newScheduledThreadPool(8));
    sslServer = new FakeSslServer(SERVER_MESSAGE);
    sslServer.start("127.0.0.1");
  }

  @After
  public void after() throws IOException {
    try {
      // A connector left open keeps its connection info cache and its metric recorders, and the
      // socket-tracker task that counting a connection schedules on the shared executor.
      for (Connector connector : connectors) {
        connector.close();
      }
    } finally {
      connectors.clear();
      // The SSL server is shared by every test in this class, so undo any per-test configuration.
      sslServer.succeedMetadataExchange();
      sslServer.resetServerCredentials();
    }
  }

  @AfterClass
  public static void afterClass() {
    defaultExecutor.shutdownNow();
    sslServer.stop();
  }

  @Test
  public void create_successfulPrivateConnection() throws IOException {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config = newTelemetryDisabledConfig();
    Connector connector = newConnector(config.getConnectorConfig(), mock);

    Socket socket = connector.connect(config);

    assertThat(readLine(socket)).isEqualTo(SERVER_MESSAGE);
  }

  @Test
  public void create_throwsTerminalException() {
    MockAlloyDBAdminGrpc mock =
        new MockAlloyDBAdminGrpc(Code.NOT_FOUND.getNumber(), ERROR_MESSAGE_NOT_FOUND);
    ConnectionConfig config = newTelemetryDisabledConfig();
    Connector connector = newConnector(config.getConnectorConfig(), mock);

    TerminalException ex = assertThrows(TerminalException.class, () -> connector.connect(config));

    assertThat(ex).hasMessageThat().contains(ERROR_MESSAGE_NOT_FOUND);
  }

  @Test
  public void connect_forcesRefresh_whenMetadataExchangeFails() throws Exception {
    sslServer.failMetadataExchange(ERROR_MESSAGE_MDX_FAILED);
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    StubConnectionInfoCache stubConnectionInfoCache = newStubConnectionInfoCache("127.0.0.1");
    Connector connector =
        newConnector(
            config.getConnectorConfig(),
            mock,
            new StubConnectionInfoCacheFactory(stubConnectionInfoCache));

    MetadataExchangeException ex =
        assertThrows(MetadataExchangeException.class, () -> connector.connect(config));

    assertThat(ex).hasMessageThat().contains(ERROR_MESSAGE_MDX_FAILED);
    // Stale connection info is a likely cause of a failed metadata exchange, so the next
    // attempt should use refreshed connection info.
    assertThat(stubConnectionInfoCache.hasForceRefreshed()).isTrue();
  }

  @Test
  public void connect_doesNotForceRefresh_whenInstanceHasNoMatchingAddress() throws Exception {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    // An instance with no private IP address, when the config asks for one.
    StubConnectionInfoCache stubConnectionInfoCache = newStubConnectionInfoCache("");
    Connector connector =
        newConnector(
            config.getConnectorConfig(),
            mock,
            new StubConnectionInfoCacheFactory(stubConnectionInfoCache));

    UserConfigException ex =
        assertThrows(UserConfigException.class, () -> connector.connect(config));

    assertThat(ex).hasMessageThat().contains("does not have an address matching type");
    // A misconfigured connection fails the same way every time, so a refresh would not help.
    assertThat(stubConnectionInfoCache.hasForceRefreshed()).isFalse();
  }

  @Test
  public void connect_forcesRefresh_whenTlsHandshakeFails() throws Exception {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    // Connection info carrying a CA certificate that did not sign the server's certificate, so the
    // client rejects the server during the handshake.
    StubConnectionInfoCache stubConnectionInfoCache =
        newStubConnectionInfoCache(
            "127.0.0.1", TestCertificates.INSTANCE.getIntermediateCertificate());
    RecordingMetricRecorder recorder = new RecordingMetricRecorder();
    Connector connector =
        newConnector(
            config.getConnectorConfig(),
            mock,
            new StubConnectionInfoCacheFactory(stubConnectionInfoCache),
            recorder);

    assertThrows(SSLException.class, () -> connector.connect(config));

    // A certificate the client cannot validate is a likely sign of stale connection info.
    assertThat(stubConnectionInfoCache.hasForceRefreshed()).isTrue();
    assertThat(recorder.dialStatuses).containsExactly(TelemetryAttributes.DIAL_TLS_ERROR);
  }

  @Test
  public void connect_returnsThePlainSocket_whenMetricsAreDisabled() throws IOException {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config = newTelemetryDisabledConfig();
    Connector connector = newConnector(config.getConnectorConfig(), mock);

    Socket socket = connector.connect(config);

    // An application that has opted out of telemetry pays nothing on its reads and writes.
    assertThat(socket).isNotInstanceOf(InstrumentedSocket.class);
    socket.close();
  }

  @Test
  public void connect_countsTheConnection_whenMetricsAreEnabled() throws Exception {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    RecordingMetricRecorder recorder = new RecordingMetricRecorder();
    recorder.enabled = true;
    Connector connector =
        newConnector(
            config.getConnectorConfig(),
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            recorder);

    Socket socket = connector.connect(config);

    assertThat(socket).isInstanceOf(InstrumentedSocket.class);
    assertThat(recorder.openConnections.get()).isEqualTo(1);
    assertThat(recorder.closedConnections.get()).isEqualTo(0);

    assertThat(readLine(socket)).isEqualTo(SERVER_MESSAGE);
    socket.close();

    assertThat(recorder.closedConnections.get()).isEqualTo(1);
    assertThat(recorder.bytesRx.get()).isAtLeast(SERVER_MESSAGE.length());
  }

  /**
   * A metric recorder that throws is not a failed dial. The connector's own dial exceptions are
   * unchecked, so recording the success inside the handlers that classify a failure let a broken
   * recorder be counted as a failed dial and force a needless refresh of connection info that was
   * perfectly good.
   */
  @Test
  public void connect_doesNotRecordAFailedDial_whenRecordingTheSuccessThrows() throws Exception {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    StubConnectionInfoCache stubConnectionInfoCache = newStubConnectionInfoCache("127.0.0.1");
    RecordingMetricRecorder recorder = new RecordingMetricRecorder();
    recorder.failDialLatency = true;
    Connector connector =
        newConnector(
            config.getConnectorConfig(),
            mock,
            new StubConnectionInfoCacheFactory(stubConnectionInfoCache),
            recorder);

    assertThrows(MetadataExchangeException.class, () -> connector.connect(config));

    // The dial itself succeeded, so that is what it is recorded as, exactly once.
    assertThat(recorder.dialStatuses).containsExactly(TelemetryAttributes.DIAL_SUCCESS);
    assertThat(stubConnectionInfoCache.hasForceRefreshed()).isFalse();
  }

  @Test
  public void connect_schedulesTheSocketTracker_onlyOnceThereIsAConnectionToReap()
      throws Exception {
    ScheduledThreadPoolExecutor raw =
        (ScheduledThreadPoolExecutor) Executors.newScheduledThreadPool(2);
    // The stub cache schedules no refresh, so the socket tracker is the only thing that can put a
    // task on this executor.
    ConnectionInfoCacheFactory connectionInfoCacheFactory =
        new StubConnectionInfoCacheFactory(newStubConnectionInfoCache("127.0.0.1"));
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    RecordingMetricRecorder recorder = new RecordingMetricRecorder();
    try {
      Connector connector =
          newConnector(
              config.getConnectorConfig(),
              mock,
              connectionInfoCacheFactory,
              recorderFor(recorder),
              MoreExecutors.listeningDecorator(raw));

      // An application that has opted out of telemetry has nothing to report, so it must not pay a
      // repeating task on the executor it shares with certificate refresh.
      Socket plain = connector.connect(config);
      plain.close();
      assertThat(raw.getQueue()).isEmpty();

      recorder.enabled = true;
      Socket counted = connector.connect(config);

      // The first connection that can be abandoned is what the reaper exists for.
      assertThat(raw.getQueue()).isNotEmpty();
      counted.close();
    } finally {
      raw.shutdownNow();
    }
  }

  private StubConnectionInfoCache newStubConnectionInfoCache(String ipAddress) throws Exception {
    return newStubConnectionInfoCache(ipAddress, TestCertificates.INSTANCE.getRootCertificate());
  }

  private StubConnectionInfoCache newStubConnectionInfoCache(
      String ipAddress, X509Certificate caCertificate) throws Exception {
    KeyPair clientConnectorKeyPair = TestCertificates.INSTANCE.getClientKey();
    X509Certificate clientCertificate =
        TestCertificates.INSTANCE.getEphemeralCertificate(
            clientConnectorKeyPair.getPublic(), Instant.now().plus(1, ChronoUnit.HOURS));
    StubConnectionInfoCache stubConnectionInfoCache = new StubConnectionInfoCache();
    stubConnectionInfoCache.setConnectionInfo(
        new ConnectionInfo(
            ipAddress,
            ipAddress,
            "abcde.12345.us-central1.alloydb.goog",
            "some-instance",
            clientCertificate,
            // The ephemeral certificate leads the chain, as it does in a real connection.
            Arrays.asList(
                clientCertificate,
                TestCertificates.INSTANCE.getIntermediateCertificate(),
                TestCertificates.INSTANCE.getRootCertificate()),
            caCertificate));
    return stubConnectionInfoCache;
  }

  /**
   * Returns a config with built-in telemetry turned off, so that a test exercising the connection
   * path alone does not stand up a Cloud Monitoring exporter.
   */
  private ConnectionConfig newTelemetryDisabledConfig() {
    return new ConnectionConfig.Builder()
        .withInstanceName(InstanceName.parse(INSTANCE_NAME))
        .withConnectorConfig(
            new ConnectorConfig.Builder().withEnableBuiltinTelemetry(false).build())
        .build();
  }

  private Connector newConnector(ConnectorConfig config, MockAlloyDBAdminGrpc mock) {
    return newConnector(
        config, mock, new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD));
  }

  private Connector newConnector(
      ConnectorConfig config,
      MockAlloyDBAdminGrpc mock,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      MetricRecorder metricRecorder) {
    return newConnector(config, mock, connectionInfoCacheFactory, recorderFor(metricRecorder));
  }

  private ConcurrentHashMap<InstanceName, MetricRecorder> recorderFor(MetricRecorder recorder) {
    ConcurrentHashMap<InstanceName, MetricRecorder> recorders = new ConcurrentHashMap<>();
    recorders.put(InstanceName.parse(INSTANCE_NAME), recorder);
    return recorders;
  }

  private Connector newConnector(
      ConnectorConfig config,
      MockAlloyDBAdminGrpc mock,
      ConnectionInfoCacheFactory connectionInfoCacheFactory) {
    return newConnector(config, mock, connectionInfoCacheFactory, new ConcurrentHashMap<>());
  }

  private Connector newConnector(
      ConnectorConfig config,
      MockAlloyDBAdminGrpc mock,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders) {
    return newConnector(config, mock, connectionInfoCacheFactory, metricRecorders, defaultExecutor);
  }

  private Connector newConnector(
      ConnectorConfig config,
      MockAlloyDBAdminGrpc mock,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders,
      ListeningScheduledExecutorService executor) {
    return newConnector(
        config,
        mock,
        connectionInfoCacheFactory,
        metricRecorders,
        executor,
        new DnsInstanceResolver(
            new DnsJavaResolver(), DnsAllowlist.parse(config.getDnsAllowedTargets())));
  }

  private Connector newConnector(
      ConnectorConfig config,
      MockAlloyDBAdminGrpc mock,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders,
      ListeningScheduledExecutorService executor,
      InstanceResolver instanceResolver) {
    CredentialFactoryProvider stubCredentialFactoryProvider =
        new CredentialFactoryProvider(new StubCredentialFactory());
    CredentialFactory instanceCredentialFactory =
        stubCredentialFactoryProvider.getInstanceCredentialFactory(config);
    ConnectionInfoRepositoryFactory connectionInfoRepositoryFactory =
        new StubConnectionInfoRepositoryFactory(executor, mock);
    ConnectionInfoRepository connectionInfoRepository =
        connectionInfoRepositoryFactory.create(instanceCredentialFactory, config);
    AccessTokenSupplier accessTokenSupplier =
        new DefaultAccessTokenSupplier(instanceCredentialFactory);

    Connector connector =
        new Connector(
            config,
            executor,
            connectionInfoRepository,
            TestCertificates.INSTANCE.getClientKey(),
            connectionInfoCacheFactory,
            new ConcurrentHashMap<>(),
            accessTokenSupplier,
            USER_AGENT,
            metricRecorders,
            instanceResolver);
    connectors.add(connector);
    return connector;
  }

  @Test
  public void connect_withDnsDomainAndDnsOnlySanCert_verifiesAgainstDnsName() throws Exception {
    String domain = "write-ep.global.alloydb-psa.goog";
    KeyPair dnsKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate dnsCert =
        TestCertificates.INSTANCE.buildDnsServerCertificate(dnsKeyPair.getPublic(), domain);
    sslServer.setServerCredentials(dnsCert, dnsKeyPair.getPrivate());
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    InstanceName instanceName = InstanceName.parse(INSTANCE_NAME);
    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> instanceName);

    Socket dnsSocket =
        connector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(connectorConfig)
                .withDomainName("Write-Ep.Global.AlloyDB-PSA.Goog.")
                .build());
    try {
      assertThat(readLine(dnsSocket)).isEqualTo(SERVER_MESSAGE);
    } finally {
      dnsSocket.close();
    }

    // Connecting by URI skips domain verification and falls back to 127.0.0.1, which fails
    // because dnsCert only lists the DNS domain in its SAN extension.
    ConnectionConfig uriConfig =
        new ConnectionConfig.Builder()
            .withConnectorConfig(connectorConfig)
            .withInstanceName(instanceName)
            .build();
    assertThrows(SSLException.class, () -> connector.connect(uriConfig));
  }

  @Test
  public void connect_withDnsDomainAndMismatchedDnsSanWithMatchingIp_throwsSslException()
      throws Exception {
    String dialedDomain = "write-ep.global.alloydb-psa.goog";
    KeyPair serverKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate mismatchedCert =
        TestCertificates.INSTANCE.buildServerCertificate(
            serverKeyPair.getPublic(), "other-ep.global.alloydb-psa.goog", "127.0.0.1");
    sslServer.setServerCredentials(mismatchedCert, serverKeyPair.getPrivate());
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    InstanceName instanceName = InstanceName.parse(INSTANCE_NAME);
    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> instanceName);
    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withConnectorConfig(connectorConfig)
            .withDomainName(dialedDomain)
            .build();

    assertThrows(SSLException.class, () -> connector.connect(config));
  }

  @Test
  public void connect_whenResolverThrowsIOException_wrapsWithHostAndPropertyContext() {
    String domain = "missing-ep.global.alloydb-psa.goog";
    IOException resolverCause = new IOException("TXT lookup timed out");
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> {
              throw resolverCause;
            });
    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withConnectorConfig(connectorConfig)
            .withDomainName(domain)
            .build();

    IOException ex = assertThrows(IOException.class, () -> connector.connect(config));
    assertThat(ex).hasMessageThat().contains(domain);
    assertThat(ex).hasMessageThat().contains("TXT lookup timed out");
    assertThat(ex).hasMessageThat().contains(ConnectionConfig.ALLOYDB_INSTANCE_NAME);
    assertThat(ex).hasCauseThat().isSameInstanceAs(resolverCause);
  }

  @Test
  public void connect_sharesConnectionInfoCacheBetweenDomainAndUri() throws Exception {
    String domain = "write-ep.global.alloydb-psa.goog";
    KeyPair serverKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate serverCert =
        TestCertificates.INSTANCE.buildServerCertificate(
            serverKeyPair.getPublic(), domain, "127.0.0.1");
    sslServer.setServerCredentials(serverCert, serverKeyPair.getPrivate());
    InstanceName instanceName = InstanceName.parse(INSTANCE_NAME);
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    AtomicInteger cacheCreations = new AtomicInteger();
    ConnectionInfoCacheFactory delegateFactory =
        new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD);
    ConnectionInfoCacheFactory countingFactory =
        (executor, repo, instance, clientKey, minRefreshDelayMs, refreshAhead) -> {
          cacheCreations.incrementAndGet();
          return delegateFactory.create(
              executor, repo, instance, clientKey, minRefreshDelayMs, refreshAhead);
        };

    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            countingFactory,
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> instanceName);

    Socket domainSocket =
        connector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(connectorConfig)
                .withDomainName(domain)
                .build());
    assertThat(readLine(domainSocket)).isEqualTo(SERVER_MESSAGE);
    domainSocket.close();

    Socket uriSocket =
        connector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(connectorConfig)
                .withInstanceName(instanceName)
                .build());
    assertThat(readLine(uriSocket)).isEqualTo(SERVER_MESSAGE);
    uriSocket.close();

    assertThat(cacheCreations.get()).isEqualTo(1);
  }

  @Test
  public void connect_withDnsSwitchover_closesOldConnectionsOnlyWhenFailoverPeriodPositive()
      throws Exception {
    String domain = "write-ep.global.alloydb-psa.goog";
    KeyPair serverKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate serverCert =
        TestCertificates.INSTANCE.buildDnsServerCertificate(serverKeyPair.getPublic(), domain);
    sslServer.setServerCredentials(serverCert, serverKeyPair.getPrivate());
    InstanceName instance1 = InstanceName.parse(INSTANCE_NAME);
    InstanceName instance2 =
        InstanceName.parse(
            "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE2>");
    AtomicReference<InstanceName> activeInstance = new AtomicReference<>(instance1);

    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig watchedConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withFailoverPeriod(Duration.ofMillis(20))
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    Connector watchedConnector =
        newConnector(
            watchedConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> activeInstance.get());

    Socket oldSocket =
        watchedConnector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(watchedConfig)
                .withDomainName(domain)
                .build());
    assertThat(readLine(oldSocket)).isEqualTo(SERVER_MESSAGE);
    assertThat(oldSocket.isClosed()).isFalse();

    activeInstance.set(instance2);
    waitUntilClosed(oldSocket, Duration.ofSeconds(5));
    assertThat(oldSocket.isClosed()).isTrue();

    Socket newSocket =
        watchedConnector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(watchedConfig)
                .withDomainName(domain)
                .build());
    try {
      assertThat(readLine(newSocket)).isEqualTo(SERVER_MESSAGE);
      assertThat(newSocket.isClosed()).isFalse();
    } finally {
      newSocket.close();
    }

    // Period of 0 disables watching DNS names.
    activeInstance.set(instance1);
    ConnectorConfig unwatchedConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withFailoverPeriod(Duration.ZERO)
            .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
            .build();
    Connector unwatchedConnector =
        newConnector(
            unwatchedConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> activeInstance.get());
    Socket unwatchedSocket =
        unwatchedConnector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(unwatchedConfig)
                .withDomainName(domain)
                .build());
    try {
      assertThat(readLine(unwatchedSocket)).isEqualTo(SERVER_MESSAGE);
      activeInstance.set(instance2);
      assertThat(unwatchedSocket.isClosed()).isFalse();
    } finally {
      unwatchedSocket.close();
    }
  }

  @Test
  public void connect_whenBothInstanceNameAndDomainNameSet_prefersInstanceName()
      throws IOException {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder().withEnableBuiltinTelemetry(false).build();
    AtomicInteger resolverCalls = new AtomicInteger();
    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> {
              resolverCalls.incrementAndGet();
              throw new IllegalStateException(
                  "Resolver should not be called when instanceName set");
            });

    Socket socket =
        connector.connect(
            new ConnectionConfig.Builder()
                .withConnectorConfig(connectorConfig)
                .withInstanceName(InstanceName.parse(INSTANCE_NAME))
                .withDomainName("write-ep.global.alloydb-psa.goog")
                .build());
    try {
      assertThat(readLine(socket)).isEqualTo(SERVER_MESSAGE);
      assertThat(resolverCalls.get()).isEqualTo(0);
    } finally {
      socket.close();
    }
  }

  @Test
  public void connect_whenNeitherInstanceNameNorDomainNameSet_throwsIllegalArgumentException() {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig config = new ConnectorConfig.Builder().build();
    Connector connector = newConnector(config, mock);
    ConnectionConfig emptyConfig =
        new ConnectionConfig.Builder().withConnectorConfig(config).build();

    assertThrows(IllegalArgumentException.class, () -> connector.connect(emptyConfig));
  }

  @Test
  public void connect_withDnsDomainAndNoAllowedTargets_throwsIOException() {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig config = new ConnectorConfig.Builder().build();
    AtomicInteger resolverCalls = new AtomicInteger();
    Connector connector =
        newConnector(
            config,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            name -> {
              resolverCalls.incrementAndGet();
              return InstanceName.parse(INSTANCE_NAME);
            });
    ConnectionConfig dnsConfig =
        new ConnectionConfig.Builder()
            .withConnectorConfig(config)
            .withDomainName("write-ep.global.alloydb-psa.goog")
            .build();

    IOException ex = assertThrows(IOException.class, () -> connector.connect(dnsConfig));
    assertThat(ex).hasMessageThat().contains(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS);
    assertThat(resolverCalls.get()).isEqualTo(0);
  }

  @Test
  public void
      connect_withDnsDomainToDisallowedTarget_throwsIOExceptionAndWatcherKeepsOpenConnections()
          throws Exception {
    String domain = "write-ep.global.alloydb-psa.goog";
    KeyPair serverKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate serverCert =
        TestCertificates.INSTANCE.buildDnsServerCertificate(serverKeyPair.getPublic(), domain);
    sslServer.setServerCredentials(serverCert, serverKeyPair.getPrivate());

    String disallowedInstance =
        "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER2>/instances/<INSTANCE2>";
    AtomicReference<String> activeRecord = new AtomicReference<>(INSTANCE_NAME);
    List<String> allowedTargets =
        Collections.singletonList("projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>");

    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withFailoverPeriod(Duration.ofMillis(20))
            .withDnsAllowedTargets(allowedTargets)
            .build();
    InstanceResolver resolver =
        new DnsInstanceResolver(
            name -> Collections.singletonList(activeRecord.get()),
            DnsAllowlist.parse(allowedTargets));
    Connector connector =
        newConnector(
            connectorConfig,
            mock,
            new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
            new ConcurrentHashMap<>(),
            defaultExecutor,
            resolver);

    ConnectionConfig dnsConfig =
        new ConnectionConfig.Builder()
            .withConnectorConfig(connectorConfig)
            .withDomainName(domain)
            .build();
    Socket allowedSocket = connector.connect(dnsConfig);
    try {
      assertThat(readLine(allowedSocket)).isEqualTo(SERVER_MESSAGE);

      // Point TXT record to a disallowed cluster: new dials fail and existing connection stays
      // open across watcher ticks.
      activeRecord.set(disallowedInstance);
      IOException ex = assertThrows(IOException.class, () -> connector.connect(dnsConfig));
      assertThat(ex).hasMessageThat().contains("not an allowed target");

      waitUntilClosed(allowedSocket, Duration.ofMillis(120));
      assertThat(allowedSocket.isClosed()).isFalse();
    } finally {
      allowedSocket.close();
    }
  }

  @Test
  public void connect_withInstanceName_notRestrictedByDnsAllowedTargets() throws IOException {
    MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withEnableBuiltinTelemetry(false)
            .withDnsAllowedTargets(Collections.singletonList("projects/other-project"))
            .build();
    Connector connector = newConnector(connectorConfig, mock);
    ConnectionConfig uriConfig =
        new ConnectionConfig.Builder()
            .withConnectorConfig(connectorConfig)
            .withInstanceName(InstanceName.parse(INSTANCE_NAME))
            .build();

    Socket socket = connector.connect(uriConfig);
    try {
      assertThat(readLine(socket)).isEqualTo(SERVER_MESSAGE);
    } finally {
      socket.close();
    }
  }

  private static void waitUntilClosed(Socket socket, Duration timeout) throws InterruptedException {
    long deadlineNanos = System.nanoTime() + timeout.toNanos();
    while (!socket.isClosed() && System.nanoTime() < deadlineNanos) {
      Thread.sleep(10);
    }
  }

  private String readLine(Socket socket) throws IOException {
    BufferedReader bufferedReader =
        new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
    return bufferedReader.readLine();
  }
}
