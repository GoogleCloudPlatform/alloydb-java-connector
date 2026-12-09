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
import java.io.IOException;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Pattern;

/** Resolves DNS domain names (via TXT records) into AlloyDB {@link InstanceName}s. */
final class DnsInstanceResolver implements InstanceResolver {

  /**
   * Matches a well-formed domain name in accordance with RFC 1035, RFC 1123, and RFC 2181. A
   * trailing dot is permitted.
   */
  private static final Pattern DOMAIN_NAME_PATTERN =
      Pattern.compile(
          "^(?:[_a-z0-9](?:[_a-z0-9-]{0,61}[a-z0-9])?\\.)+"
              + "(?:[a-z](?:[a-z0-9-]{0,61}[a-z0-9])?)?$");

  private final DnsResolver dnsResolver;
  private final DnsAllowlist allowlist;

  DnsInstanceResolver(DnsResolver dnsResolver, DnsAllowlist allowlist) {
    this.dnsResolver = dnsResolver;
    this.allowlist = allowlist != null ? allowlist : DnsAllowlist.EMPTY;
  }

  /** Returns whether {@code domainName} is a well-formed DNS domain name. */
  static boolean isValidDomain(String domainName) {
    if (domainName == null || domainName.isEmpty()) {
      return false;
    }
    return DOMAIN_NAME_PATTERN.matcher(domainName.toLowerCase(Locale.ROOT)).matches();
  }

  /**
   * Lowercases {@code domainName} and strips a trailing dot so equivalent spellings of a DNS name
   * share the same watcher key and TLS server name.
   */
  static String normalizeDomain(String domainName) {
    String lower = domainName.toLowerCase(Locale.ROOT);
    if (lower.endsWith(".")) {
      return lower.substring(0, lower.length() - 1);
    }
    return lower;
  }

  @Override
  public InstanceName resolve(String domainName) throws IOException {
    if (!isValidDomain(domainName)) {
      throw new IllegalArgumentException("invalid domain name: " + domainName);
    }

    Collection<String> records = dnsResolver.resolveTxt(domainName);
    // A record problem is an IOException rather than an unchecked exception: the Postgres driver
    // reports an IOException from the socket factory as a failed connection attempt, and anything
    // unchecked as an unexpected driver error.
    if (records.size() != 1) {
      throw new IOException(
          String.format(
              "expected exactly 1 TXT record for \"%s\", found %d", domainName, records.size()));
    }

    String txtValue = records.iterator().next().trim();
    if (!InstanceName.isParsableFrom(txtValue)) {
      throw new IOException(
          String.format(
              "TXT record for \"%s\" is not a valid instance URI: %s", domainName, txtValue));
    }

    InstanceName instanceName = InstanceName.parse(txtValue);
    if (!allowlist.allows(instanceName)) {
      throw new IOException(allowlist.disallowedMessage(domainName, instanceName));
    }

    return instanceName;
  }
}
