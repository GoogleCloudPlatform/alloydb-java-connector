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
import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.Assert.assertThrows;

import com.google.cloud.alloydb.connectors.v1.MetadataExchangeResponse;
import com.google.cloud.alloydb.connectors.v1.MetadataExchangeResponse.ResponseCode;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.security.Provider;
import org.junit.Test;

/**
 * Unit tests for JSSE provider selection.
 *
 * <p>These pass the provider in rather than resolving it, so that both the available and the
 * unavailable platform can be tested on any machine and without loading a native library. {@link
 * ConnectionSocketConscryptTest} exercises the same code path with the real Conscrypt provider and
 * a real handshake.
 */
public class ConnectionSocketTest {

  /** A platform where Conscrypt's native library will not load. */
  private static final Provider UNAVAILABLE = null;

  /** A JRE whose own JSSE provider has no ML-KEM, so AUTO has a gap to fill. */
  private static final String PRE_PQC_JRE = "21";

  /** A JRE that negotiates ML-KEM natively via JEP 527, so AUTO has no gap to fill. */
  private static final String PQC_JRE = "27";

  @Test
  public void selectProvider_jdkUsesTheJreDefault() {
    Provider provider =
        ConnectionSocket.selectProvider(
            TlsProvider.JDK, new StubSslProvider("Conscrypt"), PRE_PQC_JRE);

    // Null means the JRE's default provider. JDK must ignore Conscrypt even when it is usable.
    assertThat(provider).isNull();
  }

  @Test
  public void selectProvider_autoPrefersConscrypt() {
    Provider conscrypt = new StubSslProvider("Conscrypt");

    Provider provider = ConnectionSocket.selectProvider(TlsProvider.AUTO, conscrypt, PRE_PQC_JRE);

    assertThat(provider).isSameInstanceAs(conscrypt);
  }

  @Test
  public void selectProvider_autoFallsBackToTheJreProvider() {
    Provider provider = ConnectionSocket.selectProvider(TlsProvider.AUTO, UNAVAILABLE, PRE_PQC_JRE);

    assertThat(provider).isNull();
  }

  @Test
  public void selectProvider_autoFallsBackWhenProviderCannotServeTls13() {
    // Available, but offers no TLSv1.3 SSLContext service.
    Provider provider =
        ConnectionSocket.selectProvider(TlsProvider.AUTO, new EmptyProvider("X"), PRE_PQC_JRE);

    assertThat(provider).isNull();
  }

  @Test
  public void selectProvider_conscryptRequiredAndPresent() {
    Provider conscrypt = new StubSslProvider("Conscrypt");

    Provider provider =
        ConnectionSocket.selectProvider(TlsProvider.CONSCRYPT, conscrypt, PRE_PQC_JRE);

    assertThat(provider).isSameInstanceAs(conscrypt);
  }

  @Test
  public void selectProvider_conscryptRequiredButUnavailableFailsClosed() {
    UserConfigException ex =
        assertThrows(
            UserConfigException.class,
            () -> ConnectionSocket.selectProvider(TlsProvider.CONSCRYPT, UNAVAILABLE, PRE_PQC_JRE));

    assertThat(ex).hasMessageThat().contains("unavailable on this platform");
    assertThat(ex).hasMessageThat().contains(ConnectionConfig.ALLOYDB_TLS_PROVIDER);
  }

  @Test
  public void selectProvider_conscryptRequiredButNoTls13FailsClosed() {
    Provider noTls13 = new EmptyProvider("Conscrypt");

    UserConfigException ex =
        assertThrows(
            UserConfigException.class,
            () -> ConnectionSocket.selectProvider(TlsProvider.CONSCRYPT, noTls13, PRE_PQC_JRE));

    assertThat(ex).hasMessageThat().contains("cannot provide a TLSv1.3 SSLContext");
  }

  /**
   * A provider that serves the SSLContext but not the trust manager is no more usable than one that
   * serves neither: initializeTrustManager asks the same provider for a PKIX TrustManagerFactory,
   * and the resulting NoSuchAlgorithmException would surface as an opaque RuntimeException from
   * buildSocket rather than as a fallback or a user error.
   */
  @Test
  public void selectProvider_autoFallsBackWhenProviderHasNoTrustManagerFactory() {
    Provider provider =
        ConnectionSocket.selectProvider(
            TlsProvider.AUTO, new SslOnlyProvider("Conscrypt"), PRE_PQC_JRE);

    assertThat(provider).isNull();
  }

  @Test
  public void selectProvider_conscryptRequiredButNoTrustManagerFactoryFailsClosed() {
    Provider sslOnly = new SslOnlyProvider("Conscrypt");

    UserConfigException ex =
        assertThrows(
            UserConfigException.class,
            () -> ConnectionSocket.selectProvider(TlsProvider.CONSCRYPT, sslOnly, PRE_PQC_JRE));

    assertThat(ex).hasMessageThat().contains("cannot provide a PKIX TrustManagerFactory");
    assertThat(ex).hasMessageThat().contains(ConnectionConfig.ALLOYDB_TLS_PROVIDER);
  }

  /**
   * The gap-filling rule: AUTO exists to supply ML-KEM where the JRE cannot, so on a JRE that
   * negotiates it natively (JEP 527) AUTO stays on the default provider rather than substituting a
   * different TLS stack to deliver what the JRE already delivers.
   */
  @Test
  public void selectProvider_autoPrefersTheJreOnAJreWithItsOwnPqc() {
    Provider conscrypt = new StubSslProvider("Conscrypt");

    Provider provider = ConnectionSocket.selectProvider(TlsProvider.AUTO, conscrypt, PQC_JRE);

    assertThat(provider).isNull();
  }

  /**
   * And it must not even resolve Conscrypt there. Loading the native library is the expensive part
   * of this feature, so a JRE that needs no help must not pay for it. The supplier throwing is how
   * this test detects the load: a passing run never calls it.
   */
  @Test
  public void selectProvider_autoDoesNotResolveConscryptOnAJreWithItsOwnPqc() {
    for (String version : new String[] {"25.0.5.1", "27"}) {
      Provider provider =
          ConnectionSocket.selectProvider(
              TlsProvider.AUTO,
              () -> {
                throw new AssertionError("Conscrypt must not be resolved on JDK " + version);
              },
              version);

      assertWithMessage(version).that(provider).isNull();
    }
  }

  /**
   * CONSCRYPT is an explicit choice rather than a gap to be filled, so the JRE's own support does
   * not override it. Keeping this true is also what lets Conscrypt be exercised on a new JRE.
   */
  @Test
  public void selectProvider_conscryptIsHonoredOnAJreWithItsOwnPqc() {
    Provider conscrypt = new StubSslProvider("Conscrypt");

    Provider provider = ConnectionSocket.selectProvider(TlsProvider.CONSCRYPT, conscrypt, PQC_JRE);

    assertThat(provider).isSameInstanceAs(conscrypt);
  }

  /** JDK is unaffected by the rule in either direction. */
  @Test
  public void selectProvider_jdkUsesTheJreDefaultOnAJreWithItsOwnPqc() {
    Provider provider =
        ConnectionSocket.selectProvider(TlsProvider.JDK, new StubSslProvider("Conscrypt"), PQC_JRE);

    assertThat(provider).isNull();
  }

  @Test
  public void selectProvider_autoKeepsConscryptOnEitherSideOfTheBackport() {
    Provider conscrypt = new StubSslProvider("Conscrypt");
    for (String version : new String[] {"25.0.4.1", "26.0.2.1"}) {
      Provider provider = ConnectionSocket.selectProvider(TlsProvider.AUTO, conscrypt, version);
      assertWithMessage(version).that(provider).isSameInstanceAs(conscrypt);
    }
  }

  @Test
  public void jreSupportsPqc_recognizesJep527AndTheJdk25Backport() {
    for (String version :
        new String[] {"25.0.5", "25.0.5.1", "25.0.5+8-LTS", "25.0.10", "27", "27.0.1", "28-ea"}) {
      assertWithMessage(version).that(ConnectionSocket.jreSupportsPqc(version)).isTrue();
    }
  }

  @Test
  public void jreSupportsPqc_excludesEarlierUpdatesAndJdk26() {
    for (String version :
        new String[] {"1.8.0_462", "11", "21", "24", "25", "25.0.4.1", "26", "26.0.2"}) {
      assertWithMessage(version).that(ConnectionSocket.jreSupportsPqc(version)).isFalse();
    }
  }

  /** An unreadable version must read as "no native ML-KEM", so that AUTO still offers Conscrypt. */
  @Test
  public void jreSupportsPqc_unparseableLeavesConscryptEligible() {
    for (String version :
        new String[] {"", "garbage", "25.0", "25.0.x", "25.0.999999999999", "27.x"}) {
      assertWithMessage(version).that(ConnectionSocket.jreSupportsPqc(version)).isFalse();
    }
  }

  @Test
  public void readMetadataExchangeResponse_readsAValidResponse() throws IOException {
    byte[] body =
        MetadataExchangeResponse.newBuilder()
            .setResponseCode(ResponseCode.OK)
            .build()
            .toByteArray();

    byte[] response = read(frame(body.length, body));

    assertThat(MetadataExchangeResponse.parseFrom(response).getResponseCode())
        .isEqualTo(ResponseCode.OK);
  }

  @Test
  public void readMetadataExchangeResponse_acceptsTheLargestAllowedResponse() throws IOException {
    byte[] body = new byte[ConnectionSocket.MAX_METADATA_EXCHANGE_RESPONSE_SIZE];

    byte[] response = read(frame(body.length, body));

    assertThat(response).hasLength(ConnectionSocket.MAX_METADATA_EXCHANGE_RESPONSE_SIZE);
  }

  /** A length of 2^31 or more is negative as a Java int, and must not reach the allocation. */
  @Test
  public void readMetadataExchangeResponse_rejectsANegativeLength() throws IOException {
    byte[] frame = frame(0xffffffff, new byte[0]);

    MetadataExchangeException ex = assertThrows(MetadataExchangeException.class, () -> read(frame));

    assertThat(ex).hasMessageThat().contains("4294967295");
  }

  /** An unbounded length would let a server force an allocation of up to 2 GiB. */
  @Test
  public void readMetadataExchangeResponse_rejectsAnOversizedLength() throws IOException {
    for (int length :
        new int[] {ConnectionSocket.MAX_METADATA_EXCHANGE_RESPONSE_SIZE + 1, Integer.MAX_VALUE}) {
      byte[] frame = frame(length, new byte[0]);

      MetadataExchangeException ex =
          assertThrows(MetadataExchangeException.class, () -> read(frame));

      assertThat(ex).hasMessageThat().contains(String.valueOf(length));
    }
  }

  @Test
  public void readMetadataExchangeResponse_rejectsAnEmptyResponse() throws IOException {
    byte[] frame = frame(0, new byte[0]);

    assertThrows(MetadataExchangeException.class, () -> read(frame));
  }

  @Test
  public void readMetadataExchangeResponse_failsOnATruncatedResponse() throws IOException {
    byte[] frame = frame(16, new byte[] {0x08, 0x01});

    assertThrows(EOFException.class, () -> read(frame));
  }

  /** Bytes after the response belong to the database protocol, so they must be left unread. */
  @Test
  public void readMetadataExchangeResponse_doesNotReadPastTheResponse() throws IOException {
    byte[] body = new byte[] {0x08, 0x01};
    byte[] trailing = new byte[] {'R', 0, 0, 0, 8};
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    buf.write(frame(body.length, body));
    buf.write(trailing);
    ByteArrayInputStream in = new ByteArrayInputStream(buf.toByteArray());

    assertThat(ConnectionSocket.readMetadataExchangeResponse(in)).isEqualTo(body);

    assertThat(in.available()).isEqualTo(trailing.length);
  }

  /** Builds a metadata exchange frame: a 4-byte big-endian length, then the body. */
  private static byte[] frame(int length, byte[] body) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    DataOutputStream out = new DataOutputStream(buf);
    out.writeInt(length);
    out.write(body);
    return buf.toByteArray();
  }

  private static byte[] read(byte[] frame) throws IOException {
    return ConnectionSocket.readMetadataExchangeResponse(new ByteArrayInputStream(frame));
  }

  // --- JCA Provider stubs ---

  /** A provider offering both services the connector asks a non-default provider for. */
  public static class StubSslProvider extends Provider {
    @SuppressWarnings("deprecation") // The (String, double, String) constructor works on Java 8.
    public StubSslProvider(String name) {
      super(name, 1.0, "Stub SSL provider for connector testing");
      put("SSLContext.TLSv1.3", StubSslContextSpi.class.getName());
      put("TrustManagerFactory.PKIX", StubTrustManagerFactorySpi.class.getName());
    }
  }

  /**
   * A provider offering the SSLContext but no TrustManagerFactory, as Conscrypt does by default.
   */
  public static class SslOnlyProvider extends Provider {
    @SuppressWarnings("deprecation") // The (String, double, String) constructor works on Java 8.
    public SslOnlyProvider(String name) {
      super(name, 1.0, "Stub provider without a TrustManagerFactory service");
      put("SSLContext.TLSv1.3", StubSslContextSpi.class.getName());
    }
  }

  /** A provider that offers no services, standing in for one that cannot serve TLSv1.3. */
  public static class EmptyProvider extends Provider {
    @SuppressWarnings("deprecation") // The (String, double, String) constructor works on Java 8.
    public EmptyProvider(String name) {
      super(name, 1.0, "Stub provider without an SSLContext service");
    }
  }

  public static class StubTrustManagerFactorySpi extends javax.net.ssl.TrustManagerFactorySpi {
    public StubTrustManagerFactorySpi() {}

    @Override
    protected void engineInit(java.security.KeyStore ks) {}

    @Override
    protected void engineInit(javax.net.ssl.ManagerFactoryParameters spec) {}

    @Override
    protected javax.net.ssl.TrustManager[] engineGetTrustManagers() {
      return new javax.net.ssl.TrustManager[0];
    }
  }

  public static class StubSslContextSpi extends javax.net.ssl.SSLContextSpi {
    public StubSslContextSpi() {}

    @Override
    protected void engineInit(
        javax.net.ssl.KeyManager[] km,
        javax.net.ssl.TrustManager[] tm,
        java.security.SecureRandom sr) {}

    @Override
    protected javax.net.ssl.SSLSocketFactory engineGetSocketFactory() {
      return null;
    }

    @Override
    protected javax.net.ssl.SSLServerSocketFactory engineGetServerSocketFactory() {
      return null;
    }

    @Override
    protected javax.net.ssl.SSLEngine engineCreateSSLEngine() {
      return null;
    }

    @Override
    protected javax.net.ssl.SSLEngine engineCreateSSLEngine(String host, int port) {
      return null;
    }

    @Override
    protected javax.net.ssl.SSLSessionContext engineGetServerSessionContext() {
      return null;
    }

    @Override
    protected javax.net.ssl.SSLSessionContext engineGetClientSessionContext() {
      return null;
    }
  }
}
