/*
 * Copyright 2023 Google LLC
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
import com.google.common.base.Objects;
import com.google.common.util.concurrent.ListeningScheduledExecutorService;
import com.google.errorprone.annotations.concurrent.GuardedBy;
import io.opentelemetry.sdk.metrics.export.MetricExporter;
import java.io.IOException;
import java.net.Socket;
import java.security.KeyPair;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.SSLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class Connector {

  private static final Logger logger = LoggerFactory.getLogger(Connector.class);
  private static final long MIN_RATE_LIMIT_MS = 30000;
  private static final long METRICS_SHUTDOWN_TIMEOUT_SECONDS = 10;

  private final ListeningScheduledExecutorService executor;
  private final ConnectionInfoRepository connectionInfoRepo;
  private final KeyPair clientConnectorKeyPair;
  private final ConnectionInfoCacheFactory connectionInfoCacheFactory;
  private final ConcurrentHashMap<ConnectionConfig, ConnectionInfoCache> instances;
  private final ConnectorConfig config;
  private final AccessTokenSupplier accessTokenSupplier;
  private final String userAgents;
  private final String clientUid;
  private final ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders;
  private final ConcurrentHashMap<String, MetricExporter> metricExporters;
  private final InstrumentedSocket.Tracker socketTracker;
  private final Object socketTrackerGuard = new Object();
  private final InstanceResolver instanceResolver;
  private final ThreadPoolExecutor dnsWatcherCloseExecutor;
  private final Object domainsGuard = new Object();

  /** The watcher for each DNS name that this connector has dialed through. */
  @GuardedBy("domainsGuard")
  private final Map<String, DnsWatcher> domains = new HashMap<>();

  @GuardedBy("domainsGuard")
  private boolean closed;

  @GuardedBy("socketTrackerGuard")
  private ScheduledFuture<?> socketTrackerTick;

  Connector(
      ConnectorConfig config,
      ListeningScheduledExecutorService executor,
      ConnectionInfoRepository connectionInfoRepo,
      KeyPair clientConnectorKeyPair,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<ConnectionConfig, ConnectionInfoCache> instances,
      AccessTokenSupplier accessTokenSupplier,
      String userAgents) {
    this(
        config,
        executor,
        connectionInfoRepo,
        clientConnectorKeyPair,
        connectionInfoCacheFactory,
        instances,
        accessTokenSupplier,
        userAgents,
        new ConcurrentHashMap<>());
  }

  /**
   * Visible for testing, so a test can install a {@link MetricRecorder} for an instance and observe
   * what the connector records. Production callers use the constructor above, which starts with no
   * recorders and builds them on demand.
   */
  Connector(
      ConnectorConfig config,
      ListeningScheduledExecutorService executor,
      ConnectionInfoRepository connectionInfoRepo,
      KeyPair clientConnectorKeyPair,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<ConnectionConfig, ConnectionInfoCache> instances,
      AccessTokenSupplier accessTokenSupplier,
      String userAgents,
      ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders) {
    this(
        config,
        executor,
        connectionInfoRepo,
        clientConnectorKeyPair,
        connectionInfoCacheFactory,
        instances,
        accessTokenSupplier,
        userAgents,
        metricRecorders,
        new DnsInstanceResolver(
            new DnsJavaResolver(), DnsAllowlist.parse(config.getDnsAllowedTargets())));
  }

  Connector(
      ConnectorConfig config,
      ListeningScheduledExecutorService executor,
      ConnectionInfoRepository connectionInfoRepo,
      KeyPair clientConnectorKeyPair,
      ConnectionInfoCacheFactory connectionInfoCacheFactory,
      ConcurrentHashMap<ConnectionConfig, ConnectionInfoCache> instances,
      AccessTokenSupplier accessTokenSupplier,
      String userAgents,
      ConcurrentHashMap<InstanceName, MetricRecorder> metricRecorders,
      InstanceResolver instanceResolver) {
    this.config = config;
    this.executor = executor;
    this.connectionInfoRepo = connectionInfoRepo;
    this.clientConnectorKeyPair = clientConnectorKeyPair;
    this.connectionInfoCacheFactory = connectionInfoCacheFactory;
    this.instances = instances;
    this.accessTokenSupplier = accessTokenSupplier;
    this.userAgents = userAgents;
    this.clientUid = UUID.randomUUID().toString();
    this.metricRecorders = metricRecorders;
    this.metricExporters = new ConcurrentHashMap<>();
    this.socketTracker = new InstrumentedSocket.Tracker();
    this.instanceResolver = instanceResolver;
    this.dnsWatcherCloseExecutor = newDnsWatcherCloseExecutor();
  }

  static ThreadPoolExecutor newDnsWatcherCloseExecutor() {
    AtomicInteger threadNumber = new AtomicInteger(1);
    ThreadPoolExecutor pool =
        new ThreadPoolExecutor(
            16,
            16,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(),
            runnable -> {
              Thread thread =
                  new Thread(
                      runnable, "alloydb-dns-watcher-close-" + threadNumber.getAndIncrement());
              thread.setDaemon(true);
              return thread;
            });
    pool.allowCoreThreadTimeOut(true);
    return pool;
  }

  /**
   * Starts the socket tracker's schedule, if it is not running already: one task for every
   * connection this connector opens, rather than a reaper thread per connection. It reports the
   * close of the connections an application abandoned without closing.
   *
   * <p>Scheduled on the first instrumented connection rather than with the connector, because until
   * there is one the task has an empty queue to poll. An application with telemetry disabled never
   * gets one, and must not pay a repeating task on the executor the connector shares with
   * certificate refresh for the life of the process.
   */
  private void startSocketTracker() {
    synchronized (socketTrackerGuard) {
      if (socketTrackerTick != null) {
        return;
      }
      try {
        socketTrackerTick =
            executor.scheduleAtFixedRate(
                socketTracker::tick,
                InstrumentedSocket.Tracker.REAP_INTERVAL_MILLIS,
                InstrumentedSocket.Tracker.REAP_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS);
      } catch (RejectedExecutionException e) {
        // The registry's executor was shut down while this dial was in flight: ConnectorRegistry
        // checks for shutdown and then releases the lock before it ever reaches this far. A dial
        // must not fail for want of the reaper, and a connection the application closes properly
        // reports its own close whether or not anything is scheduled.
        logger.debug("Could not schedule the socket tracker. The executor is shut down.", e);
      }
    }
  }

  public ConnectorConfig getConfig() {
    return config;
  }

  public void close() throws IOException {
    logger.debug("Close all connections and remove them from cache.");
    synchronized (domainsGuard) {
      closed = true;
      for (DnsWatcher watcher : domains.values()) {
        watcher.stop();
      }
      domains.clear();
    }
    dnsWatcherCloseExecutor.shutdown();
    synchronized (socketTrackerGuard) {
      if (socketTrackerTick != null) {
        socketTrackerTick.cancel(false);
      }
    }
    // One last tick, now that no further one is scheduled: it reports the close of any connection
    // already collected, which the recorder shutdown below would otherwise discard.
    this.socketTracker.tick();
    this.instances.forEach((key, c) -> c.close());
    this.instances.clear();
    this.connectionInfoRepo.close();
    // Shut down all metric recorders. One recorder failing to shut down must not leave the rest
    // of them running.
    this.metricRecorders.forEach(
        (key, mr) -> {
          try {
            mr.shutdown();
          } catch (RuntimeException e) {
            logger.debug(String.format("[%s] Metric recorder failed to shut down.", key), e);
          }
        });
    this.metricRecorders.clear();
    // Only now that every meter provider has stopped, and so had its last chance to flush through
    // one of these, are the shared exporters safe to shut down.
    this.metricExporters.forEach(
        (projectId, exporter) -> {
          try {
            exporter.shutdown().join(METRICS_SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
          } catch (RuntimeException e) {
            logger.debug(String.format("[%s] Metric exporter failed to shut down.", projectId), e);
          }
        });
    this.metricExporters.clear();
  }

  private DnsWatcher watchDomain(String domainName) {
    synchronized (domainsGuard) {
      if (closed) {
        throw new IllegalStateException("Connector is closed.");
      }
      DnsWatcher watcher = domains.get(domainName);
      if (watcher == null) {
        watcher =
            new DnsWatcher(
                domainName,
                instanceResolver,
                executor,
                config.getFailoverPeriod(),
                dnsWatcherCloseExecutor);
        domains.put(domainName, watcher);
      }
      return watcher;
    }
  }

  Socket connect(ConnectionConfig config) throws IOException {
    long startNanos = System.nanoTime();

    InstanceName instanceName;
    // The DNS name the connection is dialed through, or null when it is dialed by instance URI.
    String domainName = null;
    DnsWatcher watcher = null;

    if (config.getInstanceName() != null) {
      instanceName = config.getInstanceName();
    } else if (config.getDomainName() != null) {
      domainName = config.getDomainName();
      if (this.config.getDnsAllowedTargets().isEmpty()) {
        throw new IOException(
            String.format(
                "DNS resolution for \"%s\" requires at least one allowed target in '%s' or"
                    + " ConnectorConfig.Builder.withDnsAllowedTargets.",
                domainName, ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS));
      }
      try {
        instanceName = instanceResolver.resolve(domainName);
      } catch (IOException e) {
        logger.debug(String.format("[%s] Failed to resolve the DNS name.", domainName), e);
        // The driver shows this message to the user, so it says why the host was looked up.
        throw new IOException(
            String.format(
                "Failed to resolve an AlloyDB instance for JDBC URL host \"%s\": %s. The connector"
                    + " reads the JDBC URL host as a write endpoint DNS name because '%s' is not"
                    + " set.",
                domainName, e.getMessage(), ConnectionConfig.ALLOYDB_INSTANCE_NAME),
            e);
      }
      logger.debug(String.format("[%s] Resolved domain name %s", instanceName, domainName));
      if (!this.config.getFailoverPeriod().isZero()) {
        watcher = watchDomain(domainName);
      }
    } else {
      throw new IllegalArgumentException(
          "Either alloydbInstanceName or a DNS domain name must be provided.");
    }
    // The connection info cache is keyed by instance only, so a dial by DNS name and a dial by
    // instance URI share one entry.
    ConnectionConfig resolvedConfig =
        config.getDomainName() == null ? config : config.withResolvedInstance(instanceName);

    MetricRecorder metricRecorder = getMetricRecorder(instanceName);

    boolean iamAuthn = resolvedConfig.getAuthType() == AuthType.IAM;
    // Whether the connector already held connection info for this instance before this dial.
    boolean cacheHit = instances.containsKey(resolvedConfig);

    ConnectionInfoCache connectionInfoCache = getConnection(resolvedConfig, metricRecorder);
    ConnectionInfo connectionInfo;
    try {
      connectionInfo = connectionInfoCache.getConnectionInfo();
    } catch (RuntimeException e) {
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_CACHE_ERROR);
      throw e;
    }

    Socket s;
    try {
      ConnectionSocket socket =
          new ConnectionSocket(
              connectionInfo,
              resolvedConfig,
              clientConnectorKeyPair,
              accessTokenSupplier,
              userAgents,
              domainName);
      s = socket.connect();
    } catch (SSLException e) {
      logger.debug(String.format("[%s] TLS handshake failed! Trigger a refresh.", instanceName));
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_TLS_ERROR);
      connectionInfoCache.forceRefresh();
      throw e;
    } catch (UserConfigException e) {
      logger.debug(
          String.format("[%s] Connection failed due to user configuration error.", instanceName));
      // A misconfigured connection will fail the same way on every attempt, so there is nothing
      // to be gained by refreshing the connection info.
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_USER_ERROR);
      throw e;
    } catch (MetadataExchangeException e) {
      logger.debug(
          String.format("[%s] Metadata exchange failed! Trigger a refresh.", instanceName));
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_MDX_ERROR);
      connectionInfoCache.forceRefresh();
      throw e;
    } catch (IOException e) {
      logger.debug(
          String.format("[%s] Socket connection failed! Trigger a refresh.", instanceName));
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_TCP_ERROR);
      connectionInfoCache.forceRefresh();
      // The Socket methods above will throw an IOException or a SocketException (subclass of
      // IOException). Catch that exception, trigger a refresh, and then throw it again so
      // the caller sees the problem, but the connector will have a refreshed certificate on the
      // next invocation.
      throw e;
    }

    // The dial is complete and every way it can fail has been recorded above. What follows is the
    // success path's bookkeeping, deliberately outside those handlers: a metric recorder that
    // throws is not a failed dial, and must not be recorded as one or trigger a refresh. The
    // telemetry is recorded before the socket is wrapped. The only step after the wrap is the
    // watcher's bookkeeping; if that throws, the catch below closes the wrapper, which reports the
    // close.
    Socket result = s;
    try {
      recordDial(metricRecorder, iamAuthn, cacheHit, TelemetryAttributes.DIAL_SUCCESS);
      metricRecorder.recordDialLatency((System.nanoTime() - startNanos) / 1_000_000.0);

      // When telemetry is disabled there is nothing to count, so hand back the socket itself
      // rather than paying for an instrumented wrapper on every read and write.
      if (metricRecorder.isEnabled()) {
        // There is a connection that can be abandoned now, so the tracker needs its schedule.
        startSocketTracker();
        result =
            new InstrumentedSocket(
                s, metricRecorder, TelemetryAttributes.forConnection(iamAuthn), socketTracker);
      }
      if (watcher != null) {
        // Track the socket that is handed back, so that a close after a switchover runs through
        // the instrumented wrapper and is counted.
        watcher.track(result, instanceName);
      }
      return result;
    } catch (RuntimeException e) {
      // Bookkeeping must not leak a connection. The caller never receives this socket, so nothing
      // else will ever close it.
      closeQuietly(result, instanceName);
      throw e;
    }
  }

  private static void closeQuietly(Socket socket, InstanceName instanceName) {
    try {
      socket.close();
    } catch (IOException | RuntimeException e) {
      logger.debug(
          String.format("[%s] Failed to close a socket no caller received.", instanceName), e);
    }
  }

  private static void recordDial(
      MetricRecorder metricRecorder, boolean iamAuthn, boolean cacheHit, String status) {
    metricRecorder.recordDialCount(TelemetryAttributes.forDial(iamAuthn, cacheHit, status));
  }

  private MetricRecorder getMetricRecorder(InstanceName instanceName) {
    MetricRecorder existing = metricRecorders.get(instanceName);
    if (existing != null) {
      return existing;
    }
    // Building a recorder can stand up a gRPC channel (see getMetricExporter), which is far too
    // much work to do inside computeIfAbsent while holding a bin lock. Build it outside the map and
    // discard the loser of any race instead.
    MetricRecorder created =
        MetricRecorderFactory.newMetricRecorder(
            this.config.isEnableBuiltinTelemetry(),
            () -> getMetricExporter(instanceName.getProject()),
            instanceName.getProject(),
            instanceName.getLocation(),
            instanceName.getCluster(),
            instanceName.getInstance(),
            clientUid);
    MetricRecorder raced = metricRecorders.putIfAbsent(instanceName, created);
    if (raced != null) {
      created.shutdown();
      return raced;
    }
    return created;
  }

  /**
   * Returns the Cloud Monitoring exporter for {@code projectId}, creating it if necessary. Every
   * instance in a project shares one, so an application connecting to N instances pays for one gRPC
   * channel rather than N. The exporter is safe for concurrent use by each instance's reader.
   */
  private MetricExporter getMetricExporter(String projectId) throws IOException {
    MetricExporter existing = metricExporters.get(projectId);
    if (existing != null) {
      return existing;
    }
    // As with the recorders above, building an exporter stands up a gRPC channel, which is far too
    // much work to do inside computeIfAbsent while holding a bin lock. Build it outside the map and
    // discard the loser of any race instead.
    MetricExporter created = CloudMonitoringMetricRecorder.newExporter(projectId);
    MetricExporter raced = metricExporters.putIfAbsent(projectId, created);
    if (raced != null) {
      created.shutdown();
      return raced;
    }
    return created;
  }

  ConnectionInfoCache getConnection(ConnectionConfig config, MetricRecorder metricRecorder) {
    ConnectionInfoCache instance =
        instances.computeIfAbsent(config, k -> createConnectionInfo(config, metricRecorder));

    // If the client certificate has expired (as when the computer goes to
    // sleep, and the refresh cycle cannot run), force a refresh immediately.
    // The TLS handshake will not fail on an expired client certificate. It's
    // not until the first read where the client cert error will be surfaced.
    // So check that the certificate is valid before proceeding.
    instance.refreshIfExpired();

    return instance;
  }

  private ConnectionInfoCache createConnectionInfo(
      ConnectionConfig config, MetricRecorder metricRecorder) {
    logger.debug(String.format("[%s] Connection info added to cache.", config.getInstanceName()));
    return connectionInfoCacheFactory.create(
        this.executor,
        this.connectionInfoRepo,
        config.getInstanceName(),
        this.clientConnectorKeyPair,
        MIN_RATE_LIMIT_MS,
        metricRecorder);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Connector)) {
      return false;
    }
    Connector that = (Connector) o;
    return Objects.equal(config, that.config)
        && Objects.equal(executor, that.executor)
        && Objects.equal(connectionInfoRepo, that.connectionInfoRepo)
        && Objects.equal(clientConnectorKeyPair, that.clientConnectorKeyPair)
        && Objects.equal(connectionInfoCacheFactory, that.connectionInfoCacheFactory)
        && Objects.equal(instances, that.instances)
        && Objects.equal(accessTokenSupplier, that.accessTokenSupplier)
        && Objects.equal(userAgents, that.userAgents);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(
        config,
        executor,
        connectionInfoRepo,
        clientConnectorKeyPair,
        connectionInfoCacheFactory,
        instances,
        accessTokenSupplier,
        userAgents);
  }
}
