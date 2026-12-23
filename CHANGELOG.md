# Changelog

## [1.5.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.5.0...v1.5.1) (2026-12-23)


### Dependencies

* update google-cloud-shared-dependencies to 3.75.0 ([#796](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/796)) ([0c7772f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0c7772f214299d15f5b5251df913c5f661f746c1))

## [1.5.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.4.1...v1.5.0) (2026-12-10)


### Features

* add post-quantum cryptography session encryption ([#724](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/724)) ([3db2aa4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3db2aa4b14fc672d4d2be18dd5c19fdab6c73b7c))
* enable built-in metrics by default ([#755](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/755)) ([2f3ed55](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2f3ed55148d9bcf34e9ca6b25ecc354460ab2cfa)), refs [#632](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/632)


### Bug Fixes

* avoid Credentials.toString() in exception messages ([#780](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/780)) ([b883dae](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b883dae10d493c12cc04f7d732f333df3f06207e))
* bound metadata exchange response size and close the socket on failure ([#792](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/792)) ([8869c98](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8869c980ad3a84d5cddb6f6791b39e99482509c9))
* disable built-in telemetry outside the default universe ([#791](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/791)) ([5e75aba](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5e75aba164354bba353980fc5fff32c76cd13242))


### Dependencies

* don't upgrade the metrics exporter ([#773](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/773)) ([a5d62a5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a5d62a5c53410dc7dd20d74715abd4ff2c38a426))
* pin google-http-client to 2.2.1 ([#793](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/793)) ([7160ff0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7160ff0d85d25428005f6a82e43ee8044eb4ec47))
* Update Non-major dependencies ([#776](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/776)) ([1829c02](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1829c02842e41b198d329a9fca5e40b53b0cbcd6))

## [1.4.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.4.0...v1.4.1) (2026-11-10)


### Bug Fixes

* classify connection failures with typed exceptions ([#740](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/740)) ([d6f5b3b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d6f5b3b4a07051bfd88b5ef2c491e8e09f568514))
* classify TLS handshake failures as tls_error ([#753](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/753)) ([a153b07](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a153b07443ae860d345ebc67f1462dad15182779))


### Dependencies

* Update dependency maven to v3.10.0 ([#762](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/762)) ([f516470](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f5164709006e8a032e48ca88991a01187a4a3a3e))
* Update Non-major dependencies ([#738](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/738)) ([eae1824](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/eae182467e029936e6b144467e46f151a6872b30))

## [1.4.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.3.3...v1.4.0) (2026-09-15)


### Features

* Add WithUniverseDomain / alloydbUniverseDomain support for TPC … ([#734](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/734)) ([a65fc3a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a65fc3a20f0c456e08527c3bdf63979b7c58a167))


### Dependencies

* Update Non-major dependencies ([#732](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/732)) ([573033d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/573033d74478e179ddf4ddce3a0441ac0163d90f))

## [1.3.3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.3.2...v1.3.3) (2026-08-14)


### Dependencies

* Update Non-major dependencies ([#729](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/729)) ([b2857d2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b2857d22122bbe3d0acfb6c6b6a6d98baa3dc5af))

## [1.3.2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.3.1...v1.3.2) (2026-07-15)


### Bug Fixes

* use algorithm-agnostic PKIX headers ([#722](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/722)) ([41c85cf](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/41c85cf79d992cfb93df0ef4593d0d673239e984))


### Dependencies

* Update Non-major dependencies ([#725](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/725)) ([cb433c0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cb433c0d24ce98901fda7d15cebb15d8dfe929eb))

## [1.3.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.3.0...v1.3.1) (2026-05-21)


### Dependencies

* Update dependency maven to v3.9.16 ([#708](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/708)) ([116236b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/116236bcfc7dd6f3b3b0df5132f2d99189ed361b))
* Update dependency org.postgresql:postgresql to v42.7.11 [SECURITY] ([#718](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/718)) ([270034c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/270034c27bab470d3402f37fd0641f4a9db618be))
* Update Non-major dependencies ([#710](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/710)) ([6d2b26c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6d2b26cb321b2b331646f1a842f5b9e4c95c3914))

## [1.3.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.10...v1.3.0) (2026-03-10)


### Features

* scope OAuth2 token to alloydb login scope ([#701](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/701)) ([b94f2b4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b94f2b446f3674d5add1f55f0592783f383960e2))


### Dependencies

* Update dependency maven to v3.9.13 ([#706](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/706)) ([b1547cf](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b1547cff836987002ee579153389499ec73dff5a))
* Update Non-major dependencies ([#702](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/702)) ([9ec3a0c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9ec3a0c586a7a775905ee3769a72c4f7e9b5f8c9))

## [1.2.10](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.9...v1.2.10) (2026-02-21)


### Dependencies

* Update dependency maven to v3.9.12 ([#695](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/695)) ([33c3062](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/33c3062905b2021ae6b90c0eba52b34535ac9774))
* Update Non-major dependencies ([#692](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/692)) ([54432c9](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/54432c903b35e0b6b590c7779c922fba05977f7c))

## [1.2.9](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.8...v1.2.9) (2025-12-08)


### Dependencies

* Update Non-major dependencies ([#687](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/687)) ([7704af2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7704af2a904f34618dc728dc3f256072b937c7c9))

## [1.2.8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.7...v1.2.8) (2025-11-11)


### Dependencies

* Update Non-major dependencies ([#680](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/680)) ([1113fd4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1113fd4f40e9b71ade6ccd5049640f4fa9bbf06f))

## [1.2.7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.6...v1.2.7) (2025-10-21)


### Dependencies

* Update dependency com.google.errorprone:error_prone_core to v2.41.0 ([#612](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/612)) ([8ea3ade](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8ea3ade7bd603cfb2a5715e662c9608f02f1a6ea))
* Update dependency com.google.errorprone:error_prone_core to v2.42.0 ([#676](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/676)) ([1407d97](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1407d971c0cd5b4a4a1d11c817a1f35ad61a8c41))
* Update Non-major dependencies ([#674](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/674)) ([71309fb](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/71309fbcce4c4f267f18c76601560cb33a9103ab))

## [1.2.6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.5...v1.2.6) (2025-09-12)


### Bug Fixes

* refresh cert after terminal errors ([#669](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/669)) ([d2d416d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d2d416d1efdf59d775dce605bf8cd0abb8549c44))


### Dependencies

* Update dependency maven to v3.9.11 ([#662](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/662)) ([db430be](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/db430bee99c373e58c8b9f7951caf379b2e35e74))
* Update dependency maven-wrapper to v3.3.4 ([#668](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/668)) ([889cdfa](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/889cdfaa214d7be4f17b5436881dbce444041931))
* Update Non-major dependencies ([#661](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/661)) ([2d8d2f6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2d8d2f6f94e8f68cb449b9999aaca9737bbac069))

## [1.2.5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.4...v1.2.5) (2025-07-08)


### Dependencies

* Update dependency maven to v3.9.10 ([#653](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/653)) ([13dd2a4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/13dd2a449c054f100af36291f4d9bfaf6e9c5c18))
* Update Non-major dependencies ([#652](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/652)) ([76cb25a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/76cb25a184388a80861fe7701335a607fc012cfe))

## [1.2.4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.3...v1.2.4) (2025-05-29)


### Dependencies

* Update Non-major dependencies ([#642](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/642)) ([460914c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/460914c67fda6e0e9095921d8519f37648687060))


### Documentation

* link to public docs for Java versions ([#646](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/646)) ([eba53cd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/eba53cd739c237f101ad4ad290e1a70b25d30fc7))

## [1.2.3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.2...v1.2.3) (2025-05-19)


### Bug Fixes

* close AlloyDB gRPC client on connector close ([#633](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/633)) ([1ac52d5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1ac52d591272abfcad20fbd5d7506ce3b4a62ee5))
* validate PSC DNS name in server certificate ([#628](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/628)) ([32c934f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/32c934f6e6414d35c0ea459ac6bc19f4ef7558e3))


### Dependencies

* Update Non-major dependencies ([#625](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/625)) ([225565f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/225565fde9fc3ff8ed6595c396a6b61adedac8a4))

## [1.2.2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.1...v1.2.2) (2025-04-15)


### Dependencies

* Update Non-major dependencies ([#613](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/613)) ([4867bba](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/4867bba2ebfe76414e58df11e9b29e71bb630d37))

## [1.2.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.2.0...v1.2.1) (2025-02-21)


### Bug Fixes

* use daemon threads internally ([#618](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/618)) ([6defeb3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6defeb36e97be1c1a9e6494f40d3e5c6e7cd92eb)), closes [#617](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/617)

## [1.2.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.8...v1.2.0) (2025-02-10)


### Features

* add support for lazy refresh ([#606](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/606)) ([57e44ff](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/57e44ffcc608b7844947419ab7c8bd1fa472cc19)), closes [#565](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/565)


### Dependencies

* Update JUnit dependencies ([#604](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/604)) ([0395e68](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0395e68c835164d950947dabfcd1f042d78608c1))
* Update Non-major dependencies ([#601](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/601)) ([474cc3e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/474cc3e68b729da3fa8a4f8f344cdbb38534be30))

## [1.1.8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.7...v1.1.8) (2024-12-10)


### Dependencies

* Update Non-major dependencies ([#598](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/598)) ([465ec9f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/465ec9f0fedbafa8ff03c0b47a67415516dcf863))

## [1.1.7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.6...v1.1.7) (2024-11-14)


### Dependencies

* migrate config .github/renovate.json5 ([#594](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/594)) ([62b5096](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/62b5096a42d180e7082ef325bd776bad2429cea5))
* Update JUnit dependencies ([#578](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/578)) ([f2852b4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f2852b453c9c29f2bec78cdaaf47a3f7292faad5))
* Update Non-major dependencies ([#584](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/584)) ([0a3d739](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0a3d73908231ab843dc08a52e6921c6c8038483b))


### Documentation

* add link to Spring Boot starter ([#588](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/588)) ([195553b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/195553b3987b4619063d88c9df1be598fb324112))
* add steps for testing the connector ([#582](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/582)) ([83acba1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/83acba14ff79b24785783913243895bcc9a81865))
* improve debug logging guidance ([#595](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/595)) ([fbac8aa](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/fbac8aa86e4866c424d78daeba422e80e95feabe))

## [1.1.6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.5...v1.1.6) (2024-09-10)


### Dependencies

* Update dependency maven to v3.9.9 ([#577](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/577)) ([445185a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/445185af750c15421e0848715b6e10162a2a90a5))
* Update Non-major dependencies ([#570](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/570)) ([3d6c68c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3d6c68c79c94e28b318c17afedde07185208d5ed))

## [1.1.5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.4...v1.1.5) (2024-08-14)


### Dependencies

* Update Non-major dependencies ([#560](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/560)) ([6087fe6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6087fe66a02ec0d7defac7f3c980249d81b7a610))

## [1.1.4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.3...v1.1.4) (2024-07-10)


### Dependencies

* Update Non-major dependencies ([#557](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/557)) ([02090a0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/02090a079c8e5ce8ef528f3dcc89880bd944ba4a))


### Documentation

* fix typo in configuration.md ([#553](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/553)) ([82945b6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/82945b6cf4501b2739c5e6bb7811880ce516252e))

## [1.1.3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.2...v1.1.3) (2024-06-12)


### Dependencies

* Update Non-major dependency updates ([#548](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/548)) ([b475b0b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b475b0b3e20d8c0dafb0e8384c22ebd7a7f13962))


### Documentation

* remove stale notice ([#542](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/542)) ([61f8e9c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/61f8e9c9b24ae1966accf2ce4cbe11e6e38679b7))

## [1.1.2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.1...v1.1.2) (2024-05-14)


### Dependencies

* Update alloydb BOM & shared dependencies ([#524](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/524)) ([c670b9f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/c670b9f04c51bbf5ca0528297b67ebdf2c783922))
* Update com.google.errorprone dependencies to v2.27.1 ([#523](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/523)) ([0c67b1d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0c67b1d4fc3e97e6242c1a367c11ddacd5083fdc))
* Update dependency com.google.api.grpc:proto-google-common-protos to v2.39.0 ([#527](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/527)) ([9809c34](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9809c34dafbd112325ecf10c37981c6ce0d69021))
* Update dependency org.apache.maven.plugins:maven-deploy-plugin to v3.1.2 ([#526](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/526)) ([de73ad4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/de73ad413ce93daf1267281923c4299a039f0885))

## [1.1.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.1.0...v1.1.1) (2024-04-19)


### Bug Fixes

* Add scope for Credentials ([#517](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/517)) ([5268ce3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5268ce3cb8bea986280f5b1460964963403540e7))


### Dependencies

* Update bouncycastle.version to v1.78.1 ([#513](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/513)) ([0974f7f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0974f7f1c4d76f990064aa3e4fdc53a093ee7e6a))
* Update dependency com.google.api:gax-grpc to v2.47.0 ([#515](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/515)) ([29daa5b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/29daa5b2f67f23d6cd7419ca71fb1c01318c1ecb))
* Update dependency com.google.api.grpc:proto-google-common-protos to v2.38.0 ([#514](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/514)) ([cb4b527](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cb4b527613f20a900d943b595caf8e9fac6e3e7a))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.7.7 ([#512](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/512)) ([3dca2a2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3dca2a26046ec99a763fd918180993c4105abd95))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.29.0 ([#516](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/516)) ([7737efc](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7737efcdce2f7495c5f6180366d9fe970eb35da0))

## [1.1.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v1.0.0...v1.1.0) (2024-04-15)


### Features

* add support for debug logging ([#501](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/501)) ([c2d096c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/c2d096c3c2c7b9964f7641c2e4f0727b2f1e848f))
* add support for PSC ([#448](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/448)) ([8b7ebeb](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8b7ebeb156b5052db0cd8bb239b6c696bcb1e5d3))


### Dependencies

* Update bouncycastle.version to v1.78 ([#500](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/500)) ([f1e2e46](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f1e2e46ff051fd9ed8e46ab2b47931bd1ddf9f0c))
* Update com.google.errorprone dependencies to v2.26.1 ([#467](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/467)) ([d137e63](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d137e63235f6f3397c143e0d258357595a671fcb))
* Update dependency com.google.api:gax-grpc to v2.46.1 ([#477](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/477)) ([b7f7c26](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b7f7c26c456e653adbd718ba715440ab908789b8))
* Update dependency com.google.api.grpc:proto-google-common-protos to v2.37.1 ([#478](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/478)) ([3c5b362](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3c5b36250b6e5ad324f2f192117e73cabb0db51d))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.30.0 ([#495](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/495)) ([033ab5c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/033ab5cb8b27a3f6169693342e28ee9696c3468e))
* Update dependency com.google.cloud:google-cloud-alloydb-connectors-bom to v0.19.0 ([#496](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/496)) ([119b812](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/119b8128fae9cfd0a5f21f06ce7dd8542a2bfb08))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.7.6 ([#475](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/475)) ([ca29b80](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ca29b8069b9f175591da948e56477243edb21789))
* Update dependency io.grpc:grpc-bom to v1.63.0 ([#494](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/494)) ([38808f4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/38808f4764947261725e1ca8e3f0013d985033b3))
* Update dependency org.apache.maven.plugins:maven-compiler-plugin to v3.13.0 ([#484](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/484)) ([20b7c18](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/20b7c18d2095efa9b59a0d0eca0f844614bf1f1a))
* Update dependency org.jacoco:jacoco-maven-plugin to v0.8.12 ([#490](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/490)) ([80864f2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/80864f2b1e3548f3dbfa87f87c95f42f79d363d5))
* Update dependency org.jmock:jmock to v2.13.1 ([#480](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/480)) ([b53b97e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b53b97ea568fecac707f15e26ee48e9137d13477))
* Update dependency org.slf4j:slf4j-api to v2.0.13 ([#506](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/506)) ([9070a9a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9070a9a8bdba16b1a6d2888dcd2363ff21c692c7))

## [1.0.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.6.0...v1.0.0) (2024-03-12)


### Dependencies

* Update com.google.errorprone dependencies to v2.26.0 ([#463](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/463)) ([b34030f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b34030fabb63e5dbdb61482087fc4b565c5a3b99))
* Update dependency com.google.api:gax-grpc to v2.45.0 ([#452](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/452)) ([087e688](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/087e68802ad4c68aedf06bce851d7700b6716746))
* Update dependency com.google.api.grpc:proto-google-common-protos to v2.36.0 ([#453](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/453)) ([3076195](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3076195879e146e4ddc4668961cce7f684c9f8ee))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.26.0 ([#457](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/457)) ([cb7f886](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cb7f8869c8379ec1fb51149e7abf1f6564dcacca))
* Update dependency com.google.cloud:google-cloud-alloydb-connectors-bom to v0.15.0 ([#458](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/458)) ([8793a09](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8793a09d8ed70445e8abd503ed3e2de496691ab0))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.7.4 ([#449](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/449)) ([d758798](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d758798e5954328e5de33fbc87716c7f026052a5))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.27.0 ([#454](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/454)) ([6fad6d8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6fad6d86303e3e833b39135ad851dca3a5b8c7fb))
* Update dependency com.google.truth:truth to v1.4.2 ([#451](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/451)) ([0594e4e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0594e4e4a246e2b824a7df3be9ee5a1061ed228b))
* Update dependency io.grpc:grpc-bom to v1.62.2 ([#444](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/444)) ([9204c88](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9204c8888589459d0d99ce17a485ec99c6f50985))
* Update dependency org.jmock:jmock to v2.13.0 ([#461](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/461)) ([45c462a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/45c462adb11a4eafa4bf5a555da465cc5a31b548))
* Update native-image.version to v0.10.1 ([#433](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/433)) ([3774a1f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3774a1f5ebbd6362297aeb044328657cf7b1d0a5))


### Documentation

* Use AlloyDB API for consistency with the official documentation. ([#456](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/456)) ([c0401ba](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/c0401ba01c87ec1a1cc435403d1e9e0c58a62f29))


### Miscellaneous Chores

* release 1.0.0 ([#464](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/464)) ([3e39704](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3e39704c4c5436cb9b1937bfe99c2a457feaf09f))

## [0.6.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.5.0...v0.6.0) (2024-02-13)


### Features

* Background refresh stops on unrecoverable Admin API response ([#403](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/403)) ([107f80c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/107f80c1cfde826fe1db8be1a0630c1f533aa055))


### Dependencies

* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.24.0 ([#416](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/416)) ([54edc02](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/54edc02fe005f5b3d205b23e57f18bdad552ff88))
* Update dependency com.google.cloud:google-cloud-alloydb-connectors-bom to v0.13.0 ([#417](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/417)) ([0768215](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/07682153bc89b3f29aa56bd856fdb3ac84298143))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.24.0 ([#398](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/398)) ([69fd2a2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/69fd2a2ce84a081a2122a8882aeb554b2a4ba997))
* Update dependency org.slf4j:slf4j-api to v2.0.12 ([#412](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/412)) ([011db8f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/011db8fd9f37f97dfc267f89c38fbc3974dcdc92))
* Update native-image.version to v0.10.0 ([#400](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/400)) ([09236d7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/09236d7c70dbe0f0bd087174d765e999857573c8))

## [0.5.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.4.0...v0.5.0) (2024-01-29)


### Features

* add option to specify quota project ([#393](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/393)) ([3e72435](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3e72435068d8fab9e871dbd499e3ecb80fd1ca8b))
* add support for public IP ([#373](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/373)) ([016065b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/016065b8f9885398dda2674b68591c8a67e5d808))


### Bug Fixes

* ensure cert refresh recovers from sleep ([#387](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/387)) ([06ff42c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/06ff42c7d3da088d9f7d178a0fcca361358ba6e0))


### Dependencies

* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.23.0 ([#391](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/391)) ([7097d9d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7097d9d81084440df6dee576081b5754e2ed5479))
* Update dependency com.google.cloud:google-cloud-alloydb-connectors-bom to v0.12.0 ([#392](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/392)) ([81369c5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/81369c5b4fc7065e109874f91646b2926214567e))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.22.0 ([#383](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/383)) ([a68623d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a68623df59b32db80bfc1e037131f20250ae7936))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.23.0 ([#394](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/394)) ([6969ec3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6969ec321206be9855adc926d9f35e44c5dbca66))

## [0.4.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.3.0...v0.4.0) (2024-01-17)


### Features

* add support for Auto IAM AuthN ([#363](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/363)) ([b409e32](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b409e323338cab116a1b6e37d03b3949615b1624))


### Dependencies

* Update com.google.errorprone dependencies to v2.24.0 ([#358](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/358)) ([9e000a4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9e000a48fc390ecd96e446f44de7e80eb55a43fe))
* Update com.google.errorprone dependencies to v2.24.1 ([#362](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/362)) ([3553267](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3553267ab3b43744a48357fc82ee371a4cfc1743))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.21.0 ([#345](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/345)) ([b19071f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b19071f4e29bfee0ebb264a75bd7431dda611fde))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.22.0 ([#370](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/370)) ([e191d66](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e191d66a31f25b3fd0777d5fea7b72291ebf4f7f))
* Update dependency com.google.cloud:google-cloud-alloydb-connectors-bom to v0.11.0 ([#371](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/371)) ([fed20a3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/fed20a3ba4fe09fad321ba4949b82dd81484c482))
* Update dependency org.apache.maven.plugins:maven-compiler-plugin to v3.12.0 ([#355](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/355)) ([4cb279c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/4cb279c6807d57acbc40c5a8006e21b240fc7864))
* Update dependency org.apache.maven.plugins:maven-compiler-plugin to v3.12.1 ([#360](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/360)) ([1285924](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/12859243fdde1e7eda8b5b4af13294e5806706ca))
* Update dependency org.slf4j:slf4j-api to v2.0.10 ([#361](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/361)) ([681507a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/681507a70e570e7f2f22ce48e92af2d11bbfb501))
* Update dependency org.slf4j:slf4j-api to v2.0.11 ([#367](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/367)) ([1f00ad6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1f00ad67a5feabbb6da96c6461cc9062e55fc9c5))

## [0.3.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.2.0...v0.3.0) (2023-12-11)


### Features

* add shutdown() to ConnectorRegistry ([#335](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/335)) ([ce4de4e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ce4de4e58a6d10ae693c388eec6b9be406fa0f95))


### Dependencies

* Update alloydb BOM & shared dependencies ([#326](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/326)) ([af74ade](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/af74ade1a3e275c3142630f0bf8bd5fe6b221e6b))
* Update dependencies for github ([#316](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/316)) ([7b6debf](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7b6debf02d3687f6806436858ea4b9c67dfda886))
* Update dependencies for github ([#324](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/324)) ([572019d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/572019de9c022f13772c94456ac8377366a068ad))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.7.1 ([#332](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/332)) ([5c6c85f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5c6c85f978adb3b29d2e5701e7dea1ac2aa1518e))
* Update dependency cryptography to v41.0.6 [SECURITY] ([#323](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/323)) ([7a3b120](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7a3b12008b1782f4a1da9958f4a1062ab68c0d19))
* Update dependency google-api-core to v2.15.0 ([#330](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/330)) ([d6bd90e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d6bd90e411d07c95def70ab4f26a0624b882fafb))
* Update dependency google-auth to v2.25.2 ([#336](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/336)) ([d1951cd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d1951cdb2b156c9daa8aa30316d5cfd9cdd10892))
* Update dependency importlib-metadata to v7 ([#327](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/327)) ([c10bff1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/c10bff18e5ed51984296043fe41df0ccebfaf447))
* Update dependency org.bouncycastle:bcprov-jdk18on to v1.77 ([#308](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/308)) ([3e96698](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3e96698c3969a11fa40c24826b11627bc063a4dc))
* Update dependency org.codehaus.mojo:build-helper-maven-plugin to v3.5.0 ([#321](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/321)) ([b0f0a33](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b0f0a33b0ee992bb6809325d5137285e1054ccdc))
* Update dependency org.postgresql:postgresql to v42.7.0 ([#318](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/318)) ([03fedb2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/03fedb239e25c946e72d54d936fd149a39b819d9))
* Update dependency org.postgresql:postgresql to v42.7.1 ([#328](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/328)) ([b310d38](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b310d388f1161ebc5e4625b4ca14104a4a9a1e66))
* Update dependency protobuf to v4.25.1 ([#310](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/310)) ([e0756c5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e0756c5a474cbf95e035ca8dc06db59ff88107b1))
* Update dependency typing-extensions to v4.9.0 ([#338](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/338)) ([a67126d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a67126da7eb56014db193223b5b1ab7af165829c))
* Update github/codeql-action action to v2.22.7 ([#311](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/311)) ([5f64b43](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5f64b43e766f2305321449ec05e711b2bb28462b))
* Update github/codeql-action action to v2.22.9 ([#329](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/329)) ([aa75fe8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/aa75fe8ae27f14556ce1228b1e22cb671492c01e))
* Update google-github-actions/get-secretmanager-secrets action to v2 ([#337](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/337)) ([1f602d0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1f602d0a857351e32daa53094ea5031a764fc0a4))
* Update python dependencies for kokoro ([#317](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/317)) ([6265662](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/62656623217f99f22d1cb14b1e29e2ff9f6bf54e))
* Update python dependencies for kokoro ([#331](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/331)) ([f169ef0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f169ef08962ad3faef604ae17e40ceb7a82b9a7b))

## [0.2.0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.1.2...v0.2.0) (2023-11-14)


### Features

* add reset to ConnectorRegistry ([#304](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/304)) ([e6812d0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e6812d070510b83af2af5866a33147254429bf6a))
* add support for configuring admin service endpoint ([#251](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/251)) ([063de5e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/063de5e30ddff3ad8dc7347b44ba305370108c83))
* add support for configuring connection pools with different configs ([#265](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/265)) ([54e252a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/54e252aed3b235214bc7bee639ce50a7ba674c64))
* add support for configuring named connections ([#291](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/291)) ([85babf2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/85babf2b6e0d4dd77c1ec5d94213932a95b9fa3e))
* add support for GraalVM build ([#228](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/228)) ([006f285](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/006f28531481cb711461ab6ca0f706ff2a3aaeb4))
* add support for service account impersonation ([#245](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/245)) ([70bc404](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/70bc4045e0786894914ce5317e828c803a1fae73))
* set the GoogleCredentials to use on a connector ([#296](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/296)) ([98ae6f4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/98ae6f4d7dc087e54a76f2aaa8d93a50d71fbea4))


### Dependencies

* Pin graalvm/setup-graalvm action to 6c7d417 ([#276](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/276)) ([c2626af](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/c2626af134147b251c03ec4074f605f09d6ee920))
* Update actions/checkout action to v4.1.1 ([#239](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/239)) ([26e4c5c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/26e4c5cd42773962219a279740cfaadf0fc8a0ef))
* Update dependencies for github ([#247](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/247)) ([47277cb](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/47277cb956df9f6e8a27949693bceae951a25733))
* Update dependencies for github to v7 ([#300](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/300)) ([f76c38b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f76c38bb4423ceae7f26242b8a1d56104f60ec83))
* Update dependency charset-normalizer to v3.3.1 ([#252](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/252)) ([b5907f2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b5907f222c4b2718b7c87cf60f5ab03b710665d8))
* Update dependency charset-normalizer to v3.3.2 ([#275](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/275)) ([1e24b13](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1e24b13b78546df0608ad6f15efa526963ad4cb9))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.17.0 ([#231](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/231)) ([80bc205](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/80bc2057c44c26c3bb883704a24cd51353e0f648))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.18.0 ([#262](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/262)) ([7f97c5c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7f97c5c745997af7da9e630883edb87fdf6320f4))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.19.0 ([#285](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/285)) ([d05c89d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d05c89d3d8480484d8fe5032e152b88bc24d17e5))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.6.0 ([#241](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/241)) ([bedf927](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/bedf927cd46d0dd339757887effc3fe32e34e2a4))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.6.1 ([#271](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/271)) ([2cc491a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2cc491a5c62c7fd34eb999934ed35f0e6fef58fd))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.18.0 ([#249](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/249)) ([bb46cbd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/bb46cbde801c8b1b925175e5d5017cbbf57a9f16))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.19.0 ([#274](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/274)) ([818fd81](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/818fd8181d4e39c8ffc69f826811429042eda7e7))
* Update dependency com.google.errorprone:error_prone_annotations to v2.23.0 ([#244](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/244)) ([d9ca02a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d9ca02a7f0f1e8b101fad0aeb0dbacc1e4403d62))
* Update dependency com.google.errorprone:error_prone_core to v2.23.0 ([#246](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/246)) ([ed1c77a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ed1c77ace30766bdec48abfceb0cc7eb6a439871))
* Update dependency google-api-core to v2.13.0 ([#286](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/286)) ([6e13cb8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6e13cb87eec171441ce90ef88647afb6b8f7f6fb))
* Update dependency google-api-core to v2.13.1 ([#292](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/292)) ([2f89310](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2f89310bf0532e2362ea475611bd89683e98ca2c))
* Update dependency google-api-core to v2.14.0 ([#293](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/293)) ([5a08054](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5a08054e2bc9bf8b9233264d3c64f6d712daf8c0))
* Update dependency keyring to v24.3.0 ([#297](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/297)) ([8e0c14f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8e0c14fc3c2661aabab077e016799d63a7dc8098))
* Update dependency org.jacoco:jacoco-maven-plugin to v0.8.11 ([#237](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/237)) ([409603a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/409603a01120f3ba5983b8c6cfc011ac1f20fc96))
* Update dependency protobuf to v4.25.0 ([#278](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/278)) ([cc22592](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cc22592d0f6949895874c2430141b4732018353e))
* Update dependency urllib3 to v2.0.7 [SECURITY] ([#243](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/243)) ([8496eec](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8496eecee4787a6e912973bcbe4bfa2255732c5b))
* Update dependency urllib3 to v2.1.0 ([#298](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/298)) ([ebc225e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ebc225ea51bd2683e9e54d919a4c318c9b125f18))
* Update dependency wheel to v0.41.3 ([#269](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/269)) ([f2d36fc](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f2d36fc06a54ad097ee18c731750a3a96a127151))
* Update github/codeql-action action to v2.22.2 ([#234](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/234)) ([1c43645](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1c43645ba62663b00b30e49e0611592dc5161890))
* Update github/codeql-action action to v2.22.3 ([#235](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/235)) ([b2196d7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b2196d71d1e77b14884ce5b7d1c0716ec9d55b6b))
* Update github/codeql-action action to v2.22.4 ([#250](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/250)) ([a11a0a7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a11a0a7a9dcb8f34cda88168c2ffd6f907a9aeef))
* Update github/codeql-action action to v2.22.5 ([#268](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/268)) ([6afaf72](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6afaf72e969d6decf4d679ef0dc0aad804a8be27))
* Update github/codeql-action action to v2.22.6 ([#303](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/303)) ([94bb48a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/94bb48a792ea1301372db6a8e451aa0360868240))
* Update graalvm/setup-graalvm digest to b8dc5fc ([#279](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/279)) ([4b47a97](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/4b47a973d633af7c50e8cfa4389c94c4a7147d24))
* Update junit5 monorepo ([#281](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/281)) ([6a64d9e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6a64d9e0407e18a040be636f23c82abe966c7846))
* Update ossf/scorecard-action action to v2.3.1 ([#255](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/255)) ([5f889c0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5f889c022ebcfce6fa82c5c6a019a1d99d0b2d31))
* update proto-google-cloud-alloydb to v1 ([#227](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/227)) ([7fc16e7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7fc16e7e10df096fc0dd226144e348ae4b5c3866))
* Update python dependencies for kokoro ([#217](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/217)) ([6a64152](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6a641526f987d7fec625f4a854828c5668b942cf))
* Update python dependencies for kokoro ([#257](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/257)) ([2d51860](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2d51860d618f609cb2364a49347c1e545231b912))
* Update python dependencies for kokoro ([#272](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/272)) ([4eda3a5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/4eda3a520824da0be1821d8a5d7537e2cf9c2664))


### Documentation

* add docs for connector configuration ([#302](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/302)) ([07ae5ee](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/07ae5eece965ca841245fe63967a310e033109a5))
* add documentation for Admin Service Endpoint feature ([#253](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/253)) ([78f0fe6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/78f0fe631a358db9dc8e20028e6c0b48f425a5a1))
* move driver-specific info to separate file ([#290](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/290)) ([bf2890c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/bf2890ce7a68b78f7646b436cdda4c93e363f168))

## [0.1.2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.1.1...v0.1.2) (2023-10-11)


### Bug Fixes

* re-use existing connection info during force refresh ([#180](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/180)) ([75d667a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/75d667a6037d8dc69b7a06f15df93895deac0bf1))
* remove race condition bug in refresh logic and increase threadpo… ([#170](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/170)) ([7d44e0d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7d44e0df6131b822208fd274321b5ad8d26b3622))


### Dependencies

* Update actions/checkout action to v4 ([#164](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/164)) ([0abd188](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/0abd188d2177ca7860be99e84f505a998cc9cd55))
* Update actions/setup-java action to v3.13.0 ([#190](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/190)) ([07a1643](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/07a16433e4ea98dadc59c9997c33afeb1ce8c543))
* Update com.google.errorprone dependencies to v2.22.0 ([#197](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/197)) ([8ae8acf](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8ae8acfd76eedfca94ea1223a3dfaa8b8329fd25))
* Update dependencies for github ([#198](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/198)) ([17aba0d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/17aba0d28cfb9b52b2d7f703ba87ac04f5e20df8))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.13.0 ([#168](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/168)) ([3c7af98](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3c7af98b0dfddebdc42864c433ac08d8daee9f05))
* Update dependency com.google.cloud:google-cloud-alloydb-bom to v0.16.0 ([#210](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/210)) ([9388234](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/93882344115eca2a8592070d8ab3e3c257fb3820))
* Update dependency com.google.cloud:google-cloud-shared-config to v1.5.8 ([#222](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/222)) ([f02d422](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f02d422f47ece5f767be323a2f96960f92e8720f))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.16.0 ([#195](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/195)) ([38ca011](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/38ca01152922e7cff125161662cae39131d0100b))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.16.1 ([#201](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/201)) ([bec5ac0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/bec5ac01b1839cb6d30476499909e3f6478bc0bf))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.17.0 ([#224](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/224)) ([7e4377d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7e4377de2c0b145863c6cafd03a40443cc5a352a))
* Update dependency cryptography to v41.0.4 ([#187](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/187)) ([e13794a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e13794a29b0d1f680d8670e4a2dc0a52cca3b918))
* Update dependency google-api-core to v2.12.0 ([#200](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/200)) ([95cf3fa](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/95cf3fa63d63f8aa72a9b9f2c95352a39f7a7068))
* Update dependency google-auth to v2.23.1 ([#204](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/204)) ([7dbc9c6](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7dbc9c66b7a63fe2717f774d91ad191d98aca929))
* Update dependency google-cloud-storage to v2.11.0 ([#188](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/188)) ([ba15fdc](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ba15fdcd89c2fc198d20e4350ba013afadcd8b0b))
* Update dependency typing-extensions to v4.8.0 ([#179](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/179)) ([d72f517](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d72f517046fde03eb43c1a0591bec9d5b1964faa))
* Update dependency urllib3 to v2.0.5 ([#189](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/189)) ([11c6ba7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/11c6ba793f4e11a67262fdd7b44f277ccb37fe7d))
* Update dependency urllib3 to v2.0.6 ([#213](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/213)) ([d9020bc](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d9020bcd70d26e7f79dfa481bcea6311d76481e9))
* Update dependency zipp to v3.17.0 ([#181](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/181)) ([752fe7d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/752fe7dd9207118ff51687df8026cb777c6ae46a))
* Update github/codeql-action action to v2.21.5 ([#162](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/162)) ([a71d3cd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a71d3cd0b96fdcef038aecd66981620101fba8d5))
* Update github/codeql-action action to v2.21.6 ([#171](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/171)) ([18f07de](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/18f07de8b8b7fe328334386ee24381be1cf24e75))
* Update github/codeql-action action to v2.21.7 ([#177](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/177)) ([8889f5f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8889f5f5bed5603ef5a754e3cd702271e8c3e918))
* Update github/codeql-action action to v2.21.8 ([#186](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/186)) ([e3fcb7b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e3fcb7b3cab317dad39c83f2ffbfa5d5bb5d3f9a))
* Update github/codeql-action action to v2.21.9 ([#205](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/205)) ([aaa67df](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/aaa67df4042299c368f6274f7826fe4928ae76e0))
* Update github/codeql-action action to v2.22.0 ([#223](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/223)) ([5cd17ae](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5cd17aede05bdbde4abed2e4262ded845427bb69))
* Update github/codeql-action action to v2.22.1 ([#226](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/226)) ([a2ab894](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/a2ab894c5e13d6e53ce314f0bf2681db8c736c56))
* Update ossf/scorecard-action action to v2.3.0 ([#225](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/225)) ([3254eec](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3254eec8903b1b0c27ce51c89460384ea945e5e3))
* Update python dependencies for kokoro ([#209](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/209)) ([245adb9](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/245adb9bac8fd02ba7dee545cedaa980e3ae11dd))
* Update s4u/setup-maven-action digest to 57ca7f1 ([#196](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/196)) ([7207b51](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7207b51fb08f0491ac1d0ac9aaa09ecbab069940))


### Documentation

* add test covering Auto IAM Authn on direct path ([#174](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/174)) ([cf00f22](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cf00f22d1229f3b5cba60033cb2985480e2ece3b)), closes [#178](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/178)

## [0.1.1](https://github.com/GoogleCloudPlatform/alloydb-java-connector/compare/v0.1.0...v0.1.1) (2023-09-12)


### Bug Fixes

* Use guava rate limiter instead of dev.failsafe ([#146](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/146)) ([deef8f7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/deef8f78d45542991d268af5c3cd2593e6e5e46f))


### Documentation

* add maven badge to readme ([#78](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/78)) ([e1469f2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e1469f25d69eef9ac51a7d7b1831a3e770708a14))
* add region tags for hikaricp config ([#86](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/86)) ([db19727](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/db197277f04346e7b336712d25b5899b3f6add36))
* fix URL for child pom ([#80](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/80)) ([9ef1646](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9ef1646a27209d5dc079d9e87efb847dddff9aca))
* improve description of artifact ([#82](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/82)) ([cdd02af](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/cdd02afc042575d706215701762237f3e3bcf9e2))


### Dependencies

* Pin dependencies ([#97](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/97)) ([6463beb](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6463bebfc0ae6aadb4d2f6c35fe8c7b1c19acbea))
* Update actions/checkout action to v3.6.0 ([#157](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/157)) ([b7420e9](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b7420e9218cdb731e847c6c7555c79b2d6907b41))
* update actions/checkout action to v3.6.0 ([#47](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/47)) ([578de56](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/578de569633d657def58a7a146474dee3724557e))
* Update actions/checkout action to v4 ([#143](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/143)) ([baa8c0c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/baa8c0c24fe76214c88f6369bad42d5f1682f9f1))
* Update actions/checkout action to v4 ([#159](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/159)) ([401adcd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/401adcd05d5dd2868f666ad37dcd767658641335))
* update actions/github-script action to v6.4.1 ([#48](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/48)) ([d384d06](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/d384d06f64041bef866bc0519556aae56776bd39))
* update actions/setup-java action to v3.12.0 ([#90](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/90)) ([f0ac5b7](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f0ac5b7d20743e418fb9cf135f9ebbe2848b3908))
* Update actions/upload-artifact action to v3.1.3 ([#156](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/156)) ([ec0970c](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ec0970c64e82ba46bd87349b59927811926dd2e2))
* Update dependency attrs to v22.2.0 ([#104](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/104)) ([53b8842](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/53b8842568e8ceec227d6d7830bd4cef3b0cc233))
* Update dependency attrs to v23 ([#133](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/133)) ([f9be1d5](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f9be1d540a7428b83c3c83b47de1d4f58ba61ca2))
* Update dependency cachetools to v5 ([#134](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/134)) ([73c3c1b](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/73c3c1ba9c1fb7f0ca645beda0f7c6075e83d13c))
* Update dependency charset-normalizer to v2.1.1 ([#105](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/105)) ([be828e4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/be828e410b6b4a3a777ac1870fc8ea98e393a0d8))
* Update dependency charset-normalizer to v3 ([#135](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/135)) ([368383e](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/368383e7cf2bbb224b8bb0cea389fd30a1866cd9))
* Update dependency click to v8.1.7 ([#106](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/106)) ([9bb7d81](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/9bb7d81f27e0d6b77bcf9d4c2b6b373bc30d1e50))
* Update dependency com.google.cloud:google-cloud-shared-dependencies to v3.15.0 ([#149](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/149)) ([79cac3d](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/79cac3da2d7ead1b2dada8385e02b0015ae9c062))
* Update dependency com.google.errorprone:error_prone_annotations to v2.21.1 ([#110](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/110)) ([8381561](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8381561c64900a2ad6c08cc2f16230bb03b8ef39))
* Update dependency com.google.errorprone:error_prone_core to v2.21.1 ([#111](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/111)) ([f507b8a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f507b8ac6c850b6d3190c1f78de011e2304e862d))
* update dependency dev.failsafe:failsafe to v3.3.2 ([#49](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/49)) ([b1f1f5f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b1f1f5fbd8b1915beca44f35dd90c9703e15de0a))
* Update dependency gcp-docuploader to v0.6.5 ([#98](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/98)) ([ffb605a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ffb605afa1dbaa820626e4f5cd5e4b3a3672ff1c))
* Update dependency gcp-releasetool to v1.16.0 ([#114](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/114)) ([8c60211](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8c6021108c1263250acf3b75600d9b9f077008c2))
* Update dependency google-api-core to v2.11.1 ([#115](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/115)) ([8e91537](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8e91537be76de888876bfd239c7baf7f8b57ed4e))
* Update dependency google-auth to v2.22.0 ([#116](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/116)) ([ebeb274](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/ebeb274b3a3d06552433fb399b616cf834707c64))
* Update dependency google-auth to v2.23.0 ([#153](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/153)) ([bde7784](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/bde778446bafca9f63e893486017934548d986d5))
* Update dependency google-cloud-core to v2.3.3 ([#99](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/99)) ([17372bd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/17372bd36e8fdbf9c69b158e842cf9e12f46203d))
* Update dependency google-cloud-storage to v2.10.0 ([#117](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/117)) ([8ffd217](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/8ffd217a294e054fb9eb1d6009ba7285c17d6f06))
* Update dependency google-crc32c to v1.5.0 ([#118](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/118)) ([30dbdb9](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/30dbdb922f9fd572fc6efc81dd61f4b668db1ba0))
* Update dependency google-resumable-media to v2.5.0 ([#119](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/119)) ([74b0d73](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/74b0d732d2efdb68fb1cc27aa8ab0b58a6c502f4))
* Update dependency google-resumable-media to v2.6.0 ([#145](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/145)) ([5961a66](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5961a66527b145822f7b078fb33a117c83f21ef4))
* Update dependency googleapis-common-protos to v1.60.0 ([#120](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/120)) ([adc30c2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/adc30c268349ce844cc74b5e647cdc6b1f29e5a0))
* Update dependency importlib-metadata to v4.13.0 ([#121](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/121)) ([fb886f8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/fb886f895e5d2c29ab838e87a9083e86eabb59fa))
* Update dependency importlib-metadata to v6 ([#137](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/137)) ([4a5e41f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/4a5e41f808488d422e5cd30dfcd823b1c2f92b97))
* Update dependency jinja2 to v3.1.2 ([#122](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/122)) ([3f56959](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/3f56959db000b986a8f0adab857609a79281c9cf))
* Update dependency keyring to v23.13.1 ([#123](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/123)) ([fb6bc48](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/fb6bc4867a0f65b458daa04f7a0d7d331f86ef26))
* Update dependency keyring to v24 ([#138](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/138)) ([b2bb0d4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/b2bb0d4f194e770c57d1725ad2c39c86e48d33f2))
* Update dependency markupsafe to v2.1.3 ([#124](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/124)) ([189c3a2](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/189c3a26b8161a9c22f524cfbb05f59b89aaba06))
* Update dependency org.apache.maven.plugins:maven-deploy-plugin to v3 ([#139](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/139)) ([2a589d4](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2a589d4ce170d73b40fd953eec74509b459b7cdf))
* Update dependency packaging to v23 ([#140](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/140)) ([e206641](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/e206641b986eab1d98a12539b2c14baf7490d486))
* Update dependency protobuf to v3.20.3 ([#101](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/101)) ([86e630f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/86e630fda61b3256b1cbf604fe618ca3a8b382de))
* Update dependency protobuf to v4 ([#141](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/141)) ([f0665cc](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f0665cc3bcf59d2c9460466f77c85371caf22991))
* Update dependency protobuf to v4.24.3 ([#148](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/148)) ([511a9f8](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/511a9f863fb8e8163626ca9a2d54291422644b43))
* Update dependency pyasn1 to v0.5.0 ([#125](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/125)) ([697ea63](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/697ea63cf82b469c661fe6dea5cbea4e925a3148))
* Update dependency pyasn1-modules to v0.3.0 ([#126](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/126)) ([5c216d0](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5c216d0941b38f3d007882fb6ec19115e331a73b))
* Update dependency pyjwt to v2.8.0 ([#127](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/127)) ([43770c3](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/43770c31a08c9e9af8e58a58bb2c1ee525e776ba))
* Update dependency pyparsing to v3.1.1 ([#128](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/128)) ([11462ed](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/11462ed22296c6189cc0fa046c4449dbe498eeaf))
* Update dependency typing-extensions to v4.7.1 ([#129](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/129)) ([1c73f38](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/1c73f3826b4fcf60da74cd281d86be6eb0ee5d51))
* Update dependency urllib3 to v1.26.16 ([#102](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/102)) ([7e4689f](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7e4689f53d185c9d48ac921dffecd1859c6a0322))
* Update dependency urllib3 to v2 ([#142](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/142)) ([037eb38](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/037eb38c619a86d119e95a46e3be91a9c6deb643))
* Update dependency wheel to v0.41.2 ([#130](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/130)) ([7f82001](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/7f82001b67c09b359ed2efd12a1aea6ffce2c602))
* Update dependency zipp to v3.16.2 ([#131](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/131)) ([6603d88](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/6603d88c0ca25070c8f04dfe7491f7d831902175))
* Update github/codeql-action action to v2.21.5 ([#158](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/158)) ([63320ea](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/63320ea969cc64f322dfaa3828fcb41aed2957be))
* Update google-github-actions/auth action to v1.1.1 ([#132](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/132)) ([2d4fb77](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/2d4fb770925ef45fb1fcc3192139da85d75737f0))
* update google-github-actions/get-secretmanager-secrets action to v1.0.1 ([#50](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/50)) ([5a33706](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5a3370694b82a4d0475f94b57c38aeb8566611b0))
* update s4u/setup-maven-action digest to c1ef1c9 ([#40](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/40)) ([5e05f5a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/5e05f5aacb6a44b8503581c46827ffae8385b3d5))

## 0.1.0 (2023-07-19)


### Features

* add socket factory ([59e19bd](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/59e19bdc982d7d5cf3703be9eefa2eb6d565af06))


### Documentation

* improve README ([#38](https://github.com/GoogleCloudPlatform/alloydb-java-connector/issues/38)) ([f68511a](https://github.com/GoogleCloudPlatform/alloydb-java-connector/commit/f68511ac7b43c93ef84e3e2e0a222efbdafe595e))
