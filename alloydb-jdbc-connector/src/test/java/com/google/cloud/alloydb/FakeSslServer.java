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
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.KeyStore.PasswordProtection;
import java.security.KeyStore.PrivateKeyEntry;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedKeyManager;

class FakeSslServer {

  private static final String TLS_1_3 = "TLSv1.3";
  private static final String X_509 = "X.509";
  private static final String ROOT_CA_CERT = "rootCaCert";
  private static final int IO_TIMEOUT_MS = 30000;
  private static final MetadataExchangeResponse OK_RESPONSE =
      MetadataExchangeResponse.newBuilder().setResponseCode(ResponseCode.OK).build();
  private String message;
  private final X509ExtendedKeyManager defaultKeyManager;
  private final SwappableKeyManager keyManager;
  private Thread thread;
  private volatile SSLServerSocket serverSocket;
  private volatile boolean stopped;
  private volatile MetadataExchangeResponse metadataExchangeResponse = OK_RESPONSE;

  FakeSslServer(String message) {
    this(
        message,
        TestCertificates.INSTANCE.getServerCertificate(),
        TestCertificates.INSTANCE.getServerKey().getPrivate());
  }

  FakeSslServer(String message, X509Certificate serverCertificate, PrivateKey serverKey) {
    this.message = message;
    this.defaultKeyManager = buildKeyManager(serverCertificate, serverKey);
    this.keyManager = new SwappableKeyManager(defaultKeyManager);
  }

  /** Replaces the certificate and private key served for subsequent TLS handshakes. */
  void setServerCredentials(X509Certificate serverCertificate, PrivateKey serverKey) {
    this.keyManager.setDelegate(buildKeyManager(serverCertificate, serverKey));
  }

  /** Restores the certificate and private key the server started with. */
  void resetServerCredentials() {
    this.keyManager.setDelegate(defaultKeyManager);
  }

  /** Makes every subsequent metadata exchange fail with the given error. */
  void failMetadataExchange(String error) {
    this.metadataExchangeResponse =
        MetadataExchangeResponse.newBuilder()
            .setResponseCode(ResponseCode.ERROR)
            .setError(error)
            .build();
  }

  /** Restores the default behavior of accepting every metadata exchange. */
  void succeedMetadataExchange() {
    this.metadataExchangeResponse = OK_RESPONSE;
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

                KeyManager[] keyManagers = new KeyManager[] {keyManager};
                TrustManager[] trustManagers = initializeTrustManager(signingCaCert);

                SSLContext sslContext = SSLContext.getInstance(TLS_1_3);
                sslContext.init(keyManagers, trustManagers, new SecureRandom());
                SSLServerSocketFactory sslServerSocketFactory = sslContext.getServerSocketFactory();
                SSLServerSocket sslServerSocket =
                    (SSLServerSocket) sslServerSocketFactory.createServerSocket();
                sslServerSocket.setReuseAddress(true);
                sslServerSocket.bind(new InetSocketAddress(InetAddress.getByName(ip), 5433), 5);
                sslServerSocket.setNeedClientAuth(true);
                this.serverSocket = sslServerSocket;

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
                if (!stopped) {
                  throw new RuntimeException(e);
                }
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
    MetadataExchangeResponse response = metadataExchangeResponse;
    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    out.writeInt(response.getSerializedSize());
    out.write(response.toByteArray());
    out.flush();

    // Send message to the client.
    out.write(message.getBytes(UTF_8));
    out.flush();
  }

  void stop() {
    this.stopped = true;
    if (this.serverSocket != null) {
      try {
        this.serverSocket.close();
      } catch (IOException ignored) {
        // Ignore close errors during test teardown.
      }
    }
    if (this.thread != null) {
      this.thread.interrupt();
    }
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

  private X509ExtendedKeyManager buildKeyManager(
      X509Certificate serverCertificate, PrivateKey serverKey) {
    try {
      return (X509ExtendedKeyManager)
          initializeKeyManager(new Certificate[] {serverCertificate}, serverKey)[0];
    } catch (GeneralSecurityException | IOException e) {
      throw new IllegalStateException("Failed to initialize test server key manager.", e);
    }
  }

  private static final class SwappableKeyManager extends X509ExtendedKeyManager {

    private volatile X509ExtendedKeyManager delegate;

    SwappableKeyManager(X509ExtendedKeyManager delegate) {
      this.delegate = delegate;
    }

    void setDelegate(X509ExtendedKeyManager delegate) {
      this.delegate = delegate;
    }

    @Override
    public String[] getClientAliases(String keyType, Principal[] issuers) {
      return delegate.getClientAliases(keyType, issuers);
    }

    @Override
    public String chooseClientAlias(String[] keyType, Principal[] issuers, Socket socket) {
      return delegate.chooseClientAlias(keyType, issuers, socket);
    }

    @Override
    public String[] getServerAliases(String keyType, Principal[] issuers) {
      return delegate.getServerAliases(keyType, issuers);
    }

    @Override
    public String chooseServerAlias(String keyType, Principal[] issuers, Socket socket) {
      return delegate.chooseServerAlias(keyType, issuers, socket);
    }

    @Override
    public X509Certificate[] getCertificateChain(String alias) {
      return delegate.getCertificateChain(alias);
    }

    @Override
    public PrivateKey getPrivateKey(String alias) {
      return delegate.getPrivateKey(alias);
    }

    @Override
    public String chooseEngineClientAlias(String[] keyType, Principal[] issuers, SSLEngine engine) {
      return delegate.chooseEngineClientAlias(keyType, issuers, engine);
    }

    @Override
    public String chooseEngineServerAlias(String keyType, Principal[] issuers, SSLEngine engine) {
      return delegate.chooseEngineServerAlias(keyType, issuers, engine);
    }
  }
}
