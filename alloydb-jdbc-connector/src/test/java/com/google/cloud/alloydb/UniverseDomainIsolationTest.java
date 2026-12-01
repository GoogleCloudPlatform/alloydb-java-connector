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
import static org.junit.Assert.fail;

import com.google.api.gax.core.BackgroundResourceAggregation;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.api.gax.grpc.GrpcTransportChannel;
import com.google.api.gax.rpc.EndpointContext;
import com.google.api.gax.rpc.StubSettings;
import com.google.auth.Credentials;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.alloydb.v1alpha.AlloyDBAdminClient;
import com.google.common.collect.ImmutableMap;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.opentelemetry.sdk.metrics.export.MetricExporter;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * Environment-isolated end-to-end tests verifying universe-domain isolation for S2A transport setup
 * and Application Default Credentials across {@link AlloyDBAdminClientFactory}, {@link
 * DefaultCredentialFactory}, and {@link CloudMonitoringMetricRecorder}.
 */
@RunWith(JUnit4.class)
public class UniverseDomainIsolationTest {

  private static final String CUSTOM_UNIVERSE = "my-universe.example";
  private static final String DEFAULT_UNIVERSE = Credentials.GOOGLE_DEFAULT_UNIVERSE;
  private static final String EXPECTED_S2A_ERROR =
      "S2A is not supported in any universe other than googleapis.com";
  private static final String AUTO_MTLS_CONFIG_PATH =
      "/computeMetadata/v1/instance/platform-security/auto-mtls-configuration";

  @Test
  public void create_s2aEnabledWithNonDefaultConfigUniverse_throwsIllegalArgumentException()
      throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Map<String, String> result =
          runChildProbe(
              "ADMIN_CUSTOM_CONFIG",
              ImmutableMap.of(
                  "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA",
                  "true",
                  "GCE_METADATA_HOST",
                  server.hostAndPort()));

      assertThat(result.get("OUTCOME")).isEqualTo("ILLEGAL_ARGUMENT");
      assertThat(result.get("MESSAGE")).isEqualTo(EXPECTED_S2A_ERROR);
      assertThat(server.autoMtlsHits()).isEqualTo(0);
    }
  }

  @Test
  public void create_s2aEnabledWithNonDefaultEnvUniverse_throwsIllegalArgumentException()
      throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Map<String, String> result =
          runChildProbe(
              "ADMIN_CUSTOM_ENV",
              ImmutableMap.of(
                  "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA",
                  "true",
                  "GOOGLE_CLOUD_UNIVERSE_DOMAIN",
                  CUSTOM_UNIVERSE,
                  "GCE_METADATA_HOST",
                  server.hostAndPort()));

      assertThat(result.get("OUTCOME")).isEqualTo("ILLEGAL_ARGUMENT");
      assertThat(result.get("MESSAGE")).isEqualTo(EXPECTED_S2A_ERROR);
      assertThat(server.autoMtlsHits()).isEqualTo(0);
    }
  }

  @Test
  public void newExporter_s2aEnabledWithNonDefaultEnvUniverse_throwsIllegalArgumentException()
      throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Map<String, String> result =
          runChildProbe(
              "MONITORING_CUSTOM_ENV",
              ImmutableMap.of(
                  "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA",
                  "true",
                  "GOOGLE_CLOUD_UNIVERSE_DOMAIN",
                  CUSTOM_UNIVERSE,
                  "GCE_METADATA_HOST",
                  server.hostAndPort()));

      assertThat(result.get("OUTCOME")).isEqualTo("ILLEGAL_ARGUMENT");
      assertThat(result.get("MESSAGE")).isEqualTo(EXPECTED_S2A_ERROR);
      assertThat(server.autoMtlsHits()).isEqualTo(0);
    }
  }

  @Test
  public void create_s2aDisabledWithNonDefaultUniverse_routesToConfiguredUniverseEndpoint()
      throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Map<String, String> result =
          runChildProbe(
              "ADMIN_CUSTOM_NO_S2A",
              ImmutableMap.of(
                  "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA",
                  "false",
                  "GCE_METADATA_HOST",
                  server.hostAndPort()));

      assertThat(result.get("OUTCOME")).isEqualTo("CHANNEL_CREATED");
      assertThat(result.get("USE_S2A")).isEqualTo("false");
      assertThat(result.get("UNIVERSE_DOMAIN")).isEqualTo(CUSTOM_UNIVERSE);
      assertThat(result.get("AUTHORITY")).isEqualTo("alloydb." + CUSTOM_UNIVERSE + ":443");
      assertThat(server.autoMtlsHits()).isEqualTo(0);
    }
  }

  @Test
  public void create_s2aEnabledWithDefaultUniverse_allowsChannelCreation() throws Exception {
    try (LoopbackServer server = new LoopbackServer(DEFAULT_UNIVERSE)) {
      Map<String, String> result =
          runChildProbe(
              "ADMIN_DEFAULT_S2A",
              ImmutableMap.of(
                  "EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA",
                  "true",
                  "GCE_METADATA_HOST",
                  server.hostAndPort()));

      assertThat(result.get("OUTCOME")).isEqualTo("CHANNEL_CREATED");
      assertThat(result.get("UNIVERSE_DOMAIN")).isEqualTo(DEFAULT_UNIVERSE);
    }
  }

  @Test
  public void adcImpersonatedCredentials_nonDefaultUniverse_blockedBeforeTokenExchange()
      throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Path adcJson = server.writeImpersonatedAdcJson(CUSTOM_UNIVERSE);
      Map<String, String> result =
          runChildProbe(
              "ADC_CHECK_FACTORY_AND_EXPORTER",
              ImmutableMap.of(
                  "GOOGLE_APPLICATION_CREDENTIALS", adcJson.toString(), "NO_GCE_CHECK", "true"));

      assertThat(result.get("FACTORY_OUTCOME")).isEqualTo("BLOCKED");
      assertThat(result.get("FACTORY_ERROR"))
          .contains(
              "Universe domain googleapis.com in source credentials does not match "
                  + CUSTOM_UNIVERSE);
      assertThat(result.get("EXPORTER_OUTCOME")).isEqualTo("BLOCKED");
      assertThat(result.get("EXPORTER_ERROR"))
          .contains(
              "Universe domain googleapis.com in source credentials does not match "
                  + CUSTOM_UNIVERSE);
      assertThat(server.authHits()).isEqualTo(0);
    }
  }

  @Test
  public void adcUserCredentials_nonDefaultUniverse_blockedBeforeTokenExchange() throws Exception {
    try (LoopbackServer server = new LoopbackServer(CUSTOM_UNIVERSE)) {
      Path adcJson = server.writeUserAdcJson(CUSTOM_UNIVERSE);
      Map<String, String> result =
          runChildProbe(
              "ADC_CHECK_FACTORY_AND_EXPORTER",
              ImmutableMap.of(
                  "GOOGLE_APPLICATION_CREDENTIALS", adcJson.toString(), "NO_GCE_CHECK", "true"));

      assertThat(result.get("FACTORY_OUTCOME")).isEqualTo("BLOCKED");
      assertThat(result.get("FACTORY_ERROR"))
          .contains("UserCredentials are not supported in universes other than googleapis.com");
      assertThat(result.get("EXPORTER_OUTCOME")).isEqualTo("BLOCKED");
      assertThat(result.get("EXPORTER_ERROR"))
          .contains("UserCredentials are not supported in universes other than googleapis.com");
      assertThat(server.authHits()).isEqualTo(0);
    }
  }

  private static Map<String, String> runChildProbe(String mode, Map<String, String> envOverrides)
      throws Exception {
    Path tempDir = Files.createTempDirectory("alloydb_universe_child_");
    try {
      Path emptyHome = Files.createDirectories(tempDir.resolve("home"));
      Path stdoutFile = tempDir.resolve("stdout.txt");
      Path stderrFile = tempDir.resolve("stderr.txt");

      boolean isWindows =
          System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
      String javaBin =
          Paths.get(System.getProperty("java.home"), "bin", isWindows ? "java.exe" : "java")
              .toAbsolutePath()
              .toString();
      ProcessBuilder pb =
          new ProcessBuilder(
              javaBin,
              "-Duser.home=" + emptyHome,
              "-cp",
              System.getProperty("java.class.path"),
              ChildProbe.class.getName(),
              mode);

      Map<String, String> env = pb.environment();
      env.remove("EXPERIMENTAL_GOOGLE_API_USE_S2A_JAVA");
      env.remove("GOOGLE_CLOUD_UNIVERSE_DOMAIN");
      env.remove("GCE_METADATA_HOST");
      env.remove("GOOGLE_APPLICATION_CREDENTIALS");
      env.remove("GOOGLE_API_USE_CLIENT_CERTIFICATE");
      env.remove("GOOGLE_API_USE_MTLS_ENDPOINT");
      env.remove("NO_GCE_CHECK");
      env.put("CLOUDSDK_CONFIG", emptyHome.toString());
      env.putAll(envOverrides);

      pb.redirectOutput(stdoutFile.toFile());
      pb.redirectError(stderrFile.toFile());

      Process process = pb.start();
      if (!process.waitFor(30, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        fail("Timed out waiting for ChildProbe in mode " + mode);
      }

      String stdout = new String(Files.readAllBytes(stdoutFile), StandardCharsets.UTF_8);
      String stderr = new String(Files.readAllBytes(stderrFile), StandardCharsets.UTF_8);
      if (process.exitValue() != 0) {
        fail(
            String.format(
                "ChildProbe(%s) exited with code %d.%nSTDOUT:%n%s%nSTDERR:%n%s",
                mode, process.exitValue(), stdout, stderr));
      }

      Map<String, String> parsed = new LinkedHashMap<>();
      for (String line : Files.readAllLines(stdoutFile, StandardCharsets.UTF_8)) {
        int eq = line.indexOf('=');
        if (eq > 0) {
          parsed.put(line.substring(0, eq), line.substring(eq + 1));
        }
      }
      return parsed;
    } finally {
      try (Stream<Path> walk = Files.walk(tempDir)) {
        walk.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
      }
    }
  }

  /** Loopback HTTP server simulating GCE metadata and OAuth/IAM endpoints. */
  private static final class LoopbackServer implements Closeable {
    private final Path tempDir;
    private final ServerSocket dummyS2aSocket;
    private final HttpServer httpServer;
    private final ExecutorService executor;
    private final AtomicInteger autoMtlsHits = new AtomicInteger();
    private final AtomicInteger authHits = new AtomicInteger();

    LoopbackServer(String universeDomain) throws IOException {
      this.tempDir = Files.createTempDirectory("alloydb_universe_server_");
      InetAddress loopbackV4 = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
      this.dummyS2aSocket = new ServerSocket();
      this.dummyS2aSocket.bind(new InetSocketAddress(loopbackV4, 0));
      int s2aPort = this.dummyS2aSocket.getLocalPort();

      this.httpServer = HttpServer.create(new InetSocketAddress(loopbackV4, 0), 0);
      this.executor = Executors.newCachedThreadPool();
      this.httpServer.setExecutor(this.executor);

      String s2aJson =
          String.format(
              "{\"s2a\":{\"plaintext_address\":\"127.0.0.1:%d\",\"mtls_address\":\"\"}}", s2aPort);
      String tokenJson =
          "{\"access_token\":\"test-mds-token\",\"expires_in\":3600,\"token_type\":\"Bearer\"}";

      this.httpServer.createContext(
          AUTO_MTLS_CONFIG_PATH,
          exchange -> {
            if (!"Google".equals(exchange.getRequestHeaders().getFirst("Metadata-Flavor"))) {
              respond(exchange, 403, "text/plain", "Forbidden");
              return;
            }
            autoMtlsHits.incrementAndGet();
            respond(exchange, 200, "application/json", s2aJson);
          });
      this.httpServer.createContext(
          "/computeMetadata/v1/universe/universe-domain",
          exchange -> respondWithFlavorCheck(exchange, 200, "text/plain", universeDomain));
      this.httpServer.createContext(
          "/computeMetadata/v1/instance/service-accounts/default/token",
          exchange -> respondWithFlavorCheck(exchange, 200, "application/json", tokenJson));
      this.httpServer.createContext(
          "/computeMetadata/v1/project/project-id",
          exchange -> respondWithFlavorCheck(exchange, 200, "text/plain", "example-project"));
      this.httpServer.createContext(
          "/token",
          exchange -> {
            authHits.incrementAndGet();
            respond(exchange, 200, "application/json", tokenJson);
          });
      this.httpServer.createContext(
          "/v1/",
          exchange -> {
            authHits.incrementAndGet();
            respond(
                exchange,
                200,
                "application/json",
                "{\"accessToken\":\"test-impersonated-token\","
                    + "\"expireTime\":\"2099-01-01T00:00:00Z\"}");
          });
      this.httpServer.createContext(
          "/",
          exchange -> {
            exchange.getResponseHeaders().set("Metadata-Flavor", "Google");
            respond(exchange, 200, "text/plain", "ok");
          });

      this.httpServer.start();
    }

    String hostAndPort() {
      return "127.0.0.1:" + httpServer.getAddress().getPort();
    }

    int autoMtlsHits() {
      return autoMtlsHits.get();
    }

    int authHits() {
      return authHits.get();
    }

    Path writeImpersonatedAdcJson(String universeDomain) throws IOException {
      String json =
          "{\n"
              + "  \"type\": \"impersonated_service_account\",\n"
              + "  \"universe_domain\": \""
              + universeDomain
              + "\",\n"
              + "  \"service_account_impersonation_url\": \"http://"
              + hostAndPort()
              + "/v1/projects/-/serviceAccounts/target-sa@example-project.iam.gserviceaccount.com"
              + ":generateAccessToken\",\n"
              + "  \"source_credentials\": {\n"
              + "    \"type\": \"authorized_user\",\n"
              + "    \"client_id\": \"test-client-id\",\n"
              + "    \"client_secret\": \"test-client-secret\",\n"
              + "    \"refresh_token\": \"test-refresh-token\",\n"
              + "    \"token_uri\": \"http://"
              + hostAndPort()
              + "/token\"\n"
              + "  }\n"
              + "}\n";
      Path file = tempDir.resolve("impersonated_adc.json");
      Files.write(file, json.getBytes(StandardCharsets.UTF_8));
      return file;
    }

    Path writeUserAdcJson(String universeDomain) throws IOException {
      String json =
          "{\n"
              + "  \"type\": \"authorized_user\",\n"
              + "  \"client_id\": \"test-client-id\",\n"
              + "  \"client_secret\": \"test-client-secret\",\n"
              + "  \"refresh_token\": \"test-refresh-token\",\n"
              + "  \"universe_domain\": \""
              + universeDomain
              + "\",\n"
              + "  \"token_uri\": \"http://"
              + hostAndPort()
              + "/token\"\n"
              + "}\n";
      Path file = tempDir.resolve("user_adc.json");
      Files.write(file, json.getBytes(StandardCharsets.UTF_8));
      return file;
    }

    @Override
    public void close() throws IOException {
      httpServer.stop(0);
      executor.shutdownNow();
      dummyS2aSocket.close();
      try (Stream<Path> walk = Files.walk(tempDir)) {
        walk.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
      }
    }

    private static void respondWithFlavorCheck(
        HttpExchange exchange, int code, String contentType, String body) throws IOException {
      if (!"Google".equals(exchange.getRequestHeaders().getFirst("Metadata-Flavor"))) {
        respond(exchange, 403, "text/plain", "Forbidden");
        return;
      }
      exchange.getResponseHeaders().set("Metadata-Flavor", "Google");
      respond(exchange, code, contentType, body);
    }

    private static void respond(HttpExchange exchange, int code, String contentType, String body)
        throws IOException {
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", contentType);
      exchange.sendResponseHeaders(code, bytes.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(bytes);
      }
    }
  }

  /** Child JVM entry point exercising real connector and GAX initialization under isolated env. */
  public static final class ChildProbe {

    private ChildProbe() {}

    public static void main(String[] args) throws Exception {
      String mode = args[0];
      switch (mode) {
        case "ADMIN_CUSTOM_CONFIG":
          runAdminProbe(
              CUSTOM_UNIVERSE,
              new ConnectorConfig.Builder().withUniverseDomain(CUSTOM_UNIVERSE).build());
          break;
        case "ADMIN_CUSTOM_ENV":
          runAdminProbe(CUSTOM_UNIVERSE, new ConnectorConfig.Builder().build());
          break;
        case "ADMIN_CUSTOM_NO_S2A":
          runAdminProbe(
              CUSTOM_UNIVERSE,
              new ConnectorConfig.Builder().withUniverseDomain(CUSTOM_UNIVERSE).build());
          break;
        case "ADMIN_DEFAULT_S2A":
          runAdminProbe(
              DEFAULT_UNIVERSE,
              new ConnectorConfig.Builder().withUniverseDomain(DEFAULT_UNIVERSE).build());
          break;
        case "MONITORING_CUSTOM_ENV":
          runMonitoringProbe();
          break;
        case "ADC_CHECK_FACTORY_AND_EXPORTER":
          runAdcFactoryAndExporterProbe();
          break;
        default:
          throw new IllegalArgumentException("Unknown probe mode: " + mode);
      }
    }

    private static void runAdminProbe(String credUniverse, ConnectorConfig config)
        throws Exception {
      GoogleCredentials credentials =
          GoogleCredentials.newBuilder()
              .setAccessToken(
                  new AccessToken("test-token", Date.from(Instant.now().plusSeconds(3600))))
              .setUniverseDomain(credUniverse)
              .build();
      try (AlloyDBAdminClient client =
          AlloyDBAdminClientFactory.create(
              FixedCredentialsProvider.create(credentials), config, "alloydb-jdbc-test/1.0")) {
        StubSettings<?> stubSettings = client.getSettings().getStubSettings();
        boolean useS2A = extractUseS2A(stubSettings);
        String authority = extractStubChannelAuthority(client.getStub());
        client.shutdownNow();
        System.out.println("OUTCOME=CHANNEL_CREATED");
        System.out.println("UNIVERSE_DOMAIN=" + client.getSettings().getUniverseDomain());
        System.out.println("USE_S2A=" + useS2A);
        System.out.println("AUTHORITY=" + authority);
      } catch (IllegalArgumentException ex) {
        System.out.println("OUTCOME=ILLEGAL_ARGUMENT");
        System.out.println("MESSAGE=" + ex.getMessage());
      }
    }

    private static void runMonitoringProbe() throws Exception {
      MetricExporter exporter = null;
      try {
        exporter = CloudMonitoringMetricRecorder.newExporter("example-project");
        System.out.println("OUTCOME=EXPORTER_CREATED");
      } catch (IllegalArgumentException ex) {
        System.out.println("OUTCOME=ILLEGAL_ARGUMENT");
        System.out.println("MESSAGE=" + ex.getMessage());
      } finally {
        if (exporter != null) {
          exporter.shutdown().join(5, TimeUnit.SECONDS);
        }
      }
    }

    private static void runAdcFactoryAndExporterProbe() {
      try {
        new DefaultCredentialFactory().getCredentials();
        System.out.println("FACTORY_OUTCOME=LOADED");
      } catch (Throwable t) {
        System.out.println("FACTORY_OUTCOME=BLOCKED");
        System.out.println("FACTORY_ERROR=" + flattenMessages(t));
      }

      MetricExporter exporter = null;
      try {
        exporter = CloudMonitoringMetricRecorder.newExporter("example-project");
        System.out.println("EXPORTER_OUTCOME=CREATED");
      } catch (Throwable t) {
        System.out.println("EXPORTER_OUTCOME=BLOCKED");
        System.out.println("EXPORTER_ERROR=" + flattenMessages(t));
      } finally {
        if (exporter != null) {
          exporter.shutdown().join(5, TimeUnit.SECONDS);
        }
      }
    }

    private static boolean extractUseS2A(StubSettings<?> stubSettings) throws Exception {
      Field ecField = StubSettings.class.getDeclaredField("endpointContext");
      ecField.setAccessible(true);
      EndpointContext ec = (EndpointContext) ecField.get(stubSettings);
      Method useS2AMethod = EndpointContext.class.getDeclaredMethod("useS2A");
      useS2AMethod.setAccessible(true);
      return (Boolean) useS2AMethod.invoke(ec);
    }

    private static String extractStubChannelAuthority(Object grpcStub) throws Exception {
      Field bgField = grpcStub.getClass().getDeclaredField("backgroundResources");
      bgField.setAccessible(true);
      BackgroundResourceAggregation agg = (BackgroundResourceAggregation) bgField.get(grpcStub);
      Field resField = BackgroundResourceAggregation.class.getDeclaredField("resources");
      resField.setAccessible(true);
      List<?> resources = (List<?>) resField.get(agg);
      for (Object resource : resources) {
        if (resource instanceof GrpcTransportChannel) {
          return ((GrpcTransportChannel) resource).getChannel().authority();
        }
      }
      throw new IllegalStateException("No GrpcTransportChannel found on stub");
    }

    private static String flattenMessages(Throwable t) {
      StringBuilder sb = new StringBuilder();
      Throwable cur = t;
      while (cur != null) {
        if (cur.getMessage() != null) {
          if (sb.length() > 0) {
            sb.append(" | ");
          }
          sb.append(cur.getMessage().replace('\n', ' ').replace('\r', ' '));
        }
        cur = cur.getCause();
      }
      return sb.toString();
    }
  }
}
