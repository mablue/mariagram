#include "nip44.h"

#include <cstring>

namespace nostr {
namespace nip44 {

static const uint8_t kVersion = 2;
static const size_t kMinPlaintext = 1;
static const size_t kMaxPlaintext = 65535;

bool conversationKey(const SecretKey &secret, const Hash32 &peerPublic, Hash32 &out) {
    Hash32 shared;
    if (!sharedSecretX(secret, peerPublic, shared)) return false;
    static const char *salt = "nip44-v2";
    out = hkdfExtract((const uint8_t *) salt, strlen(salt), shared.data(), shared.size());
    secureZero(shared.data(), shared.size());
    return true;
}

size_t paddedLength(size_t unpaddedLength) {
    if (unpaddedLength <= 32) return 32;
    size_t nextPower = 1;
    while (nextPower < unpaddedLength) nextPower <<= 1;
    size_t chunk = nextPower <= 256 ? 32 : nextPower / 8;
    return chunk * ((unpaddedLength - 1) / chunk + 1);
}

struct MessageKeys {
    uint8_t chachaKey[32];
    uint8_t chachaNonce[12];
    uint8_t hmacKey[32];
    ~MessageKeys() { secureZero(this, sizeof(*this)); }
};

static void deriveMessageKeys(const Hash32 &conversationKey, const uint8_t nonce[32], MessageKeys &keys) {
    Bytes expanded = hkdfExpand(conversationKey.data(), nonce, 32, 76);
    memcpy(keys.chachaKey, expanded.data(), 32);
    memcpy(keys.chachaNonce, expanded.data() + 32, 12);
    memcpy(keys.hmacKey, expanded.data() + 44, 32);
    secureZero(expanded.data(), expanded.size());
}

static Hash32 macWithAad(const uint8_t hmacKey[32], const uint8_t nonce[32], const uint8_t *ciphertext, size_t length) {
    Bytes input(nonce, nonce + 32);
    input.insert(input.end(), ciphertext, ciphertext + length);
    return hmacSha256(hmacKey, 32, input.data(), input.size());
}

bool encryptWithNonce(const Hash32 &conversationKey, const std::string &plaintext, const uint8_t nonce[32], std::string &payload) {
    if (plaintext.size() < kMinPlaintext || plaintext.size() > kMaxPlaintext) return false;
    MessageKeys keys;
    deriveMessageKeys(conversationKey, nonce, keys);

    size_t padded = paddedLength(plaintext.size());
    Bytes buffer(2 + padded, 0);
    buffer[0] = (uint8_t) (plaintext.size() >> 8);
    buffer[1] = (uint8_t) (plaintext.size() & 0xFF);
    memcpy(buffer.data() + 2, plaintext.data(), plaintext.size());
    chacha20(keys.chachaKey, keys.chachaNonce, 0, buffer.data(), buffer.size());

    Hash32 mac = macWithAad(keys.hmacKey, nonce, buffer.data(), buffer.size());

    Bytes out;
    out.reserve(1 + 32 + buffer.size() + 32);
    out.push_back(kVersion);
    out.insert(out.end(), nonce, nonce + 32);
    out.insert(out.end(), buffer.begin(), buffer.end());
    out.insert(out.end(), mac.begin(), mac.end());
    payload = base64Encode(out.data(), out.size());
    return true;
}

bool encrypt(const Hash32 &conversationKey, const std::string &plaintext, std::string &payload) {
    uint8_t nonce[32];
    if (!randomBytes(nonce, sizeof(nonce))) return false;
    return encryptWithNonce(conversationKey, plaintext, nonce, payload);
}

bool decrypt(const Hash32 &conversationKey, const std::string &payload, std::string &plaintext) {
    if (payload.empty() || payload[0] == '#') return false;
    if (payload.size() < 132 || payload.size() > 87472) return false;
    Bytes data;
    if (!base64Decode(payload, data)) return false;
    if (data.size() < 99 || data.size() > 65603) return false;
    if (data[0] != kVersion) return false;

    const uint8_t *nonce = data.data() + 1;
    const uint8_t *ciphertext = data.data() + 33;
    size_t cipherLength = data.size() - 33 - 32;
    const uint8_t *mac = data.data() + data.size() - 32;

    MessageKeys keys;
    deriveMessageKeys(conversationKey, nonce, keys);
    Hash32 expected = macWithAad(keys.hmacKey, nonce, ciphertext, cipherLength);
    if (!constantTimeEquals(expected.data(), mac, 32)) return false;

    Bytes padded(ciphertext, ciphertext + cipherLength);
    chacha20(keys.chachaKey, keys.chachaNonce, 0, padded.data(), padded.size());
    if (padded.size() < 2) return false;
    size_t length = ((size_t) padded[0] << 8) | padded[1];
    if (length < kMinPlaintext || length > kMaxPlaintext) return false;
    if (padded.size() != 2 + paddedLength(length)) return false;
    plaintext.assign((const char *) padded.data() + 2, length);
    secureZero(padded.data(), padded.size());
    return true;
}

bool encrypt(const SecretKey &secret, const std::string &peerPublicHex, const std::string &plaintext, std::string &payload) {
    Hash32 peer;
    Hash32 key;
    if (!fromHex(peerPublicHex, peer.data(), 32) || !conversationKey(secret, peer, key)) return false;
    bool ok = encrypt(key, plaintext, payload);
    secureZero(key.data(), key.size());
    return ok;
}

bool decrypt(const SecretKey &secret, const std::string &peerPublicHex, const std::string &payload, std::string &plaintext) {
    Hash32 peer;
    Hash32 key;
    if (!fromHex(peerPublicHex, peer.data(), 32) || !conversationKey(secret, peer, key)) return false;
    bool ok = decrypt(key, payload, plaintext);
    secureZero(key.data(), key.size());
    return ok;
}

}
}
