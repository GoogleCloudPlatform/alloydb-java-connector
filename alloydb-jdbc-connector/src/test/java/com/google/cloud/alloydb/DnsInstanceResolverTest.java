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

import com.google.cloud.alloydb.v1alpha.InstanceName;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class DnsInstanceResolverTest {

  private static final String VALID_INSTANCE_URI =
      "projects/test-project/locations/us-central1/clusters/test-cluster/instances/test-primary";
  private static final String SECOND_INSTANCE_URI =
      "projects/test-project/locations/us-east1/clusters/test-cluster2/instances/test-primary2";
  private static final DnsAllowlist TEST_ALLOWLIST =
      DnsAllowlist.parse(Collections.singletonList("projects/test-project"));

  @Test
  public void testIsValidDomain() {
    assertThat(DnsInstanceResolver.isValidDomain("example.com")).isTrue();
    assertThat(DnsInstanceResolver.isValidDomain("my-endpoint.global.alloydb-psa.goog")).isTrue();
    assertThat(DnsInstanceResolver.isValidDomain("My-Endpoint.Global.AlloyDB-PSA.Goog.")).isTrue();
    assertThat(DnsInstanceResolver.isValidDomain("_service._tcp.example.com")).isTrue();

    assertThat(DnsInstanceResolver.isValidDomain(null)).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("localhost")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("127.0.0.1")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("10.0.0.1")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("-leading-hyphen.example.com")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain("trailing-hyphen-.example.com")).isFalse();
    assertThat(DnsInstanceResolver.isValidDomain(VALID_INSTANCE_URI)).isFalse();
  }

  @Test
  public void testNormalizeDomain() {
    assertThat(DnsInstanceResolver.normalizeDomain("My-Ep.Global.AlloyDB-PSA.Goog."))
        .isEqualTo("my-ep.global.alloydb-psa.goog");
    assertThat(DnsInstanceResolver.normalizeDomain("my-ep.global.alloydb-psa.goog"))
        .isEqualTo("my-ep.global.alloydb-psa.goog");
  }

  @Test
  public void testResolve_domainNameReturnsInstanceAndTrimsTxtRecord() throws IOException {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(
            domainName -> Collections.singletonList("  " + VALID_INSTANCE_URI + "  "),
            TEST_ALLOWLIST);

    InstanceName resolved = resolver.resolve("My-Ep.Global.AlloyDB-PSA.Goog.");
    assertThat(resolved).isEqualTo(InstanceName.parse(VALID_INSTANCE_URI));
  }

  @Test
  public void testResolve_invalidNameOrInstanceUriThrowsIllegalArgumentException() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(domainName -> Collections.emptyList(), TEST_ALLOWLIST);

    IllegalArgumentException invalidEx =
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve("invalid-name"));
    assertThat(invalidEx).hasMessageThat().contains("invalid domain name");

    IllegalArgumentException uriEx =
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(VALID_INSTANCE_URI));
    assertThat(uriEx).hasMessageThat().contains("invalid domain name");
  }

  @Test
  public void testResolve_dnsFailurePropagatesIOException() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(
            domainName -> {
              throw new UnknownHostException("nxdomain");
            },
            TEST_ALLOWLIST);

    assertThrows(UnknownHostException.class, () -> resolver.resolve("missing.example.com"));
  }

  @Test
  public void testResolve_zeroTxtRecordsRejected() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(domainName -> Collections.emptyList(), TEST_ALLOWLIST);

    IOException ex = assertThrows(IOException.class, () -> resolver.resolve("ep.example.com"));
    assertThat(ex).hasMessageThat().contains("expected exactly 1 TXT record");
  }

  @Test
  public void testResolve_multipleTxtRecordsRejected() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(
            domainName -> Arrays.asList(VALID_INSTANCE_URI, SECOND_INSTANCE_URI), TEST_ALLOWLIST);

    IOException ex = assertThrows(IOException.class, () -> resolver.resolve("ep.example.com"));
    assertThat(ex).hasMessageThat().contains("expected exactly 1 TXT record");
  }

  @Test
  public void testResolve_invalidTxtUriRejected() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(
            domainName -> Collections.singletonList("not-an-instance-uri"), TEST_ALLOWLIST);

    IOException ex = assertThrows(IOException.class, () -> resolver.resolve("ep.example.com"));
    assertThat(ex).hasMessageThat().contains("is not a valid instance URI");
  }

  @Test
  public void testResolve_disallowedTargetRejected() {
    String otherUri =
        "projects/other-project/locations/us-central1/clusters/test-cluster/instances/test-primary";
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(domainName -> Collections.singletonList(otherUri), TEST_ALLOWLIST);

    IOException ex = assertThrows(IOException.class, () -> resolver.resolve("ep.example.com"));
    assertThat(ex).hasMessageThat().contains("not an allowed target");
    assertThat(ex).hasMessageThat().contains(otherUri);
  }

  @Test
  public void testResolve_emptyAllowlistRejectsTarget() {
    DnsInstanceResolver resolver =
        new DnsInstanceResolver(
            domainName -> Collections.singletonList(VALID_INSTANCE_URI), DnsAllowlist.EMPTY);

    IOException ex = assertThrows(IOException.class, () -> resolver.resolve("ep.example.com"));
    assertThat(ex).hasMessageThat().contains("not an allowed target");
  }

  @Test
  public void testResolve_projectNumberMismatchHint() {
    String numberUri =
        "projects/123456789/locations/us-central1/clusters/my-cluster/instances/my-inst";
    String hint = "names the project by number";

    // Record uses project number, allowed targets use project ID: include hint.
    DnsInstanceResolver idTargetResolver =
        new DnsInstanceResolver(
            domainName -> Collections.singletonList(numberUri),
            DnsAllowlist.parse(Collections.singletonList("projects/my-proj")));
    IOException hintEx =
        assertThrows(IOException.class, () -> idTargetResolver.resolve("ep.example.com"));
    assertThat(hintEx).hasMessageThat().contains("not an allowed target");
    assertThat(hintEx).hasMessageThat().contains(hint);
    assertThat(hintEx).hasMessageThat().contains("projects/123456789");

    // Record uses project number, an allowed target uses a different number: no hint.
    DnsInstanceResolver diffNumberResolver =
        new DnsInstanceResolver(
            domainName -> Collections.singletonList(numberUri),
            DnsAllowlist.parse(Arrays.asList("projects/my-proj", "projects/987654321")));
    IOException diffNumberEx =
        assertThrows(IOException.class, () -> diffNumberResolver.resolve("ep.example.com"));
    assertThat(diffNumberEx).hasMessageThat().contains("not an allowed target");
    assertThat(diffNumberEx).hasMessageThat().doesNotContain(hint);

    // Record uses project ID: no hint.
    DnsInstanceResolver idRecordResolver =
        new DnsInstanceResolver(
            domainName ->
                Collections.singletonList(
                    "projects/other-proj/locations/us-central1/clusters/my-cluster/instances/my-inst"),
            DnsAllowlist.parse(Collections.singletonList("projects/my-proj")));
    IOException idRecordEx =
        assertThrows(IOException.class, () -> idRecordResolver.resolve("ep.example.com"));
    assertThat(idRecordEx).hasMessageThat().contains("not an allowed target");
    assertThat(idRecordEx).hasMessageThat().doesNotContain(hint);
  }
}
