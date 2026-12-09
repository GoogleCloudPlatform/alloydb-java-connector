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
import static org.junit.Assert.assertThrows;

import com.google.cloud.alloydb.v1alpha.InstanceName;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Before;
import org.junit.Test;

public class InternalConnectorRegistryTest {

  private static final String INSTANCE_NAME =
      "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>";

  @Before
  public void setUp() {
    InternalConnectorRegistry.INSTANCE.setCredentialFactoryProvider(
        new CredentialFactoryProvider(new StubCredentialFactory()));
  }

  @Test
  @SuppressWarnings("AssertThrowsMinimizer")
  public void create_failOnInvalidInstanceName() {
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                InternalConnectorRegistry.INSTANCE.connect(
                    new ConnectionConfig.Builder()
                        .withInstanceName(InstanceName.parse("myProject"))
                        .build()));
    assertThat(ex)
        .hasMessageThat()
        .contains("InstanceName.parse: formattedString not in valid format");
  }

  @Test
  @SuppressWarnings("AssertThrowsMinimizer")
  public void create_failOnEmptyTargetPrincipal() {
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                InternalConnectorRegistry.INSTANCE.connect(
                    new ConnectionConfig.Builder()
                        .withInstanceName(InstanceName.parse(INSTANCE_NAME))
                        .withConnectorConfig(
                            new ConnectorConfig.Builder()
                                .withDelegates(
                                    Collections.singletonList(
                                        "delegate-service-principal@example.com"))
                                .build())
                        .build()));
    assertThat(ex.getMessage()).contains(ConnectionConfig.ALLOYDB_TARGET_PRINCIPAL);
  }

  @Test
  public void registerConnection_failWithDuplicateName() {
    // Register a Connection
    String namedConnector = "my-connection-name";
    ConnectorConfig configWithDetails = new ConnectorConfig.Builder().build();
    InternalConnectorRegistry.INSTANCE.register(namedConnector, configWithDetails);

    // Assert that you can't register a connection with a duplicate name
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.register(namedConnector, configWithDetails));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s exists.", namedConnector));
  }

  @Test
  public void registerConnection_failWithDuplicateNameAndDifferentConfig() {
    String namedConnector = "test-connection";
    ConnectorConfig config =
        new ConnectorConfig.Builder().withTargetPrincipal("joe@test.com").build();
    InternalConnectorRegistry.INSTANCE.register(namedConnector, config);

    ConnectorConfig config2 =
        new ConnectorConfig.Builder().withTargetPrincipal("jane@test.com").build();

    // Assert that you can't register a connection with a duplicate name
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.register(namedConnector, config2));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s exists.", namedConnector));
  }

  @Test
  public void registerConnection_failWithMismatchedUniverseDomain() {
    String namedConnector = "custom-universe";
    ConnectorConfig config =
        new ConnectorConfig.Builder().withUniverseDomain("custom-universe.domain").build();

    IllegalStateException ex =
        assertThrows(
            IllegalStateException.class,
            () -> InternalConnectorRegistry.INSTANCE.register(namedConnector, config));
    assertThat(ex)
        .hasMessageThat()
        .contains(
            "The configured universe domain (custom-universe.domain) does not match "
                + "the credential universe domain (googleapis.com)");
  }

  @Test
  public void registerConnection_successWithMatchingUniverseDomain() {
    String namedConnector = "googleapis-universe";
    ConnectorConfig config =
        new ConnectorConfig.Builder().withUniverseDomain("googleapis.com").build();

    InternalConnectorRegistry.INSTANCE.register(namedConnector, config);
    InternalConnectorRegistry.INSTANCE.close(namedConnector);
  }

  @Test
  public void connect_failWithMismatchedUniverseDomain() {
    Properties connProps = new Properties();
    connProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    connProps.setProperty(ConnectionConfig.ALLOYDB_UNIVERSE_DOMAIN, "custom-universe.domain");
    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(connProps);

    IllegalStateException ex =
        assertThrows(
            IllegalStateException.class, () -> InternalConnectorRegistry.INSTANCE.connect(config));
    assertThat(ex)
        .hasMessageThat()
        .contains(
            "The configured universe domain (custom-universe.domain) does not match "
                + "the credential universe domain (googleapis.com)");
  }

  @Test
  public void closeNamedConnection_failWhenNotFound() {
    String namedConnector = "a-connection";
    // Assert that you can't close a connection that doesn't exist
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.close(namedConnector));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s does not exist.", namedConnector));
  }

  @Test
  public void connect_failOnClosedNamedConnection() {
    // Register a Connection
    String namedConnector = "my-connection";
    ConnectorConfig configWithDetails = new ConnectorConfig.Builder().build();
    InternalConnectorRegistry.INSTANCE.register(namedConnector, configWithDetails);

    // Close the named connection.
    InternalConnectorRegistry.INSTANCE.close(namedConnector);

    // Attempt and fail to connect using the cloudSqlNamedConnection connection property
    Properties connProps = new Properties();
    connProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, namedConnector);
    connProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    ConnectionConfig nameOnlyConfig = ConnectionConfig.fromConnectionProperties(connProps);

    // Assert that no connection is possible because the connector is closed.
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.connect(nameOnlyConfig));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s does not exist.", namedConnector));
  }

  @Test
  public void connect_failOnUnknownNamedConnection() {
    // Attempt and fail to connect using the Named Connection not registered
    String namedConnector = "first-connection";
    Properties connProps = new Properties();
    connProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, namedConnector);
    connProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    ConnectionConfig nameOnlyConfig = ConnectionConfig.fromConnectionProperties(connProps);
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.connect(nameOnlyConfig));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s does not exist.", namedConnector));
  }

  @Test
  public void connect_failOnNamedConnectionAfterResetInstance() {
    // Register a Connection
    String namedConnector = "this-connection";
    ConnectorConfig config = new ConnectorConfig.Builder().build();
    Properties connProps = new Properties();
    connProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    connProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, namedConnector);
    ConnectionConfig nameOnlyConfig = ConnectionConfig.fromConnectionProperties(connProps);

    InternalConnectorRegistry.INSTANCE.register(namedConnector, config);

    InternalConnectorRegistry.INSTANCE.resetInstance();

    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.connect(nameOnlyConfig));
    assertThat(ex)
        .hasMessageThat()
        .contains(String.format("Named connection %s does not exist.", namedConnector));
  }

  @Test
  public void connect_namedConnectorWorksWithPostgresHostDomainAndCustomFailoverPeriod()
      throws Exception {
    String registeredName = "dns-default-config";
    ConnectorRegistry.register(
        registeredName,
        new ConnectorConfig.Builder()
            .withFailoverPeriod(Duration.ofSeconds(15))
            .withDnsAllowedTargets(Collections.singletonList("projects/123456789"))
            .build());
    try {
      Connector registeredConnector =
          InternalConnectorRegistry.INSTANCE.getNamedConnector(registeredName);
      assertThat(registeredConnector.getConfig().getFailoverPeriod())
          .isEqualTo(Duration.ofSeconds(15));
      assertThat(registeredConnector.getConfig().getDnsAllowedTargets())
          .containsExactly("projects/123456789");
    } finally {
      ConnectorRegistry.close(registeredName);
    }

    String domain = "write-ep.global.alloydb-psa.goog";
    KeyPair serverKeyPair = RsaKeyPairGenerator.generateKeyPair();
    X509Certificate serverCert =
        TestCertificates.INSTANCE.buildDnsServerCertificate(serverKeyPair.getPublic(), domain);
    FakeSslServer server = new FakeSslServer("HELLO", serverCert, serverKeyPair.getPrivate());
    server.start("127.0.0.1");
    ScheduledExecutorService scheduled = Executors.newScheduledThreadPool(2);
    String namedConnector = "dns-failover-connector";
    try {
      InstanceName instance1 =
          InstanceName.parse(
              "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE1>");
      InstanceName instance2 =
          InstanceName.parse(
              "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE2>");
      AtomicReference<InstanceName> activeInstance = new AtomicReference<>(instance1);

      ConnectorConfig connectorConfig =
          new ConnectorConfig.Builder()
              .withEnableBuiltinTelemetry(false)
              .withFailoverPeriod(Duration.ofMillis(20))
              .withDnsAllowedTargets(Collections.singletonList("projects/<PROJECT>"))
              .build();
      CredentialFactoryProvider stubCreds =
          new CredentialFactoryProvider(new StubCredentialFactory());
      CredentialFactory credFactory = stubCreds.getInstanceCredentialFactory(connectorConfig);
      MockAlloyDBAdminGrpc mock = new MockAlloyDBAdminGrpc("127.0.0.1", IpType.PRIVATE);
      com.google.common.util.concurrent.ListeningScheduledExecutorService listeningExecutor =
          com.google.common.util.concurrent.MoreExecutors.listeningDecorator(scheduled);
      ConnectionInfoRepository repo =
          new StubConnectionInfoRepositoryFactory(listeningExecutor, mock)
              .create(credFactory, connectorConfig);
      Connector connector =
          new Connector(
              connectorConfig,
              listeningExecutor,
              repo,
              TestCertificates.INSTANCE.getClientKey(),
              new DefaultConnectionInfoCacheFactory(RefreshStrategy.REFRESH_AHEAD),
              new ConcurrentHashMap<>(),
              new DefaultAccessTokenSupplier(credFactory),
              "unit-test",
              new ConcurrentHashMap<>(),
              name -> activeInstance.get());
      InternalConnectorRegistry.INSTANCE.register(namedConnector, connector);

      Properties connProps = new Properties();
      connProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, namedConnector);
      connProps.setProperty(
          ConnectionConfig.POSTGRES_HOST_PROP, "Write-Ep.Global.AlloyDB-PSA.Goog.");
      ConnectionConfig connectionConfig = ConnectionConfig.fromConnectionProperties(connProps);
      assertThat(connectionConfig.getInstanceName()).isNull();
      assertThat(connectionConfig.getDomainName()).isEqualTo(domain);

      Socket socket = InternalConnectorRegistry.INSTANCE.connect(connectionConfig);
      try {
        BufferedReader reader =
            new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        assertThat(reader.readLine()).isEqualTo("HELLO");

        activeInstance.set(instance2);
        long deadlineNanos = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (!socket.isClosed() && System.nanoTime() < deadlineNanos) {
          Thread.sleep(10);
        }
        assertThat(socket.isClosed()).isTrue();
      } finally {
        socket.close();
      }
    } finally {
      InternalConnectorRegistry.INSTANCE.close(namedConnector);
      server.stop();
      scheduled.shutdownNow();
    }
  }

  @Test
  public void connect_namedConnectorWithoutDnsAllowedTargets_rejectsPostgresHostDomain() {
    String namedConnector = "no-dns-targets-connector";
    ConnectorRegistry.register(namedConnector, new ConnectorConfig.Builder().build());
    try {
      Properties connProps = new Properties();
      connProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, namedConnector);
      connProps.setProperty(
          ConnectionConfig.POSTGRES_HOST_PROP, "write-ep.global.alloydb-psa.goog");
      ConnectionConfig connectionConfig = ConnectionConfig.fromConnectionProperties(connProps);

      IOException ex =
          assertThrows(
              IOException.class,
              () -> InternalConnectorRegistry.INSTANCE.connect(connectionConfig));
      assertThat(ex).hasMessageThat().contains(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS);
    } finally {
      ConnectorRegistry.close(namedConnector);
    }
  }

  @Test
  public void connect_failWhenMissingInstanceNameAndDomainName() {
    ConnectionConfig emptyConfig = new ConnectionConfig.Builder().build();
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> InternalConnectorRegistry.INSTANCE.connect(emptyConfig));
    assertThat(ex).hasMessageThat().contains("alloydbInstanceName property not set");
  }

  @Test
  public void addArtifactId_checkUserAgents() {
    String artifactId = "unit testing";
    InternalConnectorRegistry.INSTANCE.addArtifactId(artifactId);

    assertThat(InternalConnectorRegistry.INSTANCE.getUserAgents()).contains(artifactId);
  }
}
