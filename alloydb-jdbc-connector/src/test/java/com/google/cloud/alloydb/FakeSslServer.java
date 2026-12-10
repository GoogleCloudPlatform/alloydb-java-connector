/*
 * Copyright 2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.cloud.alloydb;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.cloud.alloydb.connectors.v1.MetadataExchangeResponse;
import com.google.cloud.alloydb.connectors.v1.MetadataExchangeResponse.ResponseCode;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.security.KeyStore;
import java.security.KeyStore.PasswordProtection;
import java.security.KeyStore.PrivateKeyEntry;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;

class FakeSslServer {

  private static final String TLS_1_3 = "TLSv1.3";
  private static final String X_509 = "X.509";
  private static final String ROOT_CA_CERT = "rootCaCert";
  private static final int IO_TIMEOUT_MS = 30000;
  private static final MetadataExchangeResponse OK_RESPONSE =
      MetadataExchangeResponse.newBuilder().setResponseCode(ResponseCode.OK).build();
  private String message;
  private Thread thread;
  private volatile MetadataExchangeResponse metadataExchangeResponse = OK_RESPONSE;
  private volatile byte[] rawMetadataExchangeResponse;
  private volatile boolean pipelineMessage;
  private volatile CountDownLatch clientClosed = new CountDownLatch(1);

  FakeSslServer(String message) {
    this.message = message;
  }

  /** Makes every subsequent metadata exchange fail with the given error. */
  void failMetadataExchange(String error) {
    this.metadataExchangeResponse =
        MetadataExchangeResponse.newBuilder()
            .setResponseCode(ResponseCode.ERROR)
            .setError(error)
            .build();
  }

  /**
   * Makes every subsequent metadata exchange answer with the given bytes in place of a framed
   * response, then wait for the client to close the connection. {@link #awaitClientClose} reports
   * whether it did.
   */
  void respondToMetadataExchangeWith(byte[] rawResponse) {
    this.clientClosed = new CountDownLatch(1);
    this.rawMetadataExchangeResponse = rawResponse;
  }

  /** Whether the client closed a connection given a raw response within the timeout. */
  boolean awaitClientClose(long timeout, TimeUnit unit) throws InterruptedException {
    return clientClosed.await(timeout, unit);
  }

  /**
   * Makes the server send its message in the same write as the metadata exchange response, so the
   * two arrive together, as pipelined database protocol bytes would.
   */
  void pipelineMessage() {
    this.pipelineMessage = true;
  }

  /** Restores the default behavior of accepting every metadata exchange. */
  void succeedMetadataExchange() {
    this.metadataExchangeResponse = OK_RESPONSE;
    this.rawMetadataExchangeResponse = null;
    this.pipelineMessage = false;
  }

  int start(final String ip) throws InterruptedException {
    final CountDownLatch countDownLatch = new CountDownLatch(1);
    final AtomicInteger pickedPort = new AtomicInteger();

    this.thread =
        new Thread(
            () -> {
              try {
                final X509Certificate signingCaCert =
                    TestCertificates.INSTANCE.getRootCertificate();

                KeyManager[] keyManagers =
                    initializeKeyManager(
                        new Certificate[] {TestCertificates.INSTANCE.getServerCertificate()},
                        TestCertificates.INSTANCE.getServerKey().getPrivate());
                TrustManager[] trustManagers = initializeTrustManager(signingCaCert);

                SSLContext sslContext = SSLContext.getInstance(TLS_1_3);
                sslContext.init(keyManagers, trustManagers, new SecureRandom());
                SSLServerSocketFactory sslServerSocketFactory = sslContext.getServerSocketFactory();
                SSLServerSocket sslServerSocket =
                    (SSLServerSocket)
                        sslServerSocketFactory.createServerSocket(
                            5433, 5, InetAddress.getByName(ip));
                sslServerSocket.setNeedClientAuth(true);

                pickedPort.set(sslServerSocket.getLocalPort());
                countDownLatch.countDown();
                for (; ; ) {
                  // accept() failures are still fatal, as they mean the server itself is done.
                  SSLSocket socket = (SSLSocket) sslServerSocket.accept();
                  // One connection per thread. A test may abandon a connection on purpose -- a
                  // client that rejects the server certificate never completes the metadata
                  // exchange -- and this server is shared by every test in a class, so neither a
                  // failure nor a read that sits until IO_TIMEOUT_MS may hold up the next test.
                  Thread worker = new Thread(() -> serveQuietly(socket));
                  worker.setDaemon(true);
                  worker.start();
                }
              } catch (Exception e) {
                throw new RuntimeException(e);
              }
            });
    this.thread.start();

    countDownLatch.await();

    return pickedPort.get();
  }

  private void serveQuietly(SSLSocket socket) {
    try {
      serve(socket);
    } catch (Exception e) {
      // Nothing useful to do: this connection is finished either way, and a test may well have
      // arranged the failure.
    } finally {
      try {
        socket.close();
      } catch (IOException ignored) {
        // Already failing; the socket is going away regardless.
      }
    }
  }

  private void serve(SSLSocket socket) throws IOException {
    socket.startHandshake();

    // Metadata exchange.
    socket.setSoTimeout(IO_TIMEOUT_MS);
    DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
    int reqSize = in.readInt();
    byte[] reqData = new byte[reqSize];
    in.readFully(reqData);
    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

    byte[] rawResponse = rawMetadataExchangeResponse;
    if (rawResponse != null) {
      CountDownLatch closed = clientClosed;
      out.write(rawResponse);
      out.flush();
      // The client should reject the response and close the connection, which reads here as the
      // end of the stream. A client that leaks the socket leaves this read waiting instead.
      while (in.read() != -1) {
        // Discard anything else the client sends.
      }
      closed.countDown();
      return;
    }

    MetadataExchangeResponse response = metadataExchangeResponse;
    out.writeInt(response.getSerializedSize());
    out.write(response.toByteArray());
    if (!pipelineMessage) {
      out.flush();
    }

    // Send message to the client.
    out.write(message.getBytes(UTF_8));
    out.flush();
  }

  void stop() {
    this.thread.interrupt();
  }

  private TrustManager[] initializeTrustManager(X509Certificate caCertificate)
      throws KeyStoreException, IOException, NoSuchAlgorithmException, CertificateException {
    KeyStore trustedKeyStore = KeyStore.getInstance(KeyStore.getDefaultType());
    trustedKeyStore.load(
        null, // don't load the key store from an input stream
        null // there is no password
        );
    trustedKeyStore.setCertificateEntry(ROOT_CA_CERT, caCertificate);
    TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(X_509);
    trustManagerFactory.init(trustedKeyStore);
    return trustManagerFactory.getTrustManagers();
  }

  private KeyManager[] initializeKeyManager(Certificate[] chainArray, PrivateKey privateKey)
      throws KeyStoreException,
          IOException,
          NoSuchAlgorithmException,
          CertificateException,
          UnrecoverableKeyException {
    KeyStore clientAuthenticationKeyStore = KeyStore.getInstance(KeyStore.getDefaultType());
    clientAuthenticationKeyStore.load(
        null, // don't load the key store from an input stream
        null // there is no password
        );

    PrivateKeyEntry privateKeyEntry = new PrivateKeyEntry(privateKey, chainArray);
    clientAuthenticationKeyStore.setEntry(
        "serverCert", privateKeyEntry, new PasswordProtection(new char[0]) /* no password */);
    KeyManagerFactory keyManagerFactory =
        KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
    keyManagerFactory.init(clientAuthenticationKeyStore, new char[0] /* no password */);
    return keyManagerFactory.getKeyManagers();
  }
}
