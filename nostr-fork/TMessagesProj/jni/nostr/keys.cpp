#include "keys.h"

#include <cstring>
#include <mutex>
#include <secp256k1.h>
#include <secp256k1_ecdh.h>
#include <secp256k1_extrakeys.h>
#include <secp256k1_schnorrsig.h>

namespace nostr {

static secp256k1_context *context() {
    static secp256k1_context *ctx = nullptr;
    static std::once_flag once;
    std::call_once(once, [] {
        ctx = secp256k1_context_create(SECP256K1_CONTEXT_NONE);
        uint8_t seed[32];
        if (randomBytes(seed, sizeof(seed))) {
            if (!secp256k1_context_randomize(ctx, seed)) {
                // Randomization only hardens against side channels; signing stays correct without it.
            }
        }
        secureZero(seed, sizeof(seed));
    });
    return ctx;
}

bool isValidSecretKey(const uint8_t key[32]) {
    return secp256k1_ec_seckey_verify(context(), key) == 1;
}

bool generateSecretKey(SecretKey &out) {
    for (int attempt = 0; attempt < 8; attempt++) {
        if (!randomBytes(out.bytes.data(), 32)) return false;
        if (isValidSecretKey(out.bytes.data())) return true;
    }
    return false;
}

bool derivePublicKey(const SecretKey &secret, Hash32 &xOnlyPublic) {
    secp256k1_keypair keypair;
    if (!secp256k1_keypair_create(context(), &keypair, secret.bytes.data())) return false;
    secp256k1_xonly_pubkey pubkey;
    bool ok = secp256k1_keypair_xonly_pub(context(), &pubkey, nullptr, &keypair) == 1 &&
              secp256k1_xonly_pubkey_serialize(context(), xOnlyPublic.data(), &pubkey) == 1;
    secureZero(&keypair, sizeof(keypair));
    return ok;
}

bool isValidPublicKey(const Hash32 &xOnlyPublic) {
    secp256k1_xonly_pubkey pubkey;
    return secp256k1_xonly_pubkey_parse(context(), &pubkey, xOnlyPublic.data()) == 1;
}

bool schnorrSign(const SecretKey &secret, const Hash32 &message, std::array<uint8_t, 64> &signature) {
    secp256k1_keypair keypair;
    if (!secp256k1_keypair_create(context(), &keypair, secret.bytes.data())) return false;
    uint8_t auxRand[32];
    bool ok = randomBytes(auxRand, sizeof(auxRand)) &&
              secp256k1_schnorrsig_sign32(context(), signature.data(), message.data(), &keypair, auxRand) == 1;
    secureZero(&keypair, sizeof(keypair));
    secureZero(auxRand, sizeof(auxRand));
    return ok;
}

bool schnorrVerify(const Hash32 &xOnlyPublic, const Hash32 &message, const std::array<uint8_t, 64> &signature) {
    secp256k1_xonly_pubkey pubkey;
    if (!secp256k1_xonly_pubkey_parse(context(), &pubkey, xOnlyPublic.data())) return false;
    return secp256k1_schnorrsig_verify(context(), signature.data(), message.data(), 32, &pubkey) == 1;
}

static int copyXCoordinate(unsigned char *output, const unsigned char *x32, const unsigned char *, void *) {
    memcpy(output, x32, 32);
    return 1;
}

bool sharedSecretX(const SecretKey &secret, const Hash32 &xOnlyPublic, Hash32 &sharedX) {
    uint8_t compressed[33];
    compressed[0] = 0x02;
    memcpy(compressed + 1, xOnlyPublic.data(), 32);
    secp256k1_pubkey pubkey;
    if (!secp256k1_ec_pubkey_parse(context(), &pubkey, compressed, sizeof(compressed))) return false;
    return secp256k1_ecdh(context(), sharedX.data(), &pubkey, secret.bytes.data(), copyXCoordinate, nullptr) == 1;
}

}
