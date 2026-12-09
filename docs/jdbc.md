# Connecting to AlloyDB using JDBC

## Setup and Usage

### Adding the Connector as a Dependency

You'll need to add the Connector and the appropriate [Postgres Driver][pg-driver] in your
list of dependencies.

[pg-driver]: https://mvnrepository.com/artifact/org.postgresql/postgresql

#### Maven

Include the following in the project's `pom.xml`:

<!-- {x-version-update-start:alloydb-jdbc-connector:released} -->
```maven-pom
<!-- Add the connector with the latest version -->
<dependency>
  <groupId>com.google.cloud</groupId>
  <artifactId>alloydb-jdbc-connector</artifactId>
  <version>1.4.1</version>
</dependency>
```
<!-- {x-version-update-end} -->

```maven-pom
<!-- Add the driver with the latest version -->
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
  <version>42.6.0</version>
</dependency>
```

#### Gradle

Include the following the project's `gradle.build`

<!-- {x-version-update-start:alloydb-jdbc-connector:released} -->
```gradle
// Add connector with the latest version
implementation group: 'com.google.cloud', name: 'alloydb-jdbc-connector', version: '1.4.1'
```
<!-- {x-version-update-end} -->

```gradle
// Add driver with the latest version
implementation group: 'org.postgresql', name: 'postgresql', version: '42.6.0'
```

### Building an uber-jar

The connector depends on [dnsjava](https://github.com/dnsjava/dnsjava), which is
a multi-release jar. If you package your application as an uber-jar (for
example with the Maven Shade Plugin) and run it on Java 18 or later, either
exclude dnsjava's name-resolution service file or mark the uber-jar as
multi-release. Otherwise every hostname lookup in the application fails with
`java.util.ServiceConfigurationError: java.net.spi.InetAddressResolverProvider`.

To exclude the service file with the Maven Shade Plugin:

```xml
<filter>
  <artifact>dnsjava:dnsjava</artifact>
  <excludes>
    <exclude>META-INF/services/java.net.spi.InetAddressResolverProvider</exclude>
  </excludes>
</filter>
```

To mark the uber-jar as multi-release instead, add `Multi-Release: true` to its
manifest.

### Configuring a Connection Pool

We recommend using [HikariCP][] for connection pooling. To use HikariCP with
the Java Connector, you will need to set the usual properties (e.g., JDBC URL,
username, password, etc) and you will need to set two Connector specific
properties:

[HikariCP]: https://github.com/brettwooldridge/HikariCP

- `socketFactory` should be set to `com.google.cloud.alloydb.SocketFactory`
- `alloydbInstanceName` should be set to the AlloyDB instance you want to
  connect to, e.g.:
```
projects/<PROJECT>/locations/<REGION>/clusters/<CLUSTER>/instances/<INSTANCE>
```

Basic configuration of a data source looks like this:

``` java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class ExampleApplication {

  private HikariDataSource dataSource;

  HikariDataSource getDataSource() {
    HikariConfig config = new HikariConfig();

    // There is no need to set a host on the JDBC URL
    // since the Connector will resolve the correct IP address.
    config.setJdbcUrl(String.format("jdbc:postgresql:///%s", System.getenv("ALLOYDB_DB")));
    config.setUsername(System.getenv("ALLOYDB_USER"));
    config.setPassword(System.getenv("ALLOYDB_PASS"));

    // Tell the driver to use the AlloyDB Java Connector's SocketFactory
    // when connecting to an instance/
    config.addDataSourceProperty("socketFactory",
        "com.google.cloud.alloydb.SocketFactory");
    // Tell the Java Connector which instance to connect to.
    config.addDataSourceProperty("alloydbInstanceName",
        System.getenv("ALLOYDB_INSTANCE_NAME"));

    this.dataSource = new HikariDataSource(config);
  }

  // Use DataSource as usual ...

}
```

See our [end to end test][e2e] for a full example.

See [About Pool Sizing][pool-sizing] for useful guidance on getting the best
performance from a connection pool.

[e2e]: https://github.com/GoogleCloudPlatform/alloydb-java-connector/blob/main/alloydb-jdbc-connector/src/test/java/com/google/cloud/alloydb/ITSocketFactoryTest.java
[pool-sizing]: https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing

### Automatic IAM Database Authentication

The Java Connector supports [IAM database authentication][iam-authn].

Make sure to
[configure your AlloyDB Instance to allow IAM authentication][configure-iam-authn]
and [add an IAM database user][add-iam-user]. Now, you can connect using
user or service account credentials instead of a password.
When setting up the connection, set the `alloydbEnableIAMAuth` connection property
to `true` and the `user` field should be formatted as follows:

- For an IAM user account, use the full user's email address,
e.g., `db-user@example.com`.
- For a service account, strip off the `.gserviceaccount.com` suffix, e.g.,
`my-sa@my-project.iam.gserviceaccount.com` should be `my-sa@my-project.iam`.

#### Example

```java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class ExampleApplication {

  private HikariDataSource dataSource;

  HikariDataSource getDataSource() {
    HikariConfig config = new HikariConfig();

    // There is no need to set a host on the JDBC URL
    // since the Connector will resolve the correct IP address.
    config.setJdbcUrl(String.format("jdbc:postgresql:///%s", System.getenv("ALLOYDB_DB")));
    config.setUsername(System.getenv("ALLOYDB_IAM_USER"));

    // Tell the driver to use the AlloyDB Java Connector's SocketFactory
    // when connecting to an instance
    config.addDataSourceProperty("socketFactory",
        "com.google.cloud.alloydb.SocketFactory");
    // Tell the Java Connector which instance to connect to.
    config.addDataSourceProperty("alloydbInstanceName",
        System.getenv("ALLOYDB_INSTANCE_NAME"));
    config.addDataSourceProperty("alloydbEnableIAMAuth", "true");

    this.dataSource = new HikariDataSource(config);
  }
  // Use DataSource as usual ...
}
```

[iam-authn]: https://cloud.google.com/alloydb/docs/manage-iam-authn
[configure-iam-authn]: https://cloud.google.com/alloydb/docs/manage-iam-authn#enable
[add-iam-user]: https://cloud.google.com/alloydb/docs/manage-iam-authn#create-user

### Service Account Impersonation

The Java Connector supports service account impersonation with the
`alloydbTargetPrincipal` JDBC connection property. When enabled,
all API requests are made impersonating the supplied service account.
The IAM principal must have the IAM role "Service Account Token Creator"
(i.e., `roles/iam.serviceAccounts.serviceAccountTokenCreator`) on the
service account provided in the `alloydbTargetPrincipal` property.

#### Example

``` java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class ExampleApplication {

  private HikariDataSource dataSource;

  HikariDataSource getDataSource() {
    HikariConfig config = new HikariConfig();

    // There is no need to set a host on the JDBC URL
    // since the Connector will resolve the correct IP address.
    config.setJdbcUrl(String.format("jdbc:postgresql:///%s", System.getenv("ALLOYDB_DB")));
    config.setUsername(System.getenv("ALLOYDB_USER"));
    config.setPassword(System.getenv("ALLOYDB_PASS"));

    // Tell the driver to use the AlloyDB Java Connector's SocketFactory
    // when connecting to an instance/
    config.addDataSourceProperty("socketFactory",
        "com.google.cloud.alloydb.SocketFactory");
    // Tell the Java Connector which instance to connect to.
    config.addDataSourceProperty("alloydbInstanceName",
        System.getenv("ALLOYDB_INSTANCE_NAME"));
    config.addDataSourceProperty("alloydbTargetPrincipal", 
        System.getenv("ALLOYDB_IMPERSONATED_USER"));

    this.dataSource = new HikariDataSource(config);
  }

  // Use DataSource as usual ...

}
```

#### Delegated Service Account Impersonation

In addition, the `alloydbDelegates` property controls impersonation delegation.
The value is a comma-separated list of service accounts containing chained
list of delegates required to grant the final access_token. If set,
the sequence of identities must have "Service Account Token Creator" capability
granted to the preceding identity. For example, if set to
`"serviceAccountB,serviceAccountC"`, the IAM principal must have the
Token Creator role on serviceAccountB. Then serviceAccountB must have the
Token Creator role on serviceAccountC. Finally, serviceAccountC must have the
Token Creator role on `alloydbTargetPrincipal`. If unset, the IAM principal
must have the Token Creator role on `alloydbTargetPrincipal`.

```java
config.addDataSourceProperty("alloydbTargetPrincipal",
    "TARGET_SERVICE_ACCOUNT");
config.addDataSourceProperty("alloydbDelegates", 
    "SERVICE_ACCOUNT_1,SERVICE_ACCOUNT_2");
```

In this example, the IAM principal impersonates SERVICE_ACCOUNT_1 which
impersonates SERVICE_ACCOUNT_2 which then impersonates the
TARGET_SERVICE_ACCOUNT.

### Admin API

#### Service Endpoint

The Java Connector supports setting the Admin API Service Endpoint with the
`alloydbAdminServiceEndpoint` JDBC connection property. This feature is
used by applications that need to connect to a Google Cloud API other
than the GCP public API.

The `alloydbAdminServiceEndpoint` property specifies a network address that
the AlloyDB API service uses to service the actual API requests,
for example `"googleapis.example.com:443"`.

If this option is not set, the connector will use the default service address
as follows:

```
DEFAULT_ENDPOINT = "alloydb.googleapis.com:443"
```

For more information, see the [underlying client library documentation][client-docs].

[client-docs]: https://cloud.google.com/java/docs/reference/google-cloud-alloydb/latest/com.google.cloud.alloydb.v1beta#alloydbadminclient_1

##### Example

```java
config.addDataSourceProperty("alloydbAdminServiceEndpoint",
    "NEW_API_SERVICE_ENDPOINT");
```

#### Quota project

The Java Connector supports setting the project ID for quota and billing
with the `alloydbQuotaProject` property. If not specified, defaults to the
project sourced from environment.

For more information, see the [documentation][quota-project-doc].

[quota-project-doc]: https://cloud.google.com/docs/quota/set-quota-project

##### Example

```java
config.addDataSourceProperty("alloydbQuotaProject", "PROJECT_NAME");
```

### Specifying IP Type

The `alloydbIpType` argument is used to specify the type of IP to be used. 
Options are: `PRIVATE` (default) and `PUBLIC`. For example, `alloydbIpType=PUBLIC` will 
use the instance's Public IP.

#### Example

```java
config.addDataSourceProperty("alloydbIpType", "PUBLIC");
```

### Write Endpoint (DNS)

You can connect using an AlloyDB write endpoint DNS name whose TXT record holds
the target instance URI by passing the write endpoint DNS name as the host in
the JDBC URL (without setting `alloydbInstanceName`) and setting
`alloydbDnsAllowedTargets` (or `ConnectorConfig.Builder.withDnsAllowedTargets`
for named connectors). Write endpoint DNS names only resolve from within the VPC
network of the cluster. If both `alloydbInstanceName` and a JDBC URL host are
set, `alloydbInstanceName` takes precedence.

`alloydbDnsAllowedTargets` lists the instances a DNS name may resolve to
(comma-separated), so that a tampered or misconfigured DNS record cannot
redirect connections to an unintended instance. Each target is an instance URI,
a cluster URI (allowing any instance in the cluster), or a project URI (allowing
any instance in the project):

```text
projects/PROJECT/locations/REGION/clusters/CLUSTER/instances/INSTANCE
projects/PROJECT/locations/REGION/clusters/CLUSTER
projects/PROJECT
```

AlloyDB write endpoint TXT records name the project by its **number** (for
example, `projects/123456789/...`), not its ID. Targets are compared exactly, so
they must also use the project number. Find it with
`gcloud projects describe PROJECT_ID --format='value(projectNumber)'`, or check
the record directly with `dig +short TXT <write-endpoint>` from within the VPC.

When `alloydbInstanceName` is not set, the connector reads the host of the JDBC
URL as a write endpoint DNS name and looks up its TXT record. Connections fail
when no allowed target is configured, when the host has no valid TXT record, or
when the TXT record points to an instance outside the allowed targets. Explicit
`alloydbInstanceName` connections are not restricted by
`alloydbDnsAllowedTargets`.

The connector periodically re-checks the TXT record every 30 seconds by default
(configurable via the `alloydbFailoverPeriod` connection property in
milliseconds — `30000` by default, `0` disables — or
`ConnectorConfig.Builder.withFailoverPeriod(Duration)` on a named connector).
When the TXT record points to a different allowed instance, for example after a
switchover or failover, the connector closes connections opened through that DNS
name so the connection pool can reconnect to the new primary. If the TXT record
points to a disallowed target, existing connections remain open.

```java
HikariConfig config = new HikariConfig();

config.setJdbcUrl(
    String.format("jdbc:postgresql://%s/%s", writeEndpoint, System.getenv("ALLOYDB_DB")));
config.setUsername(System.getenv("ALLOYDB_USER"));
config.setPassword(System.getenv("ALLOYDB_PASS"));

config.addDataSourceProperty("socketFactory", "com.google.cloud.alloydb.SocketFactory");
config.addDataSourceProperty(
    "alloydbDnsAllowedTargets",
    "projects/123456789/locations/us-central1/clusters/my-cluster");
// Optional: override the default 30000 ms (30s) DNS switchover check interval (0 disables).
config.addDataSourceProperty("alloydbFailoverPeriod", "10000");
```

## Configuration Reference

- See [Configuration Reference](configuration.md)
