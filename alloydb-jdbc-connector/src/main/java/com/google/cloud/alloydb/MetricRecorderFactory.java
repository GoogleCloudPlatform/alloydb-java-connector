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

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.sdk.metrics.export.MetricExporter;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Factory for creating MetricRecorder instances. */
class MetricRecorderFactory {

  private static final Logger logger = LoggerFactory.getLogger(MetricRecorderFactory.class);

  static final String APPLICATION_METER_NAME = "com.google.cloud.alloydb";
  static final String APPLICATION_METRIC_PREFIX = "alloydb.connector.";

  // Namespaced so they cannot collide with the application's own attributes.
  static final AttributeKey<String> PROJECT_ID_KEY = AttributeKey.stringKey("alloydb.project_id");
  static final AttributeKey<String> LOCATION_KEY = AttributeKey.stringKey("alloydb.location");
  static final AttributeKey<String> CLUSTER_ID_KEY = AttributeKey.stringKey("alloydb.cluster_id");
  static final AttributeKey<String> INSTANCE_ID_KEY = AttributeKey.stringKey("alloydb.instance_id");

  /**
   * Supplies the Cloud Monitoring exporter shared by every instance in a project. It is a supplier
   * rather than a value so that no gRPC channel is built when metrics are disabled.
   */
  interface MetricExporterSupplier {
    MetricExporter get() throws IOException;
  }

  /**
   * Returns the recorder for one instance: the built-in Cloud Monitoring recorder when {@code
   * builtInEnabled}, the application's OpenTelemetry when it has registered one globally, both, or
   * neither.
   */
  static MetricRecorder newMetricRecorder(
      boolean builtInEnabled,
      MetricExporterSupplier exporterSupplier,
      String projectId,
      String location,
      String cluster,
      String instance,
      String clientUid) {
    MetricRecorder builtIn =
        newBuiltInMetricRecorder(
            builtInEnabled, exporterSupplier, projectId, location, cluster, instance, clientUid);
    MetricRecorder application =
        newApplicationMetricRecorder(projectId, location, cluster, instance);
    if (!application.isEnabled()) {
      return builtIn;
    }
    if (!builtIn.isEnabled()) {
      return application;
    }
    return new FanOutMetricRecorder(builtIn, application);
  }

  /**
   * Records to the OpenTelemetry instance the application has registered globally, for example with
   * {@code buildAndRegisterGlobal()} or the OpenTelemetry Java agent. Its provider describes the
   * application, so the instance is identified by attributes on each measurement instead of by the
   * resource. The provider belongs to the application and is never shut down here.
   */
  static MetricRecorder newApplicationMetricRecorder(
      String projectId, String location, String cluster, String instance) {
    try {
      // Never GlobalOpenTelemetry.get(): when nothing is registered yet, it registers a no-op
      // itself, and the application's own registration later would then fail.
      if (!GlobalOpenTelemetry.isSet()) {
        return new NullMetricRecorder();
      }
      Meter meter =
          GlobalOpenTelemetry.getOrNoop()
              .meterBuilder(APPLICATION_METER_NAME)
              .setInstrumentationVersion(Version.VERSION)
              .build();
      return new OtelMetricRecorder(
          meter,
          APPLICATION_METRIC_PREFIX,
          Attributes.of(
              PROJECT_ID_KEY, projectId,
              LOCATION_KEY, location,
              CLUSTER_ID_KEY, cluster,
              INSTANCE_ID_KEY, instance));
    } catch (Throwable t) {
      // As with the built-in recorder, telemetry must never stop a connection. This includes the
      // NoSuchMethodError from an OpenTelemetry API on the classpath too old to have isSet().
      logger.debug("Application metrics are disabled.", t);
      return new NullMetricRecorder();
    }
  }

  private static MetricRecorder newBuiltInMetricRecorder(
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
              + "Connections are unaffected.",
          t.toString());
      logger.debug("Built-in metrics exporter failed to initialize.", t);
      return new NullMetricRecorder();
    }
  }

  private MetricRecorderFactory() {}
}
