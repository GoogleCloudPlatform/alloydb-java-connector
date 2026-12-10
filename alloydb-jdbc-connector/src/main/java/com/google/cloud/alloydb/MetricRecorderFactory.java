/*
 * Copyright 2026 Google LLC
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

import io.opentelemetry.sdk.metrics.export.MetricExporter;
import java.io.IOException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Factory for creating MetricRecorder instances. */
class MetricRecorderFactory {

  private static final Logger logger = LoggerFactory.getLogger(MetricRecorderFactory.class);

  /** The environment variable the Google Cloud client libraries read the universe domain from. */
  static final String UNIVERSE_DOMAIN_ENV = "GOOGLE_CLOUD_UNIVERSE_DOMAIN";

  /**
   * Supplies the Cloud Monitoring exporter shared by every instance in a project. It is a supplier
   * rather than a value so that no gRPC channel is built when metrics are disabled.
   */
  interface MetricExporterSupplier {
    MetricExporter get() throws IOException;
  }

  static MetricRecorder newMetricRecorder(
      boolean enabled,
      MetricExporterSupplier exporterSupplier,
      String projectId,
      String location,
      String cluster,
      String instance,
      String clientUid) {
    if (!enabled) {
      logger.debug("Disabling built-in metrics");
      return new NullMetricRecorder();
    }
    try {
      return new CloudMonitoringMetricRecorder(
          exporterSupplier.get(), projectId, location, cluster, instance, clientUid);
    } catch (Throwable t) {
      // Telemetry must never stop a connection from being established. Catch Throwable rather than
      // Exception so that a missing OpenTelemetry class (NoClassDefFoundError on a minimized or
      // shaded classpath) degrades to no metrics instead of failing the dial.
      // Log the summary at warn and keep the stack trace for debug: this is expected whenever the
      // caller's credentials lack monitoring.timeSeries.create, and it is not worth a stack trace
      // in every such application's logs.
      logger.warn(
          "Built-in metrics are disabled: the Cloud Monitoring exporter failed to initialize ({}). "
              + "Connections are unaffected. Set {}=false to disable built-in metrics explicitly.",
          t.toString(),
          ConnectionConfig.ALLOYDB_ENABLE_BUILTIN_TELEMETRY);
      logger.debug("Built-in metrics exporter failed to initialize.", t);
      return new NullMetricRecorder();
    }
  }

  /**
   * Reports whether built-in metrics may be exported for a connector with {@code config}. Built-in
   * metrics are only supported in the default universe (googleapis.com), as in the Go and Python
   * connectors: the Cloud Monitoring exporter always targets monitoring.googleapis.com, so a
   * connector configured for another universe must never send it credentials or metadata.
   */
  static boolean isBuiltinTelemetrySupported(ConnectorConfig config) {
    return isBuiltinTelemetrySupported(
        config.getUniverseDomain(),
        System.getenv(UNIVERSE_DOMAIN_ENV),
        config.getAdminServiceEndpoint());
  }

  /**
   * Resolves the universe the way the AlloyDB Admin API client does: the configured universe
   * domain, else the GOOGLE_CLOUD_UNIVERSE_DOMAIN environment variable, else googleapis.com. A
   * custom admin API endpoint outside googleapis.com also disables metrics, since it indicates that
   * the connector does not target the default universe. Visible for testing.
   */
  static boolean isBuiltinTelemetrySupported(
      String universeDomain, String envUniverseDomain, String adminServiceEndpoint) {
    String universe = universeDomain;
    if (isNullOrEmpty(universe)) {
      universe = envUniverseDomain;
    }
    if (!isNullOrEmpty(universe)
        && !CloudMonitoringMetricRecorder.DEFAULT_UNIVERSE_DOMAIN.equals(universe)) {
      return false;
    }
    return isNullOrEmpty(adminServiceEndpoint) || isDefaultUniverseEndpoint(adminServiceEndpoint);
  }

  /**
   * Reports whether {@code endpoint}, given as host[:port] or as a URL, is googleapis.com or one of
   * its subdomains.
   */
  private static boolean isDefaultUniverseEndpoint(String endpoint) {
    String host = endpoint.trim().toLowerCase(Locale.ROOT);
    int scheme = host.indexOf("://");
    if (scheme >= 0) {
      host = host.substring(scheme + 3);
    }
    int path = host.indexOf('/');
    if (path >= 0) {
      host = host.substring(0, path);
    }
    int port = host.lastIndexOf(':');
    if (port >= 0) {
      host = host.substring(0, port);
    }
    String domain = CloudMonitoringMetricRecorder.DEFAULT_UNIVERSE_DOMAIN;
    return host.equals(domain) || host.endsWith("." + domain);
  }

  private static boolean isNullOrEmpty(String s) {
    return s == null || s.isEmpty();
  }

  private MetricRecorderFactory() {}
}
