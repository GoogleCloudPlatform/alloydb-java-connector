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
import java.lang.ref.WeakReference;
import java.net.Socket;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class DnsWatcherTest {

  private static final String DOMAIN = "ep.global.alloydb-psa.goog";
  private static final InstanceName INSTANCE_1 =
      InstanceName.parse(
          "projects/test-project/locations/us-central1/clusters/c1/instances/primary1");
  private static final InstanceName INSTANCE_2 =
      InstanceName.parse("projects/test-project/locations/us-east1/clusters/c2/instances/primary2");

  private ScheduledExecutorService executor;

  @Before
  public void setUp() {
    executor = Executors.newScheduledThreadPool(2);
  }

  @After
  public void tearDown() {
    if (executor != null) {
      executor.shutdownNow();
    }
  }

  @Test
  public void check_skipsLookupWhenNoConnectionsTracked() {
    AtomicInteger lookups = new AtomicInteger();
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              lookups.incrementAndGet();
              return INSTANCE_1;
            },
            executor,
            Duration.ofSeconds(30),
            Runnable::run);
    try {
      watcher.check();
      assertThat(lookups.get()).isEqualTo(0);
    } finally {
      watcher.stop();
    }
  }

  @Test
  public void check_dropsClosedSockets() {
    DnsWatcher watcher =
        new DnsWatcher(DOMAIN, name -> INSTANCE_1, executor, Duration.ofSeconds(30), Runnable::run);
    TrackingFakeSocket rawClosed = new TrackingFakeSocket(null);
    TrackingFakeSocket rawOpen = new TrackingFakeSocket(null);
    watcher.track(rawClosed, INSTANCE_1);
    watcher.track(rawOpen, INSTANCE_1);
    try {
      assertThat(watcher.size()).isEqualTo(2);
      rawClosed.close();
      watcher.check();
      assertThat(watcher.size()).isEqualTo(1);
      assertThat(rawOpen.isClosed()).isFalse();
    } finally {
      rawOpen.close();
      watcher.stop();
    }
  }

  @Test
  public void check_skipsLookupWhenAllTrackedSocketsClosed() {
    AtomicInteger lookups = new AtomicInteger();
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              lookups.incrementAndGet();
              return INSTANCE_1;
            },
            executor,
            Duration.ofSeconds(30),
            Runnable::run);
    TrackingFakeSocket raw1 = new TrackingFakeSocket(null);
    TrackingFakeSocket raw2 = new TrackingFakeSocket(null);
    watcher.track(raw1, INSTANCE_1);
    watcher.track(raw2, INSTANCE_1);
    try {
      raw1.close();
      raw2.close();
      watcher.check();
      assertThat(lookups.get()).isEqualTo(0);
      assertThat(watcher.size()).isEqualTo(0);
    } finally {
      watcher.stop();
    }
  }

  /**
   * The watcher must not keep alive a socket that the application dropped without closing it. The
   * connector's telemetry reports such a connection as closed only after it is garbage collected.
   */
  @Test
  public void check_skipsLookupWhenTrackedSocketWasGarbageCollected() throws InterruptedException {
    AtomicInteger lookups = new AtomicInteger();
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              lookups.incrementAndGet();
              return INSTANCE_1;
            },
            executor,
            Duration.ofSeconds(30),
            Runnable::run);
    try {
      WeakReference<Socket> abandoned = trackAbandonedSocket(watcher);

      // The JVM is under no obligation to collect anything on demand, so keep asking.
      long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
      while (abandoned.get() != null && System.nanoTime() < deadlineNanos) {
        System.gc();
        Thread.sleep(20);
      }
      assertThat(abandoned.get()).isNull();

      // A collected socket is not an open connection, so there is nothing to look up.
      watcher.check();
      assertThat(lookups.get()).isEqualTo(0);
    } finally {
      watcher.stop();
    }
  }

  /** Tracks an open socket that nothing else references after this method returns. */
  private static WeakReference<Socket> trackAbandonedSocket(DnsWatcher watcher) {
    Socket socket = new TrackingFakeSocket(null);
    watcher.track(socket, INSTANCE_1);
    return new WeakReference<>(socket);
  }

  @Test
  public void check_keepsConnectionsWhenInstanceMatches() {
    DnsWatcher watcher =
        new DnsWatcher(DOMAIN, name -> INSTANCE_1, executor, Duration.ofSeconds(30), Runnable::run);
    TrackingFakeSocket raw1 = new TrackingFakeSocket(null);
    TrackingFakeSocket raw2 = new TrackingFakeSocket(null);
    watcher.track(raw1, INSTANCE_1);
    watcher.track(raw2, INSTANCE_1);
    try {
      watcher.check();
      assertThat(raw1.isClosed()).isFalse();
      assertThat(raw2.isClosed()).isFalse();
      assertThat(watcher.size()).isEqualTo(2);
    } finally {
      raw1.close();
      raw2.close();
      watcher.stop();
    }
  }

  @Test
  public void check_closesOnlyStaleConnectionsOnSwitchover() throws InterruptedException {
    AtomicReference<InstanceName> currentTarget = new AtomicReference<>(INSTANCE_1);
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN, name -> currentTarget.get(), executor, Duration.ofSeconds(30), Runnable::run);

    CountDownLatch closedLatch = new CountDownLatch(2);
    TrackingFakeSocket rawOld1 = new TrackingFakeSocket(closedLatch);
    TrackingFakeSocket rawOld2 = new TrackingFakeSocket(closedLatch);
    TrackingFakeSocket rawNew = new TrackingFakeSocket(null);

    watcher.track(rawOld1, INSTANCE_1);
    watcher.track(rawOld2, INSTANCE_1);
    watcher.track(rawNew, INSTANCE_2);
    try {
      currentTarget.set(INSTANCE_2);
      watcher.check();

      assertThat(closedLatch.await(5, TimeUnit.SECONDS)).isTrue();
      assertThat(rawOld1.isClosed()).isTrue();
      assertThat(rawOld2.isClosed()).isTrue();
      assertThat(rawNew.isClosed()).isFalse();
      assertThat(watcher.size()).isEqualTo(1);
    } finally {
      rawNew.close();
      watcher.stop();
    }
  }

  @Test
  public void check_keepsConnectionsOnLookupFailure() {
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              throw new UnknownHostException("transient failure");
            },
            executor,
            Duration.ofSeconds(30),
            Runnable::run);
    TrackingFakeSocket raw = new TrackingFakeSocket(null);
    watcher.track(raw, INSTANCE_1);
    try {
      watcher.check();
      assertThat(raw.isClosed()).isFalse();
      assertThat(watcher.size()).isEqualTo(1);
    } finally {
      raw.close();
      watcher.stop();
    }
  }

  @Test
  public void stop_doesNotCloseTrackedSocketsAndSkipsLaterChecks() {
    AtomicInteger lookups = new AtomicInteger();
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              lookups.incrementAndGet();
              return INSTANCE_2;
            },
            executor,
            Duration.ofSeconds(30),
            Runnable::run);
    TrackingFakeSocket raw = new TrackingFakeSocket(null);
    watcher.track(raw, INSTANCE_1);
    try {
      watcher.stop();
      assertThat(raw.isClosed()).isFalse();
      watcher.check();
      assertThat(raw.isClosed()).isFalse();
      assertThat(lookups.get()).isEqualTo(0);
    } finally {
      raw.close();
    }
  }

  @Test
  public void periodicSchedule_recoversFromErrorAndClosesAfterSwitchover()
      throws InterruptedException {
    AtomicInteger calls = new AtomicInteger();
    AtomicReference<InstanceName> currentTarget = new AtomicReference<>(INSTANCE_1);
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("first check transient error");
              }
              return currentTarget.get();
            },
            executor,
            Duration.ofMillis(20),
            Runnable::run);

    CountDownLatch closedLatch = new CountDownLatch(1);
    TrackingFakeSocket raw = new TrackingFakeSocket(closedLatch);
    watcher.track(raw, INSTANCE_1);
    try {
      currentTarget.set(INSTANCE_2);
      assertThat(closedLatch.await(5, TimeUnit.SECONDS)).isTrue();
      assertThat(raw.isClosed()).isTrue();
      assertThat(watcher.size()).isEqualTo(0);
    } finally {
      raw.close();
      watcher.stop();
    }
  }

  @Test
  public void check_usesCloseExecutorAndFallsBackInlineWhenRejected() {
    AtomicInteger executorSubmissions = new AtomicInteger();
    AtomicReference<InstanceName> target = new AtomicReference<>(INSTANCE_1);
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> target.get(),
            executor,
            Duration.ofSeconds(30),
            task -> {
              executorSubmissions.incrementAndGet();
              task.run();
            });
    TrackingFakeSocket raw = new TrackingFakeSocket(null);
    watcher.track(raw, INSTANCE_1);
    try {
      target.set(INSTANCE_2);
      watcher.check();
      assertThat(executorSubmissions.get()).isEqualTo(1);
      assertThat(raw.isClosed()).isTrue();
      assertThat(watcher.size()).isEqualTo(0);
    } finally {
      watcher.stop();
    }

    AtomicInteger rejectedCalls = new AtomicInteger();
    AtomicReference<InstanceName> rejectingTarget = new AtomicReference<>(INSTANCE_1);
    DnsWatcher rejectingWatcher =
        new DnsWatcher(
            DOMAIN,
            name -> rejectingTarget.get(),
            executor,
            Duration.ofSeconds(30),
            task -> {
              rejectedCalls.incrementAndGet();
              throw new RejectedExecutionException("executor shut down");
            });
    TrackingFakeSocket rawFallback = new TrackingFakeSocket(null);
    rejectingWatcher.track(rawFallback, INSTANCE_1);
    try {
      rejectingTarget.set(INSTANCE_2);
      rejectingWatcher.check();
      assertThat(rejectedCalls.get()).isEqualTo(1);
      assertThat(rawFallback.isClosed()).isTrue();
      assertThat(rejectingWatcher.size()).isEqualTo(0);
    } finally {
      rejectingWatcher.stop();
    }
  }

  @Test
  public void check_withBoundedCloseExecutor_closesStaleSockets() throws InterruptedException {
    ThreadPoolExecutor closeExecutor = Connector.newDnsWatcherCloseExecutor();
    AtomicReference<InstanceName> currentTarget = new AtomicReference<>(INSTANCE_1);
    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN, name -> currentTarget.get(), executor, Duration.ofSeconds(30), closeExecutor);
    CountDownLatch closedLatch = new CountDownLatch(1);
    TrackingFakeSocket raw = new TrackingFakeSocket(closedLatch);
    watcher.track(raw, INSTANCE_1);
    try {
      currentTarget.set(INSTANCE_2);
      watcher.check();
      assertThat(closedLatch.await(5, TimeUnit.SECONDS)).isTrue();
      assertThat(raw.isClosed()).isTrue();
      assertThat(watcher.size()).isEqualTo(0);
    } finally {
      raw.close();
      watcher.stop();
      closeExecutor.shutdownNow();
    }
  }

  @Test
  public void periodicSchedule_usesFixedDelayAfterSlowCheck() throws InterruptedException {
    AtomicInteger calls = new AtomicInteger();
    long delayMillis = 40;
    long slowCheckMillis = 80;
    long[] check1EndNanos = new long[1];
    long[] check2StartNanos = new long[1];
    CountDownLatch twoChecksLatch = new CountDownLatch(2);

    DnsWatcher watcher =
        new DnsWatcher(
            DOMAIN,
            name -> {
              int n = calls.incrementAndGet();
              if (n == 1) {
                try {
                  Thread.sleep(slowCheckMillis);
                } catch (InterruptedException e) {
                  Thread.currentThread().interrupt();
                }
                check1EndNanos[0] = System.nanoTime();
                twoChecksLatch.countDown();
                return INSTANCE_1;
              }
              if (n == 2) {
                check2StartNanos[0] = System.nanoTime();
                twoChecksLatch.countDown();
              }
              return INSTANCE_2;
            },
            executor,
            Duration.ofMillis(delayMillis),
            Runnable::run);

    CountDownLatch closedLatch = new CountDownLatch(1);
    TrackingFakeSocket raw = new TrackingFakeSocket(closedLatch);
    watcher.track(raw, INSTANCE_1);
    try {
      assertThat(twoChecksLatch.await(5, TimeUnit.SECONDS)).isTrue();
      assertThat(closedLatch.await(5, TimeUnit.SECONDS)).isTrue();
      // Fixed delay ensures check 2 waits ~delayMillis after check 1 completes rather than running
      // immediately back-to-back as fixed-rate would after an overrun.
      long gapMillis = TimeUnit.NANOSECONDS.toMillis(check2StartNanos[0] - check1EndNanos[0]);
      assertThat(gapMillis).isAtLeast(delayMillis - 15);
    } finally {
      raw.close();
      watcher.stop();
    }
  }

  private static final class TrackingFakeSocket extends Socket {

    private final CountDownLatch closedLatch;
    private volatile boolean closed;

    TrackingFakeSocket(CountDownLatch closedLatch) {
      this.closedLatch = closedLatch;
    }

    @Override
    @SuppressWarnings("UnsynchronizedOverridesSynchronized")
    public void close() {
      if (!closed) {
        closed = true;
        if (closedLatch != null) {
          closedLatch.countDown();
        }
      }
    }

    @Override
    public boolean isClosed() {
      return closed;
    }
  }
}
