# Mariagram

Native Android (Kotlin + Jetpack Compose + Material 3) messenger powered by the **Nostr** protocol.

## Features

- **Nostr Key Identity**: Generate a fresh secp256k1 keypair or import an existing `nsec1...` / 64-character hex private key, protected at rest with Android Keystore AES-256-GCM encryption.
- **Multi-Relay Transport**: Concurrent OkHttp WebSocket `RelayPool` with default relays (`wss://nos.lol`, `wss://relay.damus.io`, `wss://relay.primal.net`), NIP-42 `AUTH` (kind `22242`), automatic reconnection backoff, event deduplication, and NIP-17 inbox relay (`10050`) sync.
- **End-to-End Encrypted DMs**: NIP-17 private direct messages (kind `14` text and kind `15` encrypted file references) wrapped with NIP-59 seals (`13`) and gift wraps (`1059`) using NIP-44 v2 (`secp256k1` ECDH + HKDF-SHA256 + ChaCha20 + HMAC-SHA256) and BIP-340 Schnorr signatures.
- **NIP-29 Relay Groups**: Create, join (`host'groupId`), and chat in relay-moderated groups (`wss://groups.0xchat.com`) using kinds `9`, `9000`, `9002`, `9007`, `9021`, `39000`, and `39002`.
- **Blossom Encrypted Media**: Upload and download images and files via Blossom (`https://nostr.download`) with kind `24242` Nostr authorization, AES-256-GCM payload encryption for private chats, and SHA-256 verification.
- **Contacts, Profiles & NIP-05 Discovery**: Sync kind `3` contact lists, publish/fetch kind `0` profiles, and resolve `user@domain` NIP-05 identifiers.
- **Offline Cache**: Local Room SQLite persistence (`MariagramDatabase`) for conversations, messages, profiles, groups, and relays.

## Building Split APKs

The GitHub Actions workflow in `.github/workflows/android-build.yml` builds ABI-split APKs for `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` (without a universal APK):

```bash
./gradlew assembleRelease assembleDebug -PenableAbiSplits=true
```
