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

import static com.google.common.truth.Truth.assertThat;

import java.io.IOException;
import org.junit.Test;

public class MetricRecorderFactoryTest {

  @Test
  public void testDisabledReturnsNullRecorderWithoutBuildingAnExporter() {
    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            false,
            () -> {
              throw new AssertionError("the exporter must not be built when metrics are disabled");
            },
            "project",
            "region",
            "cluster",
            "instance",
            "uid");

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
    assertThat(recorder.isEnabled()).isFalse();
  }

  @Test
  public void testBuiltinTelemetrySupportedInTheDefaultUniverse() {
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported(null, null, null)).isTrue();
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported("", "", "")).isTrue();
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported("googleapis.com", null, null))
        .isTrue();
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported(null, "googleapis.com", null))
        .isTrue();
    assertThat(
            MetricRecorderFactory.isBuiltinTelemetrySupported(
                null, null, "alloydb.googleapis.com:443"))
        .isTrue();
    assertThat(
            MetricRecorderFactory.isBuiltinTelemetrySupported(
                null, null, "https://staging-alloydb.sandbox.googleapis.com/"))
        .isTrue();
  }

  @Test
  public void testBuiltinTelemetryNotSupportedOutsideTheDefaultUniverse() {
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported("test-universe.test", null, null))
        .isFalse();
    // The environment variable applies when no universe domain is configured, as it does for the
    // AlloyDB Admin API client.
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported(null, "test-universe.test", null))
        .isFalse();
    assertThat(
            MetricRecorderFactory.isBuiltinTelemetrySupported(
                "test-universe.test", "googleapis.com", null))
        .isFalse();
    assertThat(
            MetricRecorderFactory.isBuiltinTelemetrySupported(
                "googleapis.com", null, "alloydb.test-universe.test:443"))
        .isFalse();
    assertThat(MetricRecorderFactory.isBuiltinTelemetrySupported(null, null, "localhost:8080"))
        .isFalse();
    assertThat(
            MetricRecorderFactory.isBuiltinTelemetrySupported(
                null, null, "alloydb.notgoogleapis.com:443"))
        .isFalse();
  }

  @Test
  public void testExporterFailureFallsBackToNullRecorder() {
    // Telemetry never blocks a connection, so a failure to build the exporter must be swallowed in
    // favor of a no-op recorder.
    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            true,
            () -> {
              throw new IOException("no credentials");
            },
            "project",
            "region",
            "cluster",
            "instance",
            "uid");

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
    assertThat(recorder.isEnabled()).isFalse();
  }
}
