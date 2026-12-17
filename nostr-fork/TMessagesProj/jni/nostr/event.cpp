#include "event.h"

#include <ctime>

namespace nostr {

int64_t unixNow() {
    return (int64_t) time(nullptr);
}

static bool isLowerHex(const std::string &value, size_t length) {
    if (value.size() != length) return false;
    for (char c : value) {
        if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
    }
    return true;
}

bool tagsFromJson(const Json &json, Tags &out) {
    if (!json.isArray()) return false;
    out.clear();
    for (const Json &tag : json.items()) {
        if (!tag.isArray()) return false;
        std::vector<std::string> values;
        for (const Json &value : tag.items()) {
            if (!value.isString()) return false;
            values.push_back(value.str());
        }
        out.push_back(std::move(values));
    }
    return true;
}

Json tagsToJson(const Tags &tags) {
    Json array = Json::array();
    for (const auto &tag : tags) {
        Json item = Json::array();
        for (const auto &value : tag) item.push(Json(value));
        array.push(std::move(item));
    }
    return array;
}

bool Event::fromJson(const Json &json, Event &out) {
    if (!json.isObject()) return false;
    if (!json["pubkey"].isString() || !json["created_at"].isNumber() || !json["kind"].isNumber() ||
        !json["content"].isString()) {
        return false;
    }
    out.id = json["id"].isString() ? json["id"].str() : "";
    out.pubkey = json["pubkey"].str();
    out.createdAt = json["created_at"].integer();
    out.kind = (int) json["kind"].integer();
    out.content = json["content"].str();
    out.sig = json["sig"].isString() ? json["sig"].str() : "";
    if (!tagsFromJson(json["tags"], out.tags)) return false;
    return isLowerHex(out.pubkey, 64);
}

bool Event::fromJsonString(const std::string &text, Event &out) {
    Json json;
    return Json::parse(text, json) && fromJson(json, out);
}

Json Event::toJson(bool includeSignature) const {
    Json json = Json::object();
    json.set("id", Json(id));
    json.set("pubkey", Json(pubkey));
    json.set("created_at", Json(createdAt));
    json.set("kind", Json(kind));
    json.set("tags", tagsToJson(tags));
    json.set("content", Json(content));
    if (includeSignature) json.set("sig", Json(sig));
    return json;
}

std::string Event::toJsonString(bool includeSignature) const {
    return toJson(includeSignature).dump();
}

std::string Event::serializeForId() const {
    Json array = Json::array();
    array.push(Json(0));
    array.push(Json(pubkey));
    array.push(Json(createdAt));
    array.push(Json(kind));
    array.push(tagsToJson(tags));
    array.push(Json(content));
    return array.dump();
}

Hash32 Event::computeId() const {
    return sha256(serializeForId());
}

void Event::assignId() {
    id = toHex(computeId());
}

bool Event::sign(const SecretKey &secret) {
    Hash32 publicKey;
    if (!derivePublicKey(secret, publicKey)) return false;
    pubkey = toHex(publicKey);
    Hash32 hash = computeId();
    id = toHex(hash);
    std::array<uint8_t, 64> signature;
    if (!schnorrSign(secret, hash, signature)) return false;
    sig = toHex(signature.data(), signature.size());
    return true;
}

bool Event::verify() const {
    Hash32 publicKey;
    Hash32 claimedId;
    std::array<uint8_t, 64> signature;
    if (!fromHex(pubkey, publicKey.data(), 32) || !fromHex(id, claimedId.data(), 32) ||
        !fromHex(sig, signature.data(), 64)) {
        return false;
    }
    Hash32 actualId = computeId();
    if (!constantTimeEquals(actualId.data(), claimedId.data(), 32)) return false;
    return schnorrVerify(publicKey, actualId, signature);
}

std::string Event::firstTag(const std::string &name) const {
    for (const auto &tag : tags) {
        if (tag.size() >= 2 && tag[0] == name) return tag[1];
    }
    return "";
}

}
