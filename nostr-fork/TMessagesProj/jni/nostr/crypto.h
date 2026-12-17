/*
 * Hashing, KDF, stream cipher and encoding helpers for the Nostr engine.
 * Only APIs shared by BoringSSL (Android) and OpenSSL (host tests) are used.
 */

#ifndef NOSTR_CRYPTO_H
#define NOSTR_CRYPTO_H

#include <array>
#include <cstdint>
#include <string>
#include <vector>

namespace nostr {

using Bytes = std::vector<uint8_t>;
using Hash32 = std::array<uint8_t, 32>;

Hash32 sha256(const uint8_t *data, size_t length);
Hash32 sha256(const std::string &data);
Hash32 hmacSha256(const uint8_t *key, size_t keyLength, const uint8_t *data, size_t dataLength);
Hash32 hkdfExtract(const uint8_t *salt, size_t saltLength, const uint8_t *ikm, size_t ikmLength);
Bytes hkdfExpand(const uint8_t *prk, const uint8_t *info, size_t infoLength, size_t length);

// RFC 8439 ChaCha20 with a 96-bit nonce, applied in place.
void chacha20(const uint8_t key[32], const uint8_t nonce[12], uint32_t counter, uint8_t *data, size_t length);

bool aes256GcmEncrypt(const uint8_t key[32], const uint8_t *nonce, size_t nonceLength, const Bytes &plain, Bytes &cipherWithTag);
bool aes256GcmDecrypt(const uint8_t key[32], const uint8_t *nonce, size_t nonceLength, const Bytes &cipherWithTag, Bytes &plain);

bool randomBytes(uint8_t *out, size_t length);
bool constantTimeEquals(const uint8_t *a, const uint8_t *b, size_t length);
void secureZero(void *data, size_t length);

std::string toHex(const uint8_t *data, size_t length);
template <size_t N> std::string toHex(const std::array<uint8_t, N> &data) { return toHex(data.data(), N); }
bool fromHex(const std::string &hex, uint8_t *out, size_t expectedLength);
bool fromHex(const std::string &hex, Bytes &out);

std::string base64Encode(const uint8_t *data, size_t length);
bool base64Decode(const std::string &text, Bytes &out);

}

#endif
