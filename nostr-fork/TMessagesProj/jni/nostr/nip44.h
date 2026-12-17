/*
 * NIP-44 v2 versioned encryption (secp256k1 ECDH, HKDF-SHA256, ChaCha20, HMAC-SHA256).
 */

#ifndef NOSTR_NIP44_H
#define NOSTR_NIP44_H

#include "keys.h"

namespace nostr {
namespace nip44 {

bool conversationKey(const SecretKey &secret, const Hash32 &peerPublic, Hash32 &out);
size_t paddedLength(size_t unpaddedLength);
bool encryptWithNonce(const Hash32 &conversationKey, const std::string &plaintext, const uint8_t nonce[32], std::string &payload);
bool encrypt(const Hash32 &conversationKey, const std::string &plaintext, std::string &payload);
bool decrypt(const Hash32 &conversationKey, const std::string &payload, std::string &plaintext);

bool encrypt(const SecretKey &secret, const std::string &peerPublicHex, const std::string &plaintext, std::string &payload);
bool decrypt(const SecretKey &secret, const std::string &peerPublicHex, const std::string &payload, std::string &plaintext);

}
}

#endif
