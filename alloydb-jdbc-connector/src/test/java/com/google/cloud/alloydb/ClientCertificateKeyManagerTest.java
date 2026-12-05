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

import java.security.Principal;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import javax.security.auth.x500.X500Principal;
import org.junit.Before;
import org.junit.Test;

/**
 * The key manager Conscrypt connections use. ConnectorTest covers it in a real mTLS handshake,
 * which on JDK 27 and later fails with the JRE's key manager instead.
 */
public class ClientCertificateKeyManagerTest {

  private static final String[] RSA_AND_EC = {"EC", "RSA"};
  private static final Principal[] ANOTHER_CA = {new X500Principal("CN=another.ca")};

  private X509Certificate[] chain;
  private ClientCertificateKeyManager keyManager;

  @Before
  public void setUp() throws Exception {
    TestCertificates certs = TestCertificates.INSTANCE;
    chain =
        new X509Certificate[] {
          certs.getEphemeralCertificate(
              certs.getClientKey().getPublic(), Instant.now().plus(1, ChronoUnit.HOURS)),
          certs.getIntermediateCertificate()
        };
    keyManager =
        new ClientCertificateKeyManager(Arrays.asList(chain), certs.getClientKey().getPrivate());
  }

  @Test
  public void presentsTheChainAndKeyWhenTheirKeyTypeIsRequested() {
    String alias = keyManager.chooseClientAlias(RSA_AND_EC, null, null);

    assertThat(alias).isEqualTo(ClientCertificateKeyManager.ALIAS);
    assertThat(keyManager.getCertificateChain(alias)).asList().containsExactlyElementsIn(chain);
    assertThat(keyManager.getPrivateKey(alias))
        .isEqualTo(TestCertificates.INSTANCE.getClientKey().getPrivate());
  }

  @Test
  public void enginePathMatchesTheSocketPath() {
    assertThat(keyManager.chooseEngineClientAlias(RSA_AND_EC, null, null))
        .isEqualTo(ClientCertificateKeyManager.ALIAS);
  }

  /** Acceptability of the issuer is left to the server, which sees the whole chain. */
  @Test
  public void ignoresTheIssuersTheServerNames() {
    assertThat(keyManager.chooseClientAlias(RSA_AND_EC, ANOTHER_CA, null))
        .isEqualTo(ClientCertificateKeyManager.ALIAS);
  }

  @Test
  public void offersNothingForAKeyTypeItCannotSignWith() {
    assertThat(keyManager.chooseClientAlias(new String[] {"EC"}, null, null)).isNull();
    assertThat(keyManager.getClientAliases("EC", null)).isNull();
  }

  @Test
  public void knowsNoOtherAlias() {
    assertThat(keyManager.getCertificateChain("other")).isNull();
    assertThat(keyManager.getPrivateKey("other")).isNull();
  }

  @Test
  public void isNeverAServer() {
    assertThat(keyManager.chooseServerAlias("RSA", null, null)).isNull();
    assertThat(keyManager.chooseEngineServerAlias("RSA", null, null)).isNull();
    assertThat(keyManager.getServerAliases("RSA", null)).isNull();
  }
}
