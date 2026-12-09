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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class DnsAllowlistTest {

  private static final String TEST_URI =
      "projects/my-proj/locations/us-central1/clusters/my-cluster/instances/my-inst";

  @Test
  public void testParse_invalidTargetsRejected() {
    List<String> invalidTargets =
        Arrays.asList(
            null,
            "",
            "my-proj",
            "projects/",
            "projects/my-proj/",
            "projects/my-proj/locations/us-central1",
            "projects/my-proj/locations/us-central1/clusters/",
            "projects/my-proj/locations/us-central1/clusters/my-cluster/",
            "projects/my-proj/locations/us-central1/clusters/my-cluster/instances/",
            "projects/my-proj/locations/us-central1/clusters/my-cluster/instances/my-inst/extra",
            "projects/my-proj/clusters/my-cluster",
            " projects/my-proj",
            "x/projects/my-proj");

    for (String invalid : invalidTargets) {
      List<String> targets = Arrays.asList("projects/other-proj", invalid);
      IllegalArgumentException ex =
          assertThrows(
              "Expected failure for target: " + invalid,
              IllegalArgumentException.class,
              () -> DnsAllowlist.parse(targets));
      assertThat(ex).hasMessageThat().contains("Invalid allowed target");
    }
  }

  @Test
  public void testAllows_projectClusterInstanceAndDomainScoped() {
    InstanceName instance = InstanceName.parse(TEST_URI);

    assertThat(DnsAllowlist.EMPTY.allows(instance)).isFalse();
    assertThat(DnsAllowlist.parse(Collections.emptyList()).allows(instance)).isFalse();
    assertThat(DnsAllowlist.parse(null).allows(instance)).isFalse();

    assertThat(DnsAllowlist.parse(Collections.singletonList("projects/my-proj")).allows(instance))
        .isTrue();
    assertThat(
            DnsAllowlist.parse(Collections.singletonList("projects/other-proj")).allows(instance))
        .isFalse();
    // Project prefix is not a match.
    assertThat(DnsAllowlist.parse(Collections.singletonList("projects/my-pro")).allows(instance))
        .isFalse();

    assertThat(
            DnsAllowlist.parse(
                    Collections.singletonList(
                        "projects/my-proj/locations/us-central1/clusters/my-cluster"))
                .allows(instance))
        .isTrue();
    assertThat(
            DnsAllowlist.parse(
                    Collections.singletonList(
                        "projects/my-proj/locations/us-east1/clusters/my-cluster"))
                .allows(instance))
        .isFalse();
    assertThat(
            DnsAllowlist.parse(
                    Collections.singletonList(
                        "projects/my-proj/locations/us-central1/clusters/other-cluster"))
                .allows(instance))
        .isFalse();
    // Cluster prefix is not a match.
    assertThat(
            DnsAllowlist.parse(
                    Collections.singletonList(
                        "projects/my-proj/locations/us-central1/clusters/my-clust"))
                .allows(instance))
        .isFalse();

    assertThat(DnsAllowlist.parse(Collections.singletonList(TEST_URI)).allows(instance)).isTrue();
    assertThat(
            DnsAllowlist.parse(
                    Collections.singletonList(
                        "projects/my-proj/locations/us-central1/clusters/my-cluster/instances/other-inst"))
                .allows(instance))
        .isFalse();
    assertThat(DnsAllowlist.parse(Arrays.asList("projects/other-proj", TEST_URI)).allows(instance))
        .isTrue();

    InstanceName domainScoped =
        InstanceName.parse(
            "projects/google.com:my-proj/locations/us-central1/clusters/my-cluster/instances/my-inst");
    assertThat(
            DnsAllowlist.parse(Collections.singletonList("projects/google.com:my-proj"))
                .allows(domainScoped))
        .isTrue();
  }

  @Test
  public void testIsProjectNumber() {
    assertThat(DnsAllowlist.isProjectNumber("123456789")).isTrue();
    assertThat(DnsAllowlist.isProjectNumber("my-proj")).isFalse();
    assertThat(DnsAllowlist.isProjectNumber("google.com:my-proj")).isFalse();
    assertThat(DnsAllowlist.isProjectNumber("proj123")).isFalse();
    assertThat(DnsAllowlist.isProjectNumber("")).isFalse();
    assertThat(DnsAllowlist.isProjectNumber(null)).isFalse();
  }
}
