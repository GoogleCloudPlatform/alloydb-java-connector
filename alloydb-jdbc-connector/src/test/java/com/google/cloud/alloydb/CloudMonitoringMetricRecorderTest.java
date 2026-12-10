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

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.monitoring.v3.MetricServiceSettings;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.metrics.Aggregation;
import io.opentelemetry.sdk.metrics.InstrumentType;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.data.AggregationTemporality;
import io.opentelemetry.sdk.metrics.data.MetricData;
import io.opentelemetry.sdk.metrics.export.MetricExporter;
import io.opentelemetry.sdk.metrics.export.PeriodicMetricReader;
import io.opentelemetry.sdk.resources.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

public class CloudMonitoringMetricRecorderTest {

  /**
   * One exporter is shared by every instance in a project, but each instance registers its own
   * PeriodicMetricReader and a reader shuts down its exporter when it stops. This pins the wrapper
   * that stops one instance shutting down from tearing down everyone else's metrics.
   */
  @Test
  public void testNonClosingExporterDoesNotShutDownTheSharedExporter() {
    CountingExporter delegate = new CountingExporter();

    MetricExporter view = new CloudMonitoringMetricRecorder.NonClosingExporter(delegate);
    view.export(Collections.emptyList());
    view.flush();

    assertThat(view.shutdown().isSuccess()).isTrue();
    view.close();

    assertThat(delegate.exports.get()).isEqualTo(1);
    assertThat(delegate.flushes.get()).isEqualTo(1);
    assertThat(delegate.shutdowns.get()).isEqualTo(0);
  }

  /**
   * The temporality and aggregation a reader uses come from its exporter, so the wrapper has to
   * pass them through. Swallowing them would silently change how metrics are aggregated.
   */
  @Test
  public void testNonClosingExporterDelegatesAggregationSelectors() {
    CountingExporter delegate = new CountingExporter();

    MetricExporter view = new CloudMonitoringMetricRecorder.NonClosingExporter(delegate);

    assertThat(view.getAggregationTemporality(InstrumentType.COUNTER))
        .isEqualTo(delegate.getAggregationTemporality(InstrumentType.COUNTER));
    assertThat(view.getDefaultAggregation(InstrumentType.HISTOGRAM))
        .isEqualTo(delegate.getDefaultAggregation(InstrumentType.HISTOGRAM));
  }

  /**
   * The SDK records its own otel.sdk.* metrics into every meter provider with a periodic reader.
   * Cloud Monitoring rejects them under the connector's prefix, failing the whole export, so they
   * must never reach the exporter.
   */
  @Test
  public void testMeterProviderDropsSdkSelfTelemetry() {
    CountingExporter exporter = new CountingExporter();
    PeriodicMetricReader reader = PeriodicMetricReader.builder(exporter).build();
    SdkMeterProvider meterProvider =
        CloudMonitoringMetricRecorder.newMeterProvider(Resource.empty(), reader);
    try {
      meterProvider
          .get(CloudMonitoringMetricRecorder.METER_NAME)
          .counterBuilder(CloudMonitoringMetricRecorder.DIAL_COUNT)
          .build()
          .add(1);

      // The SDK records a collection's duration after that collection, so it would first show up
      // in the second export.
      meterProvider.forceFlush().join(10, TimeUnit.SECONDS);
      meterProvider.forceFlush().join(10, TimeUnit.SECONDS);
    } finally {
      meterProvider.shutdown().join(10, TimeUnit.SECONDS);
    }

    assertThat(exporter.names).contains(CloudMonitoringMetricRecorder.DIAL_COUNT);
    assertThat(exporter.names.stream().filter(name -> name.startsWith("otel.")).toArray())
        .isEmpty();
  }

  @Test
  public void testMetricServiceSettingsUseTheConnectorCredentials() throws Exception {
    GoogleCredentials credentials =
        GoogleCredentials.create(AccessToken.newBuilder().setTokenValue("token").build());
    FixedCredentialsProvider credentialsProvider = FixedCredentialsProvider.create(credentials);

    MetricServiceSettings settings =
        CloudMonitoringMetricRecorder.newMetricServiceSettings(
            credentialsProvider, "quota-project");

    // Never fall back to Application Default Credentials.
    assertThat(settings.getCredentialsProvider()).isSameInstanceAs(credentialsProvider);
    assertThat(settings.getCredentialsProvider().getCredentials()).isSameInstanceAs(credentials);
    assertThat(settings.getQuotaProjectId()).isEqualTo("quota-project");
    // Pinned to the default universe, whatever GOOGLE_CLOUD_UNIVERSE_DOMAIN says.
    assertThat(settings.getUniverseDomain()).isEqualTo("googleapis.com");
    assertThat(settings.getEndpoint()).isEqualTo("monitoring.googleapis.com:443");
  }

  @Test
  public void testMetricServiceSettingsWithoutQuotaProject() throws Exception {
    FixedCredentialsProvider credentialsProvider =
        FixedCredentialsProvider.create(
            GoogleCredentials.create(AccessToken.newBuilder().setTokenValue("token").build()));

    MetricServiceSettings settings =
        CloudMonitoringMetricRecorder.newMetricServiceSettings(credentialsProvider, null);

    assertThat(settings.getCredentialsProvider()).isSameInstanceAs(credentialsProvider);
    assertThat(settings.getQuotaProjectId()).isNull();
    assertThat(settings.getUniverseDomain()).isEqualTo("googleapis.com");
  }

  private static final class CountingExporter implements MetricExporter {

    final Set<String> names = ConcurrentHashMap.newKeySet();
    final AtomicInteger exports = new AtomicInteger();
    final AtomicInteger flushes = new AtomicInteger();
    final AtomicInteger shutdowns = new AtomicInteger();

    @Override
    public AggregationTemporality getAggregationTemporality(InstrumentType instrumentType) {
      return AggregationTemporality.CUMULATIVE;
    }

    @Override
    public Aggregation getDefaultAggregation(InstrumentType instrumentType) {
      return Aggregation.explicitBucketHistogram();
    }

    @Override
    public CompletableResultCode export(Collection<MetricData> metrics) {
      exports.incrementAndGet();
      metrics.forEach(m -> names.add(m.getName()));
      return CompletableResultCode.ofSuccess();
    }

    @Override
    public CompletableResultCode flush() {
      flushes.incrementAndGet();
      return CompletableResultCode.ofSuccess();
    }

    @Override
    public CompletableResultCode shutdown() {
      shutdowns.incrementAndGet();
      return CompletableResultCode.ofSuccess();
    }
  }
}
