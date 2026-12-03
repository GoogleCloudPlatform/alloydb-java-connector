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

import com.google.cloud.alloydb.v1alpha.InstanceName;
import io.opentelemetry.api.metrics.MeterProvider;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class MetricRecorderFactoryTest {

  private static final InstanceName INSTANCE_NAME =
      InstanceName.parse("projects/project/locations/region/clusters/cluster/instances/instance");

  @Test
  public void testDisabledReturnsNullRecorderWithoutBuildingAnExporter() {
    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            false,
            () -> {
              throw new AssertionError("the exporter must not be built when metrics are disabled");
            },
            null,
            INSTANCE_NAME,
            "uid");

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
    assertThat(recorder.isEnabled()).isFalse();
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
            null,
            INSTANCE_NAME,
            "uid");

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
    assertThat(recorder.isEnabled()).isFalse();
  }

  @Test
  public void testNothingConfiguredReturnsNullRecorderWithoutBuildingAnExporter() {
    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            false,
            () -> {
              throw new AssertionError("the exporter must not be built when metrics are disabled");
            },
            null,
            INSTANCE_NAME,
            "uid");

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
    assertThat(recorder.isEnabled()).isFalse();
  }

  @Test
  public void testClientOnlyIsAlwaysIsolated() {
    ClientMetricRecorder client = new ClientMetricRecorder(MeterProvider.noop());

    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            false,
            () -> {
              throw new AssertionError("the exporter must not be built when metrics are disabled");
            },
            client,
            INSTANCE_NAME,
            "uid");

    assertThat(recorder).isInstanceOf(CompositeMetricRecorder.class);
    assertThat(((CompositeMetricRecorder) recorder).getDelegates()).hasSize(1);
    assertThat(recorder.isEnabled()).isTrue();
  }

  @Test
  public void testBuiltInFailureStillLeavesClientPath() {
    ClientMetricRecorder client = new ClientMetricRecorder(MeterProvider.noop());

    MetricRecorder recorder =
        MetricRecorderFactory.newMetricRecorder(
            true,
            () -> {
              throw new IOException("no credentials");
            },
            client,
            INSTANCE_NAME,
            "uid");

    assertThat(recorder).isInstanceOf(CompositeMetricRecorder.class);
    assertThat(((CompositeMetricRecorder) recorder).getDelegates()).hasSize(1);
    assertThat(recorder.isEnabled()).isTrue();
  }

  @Test
  public void testCombineEmptyReturnsNullRecorder() {
    MetricRecorder recorder = MetricRecorderFactory.combine(Collections.emptyList(), true);

    assertThat(recorder).isInstanceOf(NullMetricRecorder.class);
  }

  @Test
  public void testCombineSingleReturnsDelegateWhenNotIsolated() {
    MetricRecorder only = new RecordingMetricRecorder();

    MetricRecorder recorder = MetricRecorderFactory.combine(Collections.singletonList(only), false);

    assertThat(recorder).isSameInstanceAs(only);
  }

  @Test
  public void testCombineManyReturnsComposite() {
    MetricRecorder recorder =
        MetricRecorderFactory.combine(
            Arrays.asList(new RecordingMetricRecorder(), new RecordingMetricRecorder()), false);

    assertThat(recorder).isInstanceOf(CompositeMetricRecorder.class);
    assertThat(((CompositeMetricRecorder) recorder).getDelegates()).hasSize(2);
  }

  @Test
  public void testNoMeterProviderReturnsNoClientRecorder() {
    assertThat(MetricRecorderFactory.newClientMetricRecorder(null)).isNull();
  }

  @Test
  public void testBrokenMeterProviderReturnsNoClientRecorder() {
    MeterProvider broken =
        name -> {
          throw new IllegalStateException("broken provider");
        };

    assertThat(MetricRecorderFactory.newClientMetricRecorder(broken)).isNull();
  }
}
