/*
 * secp256k1 identity keys: BIP-340 Schnorr signatures and x-only ECDH for NIP-44.
 */

#ifndef NOSTR_KEYS_H
#define NOSTR_KEYS_H

#include "crypto.h"

namespace nostr {

struct SecretKey {
    std::array<uint8_t, 32> bytes{};
    SecretKey() = default;
    SecretKey(const SecretKey &other) = default;
    SecretKey &operator=(const SecretKey &other) = default;
    ~SecretKey() { secureZero(bytes.data(), bytes.size()); }
};

bool generateSecretKey(SecretKey &out);
bool isValidSecretKey(const uint8_t key[32]);
bool derivePublicKey(const SecretKey &secret, Hash32 &xOnlyPublic);
bool isValidPublicKey(const Hash32 &xOnlyPublic);
bool schnorrSign(const SecretKey &secret, const Hash32 &message, std::array<uint8_t, 64> &signature);
bool schnorrVerify(const Hash32 &xOnlyPublic, const Hash32 &message, const std::array<uint8_t, 64> &signature);
bool sharedSecretX(const SecretKey &secret, const Hash32 &xOnlyPublic, Hash32 &sharedX);

}

#endif
