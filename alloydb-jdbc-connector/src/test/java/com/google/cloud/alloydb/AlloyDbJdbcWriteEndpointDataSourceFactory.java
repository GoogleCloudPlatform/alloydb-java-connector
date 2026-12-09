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

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class AlloyDbJdbcWriteEndpointDataSourceFactory {

  public static final String ALLOYDB_DB = System.getenv("ALLOYDB_DB");
  public static final String ALLOYDB_USER = System.getenv("ALLOYDB_USER");
  public static final String ALLOYDB_PASS = System.getenv("ALLOYDB_PASS");
  public static final String ALLOYDB_PSA_WRITE_ENDPOINT =
      System.getenv("ALLOYDB_PSA_WRITE_ENDPOINT");
  public static final String ALLOYDB_PSA_WRITE_ENDPOINT_TARGET =
      System.getenv("ALLOYDB_PSA_WRITE_ENDPOINT_TARGET");

  static HikariDataSource createDataSource() {
    HikariConfig config = new HikariConfig();

    config.setJdbcUrl(
        String.format("jdbc:postgresql://%s/%s", ALLOYDB_PSA_WRITE_ENDPOINT, ALLOYDB_DB));
    config.setUsername(ALLOYDB_USER);
    config.setPassword(ALLOYDB_PASS);
    config.addDataSourceProperty("socketFactory", "com.google.cloud.alloydb.SocketFactory");
    if (ALLOYDB_PSA_WRITE_ENDPOINT_TARGET != null) {
      config.addDataSourceProperty(
          ConnectionConfig.ALLOYDB_DNS_ALLOWED_TARGETS, ALLOYDB_PSA_WRITE_ENDPOINT_TARGET);
    }

    return new HikariDataSource(config);
  }
}
