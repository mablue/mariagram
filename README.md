# Mariagram | ماریاگرام

**English:** Native Android (Kotlin + Jetpack Compose + Material 3) messenger built on the **Nostr** protocol, with local-network sync, WebRTC audio/video conferencing, a shared C++17 core library, and cross-platform packaging.  
**فارسی:** پیام‌رسان بومی اندروید (Kotlin + Jetpack Compose + Material 3) مبتنی بر پروتکل **Nostr** با همگام‌سازی شبکه محلی، کنفرانس صوتی و تصویری WebRTC، هسته مشترک C++17 و بسته‌بندی چندپلتفرمی.

---

## Downloads & Latest Releases | دانلود آخرین نسخه و همه نسخه‌ها

Browse all releases: **[All Releases / مشاهده همه نسخه‌ها](https://github.com/mablue/mariagram/releases)** · Latest release page: **[Latest Release / صفحه آخرین نسخه](https://github.com/mablue/mariagram/releases/latest)**  
Every release is automatically versioned and published directly to GitHub Releases with `SHA256SUMS.txt` integrity checksums (Package ID: `ir.masoudsoft.mariagram`).  
تمام نسخه‌ها به‌صورت خودکار شماره‌گذاری شده و همراه با فایل بررسی اصالت `SHA256SUMS.txt` مستقیماً در بخش Releases گیتهاب منتشر می‌شوند (شناسه پکیج: `ir.masoudsoft.mariagram`).

| Platform / پلتفرم | Latest Direct Link / لینک مستقیم آخرین نسخه | Notes / توضیحات |
| --- | --- | --- |
| **Android 64-bit (`arm64-v8a`)** | [Mariagram-android-arm64-v8a-r8.apk](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-android-arm64-v8a-r8.apk) | Recommended R8 signed APK (native C++17 core) / نسخه پیشنهادی امضاشده برای گوشی‌های جدید |
| **Android 32-bit (`armeabi-v7a`)** | [Mariagram-android-armeabi-v7a-r8.apk](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-android-armeabi-v7a-r8.apk) | R8 signed APK for 32-bit ARM / نسخه امضاشده برای دستگاه‌های ۳۲ بیتی |
| **Cafe Bazaar Bundle (`.aab`)** | [Mariagram-cafebazaar-release.aab](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-cafebazaar-release.aab) | Signed Android App Bundle / بسته AAB امضاشده |
| **Cafe Bazaar Signature (`.bin`)** | [Mariagram-cafebazaar-release.bin](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-cafebazaar-release.bin) | Offline `cafebazaar/bundle-signer` `.bin` file / فایل امضای آفلاین `.bin` کافه‌بازار |
| **Windows Installer (`.exe`)** | [Mariagram-windows-x64.exe](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-windows-x64.exe) | NSIS installer for Windows x64 / نصاب ویندوز |
| **Windows Portable (`.exe`)** | [Mariagram-windows-portable.exe](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-windows-portable.exe) | No-install portable Windows app / نسخه پرتابل ویندوز |
| **Linux (`AppImage`)** | [Mariagram-linux-x86_64.AppImage](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-linux-x86_64.AppImage) | Portable universal Linux app / نسخه پرتابل لینوکس |
| **Linux (`DEB`)** | [Mariagram-linux-amd64.deb](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-linux-amd64.deb) | Ubuntu / Debian package / بسته نصبی دبیان و اوبونتو |
| **Linux (`RPM`)** | [Mariagram-linux-x86_64.rpm](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-linux-x86_64.rpm) | Fedora / RHEL / openSUSE package / بسته نصبی فدورا و RPM |
| **macOS (`DMG`)** | [Mariagram-macos.dmg](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-macos.dmg) | macOS disk image / نصاب مک |
| **iOS (Unsigned `IPA`)** | [Mariagram-ios-unsigned.ipa](https://github.com/mablue/mariagram/releases/latest/download/Mariagram-ios-unsigned.ipa) | Unsigned IPA for personal signing / خروجی امضانشده آیفون |
| **SHA-256 Checksums** | [SHA256SUMS.txt](https://github.com/mablue/mariagram/releases/latest/download/SHA256SUMS.txt) | Verification digests for every file / بررسی اصالت تمام فایل‌ها |

> **Note / نکته:** Android split APKs are signed with the permanent release keystore (no universal APK is produced). The R8 `mapping.txt` file is kept strictly as a private workflow artifact and is not attached to public releases.  
> APKهای جداگانه اندروید با کلید دائمی امضا می‌شوند (نسخه یونیورسال ساخته نمی‌شود). فایل `mapping.txt` فقط در آرتیفکت خصوصی ورک‌فلو نگه‌داری می‌شود.

---

## Key Features | امکانات اصلی

- **Nostr Key Identity / هویت کلید Nostr:** Generate a fresh `secp256k1` keypair or import `nsec1...` / hex64 private keys, protected at rest with Android Keystore (`AES-256-GCM`). / ساخت کلید جدید یا ورود با کلید خصوصی `nsec1...` با رمزنگاری محلی Android Keystore.
- **Multi-Relay Transport & Failover / اتصال چندرله و جابه‌جایی خودکار:** Concurrent WebSocket `RelayPool` with relay health scoring, automatic reconnection, NIP-42 `AUTH` (`22242`), NIP-17 inbox relay (`10050`) sync, and DoH fallback with circuit-breaker cooldown. / اتصال هم‌زمان به چند رله با امتیازدهی سلامت، اتصال مجدد خودکار و مدار قطع اضطراری در DNS.
- **End-to-End Encrypted DMs / پیام‌های خصوصی رمزنگاری‌شده:** NIP-17 DMs (`14`/`15`) wrapped with NIP-59 seals (`13`) and gift wraps (`1059`) using NIP-44 v2 (`secp256k1` ECDH + HKDF-SHA256 + ChaCha20 + HMAC-SHA256) and BIP-340 Schnorr signatures. / پیام خصوصی سرتاسر رمزنگاری‌شده بر پایه NIP-17/59/44.
- **Aegis Privacy Layer / لایه امنیتی Aegis:** Standard NIST/IETF primitives (`ECDH P-256`, `HKDF-SHA256`, `HMAC-SHA256`, `AES-256-GCM`, `SHA256withECDSA`) providing forward-secret & post-compromise-secure ratcheting, immediate old-key memory wiping, uniform bucket padding (`256B`–`4096B`+), dual-signed key rotation proofs, and symmetric safety fingerprints. / کلیدهای چرخشی پیشرو، پاک‌سازی فوری کلیدهای قبلی از حافظه، هم‌اندازه‌سازی بسته‌ها، گواهی چرخش کلید و اثرانگشت امنیتی متقارن.
- **NIP-29 Relay Groups / گروه‌های Nostr:** Create, join (`host'groupId`), and moderate groups (`9`, `9000`, `9002`, `9007`, `9021`, `39000`, `39002`). / ساخت، عضویت و مدیریت گروه‌ها.
- **Voice & Video Conferences / کنفرانس صوتی و تصویری:** WebRTC 1:1 and group calls with VP8/H264 hardware video, camera switch, grid/spotlight layouts, draggable self-preview, floating reactions, hand-raise, quality telemetry, and configurable STUN/TURN. / تماس و کنفرانس صوتی/تصویری WebRTC با کیفیت زنده و چیدمان شبکه‌ای یا متمرکز.
- **Local Micro-Relay & Embedded Web/PWA / میکرو-رله داخلی و کلاینت وب:** Built-in RFC 6455 WebSocket + HTTP micro-relay (`MeshMicroRelayServer`) supporting direct LAN/hotspot set-reconciliation (`MESH_INV` / `MESH_WANT` / `MESH_EVENT`), WebSocket fragmentation reassembly, `/health` JSON, and an embedded HTML5/PWA client at `/`, `/web`, and `/conf`. / رله داخلی شبکه محلی/هات‌اسپات با همگام‌سازی مستقیم و رابط وب داخلی.
- **Blossom Encrypted Media / مدیای رمزنگاری‌شده Blossom:** Media upload/download with kind `24242` Nostr auth, `AES-256-GCM` encryption for private chats, and SHA-256 verification. / آپلود و دانلود رمزنگاری‌شده فایل با راستی‌آزمایی SHA-256.
- **Shared C++17 Core / هسته مشترک C++17:** Zero-dependency C++17 library in `core/` (FIPS 180-4 SHA-256, FNV-1a 64-bit, relay scoring, call quality grading, IPv4/IPv6 ICE URL validation, Persian/Arabic UTF-8 normalization, conference URL builder) bridged via JNI (`NativeCoreBridge`) with identical Kotlin fallback. / کتابخانه مستقل C++17 مشترک بین اندروید، دسکتاپ و آیفون.
- **Live Self-Test Diagnostics / خودآزمایی زنده:** 13-check on-device diagnostic runner (`AppSelfTestEngine`) verifying subsystems without ever exporting private keys or message bodies. / ۱۳ تست زنده سلامت اپ بدون افشای کلید خصوصی یا متن پیام‌ها.
- **Localization & Offline Cache / چندزبانه‌بودن و کش آفلاین:** Room SQLite cache (`MariagramDatabase`) plus English (`en`), Persian (`fa`), and Arabic (`ar`) UI with RTL support and bundled Mikhak typography. / کش آفلاین داخلی و پشتیبانی کامل از فارسی، عربی و انگلیسی.

---

## Project Structure | ساختار پروژه

- `app/` — Android Kotlin/Jetpack Compose client & unit tests
- `core/` — Portable C++17 shared core (`include/`, `src/`, `tests/`, `CMakeLists.txt`)
- `packaging/desktop/` — Electron desktop wrapper (Windows, Linux, macOS)
- `packaging/ios/` — Capacitor iOS wrapper configuration
- `.github/workflows/android-build.yml` — Unified auto-versioned multi-platform build & GitHub Release pipeline

---

## Building & Testing | بیلد و تست

### Android Unit Tests

```bash
./gradlew :app:testDebugUnitTest
```

### Android Split APKs (No Universal APK) & Bundle

```bash
./gradlew :app:assembleRelease -PenableAbiSplits=true -PenableNativeCore=true
./gradlew :app:bundleRelease -PenableNativeCore=true
```

### Shared C++17 Core Tests

```bash
cmake -S core -B core/build -DCMAKE_BUILD_TYPE=Release
cmake --build core/build --config Release
ctest --test-dir core/build --output-on-failure
```

### Automated GitHub Release | انتشار خودکار روی گیتهاب

`.github/workflows/android-build.yml` automatically computes version numbers from `version.properties` (or `v*` tags), builds and signs all Android split APKs and the AAB/`.bin` bundle with the permanent release keystore, compiles/tests the C++17 core and desktop/iOS installers, and publishes everything directly as the **latest official GitHub Release** with bilingual notes and `SHA256SUMS.txt`.
