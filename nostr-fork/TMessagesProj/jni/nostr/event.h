/*
 * NIP-01 events.
 */

#ifndef NOSTR_EVENT_H
#define NOSTR_EVENT_H

#include "json.h"
#include "keys.h"

namespace nostr {

using Tags = std::vector<std::vector<std::string>>;

struct Event {
    std::string id;
    std::string pubkey;
    int64_t createdAt = 0;
    int kind = 0;
    Tags tags;
    std::string content;
    std::string sig;

    static bool fromJson(const Json &json, Event &out);
    static bool fromJsonString(const std::string &text, Event &out);
    Json toJson(bool includeSignature = true) const;
    std::string toJsonString(bool includeSignature = true) const;

    std::string serializeForId() const;
    Hash32 computeId() const;
    void assignId();
    bool sign(const SecretKey &secret);
    bool verify() const;

    std::string firstTag(const std::string &name) const;
};

bool tagsFromJson(const Json &json, Tags &out);
Json tagsToJson(const Tags &tags);
int64_t unixNow();

}

#endif
