# Mariagram

Native Android (Kotlin + Jetpack Compose + Material 3) messenger built on the **Nostr** protocol, with local-network sync, WebRTC audio/video conferencing, a shared C++17 core library, and cross-platform packaging.

## Key Features

- **Nostr Key Identity**: Generate a fresh `secp256k1` keypair or import an existing `nsec1...` / 64-character hex private key, encrypted at rest via Android Keystore (`AES-256-GCM`).
- **Multi-Relay Transport & Failover**: Concurrent OkHttp WebSocket `RelayPool` with automatic reconnection, relay health scoring, public directory discovery, NIP-42 `AUTH` (kind `22242`), event deduplication, NIP-17 inbox relay (`10050`) sync, and DoH DNS fallback with failure cooldown.
- **End-to-End Encrypted DMs**: NIP-17 private direct messages (kind `14` text and kind `15` encrypted file references) wrapped with NIP-59 seals (`13`) and gift wraps (`1059`) using NIP-44 v2 (`secp256k1` ECDH + HKDF-SHA256 + ChaCha20 + HMAC-SHA256) and BIP-340 Schnorr signatures.
- **Aegis Privacy Layer (Experimental Local Vault)**: Standard NIST/IETF cryptographic primitives (`ECDH P-256`, `HKDF-SHA256`, `HMAC-SHA256`, `AES-256-GCM`, `SHA256withECDSA`) providing forward-secret & post-compromise-secure ratcheting, immediate old-key memory wiping, uniform bucket padding (`256B`–`4096B`+), dual-signed key rotation proofs, and symmetric anti-MITM safety fingerprints.
- **NIP-29 Relay Groups**: Create, join (`host'groupId`), and chat in relay-moderated groups using kinds `9`, `9000`, `9002`, `9007`, `9021`, `39000`, and `39002`.
- **Voice & Video Conferences**: WebRTC 1:1 and group conferences with hardware VP8/H264 video, camera switching, spotlight/grid layouts, draggable self-preview, floating reactions, hand-raise, connection quality telemetry, and configurable STUN/TURN servers.
- **Local Micro-Relay & Embedded Web/PWA Client**: Built-in RFC 6455 WebSocket + HTTP micro-relay (`MeshMicroRelayServer`) supporting local LAN/hotspot set-reconciliation (`MESH_INV` / `MESH_WANT` / `MESH_EVENT`), WebSocket fragmentation reassembly, `/health` JSON status, and an embedded HTML5/PWA client served at `/`, `/web`, and `/conf`.
- **Blossom Encrypted Media**: Upload and download media via Blossom (`https://nostr.download`) with kind `24242` Nostr authorization, `AES-256-GCM` encryption for private chats, and SHA-256 verification.
- **Shared C++17 Core**: Zero-dependency C++17 library under `core/` (FIPS 180-4 SHA-256, FNV-1a 64-bit hash, relay scoring, call quality grading, IPv4/IPv6 ICE URL validation, Persian/Arabic UTF-8 normalization, and conference URL builder) bridged via JNI (`NativeCoreBridge`) with identical pure-Kotlin fallback.
- **Live Self-Test Diagnostics**: On-device 13-check diagnostic runner (`AppSelfTestEngine`) verifying environment, C++17 bridge vectors, identity round-trip, relays, WebRTC signaling, ICE/TURN config, embedded web server, cross-platform links, emoji engine, storage, permissions, Aegis cryptography, and localization (never exports private keys or message bodies).
- **Offline Cache & Localization**: Room SQLite cache (`MariagramDatabase`) and full English (`en`), Persian (`fa`), and Arabic (`ar`) localization with RTL support and bundled Mikhak typography.

## Project Structure

- `app/` — Android Kotlin/Jetpack Compose client and JVM/Robolectric unit tests
- `core/` — Portable C++17 shared core (`include/`, `src/`, `tests/`, `CMakeLists.txt`)
- `packaging/desktop/` — Electron desktop wrapper (Windows EXE/Portable, Linux AppImage/DEB/RPM, macOS DMG)
- `packaging/ios/` — Capacitor iOS wrapper configuration
- `.github/workflows/` — Automated Android ABI-split builds and multi-platform CI workflows

## Building & Testing

### Android Unit Tests

```bash
./gradlew :app:testDebugUnitTest
```

### Android Split APKs (No Universal APK)

`.github/workflows/android-build.yml` builds ABI-split APKs for `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64`:

```bash
./gradlew assembleRelease assembleDebug -PenableAbiSplits=true
```

To compile and link the optional native C++17 JNI library with Android NDK:

```bash
./gradlew assembleRelease -PenableAbiSplits=true -PenableNativeCore=true
```

### Shared C++17 Core Tests

```bash
cmake -S core -B core/build -DCMAKE_BUILD_TYPE=Release
cmake --build core/build --config Release
ctest --test-dir core/build --output-on-failure
```

### Unified Multi-Platform Release Workflow

`.github/workflows/android-build.yml` resolves auto-versioning once and builds Android R8 ABI-split APKs (no universal APK), signed release AAB + offline `.bin` signature bundle, C++17 core libraries/tests, and Windows/Linux/macOS/iOS artifacts.
