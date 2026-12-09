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
import static org.junit.Assume.assumeFalse;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ITWriteEndpointTest {

  private HikariDataSource dataSource;

  @Before
  public void setUp() {
    String writeEndpoint = AlloyDbJdbcWriteEndpointDataSourceFactory.ALLOYDB_PSA_WRITE_ENDPOINT;
    assumeFalse(
        "ALLOYDB_PSA_WRITE_ENDPOINT is not set", writeEndpoint == null || writeEndpoint.isEmpty());
    String writeEndpointTarget =
        AlloyDbJdbcWriteEndpointDataSourceFactory.ALLOYDB_PSA_WRITE_ENDPOINT_TARGET;
    if (writeEndpointTarget == null || writeEndpointTarget.isEmpty()) {
      throw new IllegalStateException("ALLOYDB_PSA_WRITE_ENDPOINT_TARGET is not set");
    }
    this.dataSource = AlloyDbJdbcWriteEndpointDataSourceFactory.createDataSource();
  }

  @After
  public void tearDown() {
    if (this.dataSource != null) {
      dataSource.close();
    }
  }

  @Test
  public void testWriteEndpointReadWrite() throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      // TEMP TABLE is isolated to this session's pg_temp schema (safe across concurrent CI runs)
      // and still requires a read-write primary (PostgreSQL rejects CREATE TEMP TABLE on standbys).
      try (PreparedStatement createStmt =
          connection.prepareStatement(
              "CREATE TEMP TABLE write_endpoint_e2e_test ("
                  + "id SERIAL PRIMARY KEY, val TEXT NOT NULL)")) {
        createStmt.execute();
      }
      try {
        int insertedId;
        try (PreparedStatement insertStmt =
            connection.prepareStatement(
                "INSERT INTO write_endpoint_e2e_test (val) VALUES (?) RETURNING id")) {
          insertStmt.setString(1, "hello-write-endpoint");
          try (ResultSet rs = insertStmt.executeQuery()) {
            rs.next();
            insertedId = rs.getInt(1);
          }
        }
        try (PreparedStatement selectStmt =
            connection.prepareStatement("SELECT val FROM write_endpoint_e2e_test WHERE id = ?")) {
          selectStmt.setInt(1, insertedId);
          try (ResultSet rs = selectStmt.executeQuery()) {
            rs.next();
            assertThat(rs.getString(1)).isEqualTo("hello-write-endpoint");
          }
        }
      } finally {
        try (PreparedStatement dropStmt =
            connection.prepareStatement("DROP TABLE IF EXISTS write_endpoint_e2e_test")) {
          dropStmt.execute();
        }
      }
    }
  }
}
