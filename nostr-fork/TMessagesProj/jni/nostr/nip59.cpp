#include "nip59.h"

#include "nip44.h"

namespace nostr {
namespace nip59 {

static const int64_t kTimestampJitterSeconds = 2 * 24 * 60 * 60;

static int64_t randomizedTimestamp() {
    uint32_t r = 0;
    randomBytes((uint8_t *) &r, sizeof(r));
    return unixNow() - (int64_t) (r % kTimestampJitterSeconds);
}

Event makeRumor(const std::string &senderPublicHex, int kind, const Tags &tags, const std::string &content, int64_t createdAt) {
    Event rumor;
    rumor.pubkey = senderPublicHex;
    rumor.kind = kind;
    rumor.tags = tags;
    rumor.content = content;
    rumor.createdAt = createdAt > 0 ? createdAt : unixNow();
    rumor.assignId();
    return rumor;
}

bool wrap(const SecretKey &sender, const Event &rumor, const std::string &recipientPublicHex, Event &giftWrap) {
    Event seal;
    seal.kind = 13;
    seal.createdAt = randomizedTimestamp();
    if (!nip44::encrypt(sender, recipientPublicHex, rumor.toJsonString(false), seal.content)) return false;
    if (!seal.sign(sender)) return false;

    SecretKey ephemeral;
    if (!generateSecretKey(ephemeral)) return false;
    giftWrap = Event();
    giftWrap.kind = 1059;
    giftWrap.createdAt = randomizedTimestamp();
    giftWrap.tags.push_back({"p", recipientPublicHex});
    if (!nip44::encrypt(ephemeral, recipientPublicHex, seal.toJsonString(true), giftWrap.content)) return false;
    return giftWrap.sign(ephemeral);
}

bool unwrap(const SecretKey &recipient, const Event &giftWrap, Event &rumor) {
    if (giftWrap.kind != 1059 || !giftWrap.verify()) return false;
    std::string sealJson;
    if (!nip44::decrypt(recipient, giftWrap.pubkey, giftWrap.content, sealJson)) return false;
    Event seal;
    if (!Event::fromJsonString(sealJson, seal) || seal.kind != 13 || !seal.verify()) return false;
    std::string rumorJson;
    if (!nip44::decrypt(recipient, seal.pubkey, seal.content, rumorJson)) return false;
    if (!Event::fromJsonString(rumorJson, rumor)) return false;
    if (rumor.pubkey != seal.pubkey) return false;
    rumor.sig.clear();
    rumor.assignId();
    return true;
}

}
}
