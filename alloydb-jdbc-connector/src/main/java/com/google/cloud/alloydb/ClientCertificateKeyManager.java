/*
 * Copyright 2026 Google LLC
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

import java.net.Socket;
import java.security.Principal;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.X509ExtendedKeyManager;

/**
 * Presents the connector's one client certificate whenever the server asks for its key type.
 *
 * <p>Used under Conscrypt in place of the JRE's key manager. From JDK 27 the JRE's {@code SunX509}
 * key manager filters certificates by the peer's signature algorithms, and for a session it did not
 * create it reads them from {@code ExtendedSSLSession.getPeerSupportedSignatureAlgorithms}. That is
 * the TLS 1.3 {@code signature_algorithms} list, which omits PKCS#1 v1.5 schemes valid only on
 * certificates ({@code signature_algorithms_cert}), so a chain signed with {@code SHA256withRSA} is
 * discarded, no certificate is sent, and the server ends the handshake with {@code
 * certificate_required}.
 *
 * <p>There is nothing to choose between in any case: the connector holds exactly one certificate,
 * and whether the server accepts its signatures and issuer is the server's decision. Only the key
 * type is checked, because Conscrypt asks for an alias per key type it can sign with, and offering
 * a key it cannot sign with would fail the handshake less clearly than offering none.
 */
class ClientCertificateKeyManager extends X509ExtendedKeyManager {

  static final String ALIAS = "clientCert";

  private final X509Certificate[] certificateChain;
  private final PrivateKey privateKey;

  ClientCertificateKeyManager(List<X509Certificate> certificateChain, PrivateKey privateKey) {
    this.certificateChain = certificateChain.toArray(new X509Certificate[0]);
    this.privateKey = privateKey;
  }

  @Override
  public String chooseClientAlias(String[] keyTypes, Principal[] issuers, Socket socket) {
    return chooseClientAlias(keyTypes);
  }

  @Override
  public String chooseEngineClientAlias(String[] keyTypes, Principal[] issuers, SSLEngine engine) {
    return chooseClientAlias(keyTypes);
  }

  @Override
  public String[] getClientAliases(String keyType, Principal[] issuers) {
    return chooseClientAlias(new String[] {keyType}) == null ? null : new String[] {ALIAS};
  }

  @Override
  public X509Certificate[] getCertificateChain(String alias) {
    return ALIAS.equals(alias) ? certificateChain.clone() : null;
  }

  @Override
  public PrivateKey getPrivateKey(String alias) {
    return ALIAS.equals(alias) ? privateKey : null;
  }

  // The connector is only ever the client.

  @Override
  public String[] getServerAliases(String keyType, Principal[] issuers) {
    return null;
  }

  @Override
  public String chooseServerAlias(String keyType, Principal[] issuers, Socket socket) {
    return null;
  }

  @Override
  public String chooseEngineServerAlias(String keyType, Principal[] issuers, SSLEngine engine) {
    return null;
  }

  private String chooseClientAlias(String[] keyTypes) {
    if (keyTypes == null || Arrays.asList(keyTypes).contains(privateKey.getAlgorithm())) {
      return ALIAS;
    }
    return null;
  }
}
