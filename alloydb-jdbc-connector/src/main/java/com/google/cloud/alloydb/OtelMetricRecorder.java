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

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.LongUpDownCounter;
import io.opentelemetry.api.metrics.Meter;

/**
 * Records the connector's metrics on an OpenTelemetry {@link Meter}. Both the built-in Cloud
 * Monitoring pipeline and an application's own OpenTelemetry setup record through this class; they
 * differ only in where the meter comes from, the prefix on the metric names, and the attributes
 * every measurement carries.
 */
class OtelMetricRecorder implements MetricRecorder {

  // Metric names.
  static final String DIAL_COUNT = "dial_count";
  static final String DIAL_LATENCY = "dial_latencies";
  static final String OPEN_CONNECTIONS = "open_connections";
  static final String BYTES_SENT = "bytes_sent_count";
  static final String BYTES_RECEIVED = "bytes_received_count";
  static final String REFRESH_COUNT = "refresh_count";

  static final String CONNECTOR_TYPE = "java";

  // AttributeKey.stringKey() allocates a fresh key on every call, so hoist the keys used on the
  // recording paths to constants rather than rebuilding them per recording.
  private static final AttributeKey<String> CONNECTOR_TYPE_KEY =
      AttributeKey.stringKey(TelemetryAttributes.CONNECTOR_TYPE);
  private static final AttributeKey<String> AUTH_TYPE_KEY =
      AttributeKey.stringKey(TelemetryAttributes.AUTH_TYPE);
  private static final AttributeKey<Boolean> IS_CACHE_HIT_KEY =
      AttributeKey.booleanKey(TelemetryAttributes.IS_CACHE_HIT);
  private static final AttributeKey<String> STATUS_KEY =
      AttributeKey.stringKey(TelemetryAttributes.STATUS);
  private static final AttributeKey<String> REFRESH_TYPE_KEY =
      AttributeKey.stringKey(TelemetryAttributes.REFRESH_TYPE);

  // dial_latencies and the byte counters carry only the common attributes, which never vary, so
  // the attribute set is built once here instead of on every recording.
  private final Attributes common;
  private final LongCounter dialCount;
  private final DoubleHistogram dialLatency;
  private final LongUpDownCounter openConnections;
  private final LongCounter bytesTx;
  private final LongCounter bytesRx;
  private final LongCounter refreshCount;

  /**
   * @param meter the meter to create the instruments on
   * @param namePrefix prepended to every metric name
   * @param attributes carried by every measurement, alongside connector_type
   */
  OtelMetricRecorder(Meter meter, String namePrefix, Attributes attributes) {
    this.common = attributes.toBuilder().put(CONNECTOR_TYPE_KEY, CONNECTOR_TYPE).build();
    this.dialCount = meter.counterBuilder(namePrefix + DIAL_COUNT).build();
    this.dialLatency = meter.histogramBuilder(namePrefix + DIAL_LATENCY).build();
    this.openConnections = meter.upDownCounterBuilder(namePrefix + OPEN_CONNECTIONS).build();
    this.bytesTx = meter.counterBuilder(namePrefix + BYTES_SENT).build();
    this.bytesRx = meter.counterBuilder(namePrefix + BYTES_RECEIVED).build();
    this.refreshCount = meter.counterBuilder(namePrefix + REFRESH_COUNT).build();
  }

  @Override
  public boolean isEnabled() {
    return true;
  }

  /** Does nothing: the meter's provider belongs to whoever supplied the meter. */
  @Override
  public void shutdown() {}

  private Attributes dialAttributes(TelemetryAttributes attrs) {
    return common.toBuilder()
        .put(AUTH_TYPE_KEY, TelemetryAttributes.authTypeValue(attrs.isIamAuthn()))
        .put(IS_CACHE_HIT_KEY, attrs.isCacheHit())
        .put(STATUS_KEY, attrs.getDialStatus())
        .build();
  }

  private Attributes connectionAttributes(TelemetryAttributes attrs) {
    return common.toBuilder()
        .put(AUTH_TYPE_KEY, TelemetryAttributes.authTypeValue(attrs.isIamAuthn()))
        .build();
  }

  @Override
  public void recordDialCount(TelemetryAttributes attrs) {
    dialCount.add(1, dialAttributes(attrs));
  }

  @Override
  public void recordDialLatency(double latencyMs) {
    dialLatency.record(latencyMs, common);
  }

  @Override
  public void recordOpenConnection(TelemetryAttributes attrs) {
    openConnections.add(1, connectionAttributes(attrs));
  }

  @Override
  public void recordClosedConnection(TelemetryAttributes attrs) {
    openConnections.add(-1, connectionAttributes(attrs));
  }

  @Override
  public void recordBytesRx(long count) {
    bytesRx.add(count, common);
  }

  @Override
  public void recordBytesTx(long count) {
    bytesTx.add(count, common);
  }

  @Override
  public void recordRefreshCount(TelemetryAttributes attrs) {
    refreshCount.add(
        1,
        common.toBuilder()
            .put(STATUS_KEY, attrs.getRefreshStatus())
            .put(REFRESH_TYPE_KEY, attrs.getRefreshType())
            .build());
  }
}
