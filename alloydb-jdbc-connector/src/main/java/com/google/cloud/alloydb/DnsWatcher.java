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

import com.google.cloud.alloydb.v1alpha.InstanceName;
import com.google.common.collect.MapMaker;
import com.google.errorprone.annotations.concurrent.GuardedBy;
import java.io.IOException;
import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tracks connections opened through a DNS domain name (for example, an AlloyDB write endpoint) and
 * periodically re-resolves the name's TXT record. When the record points to a different instance,
 * any tracked connections pointing to other instances are closed so connection pools reconnect to
 * the new primary.
 */
final class DnsWatcher {

  private static final Logger logger = LoggerFactory.getLogger(DnsWatcher.class);

  private final String name;
  private final InstanceResolver resolver;
  private final Executor closeExecutor;
  private final ScheduledFuture<?> scheduledFuture;
  private final Object lock = new Object();

  /**
   * The open connections dialed through this DNS name, and the instance each was dialed to.
   *
   * <p>The keys are weak references compared by identity, so the watcher never keeps alive a socket
   * that the application has dropped. Nothing tells the watcher when a socket closes; {@link
   * #check()} drops the closed ones.
   */
  @GuardedBy("lock")
  private final Map<Socket, InstanceName> connections = new MapMaker().weakKeys().makeMap();

  @GuardedBy("lock")
  private boolean stopped;

  DnsWatcher(
      String name,
      InstanceResolver resolver,
      ScheduledExecutorService executor,
      Duration period,
      Executor closeExecutor) {
    this.name = name;
    this.resolver = resolver;
    this.closeExecutor = closeExecutor;
    long periodNanos = period.toNanos();
    this.scheduledFuture =
        executor.scheduleWithFixedDelay(
            this::runCheckSafely, periodNanos, periodNanos, TimeUnit.NANOSECONDS);
  }

  /** Starts tracking {@code socket}, which was dialed to {@code instanceName}. */
  void track(Socket socket, InstanceName instanceName) {
    synchronized (lock) {
      if (!stopped) {
        connections.put(socket, instanceName);
      }
    }
  }

  /**
   * Returns the number of tracked connections. For tests only: the number can include connections
   * that are closed or garbage collected and not yet dropped.
   */
  int size() {
    synchronized (lock) {
      return connections.size();
    }
  }

  /** Stops the periodic DNS check without closing any tracked connection. */
  void stop() {
    synchronized (lock) {
      if (stopped) {
        return;
      }
      stopped = true;
      connections.clear();
    }
    scheduledFuture.cancel(true);
  }

  private void runCheckSafely() {
    try {
      check();
    } catch (Exception e) {
      // Must not throw: an uncaught exception from scheduleWithFixedDelay cancels future runs.
      logger.debug(String.format("[%s] Unexpected error during DNS watcher check.", name), e);
    }
  }

  /**
   * Re-resolves the DNS name and closes any tracked connection whose target instance differs from
   * the current TXT record. Failed lookups leave existing connections open.
   */
  void check() {
    synchronized (lock) {
      // With no open connections there is nothing to close, so skip the lookup.
      if (stopped || !dropClosedConnections()) {
        return;
      }
    }

    InstanceName current;
    try {
      current = resolver.resolve(name);
    } catch (Exception e) {
      logger.debug(String.format("[%s] DNS name check failed, keeping connections.", name), e);
      return;
    }

    List<Socket> stale = new ArrayList<>();
    synchronized (lock) {
      if (stopped) {
        return;
      }
      Iterator<Map.Entry<Socket, InstanceName>> it = connections.entrySet().iterator();
      while (it.hasNext()) {
        Map.Entry<Socket, InstanceName> entry = it.next();
        if (!current.equals(entry.getValue())) {
          stale.add(entry.getKey());
          it.remove();
        }
      }
    }

    if (stale.isEmpty()) {
      return;
    }

    logger.debug(
        "[{}] DNS name points to {}, closing {} connection(s) to other instances.",
        name,
        current,
        stale.size());

    // Close concurrently on a bounded daemon executor rather than the shared scheduled executor so
    // a slow TLS close_notify to an unresponsive instance cannot starve certificate refreshes or
    // DNS checks.
    for (Socket socket : stale) {
      try {
        closeExecutor.execute(() -> closeQuietly(socket));
      } catch (RejectedExecutionException e) {
        logger.debug(
            String.format("[%s] Close executor rejected task; closing stale socket inline.", name),
            e);
        closeQuietly(socket);
      }
    }
  }

  /**
   * Drops the closed connections and returns whether an open connection remains.
   *
   * <p>The answer comes from the iteration and not from {@code connections.isEmpty()}. The map
   * continues to count an entry whose socket was garbage collected until its next clean-up, but the
   * iterator never returns such an entry.
   */
  @GuardedBy("lock")
  private boolean dropClosedConnections() {
    boolean open = false;
    Iterator<Socket> it = connections.keySet().iterator();
    while (it.hasNext()) {
      if (it.next().isClosed()) {
        it.remove();
      } else {
        open = true;
      }
    }
    return open;
  }

  private void closeQuietly(Socket socket) {
    try {
      socket.close();
    } catch (IOException e) {
      logger.debug(String.format("[%s] Failed to close stale connection.", name), e);
    }
  }
}
