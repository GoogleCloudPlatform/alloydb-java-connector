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

import com.google.auth.Credentials;
import com.google.auth.oauth2.GoogleAuthUtils;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ImpersonatedCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.auth.oauth2.UserCredentials;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Validates universe domain constraints for credentials loaded or refreshed by the connector so
 * credentials targeting non-default universes cannot silently downgrade to {@code googleapis.com}
 * or send OAuth2 token refresh requests to Google Default Universe endpoints.
 */
final class UniverseDomainCredentialValidator {
  static final String CREDENTIAL_ENV_VAR = "GOOGLE_APPLICATION_CREDENTIALS";
  private static final String AUTHORIZED_USER_TYPE = "authorized_user";
  private static final String IMPERSONATED_TYPE = "impersonated_service_account";
  private static final String SERVICE_ACCOUNT_TYPE = "service_account";
  private static final int MAX_IMPERSONATION_DEPTH = 16;

  @FunctionalInterface
  interface CredentialsSupplier {
    GoogleCredentials get() throws IOException;
  }

  private UniverseDomainCredentialValidator() {}

  /**
   * Validates the active Application Default Credentials file, if one exists on disk, before
   * loading credentials via {@link GoogleCredentials#getApplicationDefault()}.
   */
  static void validateDefaultCredentialsFileIfPresent() throws IOException {
    validateDefaultCredentialsFileIfPresent(
        System::getenv, GoogleAuthUtils::getWellKnownCredentialsPath);
  }

  static void validateDefaultCredentialsFileIfPresent(
      Function<String, String> env, Supplier<String> wellKnownPathSupplier) throws IOException {
    File adcFile = resolveActiveAdcFile(env, wellKnownPathSupplier);
    if (adcFile != null && adcFile.isFile()) {
      validateCredentialFile(adcFile);
    }
  }

  /**
   * Validates the active Application Default Credentials file for paths (such as Cloud Monitoring
   * exporter initialization) that delegate credential loading to downstream libraries.
   */
  static void validateDefaultCredentialsForExporter() throws IOException {
    validateDefaultCredentialsForExporter(
        System::getenv,
        GoogleAuthUtils::getWellKnownCredentialsPath,
        GoogleCredentials::getApplicationDefault);
  }

  static void validateDefaultCredentialsForExporter(
      Function<String, String> env,
      Supplier<String> wellKnownPathSupplier,
      CredentialsSupplier defaultCredentialsSupplier)
      throws IOException {
    File adcFile = resolveActiveAdcFile(env, wellKnownPathSupplier);
    if (adcFile == null || !adcFile.isFile()) {
      return;
    }
    CredentialFileMetadata metadata = readCredentialFileMetadata(adcFile);
    validateMetadata(metadata);

    if (IMPERSONATED_TYPE.equals(metadata.topLevelFields.get("type"))) {
      String rawUniverse = metadata.topLevelFields.get("universe_domain");
      if (rawUniverse != null && !rawUniverse.trim().isEmpty()) {
        String sourceType =
            metadata.sourceCredentialsFields != null
                ? metadata.sourceCredentialsFields.get("type")
                : null;
        if (!AUTHORIZED_USER_TYPE.equals(sourceType) && !SERVICE_ACCOUNT_TYPE.equals(sourceType)) {
          GoogleCredentials credentials = defaultCredentialsSupplier.get();
          validateMetadataWithCredentials(metadata, credentials);
          validateCredentials(credentials);
        }
      }
    }
  }

  /**
   * Validates loaded Application Default Credentials against the active ADC file (if present) and
   * credential universe-domain restrictions.
   */
  static void validateDefaultCredentials(GoogleCredentials credentials) throws IOException {
    validateDefaultCredentials(
        credentials, System::getenv, GoogleAuthUtils::getWellKnownCredentialsPath);
  }

  static void validateDefaultCredentials(
      GoogleCredentials credentials,
      Function<String, String> env,
      Supplier<String> wellKnownPathSupplier)
      throws IOException {
    File adcFile = resolveActiveAdcFile(env, wellKnownPathSupplier);
    if (adcFile != null && adcFile.isFile()) {
      validateCredentialFile(adcFile, credentials);
    }
    validateCredentials(credentials);
  }

  /**
   * Validates a JSON credential file prior to loading it into {@link GoogleCredentials}.
   *
   * <p>Rejects {@code authorized_user} credentials configured for non-default universes as well as
   * {@code impersonated_service_account} files whose top-level {@code universe_domain} conflicts
   * with {@code source_credentials}.
   */
  static void validateCredentialFile(File credentialFile) throws IOException {
    if (credentialFile == null || !credentialFile.isFile()) {
      return;
    }
    validateMetadata(readCredentialFileMetadata(credentialFile));
  }

  /**
   * Validates loaded {@link GoogleCredentials} against the JSON file they were loaded from,
   * ensuring top-level {@code universe_domain} on {@code impersonated_service_account} files is not
   * silently dropped.
   */
  static void validateCredentialFile(File credentialFile, GoogleCredentials credentials)
      throws IOException {
    if (!(credentials instanceof ImpersonatedCredentials)
        || credentialFile == null
        || !credentialFile.isFile()) {
      return;
    }
    validateMetadataWithCredentials(readCredentialFileMetadata(credentialFile), credentials);
  }

  /** Validates loaded or programmatically constructed credentials for universe-domain safety. */
  static void validateCredentials(GoogleCredentials credentials) throws IOException {
    validateCredentials(credentials, 0);
  }

  private static void validateCredentials(GoogleCredentials credentials, int depth)
      throws IOException {
    if (credentials == null) {
      return;
    }
    if (credentials instanceof UserCredentials) {
      String universeDomain = credentials.getUniverseDomain();
      if (universeDomain != null
          && !universeDomain.trim().isEmpty()
          && !Credentials.GOOGLE_DEFAULT_UNIVERSE.equals(universeDomain)) {
        throw new IOException(
            String.format(
                "UserCredentials are not supported in universes other than %s (configured"
                    + " universe_domain: %s).",
                Credentials.GOOGLE_DEFAULT_UNIVERSE, universeDomain));
      }
      return;
    }
    if (credentials instanceof ImpersonatedCredentials && depth < MAX_IMPERSONATION_DEPTH) {
      validateCredentials(
          ((ImpersonatedCredentials) credentials).getSourceCredentials(), depth + 1);
    }
  }

  /**
   * Validates that OAuth2 access token refresh ({@code refreshIfExpired} / {@code
   * refreshAccessToken}) is supported for {@code credentials} in their configured universe domain.
   */
  static void validateAccessTokenRefreshSupported(GoogleCredentials credentials)
      throws IOException {
    validateCredentials(credentials);
    if (credentials instanceof ServiceAccountCredentials) {
      String universeDomain = credentials.getUniverseDomain();
      if (!Credentials.GOOGLE_DEFAULT_UNIVERSE.equals(universeDomain)) {
        throw new IOException(
            String.format(
                "OAuth2 access token refresh is not supported for ServiceAccountCredentials in"
                    + " universe domain %s. Use self-signed JWT authentication via"
                    + " getRequestMetadata() or wrap this credential in ImpersonatedCredentials to"
                    + " obtain short-lived OAuth2 access tokens.",
                universeDomain));
      }
    }
  }

  private static void validateMetadata(CredentialFileMetadata metadata) throws IOException {
    String type = metadata.topLevelFields.get("type");
    if (AUTHORIZED_USER_TYPE.equals(type)) {
      validateUserUniverseDomain(metadata.topLevelFields.get("universe_domain"));
      return;
    }
    if (!IMPERSONATED_TYPE.equals(type)) {
      return;
    }

    Map<String, String> sourceFields = metadata.sourceCredentialsFields;
    if (sourceFields != null && AUTHORIZED_USER_TYPE.equals(sourceFields.get("type"))) {
      validateUserUniverseDomain(sourceFields.get("universe_domain"));
    }

    String rawUniverse = metadata.topLevelFields.get("universe_domain");
    if (rawUniverse == null || rawUniverse.trim().isEmpty() || sourceFields == null) {
      return;
    }
    String sourceType = sourceFields.get("type");
    String sourceUniverse = null;
    if (AUTHORIZED_USER_TYPE.equals(sourceType)) {
      sourceUniverse = Credentials.GOOGLE_DEFAULT_UNIVERSE;
    } else if (SERVICE_ACCOUNT_TYPE.equals(sourceType)) {
      String rawSourceUniverse = sourceFields.get("universe_domain");
      sourceUniverse =
          (rawSourceUniverse != null && !rawSourceUniverse.trim().isEmpty())
              ? rawSourceUniverse
              : Credentials.GOOGLE_DEFAULT_UNIVERSE;
    }
    if (sourceUniverse != null && !rawUniverse.equals(sourceUniverse)) {
      throw new IOException(
          String.format(
              "Universe domain %s in source credentials does not match %s universe domain"
                  + " set for impersonated credentials.",
              sourceUniverse, rawUniverse));
    }
  }

  private static void validateMetadataWithCredentials(
      CredentialFileMetadata metadata, GoogleCredentials credentials) throws IOException {
    if (!IMPERSONATED_TYPE.equals(metadata.topLevelFields.get("type"))) {
      return;
    }
    String rawUniverse = metadata.topLevelFields.get("universe_domain");
    if (rawUniverse == null || rawUniverse.trim().isEmpty()) {
      return;
    }
    String credentialUniverse = credentials.getUniverseDomain();
    if (!rawUniverse.equals(credentialUniverse)) {
      throw new IOException(
          String.format(
              "Universe domain %s in source credentials does not match %s universe domain"
                  + " set for impersonated credentials.",
              credentialUniverse, rawUniverse));
    }
  }

  private static void validateUserUniverseDomain(String rawUniverse) throws IOException {
    if (rawUniverse != null
        && !rawUniverse.trim().isEmpty()
        && !Credentials.GOOGLE_DEFAULT_UNIVERSE.equals(rawUniverse)) {
      throw new IOException(
          String.format(
              "UserCredentials are not supported in universes other than %s (configured"
                  + " universe_domain: %s).",
              Credentials.GOOGLE_DEFAULT_UNIVERSE, rawUniverse));
    }
  }

  private static File resolveActiveAdcFile(
      Function<String, String> env, Supplier<String> wellKnownPathSupplier) {
    String envPath = env.apply(CREDENTIAL_ENV_VAR);
    if (envPath != null && !envPath.isEmpty()) {
      return new File(envPath);
    }
    String wellKnownPath = wellKnownPathSupplier.get();
    if (wellKnownPath == null || wellKnownPath.isEmpty()) {
      return null;
    }
    return new File(wellKnownPath);
  }

  static final class CredentialFileMetadata {
    final Map<String, String> topLevelFields;
    final Map<String, String> sourceCredentialsFields;

    CredentialFileMetadata(
        Map<String, String> topLevelFields, Map<String, String> sourceCredentialsFields) {
      this.topLevelFields = topLevelFields;
      this.sourceCredentialsFields = sourceCredentialsFields;
    }
  }

  /**
   * Extracts top-level string fields (and nested {@code source_credentials} string fields, when
   * present) from a JSON credential file without requiring additional runtime JSON dependencies.
   */
  static CredentialFileMetadata readCredentialFileMetadata(File file) throws IOException {
    String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    if (text.startsWith("\uFEFF")) {
      text = text.substring(1);
    }
    Map<String, String> topLevel = new HashMap<>();
    Map<String, String> sourceCredentials = null;
    int n = text.length();
    int i = skipWs(text, 0);
    if (i >= n || text.charAt(i) != '{') {
      return new CredentialFileMetadata(topLevel, null);
    }
    i++;
    while (i < n) {
      i = skipWs(text, i);
      if (i >= n || text.charAt(i) == '}') {
        break;
      }
      if (text.charAt(i) == ',') {
        i = skipWs(text, i + 1);
      }
      if (i >= n || text.charAt(i) != '"') {
        break;
      }
      int[] keyEnd = new int[1];
      String key = parseJsonString(text, i, keyEnd);
      i = skipWs(text, keyEnd[0]);
      if (i >= n || text.charAt(i) != ':') {
        break;
      }
      i = skipWs(text, i + 1);
      if (i >= n) {
        break;
      }
      char c = text.charAt(i);
      if (c == '"') {
        int[] valEnd = new int[1];
        String val = parseJsonString(text, i, valEnd);
        topLevel.put(key, val);
        i = valEnd[0];
      } else if (c == '{' && "source_credentials".equals(key)) {
        int[] objEnd = new int[1];
        sourceCredentials = parseObjectStringFields(text, i, objEnd);
        i = objEnd[0];
      } else if (c == '{' || c == '[') {
        i = skipComposite(text, i);
      } else {
        while (i < n && ",}\r\n\t ".indexOf(text.charAt(i)) < 0) {
          i++;
        }
      }
    }
    return new CredentialFileMetadata(topLevel, sourceCredentials);
  }

  private static Map<String, String> parseObjectStringFields(String text, int startIdx, int[] end)
      throws IOException {
    Map<String, String> out = new HashMap<>();
    int n = text.length();
    int i = startIdx + 1;
    while (i < n) {
      i = skipWs(text, i);
      if (i >= n || text.charAt(i) == '}') {
        end[0] = (i < n) ? i + 1 : i;
        return out;
      }
      if (text.charAt(i) == ',') {
        i = skipWs(text, i + 1);
      }
      if (i >= n || text.charAt(i) != '"') {
        end[0] = skipComposite(text, startIdx);
        return out;
      }
      int[] keyEnd = new int[1];
      String key = parseJsonString(text, i, keyEnd);
      i = skipWs(text, keyEnd[0]);
      if (i >= n || text.charAt(i) != ':') {
        end[0] = skipComposite(text, startIdx);
        return out;
      }
      i = skipWs(text, i + 1);
      if (i >= n) {
        break;
      }
      char c = text.charAt(i);
      if (c == '"') {
        int[] valEnd = new int[1];
        String val = parseJsonString(text, i, valEnd);
        out.put(key, val);
        i = valEnd[0];
      } else if (c == '{' || c == '[') {
        i = skipComposite(text, i);
      } else {
        while (i < n && ",}\r\n\t ".indexOf(text.charAt(i)) < 0) {
          i++;
        }
      }
    }
    end[0] = i;
    return out;
  }

  private static int skipWs(String s, int idx) {
    while (idx < s.length() && Character.isWhitespace(s.charAt(idx))) {
      idx++;
    }
    return idx;
  }

  private static int skipComposite(String s, int idx) throws IOException {
    int depth = 0;
    int i = idx;
    while (i < s.length()) {
      char c = s.charAt(i);
      if (c == '"') {
        int[] end = new int[1];
        parseJsonString(s, i, end);
        i = end[0];
        continue;
      }
      if (c == '{' || c == '[') {
        depth++;
      } else if (c == '}' || c == ']') {
        depth--;
        if (depth == 0) {
          return i + 1;
        }
      }
      i++;
    }
    return i;
  }

  private static String parseJsonString(String s, int quoteIdx, int[] nextIdx) throws IOException {
    StringBuilder sb = new StringBuilder();
    int i = quoteIdx + 1;
    while (i < s.length()) {
      char c = s.charAt(i++);
      if (c == '"') {
        nextIdx[0] = i;
        return sb.toString();
      }
      if (c == '\\') {
        if (i >= s.length()) {
          throw new IOException("Unterminated escape in JSON credential file");
        }
        char esc = s.charAt(i++);
        switch (esc) {
          case '"':
          case '\\':
          case '/':
            sb.append(esc);
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            if (i + 4 > s.length()) {
              throw new IOException("Invalid unicode escape in JSON credential file");
            }
            try {
              sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
            } catch (NumberFormatException e) {
              throw new IOException("Invalid unicode escape in JSON credential file", e);
            }
            i += 4;
            break;
          default:
            sb.append(esc);
            break;
        }
      } else {
        sb.append(c);
      }
    }
    throw new IOException("Unterminated string in JSON credential file");
  }
}
