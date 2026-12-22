# Mariagram — Engineering Handoff

Neutral technical reference for continuing development on Mariagram.

## 1. Architecture Overview

- **Android App (`app/`)**: Kotlin + Jetpack Compose + Material 3 + Room + OkHttp + WebRTC.
  - `com.example.nostr` — Keys (`Bech32`, `NostrKeyStore`), `RelayPool`, `RelayFailoverEngine`, event models, NIP-17/29/44/59 crypto & sync.
  - `com.example.mesh` — `MeshMicroRelayServer` (embedded RFC 6455 WebSocket + HTTP/PWA server with `MESH_INV` set-reconciliation), `ResilientTransport` (`ResilientDns` DoH fallback + `MeshPeerSyncClient`), `BleMeshTransport`.
  - `com.example.call` — WebRTC audio/video engine (`WebRtcAudioCallEngine`), call/conference signaling (`CallModels`), `IceServerProvider` (STUN/TURN).
  - `com.example.security` — `AegisProtocolEngine` (`ECDH P-256`, `HKDF-SHA256`, `HMAC-SHA256`, `AES-256-GCM`, `SHA256withECDSA`, uniform bucket padding, dual-signed `KeyRotationProof`, symmetric `SafetyFingerprint`).
  - `com.example.core` — `NativeCoreBridge` (JNI loader with exact pure-Kotlin fallback when native `.so` is absent).
  - `com.example.diagnostics` — `AppSelfTestEngine` (13 read-only/local subsystem checks; strictly strips private keys and message bodies from shareable reports).
  - `com.example.web` — `CrossPlatformLinks`, `MariagramWebClient` (embedded HTML5/PWA client served at `/`, `/web`, `/conf`, and `/manifest.json`).
  - `com.example.ui.screens` — Compose screens and sheets (`SettingsAndNetworkScreens`, `AegisVaultSheet`, `SelfTestSheet`, `MultiPlatformSheet`, `AudioCallOverlay`, `ConferenceUiComponents`).
- **Shared Native Core (`core/`)**: Zero-dependency C++17 (`include/mariagram_core.h`, `src/mariagram_core.cpp`, `src/mariagram_jni.cpp`, `src/mariagram_cli.cpp`, `tests/core_tests.cpp`, `CMakeLists.txt`).
- **Packaging (`packaging/`)**:
  - `packaging/desktop/` — Electron wrapper for Windows/Linux/macOS (`package.json`, `main.js`, `web/`).
  - `packaging/ios/` — Capacitor wrapper config for iOS (`package.json`, `capacitor.config.json`).
- **CI (`.github/workflows/`)**:
  - `android-build.yml` — Unified auto-versioned pipeline: Android R8 ABI-split APKs + signed AAB/`.bin` + C++17 core tests + Windows/Linux/macOS/iOS packaging.

## 2. Build & Verification Commands

- Compile check: `./gradlew :app:compileDebugKotlin` (or platform `compile_applet` tool).
- Unit & regression tests: `./gradlew :app:testDebugUnitTest`.
- Optional ABI splits: `-PenableAbiSplits=true` (do not enable universal APKs unless requested).
- Optional native C++17 NDK build: `-PenableNativeCore=true` (keep disabled by default so environments without NDK/CMake build cleanly).
- Native C++17 standalone tests:
  ```bash
  cmake -S core -B core/build -DCMAKE_BUILD_TYPE=Release
  cmake --build core/build --config Release
  ctest --test-dir core/build --output-on-failure
  ```
- **Environment note**: Build containers without `g++`, `cmake`, `ninja`, or Android NDK cannot execute native C++ compilation locally; verify C++ changes through `.github/workflows/android-build.yml`.

## 3. Strict Technical Invariants

1. **Signing & Keystore**: Never modify `debug.keystore`, `debug.keystore.base64`, `signingConfigs`, or `signingConfig` assignments in `app/build.gradle.kts`.
2. **C++ / Kotlin Core Parity**: Every change in `core/src/mariagram_core.cpp` must be mirrored identically in `app/src/main/java/com/example/core/NativeCoreBridge.kt` and tested in both `core/tests/core_tests.cpp` and `app/src/test/java/com/example/MariagramFixesTest.kt`.
3. **Localization Parity**: Keep exact string resource keys and format placeholders synchronized across:
   - `app/src/main/res/values/strings.xml`
   - `app/src/main/res/values-fa/strings.xml`
   - `app/src/main/res/values-ar/strings.xml`
   Wrap codes, IDs, and technical strings in `LocaleHelper.ltrIsolate(...)` inside RTL layouts, and wrap `ModalBottomSheet` contents with `ProvideLocalizedContent`.
4. **Typography & Accessibility**: Keep Mikhak typography (`MaterialTheme.typography`) across all locales, enforce `48.dp` minimum touch targets, include `contentDescription` on interactive icons/images, and add `Modifier.testTag(...)` on primary controls.
5. **Direct Local-First Networking**: Local LAN/hotspot mesh peers must always connect directly without external proxies. Keep `ResilientDns` DoH failure cooldown active so unreachable DNS endpoints never stall background threads.
6. **Cryptography Discipline**: Use standard audited `java.security`/`javax.crypto` primitives only; never roll custom ciphers. Keep `AegisRatchetSession.decrypt(...)` authenticating the AES-GCM tag **before** committing `recvChainKey`/`recvCounter`.
7. **Neutral Metadata & Copy**: Keep app copy, README, comments, and `metadata.json` strictly neutral and technical.

## 4. Verified Recent Fixes & Additions

- **Aegis Protocol Engine & Vault UI**: Added `AegisProtocolEngine.kt`, `AegisVaultSheet.kt`, Settings entry row, 13th live check in `AppSelfTestEngine.kt`, and localized `aegis_*` strings across `en`/`fa`/`ar`.
  - Fixed `rekeyEpoch` peer chain alignment using `isInitiator` so peers stay synchronized across epoch rotations.
  - Fixed `decrypt` forged-packet DoS risk by verifying `epoch` and AES-GCM tag before advancing `recvChainKey`/`recvCounter` (wipes temporary `nextChain` on failure).
- **C++17 Core & JNI Hardening**:
  - Fixed 32-bit `int` overflow in `mg_compute_relay_score` / `kotlinComputeRelayScore` using 64-bit arithmetic with safe bounds.
  - Fixed `mg_compute_call_quality` / `kotlinComputeCallQualityCode` handling of `NaN` (returns `RECONNECTING`) and negative packet loss (clamped to `0.0`).
  - Fixed `mg_validate_ice_url` / `kotlinValidateIceUrl` parity for trailing colon (`turn:host:`), double/edge dots, and added RFC 7064/7065 bracketed IPv6 literal support.
  - Added UTF-8 overlong/surrogate checks in `mg_normalize_persian_arabic_utf8` and added Arabic alef maksura (`0x0649`) → Persian Yeh (`0x06CC`) parity.
  - Added OOM null checks after `GetStringUTFChars` and `GetByteArrayElements` in `core/src/mariagram_jni.cpp`.
- **Mesh & Failover Hardening**:
  - Added a 60s circuit-breaker cooldown and tightened DoH timeout (`3s`) in `ResilientDns`.
  - Tightened `ResilientDns.isIpLiteral` IPv4 octet range check (`0..255`).
  - Added WebSocket `FIN` + continuation (`0x0`) frame reassembly (capped at `MAX_FRAME_BYTES`), whitespace-tolerant HTTP request-line parsing, blank `eventJson` guard in `MESH_INV`/`MESH_WANT`, and strict `Host:` header sanitization in `MeshMicroRelayServer`.
  - Fixed `RelayHealthRecord.reliabilityScore` overflow (`Long`) and added JSON recursion depth cap (`depth > 4`) in `RelayFailoverEngine.parseDirectoryPayload`.
- **Test Status**: `./gradlew :app:testDebugUnitTest` passes with regression assertions covering all fixes above (28 tests passing, including `aegisProtocolEngineWorks`, `nativeCoreBridgeParityWorks`, and `appSelfTestEngineProducesSafeReport`).

## 5. Suggested Next Engineering Steps

1. Run `.github/workflows/android-build.yml` on GitHub to verify native C++17 builds (`core_tests`), Android NDK `.so` linkage, R8 split APKs, AAB + `.bin` bundle, and desktop/iOS installer artifacts; fix any platform-specific compiler or packaging warnings reported by CI.
2. Integrate `AegisRatchetSession` into optional opt-in peer DM session negotiation (key exchange + persisted encrypted ratchet state inside Android Keystore-backed storage + peer safety-number verification banner in `ChatScreen`).
3. Add automated integration tests for `MeshMicroRelayServer` WebSocket fragmented text frames and `MESH_INV`/`MESH_WANT` round-trips over loopback.
4. Keep refining WebRTC conference reconnect behavior and `SelfTestSheet` diagnostics as new subsystems are added.
