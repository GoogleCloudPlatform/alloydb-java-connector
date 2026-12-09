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

import com.google.cloud.alloydb.v1alpha.InstanceName;
import com.google.common.base.Preconditions;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

class ConnectionConfig {
  public static final String ALLOYDB_INSTANCE_NAME = "alloydbInstanceName";
  public static final String ALLOYDB_UNIVERSE_DOMAIN = "alloydbUniverseDomain";
  public static final String ALLOYDB_TARGET_PRINCIPAL = "alloydbTargetPrincipal";
  public static final String ALLOYDB_DELEGATES = "alloydbDelegates";
  public static final String ALLOYDB_NAMED_CONNECTOR = "alloydbNamedConnector";
  public static final String ALLOYDB_ADMIN_SERVICE_ENDPOINT = "alloydbAdminServiceEndpoint";
  public static final String ALLOYDB_GOOGLE_CREDENTIALS_PATH = "alloydbGoogleCredentialsPath";
  public static final String ALLOYDB_QUOTA_PROJECT = "alloydbQuotaProject";
  public static final String ENABLE_IAM_AUTH_PROPERTY = "alloydbEnableIAMAuth";
  public static final String ALLOYDB_IP_TYPE = "alloydbIpType";
  public static final String ALLOYDB_REFRESH_STRATEGY = "alloydbRefreshStrategy";
  public static final String ALLOYDB_ENABLE_BUILTIN_TELEMETRY = "alloydbEnableBuiltinTelemetry";
  public static final String ALLOYDB_FAILOVER_PERIOD = "alloydbFailoverPeriod";
  public static final String ALLOYDB_DNS_ALLOWED_TARGETS = "alloydbDnsAllowedTargets";
  public static final String POSTGRES_HOST_PROP = "PGHOST";
  public static final AuthType DEFAULT_AUTH_TYPE = AuthType.PASSWORD;
  public static final IpType DEFAULT_IP_TYPE = IpType.PRIVATE;
  private final InstanceName instanceName;
  private final String domainName;
  private final String namedConnector;
  private final ConnectorConfig connectorConfig;
  private final AuthType authType;
  private final IpType ipType;

  /** Create a new ConnectionConfig from the well known JDBC Connection properties. */
  static ConnectionConfig fromConnectionProperties(Properties props) {
    final String instanceNameStr = props.getProperty(ALLOYDB_INSTANCE_NAME);
    final String hostName = props.getProperty(POSTGRES_HOST_PROP);
    final InstanceName instanceName;
    final String domainName;
    if (instanceNameStr != null && !instanceNameStr.isEmpty()) {
      Preconditions.checkArgument(
          InstanceName.isParsableFrom(instanceNameStr),
          "'%s' must have format: projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>",
          ALLOYDB_INSTANCE_NAME);
      instanceName = InstanceName.parse(instanceNameStr);
      domainName = null;
    } else if (hostName != null && !hostName.isEmpty()) {
      Preconditions.checkArgument(
          DnsInstanceResolver.isValidDomain(hostName),
          "JDBC URL host '%s' must be a valid DNS domain name, or '%s' must have format: "
              + "projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>",
          hostName,
          ALLOYDB_INSTANCE_NAME);
      instanceName = null;
      domainName = DnsInstanceResolver.normalizeDomain(hostName);
    } else {
      throw new IllegalArgumentException(
          String.format(
              "'%s' must have format: projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>, "
                  + "or a domain name must be specified in the JDBC URL host",
              ALLOYDB_INSTANCE_NAME));
    }
    final String namedConnector = props.getProperty(ALLOYDB_NAMED_CONNECTOR);
    final String adminServiceEndpoint = props.getProperty(ALLOYDB_ADMIN_SERVICE_ENDPOINT);
    final String universeDomain = props.getProperty(ALLOYDB_UNIVERSE_DOMAIN);
    final String targetPrincipal = props.getProperty(ALLOYDB_TARGET_PRINCIPAL);
    final String delegatesStr = props.getProperty(ALLOYDB_DELEGATES);
    final List<String> delegates;
    if (delegatesStr != null && !delegatesStr.isEmpty()) {
      delegates = Arrays.asList(delegatesStr.split(","));
    } else {
      delegates = Collections.emptyList();
    }
    final String googleCredentialsPath = props.getProperty(ALLOYDB_GOOGLE_CREDENTIALS_PATH);
    final AuthType authType =
        Boolean.parseBoolean(props.getProperty(ENABLE_IAM_AUTH_PROPERTY))
            ? AuthType.IAM
            : AuthType.PASSWORD;
    final String quotaProject = props.getProperty(ALLOYDB_QUOTA_PROJECT);
    IpType ipType = IpType.PRIVATE;
    if (props.getProperty(ALLOYDB_IP_TYPE) != null) {
      ipType = IpType.valueOf(props.getProperty(ALLOYDB_IP_TYPE).toUpperCase(Locale.getDefault()));
    }
    RefreshStrategy refreshStrategy = RefreshStrategy.REFRESH_AHEAD;
    if (props.getProperty(ALLOYDB_REFRESH_STRATEGY) != null) {
      refreshStrategy =
          RefreshStrategy.valueOf(
              props.getProperty(ALLOYDB_REFRESH_STRATEGY).toUpperCase(Locale.getDefault()));
    }

    boolean enableBuiltinTelemetry = true;
    if (props.getProperty(ALLOYDB_ENABLE_BUILTIN_TELEMETRY) != null) {
      enableBuiltinTelemetry =
          Boolean.parseBoolean(props.getProperty(ALLOYDB_ENABLE_BUILTIN_TELEMETRY));
    }

    Duration failoverPeriod = null;
    String failoverPeriodStr = props.getProperty(ALLOYDB_FAILOVER_PERIOD);
    if (failoverPeriodStr != null && !failoverPeriodStr.trim().isEmpty()) {
      String trimmed = failoverPeriodStr.trim();
      long millis;
      try {
        millis = Long.parseLong(trimmed);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException(
            String.format(
                "Invalid %s value: %s. Must be a non-negative integer in milliseconds.",
                ALLOYDB_FAILOVER_PERIOD, failoverPeriodStr),
            e);
      }
      if (millis < 0) {
        throw new IllegalArgumentException(
            String.format(
                "Invalid %s value: %s. Must be a non-negative integer in milliseconds.",
                ALLOYDB_FAILOVER_PERIOD, failoverPeriodStr));
      }
      failoverPeriod = Duration.ofMillis(millis);
    }

    final String dnsAllowedTargetsStr = props.getProperty(ALLOYDB_DNS_ALLOWED_TARGETS);
    final List<String> dnsAllowedTargets;
    if (dnsAllowedTargetsStr != null && !dnsAllowedTargetsStr.trim().isEmpty()) {
      String[] parts = dnsAllowedTargetsStr.split(",", -1);
      List<String> parsedTargets = new ArrayList<>(parts.length);
      for (String part : parts) {
        parsedTargets.add(part.trim());
      }
      DnsAllowlist.parse(parsedTargets);
      dnsAllowedTargets = Collections.unmodifiableList(parsedTargets);
    } else {
      dnsAllowedTargets = Collections.emptyList();
    }
    if (domainName != null
        && (namedConnector == null || namedConnector.isEmpty())
        && dnsAllowedTargets.isEmpty()) {
      throw new IllegalArgumentException(
          String.format(
              "Connecting via DNS domain name '%s' requires at least one allowed target in '%s'"
                  + " (or specify '%s')",
              domainName, ALLOYDB_DNS_ALLOWED_TARGETS, ALLOYDB_INSTANCE_NAME));
    }

    ConnectorConfig.Builder connectorConfigBuilder =
        new ConnectorConfig.Builder()
            .withTargetPrincipal(targetPrincipal)
            .withDelegates(delegates)
            .withAdminServiceEndpoint(adminServiceEndpoint)
            .withUniverseDomain(universeDomain)
            .withGoogleCredentialsPath(googleCredentialsPath)
            .withQuotaProject(quotaProject)
            .withRefreshStrategy(refreshStrategy)
            .withEnableBuiltinTelemetry(enableBuiltinTelemetry)
            .withDnsAllowedTargets(dnsAllowedTargets);
    if (failoverPeriod != null) {
      connectorConfigBuilder.withFailoverPeriod(failoverPeriod);
    }

    return new ConnectionConfig(
        instanceName, domainName, namedConnector, authType, ipType, connectorConfigBuilder.build());
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof ConnectionConfig)) {
      return false;
    }
    ConnectionConfig config = (ConnectionConfig) o;
    return Objects.equals(instanceName, config.instanceName)
        && Objects.equals(domainName, config.domainName)
        && Objects.equals(namedConnector, config.namedConnector)
        && Objects.equals(ipType, config.ipType)
        && Objects.equals(connectorConfig, config.connectorConfig);
  }

  @Override
  public int hashCode() {
    return Objects.hash(instanceName, domainName, namedConnector, ipType, connectorConfig);
  }

  private ConnectionConfig(
      InstanceName instanceName,
      String domainName,
      String namedConnector,
      AuthType authType,
      IpType ipType,
      ConnectorConfig connectorConfig) {
    this.instanceName = instanceName;
    this.domainName = domainName;
    this.namedConnector = namedConnector;
    this.connectorConfig = connectorConfig;
    this.authType = authType;
    this.ipType = ipType;
  }

  /** Creates a new instance of the ConnectionConfig with an updated connectorConfig. */
  ConnectionConfig withConnectorConfig(ConnectorConfig config) {
    return new ConnectionConfig(instanceName, domainName, namedConnector, authType, ipType, config);
  }

  /**
   * Creates a new instance of the ConnectionConfig keyed by {@code resolvedInstanceName}, clearing
   * any DNS {@code domainName} so the connection info cache is keyed solely by canonical instance
   * URI.
   */
  ConnectionConfig withResolvedInstance(InstanceName resolvedInstanceName) {
    return new ConnectionConfig(
        resolvedInstanceName, null, namedConnector, authType, ipType, connectorConfig);
  }

  InstanceName getInstanceName() {
    return instanceName;
  }

  String getDomainName() {
    return domainName;
  }

  String getNamedConnector() {
    return namedConnector;
  }

  ConnectorConfig getConnectorConfig() {
    return connectorConfig;
  }

  AuthType getAuthType() {
    return authType;
  }

  IpType getIpType() {
    return ipType;
  }

  /** The builder for the ConnectionConfig. */
  static class Builder {
    private InstanceName instanceName;
    private String domainName;
    private String namedConnector;
    private ConnectorConfig connectorConfig = new ConnectorConfig.Builder().build();
    private AuthType authType = DEFAULT_AUTH_TYPE;
    private IpType ipType = DEFAULT_IP_TYPE;

    Builder withInstanceName(InstanceName instanceName) {
      this.instanceName = instanceName;
      return this;
    }

    Builder withDomainName(String domainName) {
      this.domainName =
          (domainName != null && !domainName.isEmpty())
              ? DnsInstanceResolver.normalizeDomain(domainName)
              : domainName;
      return this;
    }

    Builder withNamedConnector(String namedConnector) {
      this.namedConnector = namedConnector;
      return this;
    }

    Builder withConnectorConfig(ConnectorConfig connectorConfig) {
      this.connectorConfig = connectorConfig;
      return this;
    }

    public Builder withAuthType(AuthType authType) {
      this.authType = authType;
      return this;
    }

    public Builder withIpType(IpType ipType) {
      this.ipType = ipType;
      return this;
    }

    ConnectionConfig build() {
      return new ConnectionConfig(
          instanceName, domainName, namedConnector, authType, ipType, connectorConfig);
    }
  }
}
