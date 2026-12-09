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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Holds the projects, clusters, and instances that a DNS name (such as an AlloyDB write endpoint)
 * may resolve to via its TXT record. An empty allowlist allows no instances.
 */
final class DnsAllowlist {

  static final DnsAllowlist EMPTY = new DnsAllowlist(Collections.emptyList());

  /**
   * Matches a project URI ({@code projects/<PROJECT>}), a cluster URI ({@code
   * projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>}), or an instance URI ({@code
   * projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>}). Permits legacy
   * domain-scoped projects (for example, {@code google.com:PROJECT}).
   */
  private static final Pattern ALLOWED_TARGET_PATTERN =
      Pattern.compile(
          "^projects/([^/]+)(?:/locations/([^/:]+)/clusters/([^/:]+)(?:/instances/([^/:]+))?)?$");

  private final List<Target> targets;

  private DnsAllowlist(List<Target> targets) {
    this.targets = targets;
  }

  /**
   * Parses {@code targets}, each of which must be a project URI, cluster URI, or instance URI.
   *
   * @throws IllegalArgumentException if any target is {@code null} or malformed.
   */
  static DnsAllowlist parse(List<String> targets) {
    if (targets == null || targets.isEmpty()) {
      return EMPTY;
    }
    List<Target> parsed = new ArrayList<>(targets.size());
    for (String target : targets) {
      if (target == null) {
        throw invalidTargetException("null");
      }
      Matcher matcher = ALLOWED_TARGET_PATTERN.matcher(target);
      if (!matcher.matches()) {
        throw invalidTargetException(target);
      }
      parsed.add(
          new Target(matcher.group(1), matcher.group(2), matcher.group(3), matcher.group(4)));
    }
    return new DnsAllowlist(Collections.unmodifiableList(parsed));
  }

  private static IllegalArgumentException invalidTargetException(String target) {
    return new IllegalArgumentException(
        String.format(
            "Invalid allowed target \"%s\", expected projects/<PROJECT>,"
                + " projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>, or"
                + " projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>",
            target));
  }

  /**
   * Returns whether {@code instanceName} is an allowed instance or belongs to an allowed project or
   * cluster.
   */
  boolean allows(InstanceName instanceName) {
    if (instanceName == null) {
      return false;
    }
    for (Target target : targets) {
      if (target.matches(instanceName)) {
        return true;
      }
    }
    return false;
  }

  /** Returns whether any allowed target names its project by number. */
  boolean hasProjectNumber() {
    for (Target target : targets) {
      if (isProjectNumber(target.project)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns whether {@code project} is a project number rather than a project ID. Project IDs must
   * start with a letter, so a non-empty all-ASCII-digit project is a project number.
   */
  static boolean isProjectNumber(String project) {
    if (project == null || project.isEmpty()) {
      return false;
    }
    for (int i = 0; i < project.length(); i++) {
      char c = project.charAt(i);
      if (c < '0' || c > '9') {
        return false;
      }
    }
    return true;
  }

  /**
   * Builds the error message for a resolved instance that is not allowed, including a hint when the
   * TXT record uses a project number while no allowed target does.
   */
  String disallowedMessage(String domainName, InstanceName instanceName) {
    String message =
        String.format(
            "TXT record for \"%s\" points to %s, which is not an allowed target",
            domainName, instanceName);
    // AlloyDB write endpoint TXT records name the project by number, while users often write the
    // project ID. Matching is exact, so point out the likely mismatch.
    if (isProjectNumber(instanceName.getProject()) && !hasProjectNumber()) {
      message +=
          String.format(
              "; the record names the project by number, so allowed targets must too"
                  + " (e.g. projects/%s) rather than by project ID",
              instanceName.getProject());
    }
    return message;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof DnsAllowlist)) {
      return false;
    }
    DnsAllowlist that = (DnsAllowlist) o;
    return Objects.equals(targets, that.targets);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(targets);
  }

  private static final class Target {
    private final String project;
    private final String location;
    private final String cluster;
    private final String instance;

    Target(String project, String location, String cluster, String instance) {
      this.project = project;
      this.location = location;
      this.cluster = cluster;
      this.instance = instance;
    }

    boolean matches(InstanceName instanceName) {
      if (!project.equals(instanceName.getProject())) {
        return false;
      }
      if (cluster != null
          && (!location.equals(instanceName.getLocation())
              || !cluster.equals(instanceName.getCluster()))) {
        return false;
      }
      return instance == null || instance.equals(instanceName.getInstance());
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) {
        return true;
      }
      if (!(o instanceof Target)) {
        return false;
      }
      Target that = (Target) o;
      return Objects.equals(project, that.project)
          && Objects.equals(location, that.location)
          && Objects.equals(cluster, that.cluster)
          && Objects.equals(instance, that.instance);
    }

    @Override
    public int hashCode() {
      return Objects.hash(project, location, cluster, instance);
    }
  }
}
