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

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.api.gax.rpc.FixedHeaderProvider;
import com.google.auth.Credentials;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.alloydb.v1alpha.AlloyDBAdminClient;
import com.google.cloud.alloydb.v1alpha.AlloyDBAdminSettings;
import com.google.common.collect.ImmutableMap;
import java.io.IOException;
import java.util.Map;
import java.util.function.Function;

/**
 * The AlloyDB Admin Client Factory encapsulates configuration of the client and is the single way
 * to create new clients in the Connector.
 */
class AlloyDBAdminClientFactory {
  static final String GOOGLE_CLOUD_UNIVERSE_DOMAIN_ENV = "GOOGLE_CLOUD_UNIVERSE_DOMAIN";
  static final String S2A_ENV_ENABLE_USE_S2A = "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA";
  static final String UNSUPPORTED_S2A_UNIVERSE_MESSAGE =
      "S2A is not supported in any universe other than googleapis.com";

  static AlloyDBAdminClient create(
      FixedCredentialsProvider credentialsProvider, ConnectorConfig config, String userAgents)
      throws IOException {
    validateS2AUniverseDomain(config, System::getenv);
    if (credentialsProvider != null
        && credentialsProvider.getCredentials() instanceof GoogleCredentials) {
      UniverseDomainCredentialValidator.validateCredentials(
          (GoogleCredentials) credentialsProvider.getCredentials());
    }

    AlloyDBAdminSettings.Builder settingsBuilder = AlloyDBAdminSettings.newBuilder();

    Map<String, String> headers =
        ImmutableMap.<String, String>builder().put("user-agent", userAgents).build();

    settingsBuilder
        .setHeaderProvider(FixedHeaderProvider.create(headers))
        .setCredentialsProvider(credentialsProvider);
    if (config.getAdminServiceEndpoint() != null) {
      settingsBuilder.setEndpoint(config.getAdminServiceEndpoint());
    } else if (config.getUniverseDomain() != null) {
      settingsBuilder.setUniverseDomain(config.getUniverseDomain());
    }

    if (config.getQuotaProject() != null) {
      settingsBuilder.setQuotaProjectId(config.getQuotaProject());
    }
    return AlloyDBAdminClient.create(settingsBuilder.build());
  }

  static void validateS2AUniverseDomain(ConnectorConfig config, Function<String, String> env) {
    boolean s2aEnabled = Boolean.parseBoolean(env.apply(S2A_ENV_ENABLE_USE_S2A));
    if (config.getAdminServiceEndpoint() == null) {
      String effectiveUniverseDomain =
          config.getUniverseDomain() != null
              ? config.getUniverseDomain()
              : env.apply(GOOGLE_CLOUD_UNIVERSE_DOMAIN_ENV);
      validateS2AUniverseDomain(effectiveUniverseDomain, s2aEnabled);
    } else {
      String envUniverseDomain = env.apply(GOOGLE_CLOUD_UNIVERSE_DOMAIN_ENV);
      if (envUniverseDomain != null
          && !envUniverseDomain.isEmpty()
          && ("alloydb." + envUniverseDomain + ":443").contains(config.getAdminServiceEndpoint())) {
        validateS2AUniverseDomain(envUniverseDomain, s2aEnabled);
      }
    }
  }

  static void validateS2AUniverseDomain(String effectiveUniverseDomain) {
    validateS2AUniverseDomain(
        effectiveUniverseDomain, Boolean.parseBoolean(System.getenv(S2A_ENV_ENABLE_USE_S2A)));
  }

  static void validateS2AUniverseDomain(String effectiveUniverseDomain, boolean s2aEnabled) {
    if (!s2aEnabled) {
      return;
    }
    if (effectiveUniverseDomain != null
        && !effectiveUniverseDomain.isEmpty()
        && !Credentials.GOOGLE_DEFAULT_UNIVERSE.equals(effectiveUniverseDomain)) {
      throw new IllegalArgumentException(UNSUPPORTED_S2A_UNIVERSE_MESSAGE);
    }
  }
}
