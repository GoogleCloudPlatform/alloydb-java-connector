/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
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

import com.google.auth.oauth2.GoogleCredentials;
import com.google.common.base.Objects;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import org.junit.Test;

public class ConnectorConfigTest {
  @Test
  public void testConfigFromBuilder() {
    final String wantTargetPrincipal = "test@example.com";
    final List<String> wantDelegates = Arrays.asList("test1@example.com", "test2@example.com");
    final String wantAdminServiceEndpoint = "alloydb.googleapis.com:443";
    final String wantQuotaProject = "myNewProject";

    ConnectorConfig cc =
        new ConnectorConfig.Builder()
            .withTargetPrincipal(wantTargetPrincipal)
            .withDelegates(wantDelegates)
            .withAdminServiceEndpoint(wantAdminServiceEndpoint)
            .withQuotaProject(wantQuotaProject)
            .withRefreshStrategy(RefreshStrategy.REFRESH_AHEAD)
            .build();

    assertThat(cc.getTargetPrincipal()).isEqualTo(wantTargetPrincipal);
    assertThat(cc.getDelegates()).isEqualTo(wantDelegates);
    assertThat(cc.getAdminServiceEndpoint()).isEqualTo(wantAdminServiceEndpoint);
    assertThat(cc.getQuotaProject()).isEqualTo(wantQuotaProject);
    assertThat(cc.getRefreshStrategy()).isEqualTo(RefreshStrategy.REFRESH_AHEAD);
  }

  @Test
  public void testNotEqual_withAdminServiceEndpointNotEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("alloydb.googleapis.com:443")
            .build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("private-alloydb.googleapis.com:443")
            .build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withAdminServiceEndpointEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("alloydb.googleapis.com:443")
            .build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("alloydb.googleapis.com:443")
            .build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withUniverseDomainNotEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withUniverseDomain("test1.googleapis.com").build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withUniverseDomain("test2.googleapis.com").build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withUniverseDomainEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withUniverseDomain("test.googleapis.com").build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withUniverseDomain("test.googleapis.com").build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withTargetPrincipalNotEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withTargetPrincipal("joe@example.com").build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withTargetPrincipal("steve@example.com").build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withTargetPrincipalEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withTargetPrincipal("joe@example.com").build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withTargetPrincipal("joe@example.com").build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withDelegatesNotEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withDelegates(Arrays.asList("joe@example.com")).build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withDelegates(Arrays.asList("steve@example.com")).build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withDelegatesEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withDelegates(Arrays.asList("joe@example.com")).build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withDelegates(Arrays.asList("joe@example.com")).build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testNotEqual_withQuotaProjectNotEqual() {
    ConnectorConfig k1 = new ConnectorConfig.Builder().withQuotaProject("myNewProject").build();
    ConnectorConfig k2 = new ConnectorConfig.Builder().withQuotaProject("anotherProject").build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withQuotaProjectEqual() {
    ConnectorConfig k1 = new ConnectorConfig.Builder().withQuotaProject("myNewProject").build();
    ConnectorConfig k2 = new ConnectorConfig.Builder().withQuotaProject("myNewProject").build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withRefreshStrategyEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withRefreshStrategy(RefreshStrategy.LAZY).build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withRefreshStrategy(RefreshStrategy.LAZY).build();

    assertThat(k1).isEqualTo(k2);
    assertThat(k1.hashCode()).isEqualTo(k2.hashCode());
  }

  @Test
  public void testEqual_withRefreshStrategyNotEqual() {
    ConnectorConfig k1 =
        new ConnectorConfig.Builder().withRefreshStrategy(RefreshStrategy.LAZY).build();
    ConnectorConfig k2 =
        new ConnectorConfig.Builder().withRefreshStrategy(RefreshStrategy.REFRESH_AHEAD).build();

    assertThat(k1).isNotEqualTo(k2);
    assertThat(k1.hashCode()).isNotEqualTo(k2.hashCode());
  }

  @Test
  public void testBuild_withGoogleCredentialsPath() {
    final String wantGoogleCredentialsPath = "/path/to/credentials";
    ConnectorConfig cc =
        new ConnectorConfig.Builder().withGoogleCredentialsPath(wantGoogleCredentialsPath).build();
    assertThat(cc.getGoogleCredentialsPath()).isEqualTo(wantGoogleCredentialsPath);
  }

  @Test
  public void testBuild_withGoogleCredentials() {
    final GoogleCredentials wantGoogleCredentials = GoogleCredentials.create(null);
    ConnectorConfig cc =
        new ConnectorConfig.Builder().withGoogleCredentials(wantGoogleCredentials).build();
    assertThat(cc.getGoogleCredentials()).isSameInstanceAs(wantGoogleCredentials);
  }

  @Test
  public void testBuild_withGoogleCredentialsSupplier() {
    final Supplier<GoogleCredentials> wantGoogleCredentialSupplier =
        () -> GoogleCredentials.create(null);
    ConnectorConfig cc =
        new ConnectorConfig.Builder()
            .withGoogleCredentialsSupplier(wantGoogleCredentialSupplier)
            .build();
    assertThat(cc.getGoogleCredentialsSupplier()).isSameInstanceAs(wantGoogleCredentialSupplier);
  }

  @Test
  public void testBuild_withUniverseDomain() {
    final String wantUniverseDomain = "test-universe.domain";
    ConnectorConfig cc =
        new ConnectorConfig.Builder().withUniverseDomain(wantUniverseDomain).build();
    assertThat(cc.getUniverseDomain()).isEqualTo(wantUniverseDomain);
  }

  @Test
  public void testBuild_failsWhenAdminServiceEndpointAndUniverseDomainAreSet() {
    ConnectorConfig.Builder builder =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("alloydb.googleapis.com:443")
            .withUniverseDomain("test-universe.domain");
    assertThrows(IllegalStateException.class, builder::build);
  }

  @Test
  @SuppressWarnings("AssertThrowsMinimizer")
  public void testBuild_failsWhenManyGoogleCredentialFieldsSet() {
    final Supplier<GoogleCredentials> wantGoogleCredentialSupplier =
        () -> GoogleCredentials.create(null);
    final GoogleCredentials wantGoogleCredentials = GoogleCredentials.create(null);
    final String wantGoogleCredentialsPath = "/path/to/credentials";

    assertThrows(
        IllegalStateException.class,
        () ->
            new ConnectorConfig.Builder()
                .withGoogleCredentials(wantGoogleCredentials)
                .withGoogleCredentialsSupplier(wantGoogleCredentialSupplier)
                .build());
    assertThrows(
        IllegalStateException.class,
        () ->
            new ConnectorConfig.Builder()
                .withGoogleCredentialsPath(wantGoogleCredentialsPath)
                .withGoogleCredentialsSupplier(wantGoogleCredentialSupplier)
                .build());
    assertThrows(
        IllegalStateException.class,
        () ->
            new ConnectorConfig.Builder()
                .withGoogleCredentialsPath(wantGoogleCredentialsPath)
                .withGoogleCredentials(wantGoogleCredentials)
                .build());
    assertThrows(
        IllegalStateException.class,
        () ->
            new ConnectorConfig.Builder()
                .withGoogleCredentialsPath(wantGoogleCredentialsPath)
                .withGoogleCredentials(wantGoogleCredentials)
                .withGoogleCredentialsSupplier(wantGoogleCredentialSupplier)
                .build());
  }

  @Test
  public void testHashCode() {
    final String wantTargetPrincipal = "test@example.com";
    final List<String> wantDelegates = Arrays.asList("test1@example.com", "test2@example.com");
    final String wantAdminServiceEndpoint = "alloydb.googleapis.com:443";
    final String wantGoogleCredentialsPath = "/path/to/credentials";
    final String wantQuotaProject = "myNewProject";
    // Fields left unset on the builder are null.
    final String wantUniverseDomain = null;
    final Supplier<GoogleCredentials> wantGoogleCredentialsSupplier = null;
    final GoogleCredentials wantGoogleCredentials = null;
    ConnectorConfig cc =
        new ConnectorConfig.Builder()
            .withTargetPrincipal(wantTargetPrincipal)
            .withDelegates(wantDelegates)
            .withAdminServiceEndpoint(wantAdminServiceEndpoint)
            .withGoogleCredentialsPath(wantGoogleCredentialsPath)
            .withQuotaProject(wantQuotaProject)
            .withRefreshStrategy(RefreshStrategy.REFRESH_AHEAD)
            .build();

    assertThat(cc.hashCode())
        .isEqualTo(
            Objects.hashCode(
                wantTargetPrincipal,
                wantDelegates,
                wantAdminServiceEndpoint,
                wantUniverseDomain,
                wantGoogleCredentialsSupplier,
                wantGoogleCredentials,
                wantGoogleCredentialsPath,
                wantQuotaProject,
                RefreshStrategy.REFRESH_AHEAD,
                true,
                ConnectorConfig.DEFAULT_FAILOVER_PERIOD,
                Collections.emptyList()));
  }

  @Test
  public void testFailoverPeriod() {
    ConnectorConfig defaultConfig = new ConnectorConfig.Builder().build();
    assertThat(defaultConfig.getFailoverPeriod()).isEqualTo(java.time.Duration.ofSeconds(30));

    ConnectorConfig zeroConfig =
        new ConnectorConfig.Builder().withFailoverPeriod(java.time.Duration.ZERO).build();
    assertThat(zeroConfig.getFailoverPeriod()).isEqualTo(java.time.Duration.ZERO);

    ConnectorConfig nullConfig = new ConnectorConfig.Builder().withFailoverPeriod(null).build();
    assertThat(nullConfig.getFailoverPeriod()).isEqualTo(ConnectorConfig.DEFAULT_FAILOVER_PERIOD);

    ConnectorConfig customConfig =
        new ConnectorConfig.Builder().withFailoverPeriod(java.time.Duration.ofSeconds(45)).build();
    assertThat(customConfig.getFailoverPeriod()).isEqualTo(java.time.Duration.ofSeconds(45));
    assertThat(customConfig).isNotEqualTo(defaultConfig);
  }

  @Test
  public void testBuild_failsWhenFailoverPeriodIsNegative() {
    ConnectorConfig.Builder negativeBuilder =
        new ConnectorConfig.Builder().withFailoverPeriod(java.time.Duration.ofSeconds(-1));
    assertThrows(IllegalStateException.class, negativeBuilder::build);
  }

  @Test
  public void testDnsAllowedTargets() {
    ConnectorConfig defaultConfig = new ConnectorConfig.Builder().build();
    assertThat(defaultConfig.getDnsAllowedTargets()).isEmpty();

    ConnectorConfig nullConfig = new ConnectorConfig.Builder().withDnsAllowedTargets(null).build();
    assertThat(nullConfig.getDnsAllowedTargets()).isEmpty();
    assertThat(nullConfig).isEqualTo(defaultConfig);

    List<String> mutableTargets = new ArrayList<>();
    mutableTargets.add("projects/123456789");
    mutableTargets.add("projects/123456789/locations/us-central1/clusters/my-cluster");
    ConnectorConfig customConfig =
        new ConnectorConfig.Builder().withDnsAllowedTargets(mutableTargets).build();
    mutableTargets.add("projects/987654321");

    List<String> configuredTargets = customConfig.getDnsAllowedTargets();
    assertThat(configuredTargets)
        .containsExactly(
            "projects/123456789", "projects/123456789/locations/us-central1/clusters/my-cluster")
        .inOrder();
    assertThrows(UnsupportedOperationException.class, () -> configuredTargets.add("projects/000"));
    assertThat(customConfig).isNotEqualTo(defaultConfig);
    assertThat(customConfig.hashCode()).isNotEqualTo(defaultConfig.hashCode());
  }

  @Test
  public void testBuild_failsWhenDnsAllowedTargetsMalformed() {
    ConnectorConfig.Builder malformedBuilder =
        new ConnectorConfig.Builder()
            .withDnsAllowedTargets(Arrays.asList("projects/123456789", "not-a-valid-target"));
    IllegalStateException ex = assertThrows(IllegalStateException.class, malformedBuilder::build);
    assertThat(ex).hasMessageThat().contains("Invalid allowed target");

    ConnectorConfig.Builder nullElementBuilder =
        new ConnectorConfig.Builder()
            .withDnsAllowedTargets(Arrays.asList("projects/123456789", null));
    assertThrows(IllegalStateException.class, nullElementBuilder::build);
  }
}
