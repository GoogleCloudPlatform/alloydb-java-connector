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

import com.google.common.base.Suppliers;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import org.xbill.DNS.ExtendedResolver;
import org.xbill.DNS.Lookup;
import org.xbill.DNS.Name;
import org.xbill.DNS.Record;
import org.xbill.DNS.Resolver;
import org.xbill.DNS.SimpleResolver;
import org.xbill.DNS.TXTRecord;
import org.xbill.DNS.Type;

/** {@link DnsResolver} backed by dnsjava. */
final class DnsJavaResolver implements DnsResolver {

  /** How long to wait for one DNS server to answer one query. */
  static final Duration SERVER_TIMEOUT = Duration.ofSeconds(2);

  /** How many times each DNS server is asked before the lookup gives up on it. */
  static final int ATTEMPTS_PER_SERVER = 2;

  /** The limit for one lookup, across all servers and attempts. */
  static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(5);

  // Built on first use, so that a connector that never dials a DNS name never runs dnsjava's
  // start-up code. One ExtendedResolver is safe to share between threads; dnsjava shares its own
  // default resolver between all lookups the same way.
  private final Supplier<Resolver> resolver;

  /** Uses the DNS servers of the system's resolver configuration. */
  DnsJavaResolver() {
    this.resolver =
        Suppliers.memoize(
            () ->
                configure(
                    new ExtendedResolver(), SERVER_TIMEOUT, ATTEMPTS_PER_SERVER, TOTAL_TIMEOUT));
  }

  /** Visible for testing: uses the given DNS servers and timeouts. */
  DnsJavaResolver(
      List<InetSocketAddress> servers,
      Duration serverTimeout,
      int attemptsPerServer,
      Duration totalTimeout) {
    Resolver[] resolvers = new Resolver[servers.size()];
    for (int i = 0; i < resolvers.length; i++) {
      resolvers[i] = new SimpleResolver(servers.get(i));
    }
    ExtendedResolver extended =
        configure(new ExtendedResolver(resolvers), serverTimeout, attemptsPerServer, totalTimeout);
    this.resolver = () -> extended;
  }

  private static ExtendedResolver configure(
      ExtendedResolver resolver,
      Duration serverTimeout,
      int attemptsPerServer,
      Duration totalTimeout) {
    // ExtendedResolver.setTimeout sets the limit for the whole lookup, not for one server, and
    // setRetries sets how many times each server is asked. The per-server timeout must be shorter
    // than the total: otherwise a server that does not answer uses the whole budget, and the next
    // server is never asked.
    for (Resolver server : resolver.getResolvers()) {
      server.setTimeout(serverTimeout);
    }
    resolver.setTimeout(totalTimeout);
    resolver.setRetries(attemptsPerServer);
    return resolver;
  }

  @Override
  public Collection<String> resolveTxt(String domainName) throws IOException {
    Lookup lookup = new Lookup(domainName, Type.TXT);
    lookup.setResolver(resolver.get());
    // Disable the default dnsjava cache. By default, dnsjava stores DNS answers
    // and errors in memory until their TTL expires. Set the cache to null so each
    // lookup sends a fresh query to the DNS server.
    lookup.setCache(null);
    lookup.setSearchPath(Collections.<Name>emptyList());

    Record[] records = lookup.run();
    int result = lookup.getResult();
    if (result == Lookup.TYPE_NOT_FOUND) {
      return Collections.emptyList();
    }
    if (result != Lookup.SUCCESSFUL || records == null) {
      String message =
          String.format("TXT lookup for %s failed: %s", domainName, lookup.getErrorString());
      if (result == Lookup.HOST_NOT_FOUND) {
        throw new UnknownHostException(message);
      }
      throw new IOException(message);
    }

    List<String> txtRecords = new ArrayList<>();
    for (Record record : records) {
      if (record instanceof TXTRecord) {
        TXTRecord txt = (TXTRecord) record;
        txtRecords.add(String.join("", txt.getStrings()));
      }
    }
    return Collections.unmodifiableList(txtRecords);
  }
}
