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

/** Records to two recorders, for when both built-in and application metrics are on. */
class FanOutMetricRecorder implements MetricRecorder {

  private final MetricRecorder first;
  private final MetricRecorder second;

  FanOutMetricRecorder(MetricRecorder first, MetricRecorder second) {
    this.first = first;
    this.second = second;
  }

  @Override
  public boolean isEnabled() {
    return true;
  }

  @Override
  public void shutdown() {
    try {
      first.shutdown();
    } finally {
      second.shutdown();
    }
  }

  @Override
  public void recordDialCount(TelemetryAttributes attrs) {
    first.recordDialCount(attrs);
    second.recordDialCount(attrs);
  }

  @Override
  public void recordDialLatency(double latencyMs) {
    first.recordDialLatency(latencyMs);
    second.recordDialLatency(latencyMs);
  }

  @Override
  public void recordOpenConnection(TelemetryAttributes attrs) {
    first.recordOpenConnection(attrs);
    second.recordOpenConnection(attrs);
  }

  @Override
  public void recordClosedConnection(TelemetryAttributes attrs) {
    first.recordClosedConnection(attrs);
    second.recordClosedConnection(attrs);
  }

  @Override
  public void recordBytesRx(long count) {
    first.recordBytesRx(count);
    second.recordBytesRx(count);
  }

  @Override
  public void recordBytesTx(long count) {
    first.recordBytesTx(count);
    second.recordBytesTx(count);
  }

  @Override
  public void recordRefreshCount(TelemetryAttributes attrs) {
    first.recordRefreshCount(attrs);
    second.recordRefreshCount(attrs);
  }
}
