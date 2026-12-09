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
import static org.junit.Assert.fail;

import com.google.cloud.alloydb.v1alpha.InstanceName;
import com.google.common.base.Objects;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;
import org.junit.Test;
import org.postgresql.Driver;

public class ConnectionConfigTest {

  private static final String INSTANCE_NAME =
      "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>";

  @Test
  public void testConfigFromProps() {
    final String wantNamedConnector = "my-connection";
    final String wantTargetPrincipal = "test@example.com";
    final List<String> wantDelegates = Arrays.asList("test1@example.com", "test2@example.com");
    final String delegates = wantDelegates.stream().collect(Collectors.joining(","));
    final String wantAdminServiceEndpoint = "alloydb.googleapis.com:443";
    final String wantPath = "my-path";
    final String iamAuthN = "true";
    final String wantQuotaProject = "myNewProject";
    final String ipType = "PUBLIC";
    final String refreshStrategy = "REFRESH_AHEAD";

    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    props.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, wantNamedConnector);
    props.setProperty(ConnectionConfig.ALLOYDB_TARGET_PRINCIPAL, wantTargetPrincipal);
    props.setProperty(ConnectionConfig.ALLOYDB_DELEGATES, delegates);
    props.setProperty(ConnectionConfig.ALLOYDB_ADMIN_SERVICE_ENDPOINT, wantAdminServiceEndpoint);
    props.setProperty(ConnectionConfig.ALLOYDB_GOOGLE_CREDENTIALS_PATH, wantPath);
    props.setProperty(ConnectionConfig.ENABLE_IAM_AUTH_PROPERTY, iamAuthN);
    props.setProperty(ConnectionConfig.ALLOYDB_QUOTA_PROJECT, wantQuotaProject);
    props.setProperty(ConnectionConfig.ALLOYDB_IP_TYPE, ipType);
    props.setProperty(ConnectionConfig.ALLOYDB_REFRESH_STRATEGY, refreshStrategy);

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);

    assertThat(config.getInstanceName().toString()).isEqualTo(INSTANCE_NAME);
    assertThat(config.getNamedConnector()).isEqualTo(wantNamedConnector);
    assertThat(config.getConnectorConfig().getTargetPrincipal()).isEqualTo(wantTargetPrincipal);
    assertThat(config.getConnectorConfig().getDelegates()).isEqualTo(wantDelegates);
    assertThat(config.getConnectorConfig().getAdminServiceEndpoint())
        .isEqualTo(wantAdminServiceEndpoint);
    assertThat(config.getConnectorConfig().getGoogleCredentialsPath()).isEqualTo(wantPath);
    assertThat(config.getConnectorConfig().getQuotaProject()).isEqualTo(wantQuotaProject);
    assertThat(config.getAuthType()).isEqualTo(AuthType.IAM);
    assertThat(config.getIpType()).isEqualTo(IpType.PUBLIC);
    assertThat(config.getConnectorConfig().getRefreshStrategy())
        .isEqualTo(RefreshStrategy.REFRESH_AHEAD);
    assertThat(config.getConnectorConfig().isEnableBuiltinTelemetry()).isTrue();
  }

  @Test
  public void testConfigFromProps_enableBuiltinTelemetryFalse() {
    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    props.setProperty(ConnectionConfig.ALLOYDB_ENABLE_BUILTIN_TELEMETRY, "false");

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);

    assertThat(config.getConnectorConfig().isEnableBuiltinTelemetry()).isFalse();
  }

  @Test
  public void testConfigFromProps_enableBuiltinTelemetryDefaultsToTrue() {
    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);

    assertThat(config.getConnectorConfig().isEnableBuiltinTelemetry()).isTrue();
  }

  @Test
  public void testConfigFromProps_withUniverseDomain() {
    final String wantUniverseDomain = "test-universe.test";

    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    props.setProperty(ConnectionConfig.ALLOYDB_UNIVERSE_DOMAIN, wantUniverseDomain);

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);

    assertThat(config.getConnectorConfig().getUniverseDomain()).isEqualTo(wantUniverseDomain);
  }

  @Test
  public void testConfigFromBuilder() {
    final InstanceName wantInstance = InstanceName.parse(INSTANCE_NAME);
    final String wantNamedConnector = "my-connection";
    final String wantTargetPrincipal = "test@example.com";
    final List<String> wantDelegates = Arrays.asList("test1@example.com", "test2@example.com");
    final String wantAdminServiceEndpoint = "alloydb.googleapis.com:443";
    final String wantPath = "my-path";
    final AuthType wantAuthType = AuthType.PASSWORD;
    final String wantQuotaProject = "myNewProject";
    final IpType ipType = IpType.PRIVATE;

    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder()
            .withTargetPrincipal(wantTargetPrincipal)
            .withDelegates(wantDelegates)
            .withAdminServiceEndpoint(wantAdminServiceEndpoint)
            .withGoogleCredentialsPath(wantPath)
            .withQuotaProject(wantQuotaProject)
            .build();

    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withInstanceName(wantInstance)
            .withNamedConnector(wantNamedConnector)
            .withConnectorConfig(connectorConfig)
            .withAuthType(wantAuthType)
            .withIpType(ipType)
            .build();

    assertThat(config.getInstanceName()).isEqualTo(wantInstance);
    assertThat(config.getNamedConnector()).isEqualTo(wantNamedConnector);
    assertThat(config.getConnectorConfig()).isSameInstanceAs(connectorConfig);
    assertThat(config.getConnectorConfig().getTargetPrincipal()).isEqualTo(wantTargetPrincipal);
    assertThat(config.getConnectorConfig().getDelegates()).isEqualTo(wantDelegates);
    assertThat(config.getConnectorConfig().getAdminServiceEndpoint())
        .isEqualTo(wantAdminServiceEndpoint);
    assertThat(config.getConnectorConfig().getGoogleCredentialsPath()).isEqualTo(wantPath);
    assertThat(config.getConnectorConfig().getQuotaProject()).isEqualTo(wantQuotaProject);
    assertThat(config.getAuthType()).isEqualTo(wantAuthType);
    assertThat(config.getIpType()).isEqualTo(IpType.PRIVATE);
  }

  @Test
  public void testConfigFromBuilder_withUniverseDomain() {
    final String wantUniverseDomain = "test-universe.test";

    ConnectorConfig connectorConfig =
        new ConnectorConfig.Builder().withUniverseDomain(wantUniverseDomain).build();

    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withInstanceName(InstanceName.parse(INSTANCE_NAME))
            .withConnectorConfig(connectorConfig)
            .build();

    assertThat(config.getConnectorConfig().getUniverseDomain()).isEqualTo(wantUniverseDomain);
  }

  @Test
  public void testWithConnectorConfig() {
    final InstanceName wantInstance = InstanceName.parse(INSTANCE_NAME);
    final String wantNamedConnector = "my-connection";

    ConnectorConfig connectorConfig = new ConnectorConfig.Builder().build();

    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withInstanceName(wantInstance)
            .withNamedConnector(wantNamedConnector)
            .build();

    assertThat(config.getInstanceName()).isEqualTo(wantInstance);
    assertThat(config.getNamedConnector()).isEqualTo(wantNamedConnector);
    assertThat(config.getConnectorConfig()).isNotSameInstanceAs(connectorConfig);

    ConnectionConfig newConfig = config.withConnectorConfig(connectorConfig);

    assertThat(newConfig).isNotSameInstanceAs(config);
    assertThat(newConfig.getInstanceName()).isEqualTo(wantInstance);
    assertThat(newConfig.getNamedConnector()).isEqualTo(wantNamedConnector);
    assertThat(newConfig.getConnectorConfig()).isSameInstanceAs(connectorConfig);
  }

  @Test
  public void testEqual_withInstanceNameEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withInstanceNameNotEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder().withInstanceName(InstanceName.parse(INSTANCE_NAME)).build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder()
            .withInstanceName(InstanceName.parse(INSTANCE_NAME + "diff"))
            .build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withNamedConnectorEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder().withNamedConnector("my-connection").build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder().withNamedConnector("my-connection").build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withNamedConnectorNotEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder().withNamedConnector("my-connection").build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder().withNamedConnector("new-connection").build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withConnectorConfigEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder()
            .withConnectorConfig(new ConnectorConfig.Builder().build())
            .build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder()
            .withConnectorConfig(new ConnectorConfig.Builder().build())
            .build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withConnectorConfigNotEqual() {
    ConnectionConfig k1 =
        new ConnectionConfig.Builder()
            .withConnectorConfig(new ConnectorConfig.Builder().build())
            .build();
    ConnectionConfig k2 =
        new ConnectionConfig.Builder()
            .withConnectorConfig(
                new ConnectorConfig.Builder().withTargetPrincipal("test@example.com").build())
            .build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testHashCode() {
    final String wantTargetPrincipal = "test@example.com";
    final List<String> wantDelegates = Arrays.asList("test1@example.com", "test2@example.com");
    final String wantAdminServiceEndpoint = "alloydb.googleapis.com:443";
    final InstanceName wantInstance = InstanceName.parse(INSTANCE_NAME);
    final String wantNamedConnector = "my-connection";
    final String wantQuotaProject = "myNewProject";
    final IpType ipType = IpType.PUBLIC;

    ConnectorConfig cc =
        new ConnectorConfig.Builder()
            .withTargetPrincipal(wantTargetPrincipal)
            .withDelegates(wantDelegates)
            .withAdminServiceEndpoint(wantAdminServiceEndpoint)
            .withQuotaProject(wantQuotaProject)
            .build();

    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withInstanceName(wantInstance)
            .withNamedConnector(wantNamedConnector)
            .withConnectorConfig(cc)
            .withIpType(ipType)
            .build();

    assertThat(config.hashCode())
        .isEqualTo(Objects.hashCode(wantInstance, null, wantNamedConnector, ipType, cc));
  }

  @Test
  public void testDnsDomainFromPostgresHostAndEagerNormalization() {
    Properties props = new Properties();
    props.setProperty(ConnectionConfig.POSTGRES_HOST_PROP, "My-Write-Ep.Global.AlloyDB-PSA.Goog.");
    props.setProperty(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "projects/p");

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);
    assertThat(config.getInstanceName()).isNull();
    assertThat(config.getDomainName()).isEqualTo("my-write-ep.global.alloydb-psa.goog");
    assertThat(config.getConnectorConfig().getFailoverPeriod())
        .isEqualTo(ConnectorConfig.DEFAULT_FAILOVER_PERIOD);
    assertThat(config.getConnectorConfig().getDnsAllowedTargets()).containsExactly("projects/p");

    Properties lowercaseProps = new Properties();
    lowercaseProps.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");
    lowercaseProps.setProperty(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "projects/p");
    ConnectionConfig lowercaseConfig = ConnectionConfig.fromConnectionProperties(lowercaseProps);
    assertThat(config).isEqualTo(lowercaseConfig);
    assertThat(config.hashCode()).isEqualTo(lowercaseConfig.hashCode());

    InstanceName resolved = InstanceName.parse("projects/p/locations/r/clusters/c/instances/i");
    ConnectionConfig resolvedConfig = config.withResolvedInstance(resolved);
    assertThat(resolvedConfig.getInstanceName()).isEqualTo(resolved);
    assertThat(resolvedConfig.getDomainName()).isNull();

    Properties uriProps = new Properties();
    uriProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, resolved.toString());
    uriProps.setProperty(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "projects/p");
    assertThat(resolvedConfig).isEqualTo(ConnectionConfig.fromConnectionProperties(uriProps));
  }

  @Test
  public void testDnsAllowedTargetsFromProps() {
    Properties multiProps = new Properties();
    multiProps.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");
    multiProps.setProperty(
        ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS,
        "projects/123456789, projects/123456789/locations/us-central1/clusters/c1");
    ConnectionConfig multiConfig = ConnectionConfig.fromConnectionProperties(multiProps);
    assertThat(multiConfig.getConnectorConfig().getDnsAllowedTargets())
        .containsExactly(
            "projects/123456789", "projects/123456789/locations/us-central1/clusters/c1")
        .inOrder();

    // Blank property is treated as unset for explicit instance URI connections.
    Properties blankWithUri = new Properties();
    blankWithUri.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    blankWithUri.setProperty(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "   ");
    assertThat(
            ConnectionConfig.fromConnectionProperties(blankWithUri)
                .getConnectorConfig()
                .getDnsAllowedTargets())
        .isEmpty();

    // Unnamed DNS connections require at least one allowed target.
    Properties missingTargets = new Properties();
    missingTargets.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");
    IllegalArgumentException missingEx =
        assertThrows(
            IllegalArgumentException.class,
            () -> ConnectionConfig.fromConnectionProperties(missingTargets));
    assertThat(missingEx).hasMessageThat().contains(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS);

    // Named connector supplies its own ConnectorConfig, so JDBC property may omit allowed targets.
    Properties namedConnectorProps = new Properties();
    namedConnectorProps.setProperty(ConnectionConfig.ALLOYDB_NAMED_CONNECTOR, "my-connector");
    namedConnectorProps.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");
    ConnectionConfig namedConfig = ConnectionConfig.fromConnectionProperties(namedConnectorProps);
    assertThat(namedConfig.getDomainName()).isEqualTo("my-write-ep.global.alloydb-psa.goog");
    assertThat(namedConfig.getConnectorConfig().getDnsAllowedTargets()).isEmpty();

    // Malformed targets and trailing/empty commas fail validation.
    Properties malformedProps = new Properties();
    malformedProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    malformedProps.setProperty(ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "my-project");
    assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(malformedProps));

    Properties trailingCommaProps = new Properties();
    trailingCommaProps.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");
    trailingCommaProps.setProperty(
        ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, "projects/123456789,");
    assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(trailingCommaProps));
  }

  @Test
  public void testFailoverPeriodFromProps() {
    Properties defaultProps = new Properties();
    defaultProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    assertThat(
            ConnectionConfig.fromConnectionProperties(defaultProps)
                .getConnectorConfig()
                .getFailoverPeriod())
        .isEqualTo(Duration.ofSeconds(30));

    Properties customProps = new Properties();
    customProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    customProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, "10000");
    assertThat(
            ConnectionConfig.fromConnectionProperties(customProps)
                .getConnectorConfig()
                .getFailoverPeriod())
        .isEqualTo(Duration.ofSeconds(10));

    Properties millisProps = new Properties();
    millisProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    millisProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, " 2500 ");
    assertThat(
            ConnectionConfig.fromConnectionProperties(millisProps)
                .getConnectorConfig()
                .getFailoverPeriod())
        .isEqualTo(Duration.ofMillis(2500));

    Properties blankProps = new Properties();
    blankProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    blankProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, "   ");
    assertThat(
            ConnectionConfig.fromConnectionProperties(blankProps)
                .getConnectorConfig()
                .getFailoverPeriod())
        .isEqualTo(Duration.ofSeconds(30));

    Properties disabledProps = new Properties();
    disabledProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    disabledProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, "0");
    assertThat(
            ConnectionConfig.fromConnectionProperties(disabledProps)
                .getConnectorConfig()
                .getFailoverPeriod())
        .isEqualTo(Duration.ZERO);

    Properties negativeProps = new Properties();
    negativeProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    negativeProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, "-1");
    IllegalArgumentException negativeEx =
        assertThrows(
            IllegalArgumentException.class,
            () -> ConnectionConfig.fromConnectionProperties(negativeProps));
    assertThat(negativeEx).hasMessageThat().contains(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD);

    Properties nonNumericProps = new Properties();
    nonNumericProps.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    nonNumericProps.setProperty(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD, "abc");
    IllegalArgumentException nonNumericEx =
        assertThrows(
            IllegalArgumentException.class,
            () -> ConnectionConfig.fromConnectionProperties(nonNumericProps));
    assertThat(nonNumericEx).hasMessageThat().contains(ConnectionConfig.ALLOYDB_FAILOVER_PERIOD);
  }

  @Test
  public void testInstanceNameTakesPrecedenceOverPostgresHost() {
    Properties propsWithLocalhost = new Properties();
    propsWithLocalhost.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    propsWithLocalhost.setProperty(ConnectionConfig.POSTGRES_HOST_PROP, "localhost");

    ConnectionConfig configFromLocalhost =
        ConnectionConfig.fromConnectionProperties(propsWithLocalhost);
    assertThat(configFromLocalhost.getInstanceName()).isEqualTo(InstanceName.parse(INSTANCE_NAME));
    assertThat(configFromLocalhost.getDomainName()).isNull();

    Properties propsWithDnsHost = new Properties();
    propsWithDnsHost.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, INSTANCE_NAME);
    propsWithDnsHost.setProperty(
        ConnectionConfig.POSTGRES_HOST_PROP, "my-write-ep.global.alloydb-psa.goog");

    ConnectionConfig configFromDnsHost =
        ConnectionConfig.fromConnectionProperties(propsWithDnsHost);
    assertThat(configFromDnsHost.getInstanceName()).isEqualTo(InstanceName.parse(INSTANCE_NAME));
    assertThat(configFromDnsHost.getDomainName()).isNull();
  }

  @Test
  public void testFromDriverParseUrl() {
    Properties dnsProps =
        Driver.parseURL(
            "jdbc:postgresql://Write-Ep.Global.AlloyDB-PSA.Goog/mydb"
                + "?alloydbDnsAllowedTargets=projects/123456789",
            null);
    assertThat(dnsProps).isNotNull();
    ConnectionConfig dnsConfig = ConnectionConfig.fromConnectionProperties(dnsProps);
    assertThat(dnsConfig.getDomainName()).isEqualTo("write-ep.global.alloydb-psa.goog");
    assertThat(dnsConfig.getInstanceName()).isNull();
    assertThat(dnsConfig.getConnectorConfig().getDnsAllowedTargets())
        .isEqualTo(Collections.singletonList("projects/123456789"));

    Properties uriProps =
        Driver.parseURL("jdbc:postgresql:///mydb?alloydbInstanceName=" + INSTANCE_NAME, null);
    assertThat(uriProps).isNotNull();
    ConnectionConfig uriConfig = ConnectionConfig.fromConnectionProperties(uriProps);
    assertThat(uriConfig.getInstanceName()).isEqualTo(InstanceName.parse(INSTANCE_NAME));
    assertThat(uriConfig.getDomainName()).isNull();

    Properties hostAndUriProps =
        Driver.parseURL(
            "jdbc:postgresql://localhost/mydb?alloydbInstanceName=" + INSTANCE_NAME, null);
    assertThat(hostAndUriProps).isNotNull();
    ConnectionConfig hostAndUriConfig = ConnectionConfig.fromConnectionProperties(hostAndUriProps);
    assertThat(hostAndUriConfig.getInstanceName()).isEqualTo(InstanceName.parse(INSTANCE_NAME));
    assertThat(hostAndUriConfig.getDomainName()).isNull();
  }

  @Test
  public void testBuilder_normalizesDomainName() {
    ConnectionConfig config =
        new ConnectionConfig.Builder()
            .withDomainName("My-Write-Ep.Global.AlloyDB-PSA.Goog.")
            .build();
    assertThat(config.getDomainName()).isEqualTo("my-write-ep.global.alloydb-psa.goog");

    ConnectionConfig nullDomainConfig = new ConnectionConfig.Builder().withDomainName(null).build();
    assertThat(nullDomainConfig.getDomainName()).isNull();

    ConnectionConfig emptyDomainConfig = new ConnectionConfig.Builder().withDomainName("").build();
    assertThat(emptyDomainConfig.getDomainName()).isEmpty();
  }

  @Test
  public void testInvalidOrMissingPostgresHostAndInstanceNameRejected() {
    Properties localhostProps = new Properties();
    localhostProps.setProperty(ConnectionConfig.POSTGRES_HOST_PROP, "localhost");
    org.junit.Assert.assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(localhostProps));

    Properties badHostProps = new Properties();
    badHostProps.setProperty(ConnectionConfig.POSTGRES_HOST_PROP, "bad host");
    org.junit.Assert.assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(badHostProps));

    Properties emptyHostProps = new Properties();
    emptyHostProps.setProperty(ConnectionConfig.POSTGRES_HOST_PROP, "");
    org.junit.Assert.assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(emptyHostProps));

    Properties missingProps = new Properties();
    IllegalArgumentException missingEx =
        org.junit.Assert.assertThrows(
            IllegalArgumentException.class,
            () -> ConnectionConfig.fromConnectionProperties(missingProps));
    assertThat(missingEx)
        .hasMessageThat()
        .contains(String.format("'%s' must have format", ConnectionConfig.ALLOYDB_INSTANCE_NAME));

    Properties domainInInstanceNameProps = new Properties();
    domainInInstanceNameProps.setProperty(
        ConnectionConfig.ALLOYDB_INSTANCE_NAME, "my-write-ep.global.alloydb-psa.goog");
    org.junit.Assert.assertThrows(
        IllegalArgumentException.class,
        () -> ConnectionConfig.fromConnectionProperties(domainInInstanceNameProps));
  }

  @Test
  public void testInstanceName_withDomainScopedProject() {
    String projectName = "google.com:project";
    String instanceName =
        String.format(
            "projects/%s/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>", projectName);
    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, instanceName);

    ConnectionConfig config = ConnectionConfig.fromConnectionProperties(props);

    assertThat(config.getInstanceName().getProject()).isEqualTo(projectName);
  }

  @Test
  public void testInstanceName_withInvalidProject() {
    String instanceName = "projects///locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>";
    Properties props = new Properties();
    props.setProperty(ConnectionConfig.ALLOYDB_INSTANCE_NAME, instanceName);

    try {
      ConnectionConfig.fromConnectionProperties(props);
      fail();
    } catch (IllegalArgumentException e) {
      assertThat(e)
          .hasMessageThat()
          .contains(String.format("'%s' must have format", ConnectionConfig.ALLOYDB_INSTANCE_NAME));
    }
  }
}
