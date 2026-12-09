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

/** Resolves a DNS domain name, such as an AlloyDB write endpoint, to the instance it points to. */
interface InstanceResolver {

  /**
   * Returns the instance that {@code domainName} points to.
   *
   * @throws IllegalArgumentException if {@code domainName} is not a well-formed domain name.
   * @throws IOException if the DNS lookup fails, or if the name does not have exactly one TXT
   *     record that holds an instance URI.
   */
  InstanceName resolve(String domainName) throws IOException;
}
