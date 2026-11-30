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
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;
import org.xbill.DNS.DClass;
import org.xbill.DNS.Flags;
import org.xbill.DNS.Lookup;
import org.xbill.DNS.Message;
import org.xbill.DNS.Name;
import org.xbill.DNS.Rcode;
import org.xbill.DNS.Record;
import org.xbill.DNS.ResolverConfig;
import org.xbill.DNS.Section;
import org.xbill.DNS.TXTRecord;
import org.xbill.DNS.Type;
import org.xbill.DNS.config.ResolverConfigProvider;

@RunWith(JUnit4.class)
public class DnsJavaResolverTest {

  private static final String VALID_DOMAIN_NAME = "write-ep.example.test";
  private static final String MULTI_STRING_DOMAIN_NAME = "multi-string.example.test";
  private static final String MULTIPLE_RECORDS_DOMAIN_NAME = "multi-record.example.test";
  private static final String NODATA_DOMAIN_NAME = "nodata.example.test";
  private static final String SERVFAIL_DOMAIN_NAME = "servfail.example.test";
  private static final String INVALID_DOMAIN_NAME = "not-a-real-domain.example.test";
  private static final String VALID_INSTANCE_URI =
      "projects/test-project/locations/us-central1/clusters/test-cluster/instances/test-primary";
  private static final String SECOND_INSTANCE_URI =
      "projects/test-project/locations/us-east1/clusters/test-cluster2/instances/test-primary2";

  private LocalDnsServer dnsServer;
  private DnsJavaResolver resolver;

  @Before
  public void setUp() throws IOException {
    dnsServer = new LocalDnsServer();
    dnsServer.setTxtRecords(
        VALID_DOMAIN_NAME,
        Collections.singletonList(Collections.singletonList(VALID_INSTANCE_URI)));
    dnsServer.setTxtRecords(
        MULTI_STRING_DOMAIN_NAME, Collections.singletonList(Arrays.asList("string1", "string2")));
    dnsServer.setTxtRecords(
        MULTIPLE_RECORDS_DOMAIN_NAME,
        Arrays.asList(
            Collections.singletonList(VALID_INSTANCE_URI),
            Collections.singletonList(SECOND_INSTANCE_URI)));
    dnsServer.setTxtRecords(NODATA_DOMAIN_NAME, Collections.emptyList());
    dnsServer.setServfail(SERVFAIL_DOMAIN_NAME);
    dnsServer.start();
    resolver =
        new DnsJavaResolver(
            Collections.singletonList(dnsServer.address()),
            DnsJavaResolver.SERVER_TIMEOUT,
            DnsJavaResolver.ATTEMPTS_PER_SERVER,
            DnsJavaResolver.TOTAL_TIMEOUT);
  }

  @After
  public void tearDown() {
    if (dnsServer != null) {
      dnsServer.close();
    }
  }

  @Test
  public void testResolveTxt_validDomainName() throws IOException {
    Collection<String> records = resolver.resolveTxt(VALID_DOMAIN_NAME);
    assertThat(records).containsExactly(VALID_INSTANCE_URI);
  }

  @Test
  public void testResolveTxt_multiStringRecord() throws IOException {
    Collection<String> records = resolver.resolveTxt(MULTI_STRING_DOMAIN_NAME);
    assertThat(records).containsExactly("string1string2");
  }

  @Test
  public void testResolveTxt_multipleRecords() throws IOException {
    Collection<String> records = resolver.resolveTxt(MULTIPLE_RECORDS_DOMAIN_NAME);
    assertThat(records).containsExactly(VALID_INSTANCE_URI, SECOND_INSTANCE_URI);
  }

  @Test
  public void testResolveTxt_notFound() {
    assertThrows(UnknownHostException.class, () -> resolver.resolveTxt(INVALID_DOMAIN_NAME));
  }

  @Test
  public void testResolveTxt_noTxtRecords() throws IOException {
    assertThat(resolver.resolveTxt(NODATA_DOMAIN_NAME)).isEmpty();
  }

  @Test
  public void testResolveTxt_serverFailure() {
    IOException thrown =
        assertThrows(IOException.class, () -> resolver.resolveTxt(SERVFAIL_DOMAIN_NAME));
    assertThat(thrown).isNotInstanceOf(UnknownHostException.class);
  }

  @Test
  public void testResolveTxt_observesUpdatedRecordWithoutCaching() throws IOException {
    assertThat(resolver.resolveTxt(VALID_DOMAIN_NAME)).containsExactly(VALID_INSTANCE_URI);
    dnsServer.setTxtRecords(
        VALID_DOMAIN_NAME,
        Collections.singletonList(Collections.singletonList(SECOND_INSTANCE_URI)));
    assertThat(resolver.resolveTxt(VALID_DOMAIN_NAME)).containsExactly(SECOND_INSTANCE_URI);
  }

  @Test
  public void testResolveTxt_ignoresSystemSearchPathAndNdots() throws IOException {
    try (SystemDnsConfig systemDns = new SystemDnsConfig()) {
      systemDns.set(
          Collections.singletonList(dnsServer.address()),
          Arrays.asList(
              Name.fromConstantString("default.svc.cluster.local."),
              Name.fromConstantString("svc.cluster.local."),
              Name.fromConstantString("cluster.local.")),
          5);
      dnsServer.clearQueriedNames();
      Collection<String> records = resolver.resolveTxt(VALID_DOMAIN_NAME);
      assertThat(records).containsExactly(VALID_INSTANCE_URI);
      assertThat(dnsServer.getQueriedNames()).containsExactly(VALID_DOMAIN_NAME + ".");
    }
  }

  @Test
  public void testResolveTxt_silentServer_failsAfterConfiguredAttempts() throws IOException {
    // dnsjava's NioClient wakes its selector every 1000 ms by default, so sub-second per-server
    // timeouts expire on 1-second boundaries. Use a 1s per-server timeout and a 6s total timeout
    // so that totalTimeout does not mask ExtendedResolver's default retry count (3).
    try (SilentDnsServer silentServer = new SilentDnsServer()) {
      silentServer.start();
      DnsJavaResolver shortTimeoutResolver =
          new DnsJavaResolver(
              Collections.singletonList(silentServer.address()),
              Duration.ofSeconds(1),
              2,
              Duration.ofSeconds(6));
      IOException thrown =
          assertThrows(IOException.class, () -> shortTimeoutResolver.resolveTxt(VALID_DOMAIN_NAME));
      assertThat(thrown).isNotInstanceOf(UnknownHostException.class);
      assertThat(silentServer.getQueryCount()).isEqualTo(2);
    }
  }

  @Test
  public void testResolveTxt_silentServerFollowedByHealthyServer_failsOverToHealthyServer()
      throws IOException {
    // Total timeout (4s) stays below SimpleResolver's default timeout (5s) so removing
    // server.setTimeout prevents failover to the second server.
    try (SilentDnsServer silentServer = new SilentDnsServer()) {
      silentServer.start();
      DnsJavaResolver failoverResolver =
          new DnsJavaResolver(
              Arrays.asList(silentServer.address(), dnsServer.address()),
              Duration.ofSeconds(1),
              2,
              Duration.ofSeconds(4));
      Collection<String> records = failoverResolver.resolveTxt(VALID_DOMAIN_NAME);
      assertThat(records).containsExactly(VALID_INSTANCE_URI);
    }
  }

  @Test
  public void testResolveTxt_twoSilentServers_stopsAtTotalTimeout() throws IOException {
    // Two servers x 2 attempts x 1s would send 4 queries under ExtendedResolver's default 10s
    // total timeout; a 2.5s total timeout stops before the fourth query is sent.
    try (SilentDnsServer silent1 = new SilentDnsServer();
        SilentDnsServer silent2 = new SilentDnsServer()) {
      silent1.start();
      silent2.start();
      DnsJavaResolver shortTotalResolver =
          new DnsJavaResolver(
              Arrays.asList(silent1.address(), silent2.address()),
              Duration.ofSeconds(1),
              2,
              Duration.ofMillis(2500));
      IOException thrown =
          assertThrows(IOException.class, () -> shortTotalResolver.resolveTxt(VALID_DOMAIN_NAME));
      assertThat(thrown).isNotInstanceOf(UnknownHostException.class);
      int totalQueries = silent1.getQueryCount() + silent2.getQueryCount();
      assertThat(totalQueries).isAtLeast(2);
      assertThat(totalQueries).isLessThan(4);
    }
  }

  @Test
  public void testResolveTxt_defaultConstructor_initializesLazilyAndMemoizes() throws IOException {
    try (LocalDnsServer secondServer = new LocalDnsServer();
        SystemDnsConfig systemDns = new SystemDnsConfig()) {
      secondServer.setTxtRecords(
          VALID_DOMAIN_NAME,
          Collections.singletonList(Collections.singletonList(SECOND_INSTANCE_URI)));
      secondServer.start();

      systemDns.set(Collections.singletonList(dnsServer.address()), Collections.emptyList(), 1);
      DnsJavaResolver defaultResolver = new DnsJavaResolver();

      // Switch system DNS before the first lookup: a lazy resolver must pick up secondServer.
      systemDns.set(Collections.singletonList(secondServer.address()), Collections.emptyList(), 1);
      dnsServer.clearQueriedNames();
      assertThat(defaultResolver.resolveTxt(VALID_DOMAIN_NAME))
          .containsExactly(SECOND_INSTANCE_URI);
      assertThat(dnsServer.getQueriedNames()).isEmpty();
      assertThat(secondServer.getQueriedNames()).containsExactly(VALID_DOMAIN_NAME + ".");

      // Switch system DNS back: a memoized resolver keeps reusing secondServer.
      systemDns.set(Collections.singletonList(dnsServer.address()), Collections.emptyList(), 1);
      assertThat(defaultResolver.resolveTxt(VALID_DOMAIN_NAME))
          .containsExactly(SECOND_INSTANCE_URI);
      assertThat(dnsServer.getQueriedNames()).isEmpty();
      assertThat(secondServer.getQueriedNames()).hasSize(2);
    }
  }

  @Test
  public void testResolveTxt_defaultConstructor_appliesConfiguredTimeouts() throws IOException {
    // Without configure(), ExtendedResolver defaults to 5s per server and 10s total (~10s elapsed).
    // With SERVER_TIMEOUT=2s, ATTEMPTS_PER_SERVER=2, TOTAL_TIMEOUT=5s, a single silent server
    // receives 2 queries and fails in ~4s (capped at 5s).
    try (SilentDnsServer silentServer = new SilentDnsServer();
        SystemDnsConfig systemDns = new SystemDnsConfig()) {
      silentServer.start();
      systemDns.set(Collections.singletonList(silentServer.address()), Collections.emptyList(), 1);
      DnsJavaResolver defaultResolver = new DnsJavaResolver();
      long startNanos = System.nanoTime();
      IOException thrown =
          assertThrows(IOException.class, () -> defaultResolver.resolveTxt(VALID_DOMAIN_NAME));
      Duration elapsed = Duration.ofNanos(System.nanoTime() - startNanos);
      assertThat(thrown).isNotInstanceOf(UnknownHostException.class);
      assertThat(silentServer.getQueryCount()).isEqualTo(DnsJavaResolver.ATTEMPTS_PER_SERVER);
      assertThat(elapsed).isLessThan(Duration.ofSeconds(8));
    }
  }

  /** Loopback UDP socket that counts incoming DNS queries and never sends a reply. */
  private static final class SilentDnsServer implements AutoCloseable {

    private final DatagramSocket socket;
    private final AtomicInteger queryCount = new AtomicInteger();
    private volatile boolean running;
    private Thread thread;

    SilentDnsServer() throws IOException {
      this.socket = new DatagramSocket(0, InetAddress.getLoopbackAddress());
    }

    InetSocketAddress address() {
      return new InetSocketAddress(InetAddress.getLoopbackAddress(), socket.getLocalPort());
    }

    int getQueryCount() {
      return queryCount.get();
    }

    void start() {
      running = true;
      thread = new Thread(this::receiveLoop, "silent-dns-test-server");
      thread.setDaemon(true);
      thread.start();
    }

    private void receiveLoop() {
      byte[] buf = new byte[4096];
      while (running && !socket.isClosed()) {
        try {
          DatagramPacket packet = new DatagramPacket(buf, buf.length);
          socket.receive(packet);
          queryCount.incrementAndGet();
        } catch (IOException ignored) {
          if (!running || socket.isClosed()) {
            return;
          }
        }
      }
    }

    @Override
    public void close() {
      running = false;
      socket.close();
      if (thread != null) {
        thread.interrupt();
      }
    }
  }

  /** Temporarily overrides dnsjava's global ResolverConfig providers and restores them on close. */
  private static final class SystemDnsConfig implements AutoCloseable {

    private final List<ResolverConfigProvider> originalProviders;

    SystemDnsConfig() {
      this.originalProviders = ResolverConfig.getConfigProviders();
    }

    void set(List<InetSocketAddress> servers, List<Name> searchPaths, int ndots) {
      ResolverConfig.setConfigProviders(
          Collections.singletonList(new StaticResolverConfigProvider(servers, searchPaths, ndots)));
      ResolverConfig.refresh();
      Lookup.refreshDefault();
    }

    @Override
    public void close() {
      ResolverConfig.setConfigProviders(originalProviders);
      ResolverConfig.refresh();
      Lookup.refreshDefault();
    }
  }

  private static final class StaticResolverConfigProvider implements ResolverConfigProvider {

    private final List<InetSocketAddress> servers;
    private final List<Name> searchPaths;
    private final int ndots;

    StaticResolverConfigProvider(
        List<InetSocketAddress> servers, List<Name> searchPaths, int ndots) {
      this.servers = new ArrayList<>(servers);
      this.searchPaths = new ArrayList<>(searchPaths);
      this.ndots = ndots;
    }

    @Override
    public void initialize() {}

    @Override
    public List<InetSocketAddress> servers() {
      return Collections.unmodifiableList(servers);
    }

    @Override
    public List<Name> searchPaths() {
      return Collections.unmodifiableList(searchPaths);
    }

    @Override
    public int ndots() {
      return ndots;
    }
  }

  /** Minimal loopback UDP DNS server returning configured TXT records via dnsjava wire codec. */
  private static final class LocalDnsServer implements AutoCloseable {

    private final DatagramSocket socket;
    private final Map<String, List<List<String>>> records = new ConcurrentHashMap<>();
    private final Map<String, Boolean> servfailDomains = new ConcurrentHashMap<>();
    private final List<String> queriedNames = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean running;
    private Thread thread;

    LocalDnsServer() throws IOException {
      this.socket = new DatagramSocket(0, InetAddress.getLoopbackAddress());
    }

    InetSocketAddress address() {
      return new InetSocketAddress(InetAddress.getLoopbackAddress(), socket.getLocalPort());
    }

    List<String> getQueriedNames() {
      synchronized (queriedNames) {
        return new ArrayList<>(queriedNames);
      }
    }

    void clearQueriedNames() {
      queriedNames.clear();
    }

    void setTxtRecords(String domainName, List<List<String>> txtValues) {
      records.put(normalize(domainName), txtValues);
    }

    void setServfail(String domainName) {
      servfailDomains.put(normalize(domainName), Boolean.TRUE);
    }

    private static String normalize(String name) {
      String lower = name.toLowerCase(Locale.ROOT);
      return lower.endsWith(".") ? lower : lower + ".";
    }

    void start() {
      running = true;
      thread = new Thread(this::serveLoop, "local-dns-test-server");
      thread.setDaemon(true);
      thread.start();
    }

    private void serveLoop() {
      byte[] buf = new byte[4096];
      while (running && !socket.isClosed()) {
        try {
          DatagramPacket packet = new DatagramPacket(buf, buf.length);
          socket.receive(packet);
          Message query = new Message(Arrays.copyOf(packet.getData(), packet.getLength()));
          Message response = buildResponse(query);
          byte[] wire = response.toWire();
          DatagramPacket reply =
              new DatagramPacket(wire, wire.length, packet.getAddress(), packet.getPort());
          socket.send(reply);
        } catch (IOException ignored) {
          if (!running || socket.isClosed()) {
            return;
          }
        }
      }
    }

    private Message buildResponse(Message query) {
      Message response = new Message(query.getHeader().getID());
      response.getHeader().setFlag(Flags.QR);
      response.getHeader().setFlag(Flags.AA);
      Record question = query.getQuestion();
      if (question == null) {
        response.getHeader().setRcode(Rcode.FORMERR);
        return response;
      }
      response.addRecord(question, Section.QUESTION);
      Name qname = question.getName();
      String key = qname.toString().toLowerCase(Locale.ROOT);
      queriedNames.add(key);

      if (Boolean.TRUE.equals(servfailDomains.get(key))) {
        response.getHeader().setRcode(Rcode.SERVFAIL);
        return response;
      }

      List<List<String>> rrSets = records.get(key);
      if (rrSets == null) {
        response.getHeader().setRcode(Rcode.NXDOMAIN);
        return response;
      }

      if (question.getType() == Type.TXT) {
        for (List<String> strings : rrSets) {
          response.addRecord(new TXTRecord(qname, DClass.IN, 60, strings), Section.ANSWER);
        }
      }
      return response;
    }

    @Override
    public void close() {
      running = false;
      socket.close();
      if (thread != null) {
        thread.interrupt();
      }
    }
  }
}
