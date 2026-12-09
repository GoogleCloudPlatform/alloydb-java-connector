/*
 * Copyright 2023 Google LLC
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

import com.google.auth.oauth2.GoogleCredentials;
import com.google.common.base.Objects;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * ConnectorConfig is an immutable configuration value object that holds the entire configuration of
 * a AlloyDB Connector that may be used to connect to multiple AlloyDB Instances.
 */
public class ConnectorConfig {

  public static final Duration DEFAULT_FAILOVER_PERIOD = Duration.ofSeconds(30);

  // go into ConnectorConfig
  private final String targetPrincipal;
  private final List<String> delegates;
  private final String adminServiceEndpoint;
  private final String universeDomain;
  private final Supplier<GoogleCredentials> googleCredentialsSupplier;
  private final GoogleCredentials googleCredentials;
  private final String googleCredentialsPath;
  private final String quotaProject;
  private final RefreshStrategy refreshStrategy;
  private final boolean enableBuiltinTelemetry;
  private final Duration failoverPeriod;
  private final List<String> dnsAllowedTargets;

  private ConnectorConfig(
      String targetPrincipal,
      List<String> delegates,
      String adminServiceEndpoint,
      String universeDomain,
      Supplier<GoogleCredentials> googleCredentialsSupplier,
      GoogleCredentials googleCredentials,
      String googleCredentialsPath,
      String quotaProject,
      RefreshStrategy refreshStrategy,
      boolean enableBuiltinTelemetry,
      Duration failoverPeriod,
      List<String> dnsAllowedTargets) {
    this.targetPrincipal = targetPrincipal;
    this.delegates = delegates;
    this.adminServiceEndpoint = adminServiceEndpoint;
    this.universeDomain = universeDomain;
    this.googleCredentialsSupplier = googleCredentialsSupplier;
    this.googleCredentials = googleCredentials;
    this.googleCredentialsPath = googleCredentialsPath;
    this.quotaProject = quotaProject;
    this.refreshStrategy = refreshStrategy;
    this.enableBuiltinTelemetry = enableBuiltinTelemetry;
    this.failoverPeriod = failoverPeriod;
    this.dnsAllowedTargets = dnsAllowedTargets;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof ConnectorConfig)) {
      return false;
    }
    ConnectorConfig that = (ConnectorConfig) o;
    return Objects.equal(targetPrincipal, that.targetPrincipal)
        && Objects.equal(delegates, that.delegates)
        && Objects.equal(adminServiceEndpoint, that.adminServiceEndpoint)
        && Objects.equal(universeDomain, that.universeDomain)
        && Objects.equal(googleCredentialsSupplier, that.googleCredentialsSupplier)
        && Objects.equal(googleCredentials, that.googleCredentials)
        && Objects.equal(googleCredentialsPath, that.googleCredentialsPath)
        && Objects.equal(quotaProject, that.quotaProject)
        && Objects.equal(refreshStrategy, that.refreshStrategy)
        && enableBuiltinTelemetry == that.enableBuiltinTelemetry
        && Objects.equal(failoverPeriod, that.failoverPeriod)
        && Objects.equal(dnsAllowedTargets, that.dnsAllowedTargets);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(
        targetPrincipal,
        delegates,
        adminServiceEndpoint,
        universeDomain,
        googleCredentialsSupplier,
        googleCredentials,
        googleCredentialsPath,
        quotaProject,
        refreshStrategy,
        enableBuiltinTelemetry,
        failoverPeriod,
        dnsAllowedTargets);
  }

  public String getTargetPrincipal() {
    return targetPrincipal;
  }

  public List<String> getDelegates() {
    return delegates;
  }

  public String getAdminServiceEndpoint() {
    return adminServiceEndpoint;
  }

  public String getUniverseDomain() {
    return universeDomain;
  }

  public Supplier<GoogleCredentials> getGoogleCredentialsSupplier() {
    return googleCredentialsSupplier;
  }

  public GoogleCredentials getGoogleCredentials() {
    return googleCredentials;
  }

  public String getGoogleCredentialsPath() {
    return googleCredentialsPath;
  }

  public String getQuotaProject() {
    return quotaProject;
  }

  public RefreshStrategy getRefreshStrategy() {
    return refreshStrategy;
  }

  public boolean isEnableBuiltinTelemetry() {
    return enableBuiltinTelemetry;
  }

  public Duration getFailoverPeriod() {
    return failoverPeriod;
  }

  public List<String> getDnsAllowedTargets() {
    return dnsAllowedTargets;
  }

  /** The builder for the ConnectionConfig. */
  public static class Builder {

    private String targetPrincipal;
    private List<String> delegates;
    private String adminServiceEndpoint;
    private String universeDomain;
    private Supplier<GoogleCredentials> googleCredentialsSupplier;
    private GoogleCredentials googleCredentials;
    private String googleCredentialsPath;
    private String quotaProject;
    private RefreshStrategy refreshStrategy;
    private boolean enableBuiltinTelemetry = true;
    private Duration failoverPeriod = DEFAULT_FAILOVER_PERIOD;
    private List<String> dnsAllowedTargets = Collections.emptyList();

    public Builder withTargetPrincipal(String targetPrincipal) {
      this.targetPrincipal = targetPrincipal;
      return this;
    }

    public Builder withDelegates(List<String> delegates) {
      this.delegates = delegates;
      return this;
    }

    public Builder withAdminServiceEndpoint(String adminServiceEndpoint) {
      this.adminServiceEndpoint = adminServiceEndpoint;
      return this;
    }

    public Builder withUniverseDomain(String universeDomain) {
      this.universeDomain = universeDomain;
      return this;
    }

    public Builder withGoogleCredentialsSupplier(
        Supplier<GoogleCredentials> googleCredentialsSupplier) {
      this.googleCredentialsSupplier = googleCredentialsSupplier;
      return this;
    }

    public Builder withGoogleCredentials(GoogleCredentials googleCredentials) {
      this.googleCredentials = googleCredentials;
      return this;
    }

    public Builder withGoogleCredentialsPath(String googleCredentialsPath) {
      this.googleCredentialsPath = googleCredentialsPath;
      return this;
    }

    public Builder withQuotaProject(String quotaProject) {
      this.quotaProject = quotaProject;
      return this;
    }

    public Builder withRefreshStrategy(RefreshStrategy refreshStrategy) {
      this.refreshStrategy = refreshStrategy;
      return this;
    }

    public Builder withEnableBuiltinTelemetry(boolean enableBuiltinTelemetry) {
      this.enableBuiltinTelemetry = enableBuiltinTelemetry;
      return this;
    }

    /**
     * Configures how often the connector re-checks the TXT record of a DNS name to close
     * connections pointing to a stale instance after failover or switchover. Defaults to 30
     * seconds; {@link Duration#ZERO} disables watching DNS names.
     */
    public Builder withFailoverPeriod(Duration failoverPeriod) {
      this.failoverPeriod = failoverPeriod;
      return this;
    }

    /**
     * Configures the projects, clusters, and instances that a DNS name (such as an AlloyDB write
     * endpoint) may resolve to via its TXT record. Required when connecting via a DNS domain name.
     *
     * <p>Each target must be an instance URI ({@code
     * projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>}), a cluster
     * URI ({@code projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>}), or a project URI
     * ({@code projects/<PROJECT>}). AlloyDB write endpoint TXT records name the project by its
     * number (for example, {@code projects/123456789/...}), not its ID, so targets must also use
     * the project number.
     *
     * <p>Allowed targets do not restrict connections configured with {@code alloydbInstanceName}.
     * Passing {@code null} resets the list to empty (disallowing DNS resolution).
     */
    public Builder withDnsAllowedTargets(List<String> dnsAllowedTargets) {
      this.dnsAllowedTargets = dnsAllowedTargets;
      return this;
    }

    /** Builds a new instance of {@code ConnectionConfig}. */
    public ConnectorConfig build() {
      // validate only one GoogleCredentials configuration field set
      int googleCredsCount = 0;
      if (googleCredentials != null) {
        googleCredsCount++;
      }
      if (googleCredentialsPath != null) {
        googleCredsCount++;
      }
      if (googleCredentialsSupplier != null) {
        googleCredsCount++;
      }
      Duration resolvedFailoverPeriod =
          failoverPeriod != null ? failoverPeriod : DEFAULT_FAILOVER_PERIOD;
      if (resolvedFailoverPeriod.isNegative()) {
        throw new IllegalStateException("failoverPeriod must not be negative.");
      }
      List<String> resolvedDnsAllowedTargets =
          dnsAllowedTargets != null
              ? Collections.unmodifiableList(new ArrayList<>(dnsAllowedTargets))
              : Collections.emptyList();
      try {
        DnsAllowlist.parse(resolvedDnsAllowedTargets);
      } catch (IllegalArgumentException e) {
        throw new IllegalStateException(e.getMessage(), e);
      }
      if (universeDomain != null && adminServiceEndpoint != null) {
        throw new IllegalStateException(
            "Invalid configuration, cannot set both universeDomain and adminServiceEndpoint");
      }
      if (googleCredsCount > 1) {
        throw new IllegalStateException(
            "Invalid configuration, more than one GoogleCredentials field has a value "
                + "(googleCredentials, googleCredentialsPath, googleCredentialsSupplier)");
      }

      return new ConnectorConfig(
          targetPrincipal,
          delegates,
          adminServiceEndpoint,
          universeDomain,
          googleCredentialsSupplier,
          googleCredentials,
          googleCredentialsPath,
          quotaProject,
          refreshStrategy,
          enableBuiltinTelemetry,
          resolvedFailoverPeriod,
          resolvedDnsAllowedTargets);
    }
  }
}
