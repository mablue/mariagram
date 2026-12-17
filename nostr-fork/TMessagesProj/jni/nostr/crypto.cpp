#include "crypto.h"

#include <algorithm>
#include <cstring>
#include <openssl/crypto.h>
#include <openssl/evp.h>
#include <openssl/hmac.h>
#include <openssl/rand.h>
#include <openssl/sha.h>

namespace nostr {

Hash32 sha256(const uint8_t *data, size_t length) {
    Hash32 out;
    SHA256(data, length, out.data());
    return out;
}

Hash32 sha256(const std::string &data) {
    return sha256((const uint8_t *) data.data(), data.size());
}

Hash32 hmacSha256(const uint8_t *key, size_t keyLength, const uint8_t *data, size_t dataLength) {
    Hash32 out;
    unsigned int outLength = 32;
    HMAC(EVP_sha256(), key, (int) keyLength, data, dataLength, out.data(), &outLength);
    return out;
}

Hash32 hkdfExtract(const uint8_t *salt, size_t saltLength, const uint8_t *ikm, size_t ikmLength) {
    return hmacSha256(salt, saltLength, ikm, ikmLength);
}

Bytes hkdfExpand(const uint8_t *prk, const uint8_t *info, size_t infoLength, size_t length) {
    Bytes out;
    out.reserve(length);
    Bytes block;
    uint8_t counter = 1;
    while (out.size() < length) {
        Bytes input(block);
        input.insert(input.end(), info, info + infoLength);
        input.push_back(counter++);
        Hash32 t = hmacSha256(prk, 32, input.data(), input.size());
        block.assign(t.begin(), t.end());
        size_t take = std::min(length - out.size(), block.size());
        out.insert(out.end(), block.begin(), block.begin() + take);
    }
    return out;
}

static inline uint32_t rotl32(uint32_t v, int c) {
    return (v << c) | (v >> (32 - c));
}

static inline uint32_t load32le(const uint8_t *p) {
    return (uint32_t) p[0] | ((uint32_t) p[1] << 8) | ((uint32_t) p[2] << 16) | ((uint32_t) p[3] << 24);
}

#define QUARTER_ROUND(a, b, c, d) \
    a += b; d ^= a; d = rotl32(d, 16); \
    c += d; b ^= c; b = rotl32(b, 12); \
    a += b; d ^= a; d = rotl32(d, 8);  \
    c += d; b ^= c; b = rotl32(b, 7);

void chacha20(const uint8_t key[32], const uint8_t nonce[12], uint32_t counter, uint8_t *data, size_t length) {
    uint32_t state[16];
    state[0] = 0x61707865;
    state[1] = 0x3320646e;
    state[2] = 0x79622d32;
    state[3] = 0x6b206574;
    for (int i = 0; i < 8; i++) state[4 + i] = load32le(key + i * 4);
    state[12] = counter;
    for (int i = 0; i < 3; i++) state[13 + i] = load32le(nonce + i * 4);

    uint8_t keystream[64];
    size_t offset = 0;
    while (offset < length) {
        uint32_t x[16];
        memcpy(x, state, sizeof(x));
        for (int i = 0; i < 10; i++) {
            QUARTER_ROUND(x[0], x[4], x[8], x[12])
            QUARTER_ROUND(x[1], x[5], x[9], x[13])
            QUARTER_ROUND(x[2], x[6], x[10], x[14])
            QUARTER_ROUND(x[3], x[7], x[11], x[15])
            QUARTER_ROUND(x[0], x[5], x[10], x[15])
            QUARTER_ROUND(x[1], x[6], x[11], x[12])
            QUARTER_ROUND(x[2], x[7], x[8], x[13])
            QUARTER_ROUND(x[3], x[4], x[9], x[14])
        }
        for (int i = 0; i < 16; i++) {
            uint32_t v = x[i] + state[i];
            keystream[i * 4] = (uint8_t) v;
            keystream[i * 4 + 1] = (uint8_t) (v >> 8);
            keystream[i * 4 + 2] = (uint8_t) (v >> 16);
            keystream[i * 4 + 3] = (uint8_t) (v >> 24);
        }
        size_t take = std::min((size_t) 64, length - offset);
        for (size_t i = 0; i < take; i++) data[offset + i] ^= keystream[i];
        offset += take;
        state[12]++;
    }
    secureZero(keystream, sizeof(keystream));
    secureZero(state, sizeof(state));
}

#undef QUARTER_ROUND

bool aes256GcmEncrypt(const uint8_t key[32], const uint8_t *nonce, size_t nonceLength, const Bytes &plain, Bytes &cipherWithTag) {
    EVP_CIPHER_CTX *ctx = EVP_CIPHER_CTX_new();
    if (!ctx) return false;
    bool ok = false;
    int len = 0;
    cipherWithTag.assign(plain.size() + 16, 0);
    if (EVP_EncryptInit_ex(ctx, EVP_aes_256_gcm(), nullptr, nullptr, nullptr) == 1 &&
        EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_IVLEN, (int) nonceLength, nullptr) == 1 &&
        EVP_EncryptInit_ex(ctx, nullptr, nullptr, key, nonce) == 1 &&
        EVP_EncryptUpdate(ctx, cipherWithTag.data(), &len, plain.data(), (int) plain.size()) == 1) {
        int finalLen = 0;
        if (EVP_EncryptFinal_ex(ctx, cipherWithTag.data() + len, &finalLen) == 1 &&
            EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_GET_TAG, 16, cipherWithTag.data() + plain.size()) == 1) {
            ok = true;
        }
    }
    EVP_CIPHER_CTX_free(ctx);
    if (!ok) cipherWithTag.clear();
    return ok;
}

bool aes256GcmDecrypt(const uint8_t key[32], const uint8_t *nonce, size_t nonceLength, const Bytes &cipherWithTag, Bytes &plain) {
    if (cipherWithTag.size() < 16) return false;
    size_t cipherLength = cipherWithTag.size() - 16;
    EVP_CIPHER_CTX *ctx = EVP_CIPHER_CTX_new();
    if (!ctx) return false;
    bool ok = false;
    int len = 0;
    plain.assign(cipherLength, 0);
    Bytes tag(cipherWithTag.end() - 16, cipherWithTag.end());
    if (EVP_DecryptInit_ex(ctx, EVP_aes_256_gcm(), nullptr, nullptr, nullptr) == 1 &&
        EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_IVLEN, (int) nonceLength, nullptr) == 1 &&
        EVP_DecryptInit_ex(ctx, nullptr, nullptr, key, nonce) == 1 &&
        EVP_DecryptUpdate(ctx, plain.data(), &len, cipherWithTag.data(), (int) cipherLength) == 1 &&
        EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_TAG, 16, tag.data()) == 1) {
        int finalLen = 0;
        ok = EVP_DecryptFinal_ex(ctx, plain.data() + len, &finalLen) == 1;
    }
    EVP_CIPHER_CTX_free(ctx);
    if (!ok) plain.clear();
    return ok;
}

bool randomBytes(uint8_t *out, size_t length) {
    return RAND_bytes(out, (int) length) == 1;
}

bool constantTimeEquals(const uint8_t *a, const uint8_t *b, size_t length) {
    return CRYPTO_memcmp(a, b, length) == 0;
}

void secureZero(void *data, size_t length) {
    OPENSSL_cleanse(data, length);
}

std::string toHex(const uint8_t *data, size_t length) {
    static const char *digits = "0123456789abcdef";
    std::string out;
    out.resize(length * 2);
    for (size_t i = 0; i < length; i++) {
        out[i * 2] = digits[data[i] >> 4];
        out[i * 2 + 1] = digits[data[i] & 0x0F];
    }
    return out;
}

static int hexValue(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return -1;
}

bool fromHex(const std::string &hex, uint8_t *out, size_t expectedLength) {
    if (hex.size() != expectedLength * 2) return false;
    for (size_t i = 0; i < expectedLength; i++) {
        int hi = hexValue(hex[i * 2]);
        int lo = hexValue(hex[i * 2 + 1]);
        if (hi < 0 || lo < 0) return false;
        out[i] = (uint8_t) ((hi << 4) | lo);
    }
    return true;
}

bool fromHex(const std::string &hex, Bytes &out) {
    if (hex.size() % 2 != 0) return false;
    out.resize(hex.size() / 2);
    return fromHex(hex, out.data(), out.size());
}

std::string base64Encode(const uint8_t *data, size_t length) {
    std::string out;
    out.resize(4 * ((length + 2) / 3));
    int written = EVP_EncodeBlock((uint8_t *) &out[0], data, (int) length);
    out.resize(written > 0 ? (size_t) written : 0);
    return out;
}

bool base64Decode(const std::string &text, Bytes &out) {
    if (text.empty() || text.size() % 4 != 0) return false;
    out.resize(3 * text.size() / 4);
    int written = EVP_DecodeBlock(out.data(), (const uint8_t *) text.data(), (int) text.size());
    if (written < 0) return false;
    size_t padding = 0;
    if (text[text.size() - 1] == '=') padding++;
    if (text[text.size() - 2] == '=') padding++;
    out.resize((size_t) written - padding);
    return true;
}

}
