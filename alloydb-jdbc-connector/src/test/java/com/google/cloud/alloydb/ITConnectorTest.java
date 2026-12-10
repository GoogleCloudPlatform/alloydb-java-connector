/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.cloud.alloydb;

import static com.google.common.truth.Truth.assertThat;

import com.google.cloud.alloydb.v1alpha.InstanceName;
import com.google.common.base.Objects;
import com.google.common.util.concurrent.ListeningScheduledExecutorService;
import com.google.common.util.concurrent.MoreExecutors;
import java.io.IOException;
import java.net.ConnectException;
import java.net.Socket;
import java.security.KeyPair;
import java.security.cert.CertificateException;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import javax.net.ssl.SSLSocket;
import org.bouncycastle.operator.OperatorCreationException;
import org.conscrypt.Conscrypt;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ITConnectorTest {

  private String instanceName;
  private ListeningScheduledExecutorService executor;
  private ConnectionInfoRepositoryFactory connectionInfoRepositoryFactory;
  private ConnectionInfoRepository connectionInfoRepo;
  private CredentialFactoryProvider credentialFactoryProvider;
  private AccessTokenSupplier accessTokenSupplier;
  private CredentialFactory credentialFactory;
  private static final String USER_AGENT = "integration tests";

  @Before
  public void setUp() throws IOException {
    executor = newTestExecutor();
    instanceName = System.getenv("ALLOYDB_INSTANCE_NAME");
    // Create the client once and close it later.
    ConnectorConfig config = new ConnectorConfig.Builder().build();
    credentialFactoryProvider = new CredentialFactoryProvider();
    CredentialFactory instanceCredentialFactory =
        credentialFactoryProvider.getInstanceCredentialFactory(config);
    connectionInfoRepositoryFactory =
        new DefaultConnectionInfoRepositoryFactory(executor, USER_AGENT);
    connectionInfoRepo = connectionInfoRepositoryFactory.create(instanceCredentialFactory, config);
    accessTokenSupplier = new DefaultAccessTokenSupplier(instanceCredentialFactory);
    credentialFactory = instanceCredentialFactory;
  }

  @After
  public void tearDown() {
    executor.shutdown();
  }

  private ListeningScheduledExecutorService newTestExecutor() {
    ScheduledThreadPoolExecutor executor =
        (ScheduledThreadPoolExecutor) Executors.newScheduledThreadPool(2);
    executor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    executor.setContinueExistingPeriodicTasksAfterShutdownPolicy(false);
    return MoreExecutors.listeningDecorator(
        MoreExecutors.getExitingScheduledExecutorService(executor));
  }

  @Test
  public void testConnect_createsSocketConnection() throws IOException {
    Socket socket = null;
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(instanceName)).build();
    try {
      Connector connector =
          new Connector(
              config.getConnectorConfig(),
              executor,
              connectionInfoRepo,
              RsaKeyPairGenerator.generateKeyPair(),
              new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
              new ConcurrentHashMap<>(),
              accessTokenSupplier,
              credentialFactory,
              USER_AGENT);

      socket = connector.connect(config);

      assertThat(socket.getKeepAlive()).isTrue();
      assertThat(socket.getTcpNoDelay()).isTrue();
    } finally {
      if (socket != null) {
        socket.close();
      }
    }
  }

  /**
   * The same connection against the real instance, served by Conscrypt rather than the JRE's
   * provider. This is the only coverage that the server-side proxy completes a handshake with
   * BoringSSL and that the connector's Conscrypt trust manager accepts the real certificate chain;
   * ConnectionSocketConscryptTest can only use a local peer.
   *
   * <p>It does not assert that a post-quantum group was negotiated. No JSSE API reports the
   * negotiated group, and pinning the client to a hybrid group here would change TLS behavior for
   * everything else in this JVM, including the Admin API calls. See docs/pqc.md for how to confirm
   * the group on the wire.
   */
  @Test
  public void testConnect_withConscrypt_createsSocketConnection() throws IOException {
    // The scheduled GraalVM job runs this class -- the native profile's surefire include list
    // matches IT*.java -- and Conscrypt cannot load there. See NativeImage.
    NativeImage.assumeConscryptIsLoadable();
    SSLSocket socket = null;
    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withInstanceName(InstanceName.parse(instanceName))
            .withTlsProvider(TlsProvider.CONSCRYPT)
            // With built-in telemetry on, the connector wraps the socket in an
            // InstrumentedSocket, which is a plain Socket. Turn it off so the connector hands
            // back the SSLSocket itself and the TLS session can be inspected.
            .withConnectorConfig(
                new ConnectorConfig.Builder().withEnableBuiltinTelemetry(false).build())
            .build();
    try {
      Connector connector =
          new Connector(
              config.getConnectorConfig(),
              executor,
              connectionInfoRepo,
              RsaKeyPairGenerator.generateKeyPair(),
              new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
              new ConcurrentHashMap<>(),
              accessTokenSupplier,
              credentialFactory,
              USER_AGENT);

      socket = (SSLSocket) connector.connect(config);

      assertThat(Conscrypt.isConscrypt(socket)).isTrue();
      assertThat(socket.getSession().getProtocol()).isEqualTo("TLSv1.3");
      assertThat(socket.getKeepAlive()).isTrue();
      assertThat(socket.getTcpNoDelay()).isTrue();
    } finally {
      if (socket != null) {
        socket.close();
      }
    }
  }

  @Test
  public void testConnect_whenTlsHandshakeFails()
      throws IOException, CertificateException, OperatorCreationException {
    KeyPair clientConnectorKeyPair = RsaKeyPairGenerator.generateKeyPair();
    StubConnectionInfoCache stubConnectionInfoCache = new StubConnectionInfoCache();
    stubConnectionInfoCache.setConnectionInfo(
        new ConnectionInfo(
            "127.0.0.1", // localhost doesn't do TLS
            "127.0.0.1", // localhost doesn't do TLS
            "abcde.12345.us-central1.alloydb.goog",
            "some-instance",
            TestCertificates.INSTANCE.getEphemeralCertificate(
                clientConnectorKeyPair.getPublic(), Instant.now()),
            Arrays.asList(
                TestCertificates.INSTANCE.getIntermediateCertificate(),
                TestCertificates.INSTANCE.getRootCertificate()),
            TestCertificates.INSTANCE.getRootCertificate()));
    StubConnectionInfoCacheFactory connectionInfoCacheFactory =
        new StubConnectionInfoCacheFactory(stubConnectionInfoCache);
    Socket socket = null;
    ConnectionConfig config =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(instanceName)).build();

    try {
      Connector connector =
          new Connector(
              config.getConnectorConfig(),
              executor,
              connectionInfoRepo,
              clientConnectorKeyPair,
              connectionInfoCacheFactory,
              new ConcurrentHashMap<>(),
              accessTokenSupplier,
              credentialFactory,
              USER_AGENT);
      socket = connector.connect(config);
    } catch (ConnectException ignore) {
      // The socket connect will fail because it's trying to connect to localhost with TLS certs.
      // So ignore the exception here.
    } finally {
      if (socket != null) {
        socket.close();
      }
      if (executor != null) {
        executor.shutdown();
      }
    }

    assertThat(stubConnectionInfoCache.hasForceRefreshed()).isTrue();
    assertThat(stubConnectionInfoCache.hasRefreshedIfExpired()).isTrue();
    assertThat(stubConnectionInfoCache.hasClosed()).isFalse();
  }

  @Test
  public void testEquals() {
    KeyPair clientConnectorKeyPair = RsaKeyPairGenerator.generateKeyPair();
    DefaultConnectionInfoCacheFactory connectionInfoCacheFactory =
        new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD);
    ListeningScheduledExecutorService exec =
        MoreExecutors.listeningDecorator(Executors.newSingleThreadScheduledExecutor());
    ConnectorConfig config = new ConnectorConfig.Builder().build();
    ConnectorConfig newConfig =
        new ConnectorConfig.Builder().withAdminServiceEndpoint("endpoint:3443").build();
    CredentialFactory instanceCredentialFactory =
        credentialFactoryProvider.getInstanceCredentialFactory(newConfig);
    ConnectionInfoRepository newConnectionInfoRepo =
        connectionInfoRepositoryFactory.create(instanceCredentialFactory, config);

    Connector a =
        new Connector(
            config,
            executor,
            connectionInfoRepo,
            clientConnectorKeyPair,
            connectionInfoCacheFactory,
            new ConcurrentHashMap<>(),
            accessTokenSupplier,
            credentialFactory,
            USER_AGENT);

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                newConfig, // Different
                executor,
                connectionInfoRepo,
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                exec, // Different
                connectionInfoRepo,
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                executor,
                newConnectionInfoRepo, // Different
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                executor,
                connectionInfoRepo,
                RsaKeyPairGenerator.generateKeyPair(), // Different
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                executor,
                connectionInfoRepo,
                clientConnectorKeyPair,
                new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD), // Different
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                executor,
                connectionInfoRepo,
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                null, // Different
                credentialFactory,
                USER_AGENT));

    assertThat(a)
        .isNotEqualTo(
            new Connector(
                config,
                executor,
                connectionInfoRepo,
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                new ConcurrentHashMap<>(),
                accessTokenSupplier,
                credentialFactory,
                null)); // Different
  }

  @Test
  public void testHashCode() {
    KeyPair clientConnectorKeyPair = RsaKeyPairGenerator.generateKeyPair();
    DefaultConnectionInfoCacheFactory connectionInfoCacheFactory =
        new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD);
    ConcurrentHashMap<ConnectionConfig, ConnectionInfoCache> instances = new ConcurrentHashMap<>();
    ConnectorConfig config = new ConnectorConfig.Builder().build();

    Connector a =
        new Connector(
            config,
            executor,
            connectionInfoRepo,
            clientConnectorKeyPair,
            connectionInfoCacheFactory,
            instances,
            accessTokenSupplier,
            credentialFactory,
            USER_AGENT);

    assertThat(a.hashCode())
        .isEqualTo(
            Objects.hashCode(
                config,
                executor,
                connectionInfoRepo,
                clientConnectorKeyPair,
                connectionInfoCacheFactory,
                instances,
                accessTokenSupplier,
                credentialFactory,
                USER_AGENT));
  }
}
