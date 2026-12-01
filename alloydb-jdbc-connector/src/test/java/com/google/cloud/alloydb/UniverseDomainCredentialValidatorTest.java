/*
 * Copyright 2026 Google LLC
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

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.Credentials;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ImpersonatedCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.auth.oauth2.UserCredentials;
import com.google.common.collect.ImmutableMap;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class UniverseDomainCredentialValidatorTest {

  private static final String CUSTOM_UNIVERSE = "my-universe.example";
  private static final String OTHER_UNIVERSE = "other-universe.example";
  private static final String DEFAULT_UNIVERSE = Credentials.GOOGLE_DEFAULT_UNIVERSE;
  private static final String TARGET_SA = "target-sa@example-project.iam.gserviceaccount.com";
  private static final String SOURCE_SA = "source-sa@example-project.iam.gserviceaccount.com";

  private static String testPrivateKeyPem;

  @Rule public TemporaryFolder tempFolder = new TemporaryFolder();

  @BeforeClass
  public static void generateTestKey() throws Exception {
    KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
    kpg.initialize(2048);
    KeyPair keyPair = kpg.generateKeyPair();
    testPrivateKeyPem =
        "-----BEGIN PRIVATE KEY-----\\n"
            + Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded())
            + "\\n-----END PRIVATE KEY-----\\n";
  }

  @Test
  public void fileCredentialFactory_userCredentialsNonDefaultUniverse_throwsIllegalStateException()
      throws IOException {
    File credFile = writeUserCredentialsJson(CUSTOM_UNIVERSE, null);
    FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

    IllegalStateException ex = assertThrows(IllegalStateException.class, factory::getCredentials);
    assertThat(ex.getCause()).isInstanceOf(IOException.class);
    assertThat(ex.getCause())
        .hasMessageThat()
        .contains(
            "UserCredentials are not supported in universes other than googleapis.com"
                + " (configured universe_domain: "
                + CUSTOM_UNIVERSE
                + ")");
  }

  @Test
  public void fileCredentialFactory_userCredentialsNonDefaultUniverseWithCustomTokenUri_throws()
      throws IOException {
    File credFile =
        writeUserCredentialsJson(CUSTOM_UNIVERSE, "https://oauth2." + CUSTOM_UNIVERSE + "/token");
    FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

    IllegalStateException ex = assertThrows(IllegalStateException.class, factory::getCredentials);
    assertThat(ex.getCause()).isInstanceOf(IOException.class);
    assertThat(ex.getCause())
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");
  }

  @Test
  public void fileCredentialFactory_userCredentialsDefaultOrBlankUniverse_succeeds()
      throws IOException {
    String[] allowedUniverses = {null, "", "   ", DEFAULT_UNIVERSE};
    for (String universe : allowedUniverses) {
      File credFile = writeUserCredentialsJson(universe, null);
      FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

      GoogleCredentials creds = factory.getCredentials();
      assertThat(creds).isInstanceOf(UserCredentials.class);
      assertThat(creds.getUniverseDomain()).isEqualTo(DEFAULT_UNIVERSE);
    }
  }

  @Test
  public void fileCredentialFactory_impersonatedCredentialsWithMismatchedUserSourceUniverse_throws()
      throws IOException {
    File credFile = writeImpersonatedUserSourceJson(CUSTOM_UNIVERSE, null);
    FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

    IllegalStateException ex = assertThrows(IllegalStateException.class, factory::getCredentials);
    assertThat(ex.getCause()).isInstanceOf(IOException.class);
    assertThat(ex.getCause())
        .hasMessageThat()
        .contains(
            "Universe domain googleapis.com in source credentials does not match "
                + CUSTOM_UNIVERSE
                + " universe domain set for impersonated credentials.");
  }

  @Test
  public void fileCredentialFactory_impersonatedCredentialsWithNonDefaultNestedUserSource_throws()
      throws IOException {
    File credFile = writeImpersonatedUserSourceJson(null, CUSTOM_UNIVERSE);
    FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

    IllegalStateException ex = assertThrows(IllegalStateException.class, factory::getCredentials);
    assertThat(ex.getCause()).isInstanceOf(IOException.class);
    assertThat(ex.getCause())
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");
  }

  @Test
  public void
      fileCredentialFactory_impersonatedCredentialsWithMismatchedServiceAccountSource_throws()
          throws IOException {
    File omittedSourceUniverse = writeImpersonatedServiceAccountSourceJson(CUSTOM_UNIVERSE, null);
    FileCredentialFactory factory1 =
        new FileCredentialFactory(omittedSourceUniverse.getAbsolutePath());
    IllegalStateException ex1 = assertThrows(IllegalStateException.class, factory1::getCredentials);
    assertThat(ex1.getCause())
        .hasMessageThat()
        .contains("Universe domain googleapis.com in source credentials does not match");

    File differentSourceUniverse =
        writeImpersonatedServiceAccountSourceJson(CUSTOM_UNIVERSE, OTHER_UNIVERSE);
    FileCredentialFactory factory2 =
        new FileCredentialFactory(differentSourceUniverse.getAbsolutePath());
    IllegalStateException ex2 = assertThrows(IllegalStateException.class, factory2::getCredentials);
    assertThat(ex2.getCause())
        .hasMessageThat()
        .contains("Universe domain " + OTHER_UNIVERSE + " in source credentials does not match");
  }

  @Test
  public void
      fileCredentialFactory_impersonatedCredentialsWithMatchingServiceAccountSource_succeeds()
          throws IOException {
    File credFile = writeImpersonatedServiceAccountSourceJson(CUSTOM_UNIVERSE, CUSTOM_UNIVERSE);
    FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

    GoogleCredentials creds = factory.getCredentials();
    assertThat(creds).isInstanceOf(ImpersonatedCredentials.class);
    assertThat(creds.getUniverseDomain()).isEqualTo(CUSTOM_UNIVERSE);
  }

  @Test
  public void fileCredentialFactory_impersonatedCredentialsDefaultOrBlankUniverse_succeeds()
      throws IOException {
    String[] allowedTopLevelUniverses = {null, "", "   ", DEFAULT_UNIVERSE};
    for (String universe : allowedTopLevelUniverses) {
      File credFile = writeImpersonatedUserSourceJson(universe, null);
      FileCredentialFactory factory = new FileCredentialFactory(credFile.getAbsolutePath());

      GoogleCredentials creds = factory.getCredentials();
      assertThat(creds).isInstanceOf(ImpersonatedCredentials.class);
      assertThat(creds.getUniverseDomain()).isEqualTo(DEFAULT_UNIVERSE);
    }
  }

  @Test
  public void validateCredentialFile_postLoadMismatchWithImpersonatedCredentials_throws()
      throws IOException {
    File credFile = writeImpersonatedUserSourceJson(CUSTOM_UNIVERSE, null);
    GoogleCredentials gduSource =
        GoogleCredentials.create(
            new AccessToken("token", Date.from(Instant.now().plusSeconds(3600))));
    ImpersonatedCredentials impersonated =
        ImpersonatedCredentials.newBuilder()
            .setSourceCredentials(gduSource)
            .setTargetPrincipal(TARGET_SA)
            .setScopes(Collections.singletonList(CredentialFactory.SCOPE_CLOUD_PLATFORM))
            .build();

    IOException ex =
        assertThrows(
            IOException.class,
            () -> UniverseDomainCredentialValidator.validateCredentialFile(credFile, impersonated));
    assertThat(ex)
        .hasMessageThat()
        .contains(
            "Universe domain googleapis.com in source credentials does not match "
                + CUSTOM_UNIVERSE);
  }

  @Test
  public void validateCredentialFile_postLoadSkipsNonImpersonatedOrMissingOrBlankUniverse()
      throws IOException {
    GoogleCredentials gduCreds =
        GoogleCredentials.create(
            new AccessToken("token", Date.from(Instant.now().plusSeconds(3600))));
    ImpersonatedCredentials impersonated =
        ImpersonatedCredentials.newBuilder()
            .setSourceCredentials(gduCreds)
            .setTargetPrincipal(TARGET_SA)
            .setScopes(Collections.singletonList(CredentialFactory.SCOPE_CLOUD_PLATFORM))
            .build();

    File userFile = writeUserCredentialsJson(DEFAULT_UNIVERSE, null);
    File blankImpersonatedFile = writeImpersonatedUserSourceJson("   ", null);
    File matchingImpersonatedFile = writeImpersonatedUserSourceJson(DEFAULT_UNIVERSE, null);
    File missingFile = new File(tempFolder.getRoot(), "does-not-exist.json");

    UniverseDomainCredentialValidator.validateCredentialFile(null);
    UniverseDomainCredentialValidator.validateCredentialFile(missingFile);
    UniverseDomainCredentialValidator.validateCredentialFile(userFile, gduCreds);
    UniverseDomainCredentialValidator.validateCredentialFile(null, impersonated);
    UniverseDomainCredentialValidator.validateCredentialFile(missingFile, impersonated);
    UniverseDomainCredentialValidator.validateCredentialFile(userFile, impersonated);
    UniverseDomainCredentialValidator.validateCredentialFile(blankImpersonatedFile, impersonated);
    UniverseDomainCredentialValidator.validateCredentialFile(
        matchingImpersonatedFile, impersonated);
  }

  @Test
  public void validateCredentials_programmaticUserCredentialsAndImpersonation() throws IOException {
    UserCredentials nonDefaultUser = createUserCredentials(CUSTOM_UNIVERSE);

    IOException ex =
        assertThrows(
            IOException.class,
            () -> UniverseDomainCredentialValidator.validateCredentials(nonDefaultUser));
    assertThat(ex)
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");

    ImpersonatedCredentials wrappedNonDefaultUser =
        ImpersonatedCredentials.newBuilder()
            .setSourceCredentials(nonDefaultUser)
            .setTargetPrincipal(TARGET_SA)
            .setScopes(Collections.singletonList(CredentialFactory.SCOPE_CLOUD_PLATFORM))
            .build();

    IOException wrappedEx =
        assertThrows(
            IOException.class,
            () -> UniverseDomainCredentialValidator.validateCredentials(wrappedNonDefaultUser));
    assertThat(wrappedEx)
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");

    UserCredentials defaultUser = createUserCredentials(null);
    UniverseDomainCredentialValidator.validateCredentials(defaultUser);
    UniverseDomainCredentialValidator.validateCredentials(null);
  }

  @Test
  public void defaultAccessTokenSupplier_nonDefaultServiceAccount_throwsWithoutNetworkCall()
      throws IOException {
    File saFile = writeServiceAccountJson(CUSTOM_UNIVERSE);
    FileCredentialFactory factory = new FileCredentialFactory(saFile.getAbsolutePath());
    GoogleCredentials loaded = factory.getCredentials();
    assertThat(loaded).isInstanceOf(ServiceAccountCredentials.class);
    assertThat(loaded.getUniverseDomain()).isEqualTo(CUSTOM_UNIVERSE);

    DefaultAccessTokenSupplier supplier = new DefaultAccessTokenSupplier(factory);
    IOException ex = assertThrows(IOException.class, supplier::getTokenValue);
    assertThat(ex)
        .hasMessageThat()
        .contains(
            "OAuth2 access token refresh is not supported for ServiceAccountCredentials in"
                + " universe domain "
                + CUSTOM_UNIVERSE);
  }

  @Test
  public void validateAccessTokenRefreshSupported_allowsDefaultSaAndImpersonatedNonDefaultSa()
      throws IOException {
    File defaultSaFile = writeServiceAccountJson(DEFAULT_UNIVERSE);
    GoogleCredentials defaultSa =
        new FileCredentialFactory(defaultSaFile.getAbsolutePath()).getCredentials();
    UniverseDomainCredentialValidator.validateAccessTokenRefreshSupported(defaultSa);

    File customSaFile = writeServiceAccountJson(CUSTOM_UNIVERSE);
    CredentialFactory impersonatedFactory =
        new ServiceAccountImpersonatingCredentialFactory(
            new FileCredentialFactory(customSaFile.getAbsolutePath()), TARGET_SA, null);
    GoogleCredentials impersonatedCustomSa = impersonatedFactory.getCredentials();
    assertThat(impersonatedCustomSa).isInstanceOf(ImpersonatedCredentials.class);
    assertThat(impersonatedCustomSa.getUniverseDomain()).isEqualTo(CUSTOM_UNIVERSE);
    UniverseDomainCredentialValidator.validateAccessTokenRefreshSupported(impersonatedCustomSa);
  }

  @Test
  public void defaultAccessTokenSupplier_nonDefaultUserCredentials_throwsWithoutNetworkCall() {
    UserCredentials nonDefaultUser = createUserCredentials(CUSTOM_UNIVERSE);
    DefaultAccessTokenSupplier supplier =
        new DefaultAccessTokenSupplier(new ConstantCredentialFactory(nonDefaultUser));

    IOException ex = assertThrows(IOException.class, supplier::getTokenValue);
    assertThat(ex)
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");
  }

  @Test
  public void internalConnectorRegistry_rejectsNonDefaultUserCredentials() {
    UserCredentials nonDefaultUser = createUserCredentials(CUSTOM_UNIVERSE);
    ConnectorConfig config1 =
        new ConnectorConfig.Builder().withGoogleCredentials(nonDefaultUser).build();

    IllegalStateException ex1 =
        assertThrows(
            IllegalStateException.class,
            () ->
                InternalConnectorRegistry.INSTANCE.register(
                    "non-default-user-creds-test", config1));
    assertThat(ex1.getCause()).isInstanceOf(IOException.class);
    assertThat(ex1.getCause())
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");

    UserCredentials defaultUser = createUserCredentials(null);
    ConnectorConfig config2 =
        new ConnectorConfig.Builder()
            .withGoogleCredentials(defaultUser)
            .withUniverseDomain(CUSTOM_UNIVERSE)
            .build();

    IllegalStateException ex2 =
        assertThrows(
            IllegalStateException.class,
            () ->
                InternalConnectorRegistry.INSTANCE.register(
                    "default-user-custom-universe-test", config2));
    assertThat(ex2)
        .hasMessageThat()
        .contains(
            "UserCredentials are not supported in universes other than googleapis.com"
                + " (configured universe_domain: "
                + CUSTOM_UNIVERSE
                + ")");
  }

  @Test
  public void alloyDBAdminClientFactory_rejectsNonDefaultUserCredentials() {
    UserCredentials nonDefaultUser = createUserCredentials(CUSTOM_UNIVERSE);
    ConnectorConfig config = new ConnectorConfig.Builder().build();

    IOException ex =
        assertThrows(
            IOException.class,
            () ->
                AlloyDBAdminClientFactory.create(
                    FixedCredentialsProvider.create(nonDefaultUser), config, "test-agent/1.0"));
    assertThat(ex)
        .hasMessageThat()
        .contains("UserCredentials are not supported in universes other than googleapis.com");
  }

  @Test
  public void validateS2AUniverseDomain_enforcesDefaultUniverseIsolation() {
    Map<String, String> s2aEnabledOnly =
        ImmutableMap.of(AlloyDBAdminClientFactory.S2A_ENV_ENABLE_USE_S2A, "true");
    Map<String, String> s2aEnabledCustomEnv =
        ImmutableMap.of(
            AlloyDBAdminClientFactory.S2A_ENV_ENABLE_USE_S2A,
            "true",
            AlloyDBAdminClientFactory.GOOGLE_CLOUD_UNIVERSE_DOMAIN_ENV,
            CUSTOM_UNIVERSE);
    Map<String, String> s2aDisabledCustomEnv =
        ImmutableMap.of(
            AlloyDBAdminClientFactory.S2A_ENV_ENABLE_USE_S2A,
            "false",
            AlloyDBAdminClientFactory.GOOGLE_CLOUD_UNIVERSE_DOMAIN_ENV,
            CUSTOM_UNIVERSE);

    // Non-default config universe with S2A enabled -> throws
    ConnectorConfig customConfig =
        new ConnectorConfig.Builder().withUniverseDomain(CUSTOM_UNIVERSE).build();
    IllegalArgumentException ex1 =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                AlloyDBAdminClientFactory.validateS2AUniverseDomain(
                    customConfig, s2aEnabledOnly::get));
    assertThat(ex1)
        .hasMessageThat()
        .isEqualTo(AlloyDBAdminClientFactory.UNSUPPORTED_S2A_UNIVERSE_MESSAGE);

    // Non-default env universe with default config and S2A enabled -> throws
    ConnectorConfig defaultConfig = new ConnectorConfig.Builder().build();
    IllegalArgumentException ex2 =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                AlloyDBAdminClientFactory.validateS2AUniverseDomain(
                    defaultConfig, s2aEnabledCustomEnv::get));
    assertThat(ex2)
        .hasMessageThat()
        .isEqualTo(AlloyDBAdminClientFactory.UNSUPPORTED_S2A_UNIVERSE_MESSAGE);

    // Admin endpoint matching env universe template with S2A enabled -> throws
    ConnectorConfig matchingEndpointConfig =
        new ConnectorConfig.Builder()
            .withAdminServiceEndpoint("alloydb." + CUSTOM_UNIVERSE + ":443")
            .build();
    IllegalArgumentException ex3 =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                AlloyDBAdminClientFactory.validateS2AUniverseDomain(
                    matchingEndpointConfig, s2aEnabledCustomEnv::get));
    assertThat(ex3)
        .hasMessageThat()
        .isEqualTo(AlloyDBAdminClientFactory.UNSUPPORTED_S2A_UNIVERSE_MESSAGE);

    // Custom unrelated admin endpoint -> allowed (GAX skips S2A)
    ConnectorConfig customEndpointConfig =
        new ConnectorConfig.Builder().withAdminServiceEndpoint("proxy.internal:8443").build();
    AlloyDBAdminClientFactory.validateS2AUniverseDomain(
        customEndpointConfig, s2aEnabledCustomEnv::get);

    // Default universe or unset universe with S2A enabled -> allowed
    ConnectorConfig gduConfig =
        new ConnectorConfig.Builder().withUniverseDomain(DEFAULT_UNIVERSE).build();
    AlloyDBAdminClientFactory.validateS2AUniverseDomain(gduConfig, s2aEnabledOnly::get);
    AlloyDBAdminClientFactory.validateS2AUniverseDomain(defaultConfig, s2aEnabledOnly::get);

    // S2A disabled with non-default universe -> allowed
    AlloyDBAdminClientFactory.validateS2AUniverseDomain(customConfig, s2aDisabledCustomEnv::get);
    AlloyDBAdminClientFactory.validateS2AUniverseDomain(defaultConfig, s2aDisabledCustomEnv::get);
  }

  @Test
  public void defaultAdcValidators_checkEnvAndWellKnownPaths() throws IOException {
    File nonDefaultUserFile = writeUserCredentialsJson(CUSTOM_UNIVERSE, null);
    Map<String, String> envWithCreds =
        ImmutableMap.of(
            UniverseDomainCredentialValidator.CREDENTIAL_ENV_VAR,
            nonDefaultUserFile.getAbsolutePath());

    assertThrows(
        IOException.class,
        () ->
            UniverseDomainCredentialValidator.validateDefaultCredentialsFileIfPresent(
                envWithCreds::get, () -> null));

    // Falls back to well-known path when env var is unset
    assertThrows(
        IOException.class,
        () ->
            UniverseDomainCredentialValidator.validateDefaultCredentialsFileIfPresent(
                key -> null, nonDefaultUserFile::getAbsolutePath));

    // No-op when neither env var nor well-known path points to an existing file
    UniverseDomainCredentialValidator.validateDefaultCredentialsFileIfPresent(
        key -> "", () -> null);
    UniverseDomainCredentialValidator.validateDefaultCredentialsForExporter(
        key -> null, () -> "", () -> null);

    // Exporter check with unknown source credential type falls back to default credentials supplier
    File customSourceImpersonated =
        writeRawJson(
            "{\n"
                + "  \"type\": \"impersonated_service_account\",\n"
                + "  \"universe_domain\": \""
                + CUSTOM_UNIVERSE
                + "\",\n"
                + "  \"source_credentials\": {\n"
                + "    \"type\": \"external_account\"\n"
                + "  }\n"
                + "}\n");
    GoogleCredentials gduSource =
        GoogleCredentials.create(
            new AccessToken("token", Date.from(Instant.now().plusSeconds(3600))));
    ImpersonatedCredentials mismatchedImpersonated =
        ImpersonatedCredentials.newBuilder()
            .setSourceCredentials(gduSource)
            .setTargetPrincipal(TARGET_SA)
            .setScopes(Collections.singletonList(CredentialFactory.SCOPE_CLOUD_PLATFORM))
            .build();
    AtomicInteger supplierCalls = new AtomicInteger();

    IOException exporterEx =
        assertThrows(
            IOException.class,
            () ->
                UniverseDomainCredentialValidator.validateDefaultCredentialsForExporter(
                    key -> customSourceImpersonated.getAbsolutePath(),
                    () -> null,
                    () -> {
                      supplierCalls.incrementAndGet();
                      return mismatchedImpersonated;
                    }));
    assertThat(supplierCalls.get()).isEqualTo(1);
    assertThat(exporterEx)
        .hasMessageThat()
        .contains("Universe domain googleapis.com in source credentials does not match");

    // Default credentials post-load validation checks file vs ImpersonatedCredentials
    IOException postLoadEx =
        assertThrows(
            IOException.class,
            () ->
                UniverseDomainCredentialValidator.validateDefaultCredentials(
                    mismatchedImpersonated,
                    key -> customSourceImpersonated.getAbsolutePath(),
                    () -> null));
    assertThat(postLoadEx)
        .hasMessageThat()
        .contains("Universe domain googleapis.com in source credentials does not match");
  }

  @Test
  public void readCredentialFileMetadata_handlesJsonEscapesAndStructures() throws IOException {
    File complexJson =
        writeRawJson(
            "\uFEFF{\n"
                + "  \"nested\": {\"braces\": \"}\","
                + " \"arr\": [1, true, null, \"[\\\"quoted\\\"]\"]},\n"
                + "  \"flag\": false,\n"
                + "  \"count\": 42,\n"
                + "  \"type\": \"impersonated_service_account\",\n"
                + "  \"universe_domain\": \"my-universe\\u002eexample\",\n"
                + "  \"escaped\": \"a\\/b\\\\c\\b\\f\\n\\r\\t\\x\",\n"
                + "  \"source_credentials\": {\n"
                + "    \"extra\": [{\"k\": \"v\"}],\n"
                + "    \"num\": 7,\n"
                + "    \"type\": \"service_account\",\n"
                + "    \"universe_domain\": \"my-universe.example\"\n"
                + "  }\n"
                + "}\n");

    UniverseDomainCredentialValidator.CredentialFileMetadata metadata =
        UniverseDomainCredentialValidator.readCredentialFileMetadata(complexJson);
    assertThat(metadata.topLevelFields.get("type")).isEqualTo("impersonated_service_account");
    assertThat(metadata.topLevelFields.get("universe_domain")).isEqualTo(CUSTOM_UNIVERSE);
    assertThat(metadata.topLevelFields.get("escaped")).isEqualTo("a/b\\c\b\f\n\r\tx");
    assertThat(metadata.sourceCredentialsFields).isNotNull();
    assertThat(metadata.sourceCredentialsFields.get("type")).isEqualTo("service_account");
    assertThat(metadata.sourceCredentialsFields.get("universe_domain")).isEqualTo(CUSTOM_UNIVERSE);

    // Non-object JSON returns empty metadata without throwing
    File nonObject = writeRawJson("[]");
    assertThat(
            UniverseDomainCredentialValidator.readCredentialFileMetadata(nonObject).topLevelFields)
        .isEmpty();

    // Malformed strings and escapes throw IOException
    File unterminatedString = writeRawJson("{\"type\": \"unterminated");
    assertThrows(
        IOException.class,
        () -> UniverseDomainCredentialValidator.readCredentialFileMetadata(unterminatedString));

    File unterminatedEscape = writeRawJson("{\"type\": \"abc\\");
    assertThrows(
        IOException.class,
        () -> UniverseDomainCredentialValidator.readCredentialFileMetadata(unterminatedEscape));

    File shortUnicode = writeRawJson("{\"type\": \"\\u12\"}");
    assertThrows(
        IOException.class,
        () -> UniverseDomainCredentialValidator.readCredentialFileMetadata(shortUnicode));

    File invalidUnicode = writeRawJson("{\"type\": \"\\uZZZZ\"}");
    assertThrows(
        IOException.class,
        () -> UniverseDomainCredentialValidator.readCredentialFileMetadata(invalidUnicode));
  }

  private static UserCredentials createUserCredentials(String universeDomain) {
    UserCredentials.Builder builder =
        UserCredentials.newBuilder()
            .setClientId("test-client-id")
            .setClientSecret("test-client-secret")
            .setRefreshToken("test-refresh-token");
    if (universeDomain != null) {
      builder.setUniverseDomain(universeDomain);
    }
    return builder.build();
  }

  private File writeRawJson(String json) throws IOException {
    File file = tempFolder.newFile();
    Path path = file.toPath();
    Files.write(path, json.getBytes(StandardCharsets.UTF_8));
    return file;
  }

  private File writeUserCredentialsJson(String universeDomain, String tokenUri) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  \"type\": \"authorized_user\",\n");
    sb.append("  \"client_id\": \"test-client-id\",\n");
    sb.append("  \"client_secret\": \"test-client-secret\",\n");
    sb.append("  \"refresh_token\": \"test-refresh-token\"");
    if (universeDomain != null) {
      sb.append(",\n  \"universe_domain\": \"").append(universeDomain).append("\"");
    }
    if (tokenUri != null) {
      sb.append(",\n  \"token_uri\": \"").append(tokenUri).append("\"");
    }
    sb.append("\n}\n");
    return writeRawJson(sb.toString());
  }

  private File writeServiceAccountJson(String universeDomain) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  \"type\": \"service_account\",\n");
    sb.append("  \"project_id\": \"example-project\",\n");
    sb.append("  \"private_key_id\": \"test-key-id\",\n");
    sb.append("  \"private_key\": \"").append(testPrivateKeyPem).append("\",\n");
    sb.append("  \"client_email\": \"").append(SOURCE_SA).append("\",\n");
    sb.append("  \"client_id\": \"12345678901234567890\"");
    if (universeDomain != null) {
      sb.append(",\n  \"universe_domain\": \"").append(universeDomain).append("\"");
    }
    sb.append("\n}\n");
    return writeRawJson(sb.toString());
  }

  private File writeImpersonatedUserSourceJson(String topLevelUniverse, String sourceUniverse)
      throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  \"type\": \"impersonated_service_account\",\n");
    if (topLevelUniverse != null) {
      sb.append("  \"universe_domain\": \"").append(topLevelUniverse).append("\",\n");
    }
    sb.append(
            "  \"service_account_impersonation_url\":"
                + " \"https://iamcredentials.googleapis.com/v1/projects/-/serviceAccounts/")
        .append(TARGET_SA)
        .append(":generateAccessToken\",\n");
    sb.append("  \"source_credentials\": {\n");
    sb.append("    \"type\": \"authorized_user\",\n");
    sb.append("    \"client_id\": \"test-client-id\",\n");
    sb.append("    \"client_secret\": \"test-client-secret\",\n");
    sb.append("    \"refresh_token\": \"test-refresh-token\"");
    if (sourceUniverse != null) {
      sb.append(",\n    \"universe_domain\": \"").append(sourceUniverse).append("\"");
    }
    sb.append("\n  }\n");
    sb.append("}\n");
    return writeRawJson(sb.toString());
  }

  private File writeImpersonatedServiceAccountSourceJson(
      String topLevelUniverse, String sourceUniverse) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  \"type\": \"impersonated_service_account\",\n");
    if (topLevelUniverse != null) {
      sb.append("  \"universe_domain\": \"").append(topLevelUniverse).append("\",\n");
    }
    sb.append("  \"service_account_impersonation_url\": \"https://iamcredentials.")
        .append(topLevelUniverse != null ? topLevelUniverse : DEFAULT_UNIVERSE)
        .append("/v1/projects/-/serviceAccounts/")
        .append(TARGET_SA)
        .append(":generateAccessToken\",\n");
    sb.append("  \"source_credentials\": {\n");
    sb.append("    \"type\": \"service_account\",\n");
    sb.append("    \"project_id\": \"example-project\",\n");
    sb.append("    \"private_key_id\": \"test-key-id\",\n");
    sb.append("    \"private_key\": \"").append(testPrivateKeyPem).append("\",\n");
    sb.append("    \"client_email\": \"").append(SOURCE_SA).append("\",\n");
    sb.append("    \"client_id\": \"12345678901234567890\"");
    if (sourceUniverse != null) {
      sb.append(",\n    \"universe_domain\": \"").append(sourceUniverse).append("\"");
    }
    sb.append("\n  }\n");
    sb.append("}\n");
    return writeRawJson(sb.toString());
  }
}
