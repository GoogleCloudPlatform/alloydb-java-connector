/*
 * Copyright 2023 Google LLC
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

import com.google.auth.oauth2.GoogleCredentials;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;

class FileCredentialFactory implements CredentialFactory {
  private final String path;

  FileCredentialFactory(String path) {
    this.path = path;
  }

  @Override
  public GoogleCredentials getCredentials() {
    GoogleCredentials credentials;
    File credentialFile = new File(path);
    try {
      UniverseDomainCredentialValidator.validateCredentialFile(credentialFile);
      try (FileInputStream stream = new FileInputStream(credentialFile)) {
        credentials = GoogleCredentials.fromStream(stream);
      }
      UniverseDomainCredentialValidator.validateCredentialFile(credentialFile, credentials);
      UniverseDomainCredentialValidator.validateCredentials(credentials);
    } catch (IOException e) {
      throw new IllegalStateException("Unable to load GoogleCredentials from file " + path, e);
    }

    if (credentials.createScopedRequired()) {
      credentials = credentials.createScoped(Arrays.asList(SCOPE_CLOUD_PLATFORM));
    }

    return credentials;
  }
}
