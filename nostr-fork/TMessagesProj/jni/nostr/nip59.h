/*
 * NIP-59 gift wrap (rumor -> kind 13 seal -> kind 1059 wrap), used by NIP-17 private messages.
 */

#ifndef NOSTR_NIP59_H
#define NOSTR_NIP59_H

#include "event.h"

namespace nostr {
namespace nip59 {

Event makeRumor(const std::string &senderPublicHex, int kind, const Tags &tags, const std::string &content, int64_t createdAt);
bool wrap(const SecretKey &sender, const Event &rumor, const std::string &recipientPublicHex, Event &giftWrap);

// Checks the wrap and seal signatures and that the rumor author matches the seal signer.
bool unwrap(const SecretKey &recipient, const Event &giftWrap, Event &rumor);

}
}

#endif
