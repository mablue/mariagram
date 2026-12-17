/*
 * Host-side tests for the Nostr engine. Build with tests/CMakeLists.txt.
 *   host_tests <nip44.vectors.json> [relay-url]
 * With a relay URL the live test publishes a NIP-17 gift wrap and reads it back.
 */

#include "../blossom.h"
#include "../nip44.h"
#include "../nip59.h"
#include "../relay_pool.h"

#include <chrono>
#include <condition_variable>
#include <cstdio>
#include <fstream>
#include <sstream>

using namespace nostr;

static int failures = 0;
static int checks = 0;

#define CHECK(cond, msg) do { checks++; if (!(cond)) { failures++; fprintf(stderr, "FAIL: %s (%s:%d)\n", msg, __FILE__, __LINE__); } } while (0)

static bool secretFromHex(const std::string &hex, SecretKey &out) {
    return fromHex(hex, out.bytes.data(), 32);
}

static void testNip44Vectors(const std::string &path) {
    std::ifstream file(path);
    std::stringstream buffer;
    buffer << file.rdbuf();
    Json root;
    CHECK(Json::parse(buffer.str(), root), "parse nip44 vectors");
    const Json &valid = root["v2"]["valid"];

    int conv = 0;
    for (const Json &v : valid["get_conversation_key"].items()) {
        SecretKey sec;
        Hash32 pub;
        Hash32 key;
        secretFromHex(v["sec1"].str(), sec);
        fromHex(v["pub2"].str(), pub.data(), 32);
        CHECK(nip44::conversationKey(sec, pub, key) && toHex(key) == v["conversation_key"].str(), "conversation key vector");
        conv++;
    }

    int enc = 0;
    for (const Json &v : valid["encrypt_decrypt"].items()) {
        Hash32 key;
        uint8_t nonce[32];
        fromHex(v["conversation_key"].str(), key.data(), 32);
        fromHex(v["nonce"].str(), nonce, 32);
        std::string payload;
        CHECK(nip44::encryptWithNonce(key, v["plaintext"].str(), nonce, payload), "encrypt vector");
        CHECK(payload == v["payload"].str(), "payload matches vector");
        std::string plain;
        CHECK(nip44::decrypt(key, v["payload"].str(), plain) && plain == v["plaintext"].str(), "decrypt vector");
        enc++;
    }

    int pad = 0;
    for (const Json &v : valid["calc_padded_len"].items()) {
        CHECK(nip44::paddedLength((size_t) v[0].integer()) == (size_t) v[1].integer(), "padded length vector");
        pad++;
    }

    int bad = 0;
    for (const Json &v : root["v2"]["invalid"]["decrypt"].items()) {
        Hash32 key;
        fromHex(v["conversation_key"].str(), key.data(), 32);
        std::string plain;
        CHECK(!nip44::decrypt(key, v["payload"].str(), plain), v["note"].str().c_str());
        bad++;
    }
    printf("nip44: %d conversation keys, %d encrypt/decrypt, %d padding, %d invalid payloads\n", conv, enc, pad, bad);
}

static void testEventsAndGiftWrap() {
    SecretKey alice;
    SecretKey bob;
    CHECK(generateSecretKey(alice) && generateSecretKey(bob), "generate keys");
    Hash32 alicePub;
    Hash32 bobPub;
    derivePublicKey(alice, alicePub);
    derivePublicKey(bob, bobPub);

    Event note;
    note.kind = 1;
    note.createdAt = unixNow();
    note.content = "quote \" backslash \\ newline \n tab \t unicode \xC3\xA9 control \x01";
    note.tags.push_back({"t", "nostr"});
    CHECK(note.sign(alice) && note.verify(), "sign and verify event");

    Event roundTrip;
    CHECK(Event::fromJsonString(note.toJsonString(), roundTrip) && roundTrip.verify(), "event json round trip verifies");
    roundTrip.content += "x";
    CHECK(!roundTrip.verify(), "tampered event rejected");

    Event rumor = nip59::makeRumor(toHex(alicePub), 14, {{"p", toHex(bobPub)}}, "hello bob", 0);
    Event wrap;
    CHECK(nip59::wrap(alice, rumor, toHex(bobPub), wrap), "gift wrap");
    CHECK(wrap.kind == 1059 && wrap.pubkey != toHex(alicePub) && wrap.verify(), "wrap uses ephemeral signer");
    Event opened;
    CHECK(nip59::unwrap(bob, wrap, opened), "unwrap by recipient");
    CHECK(opened.content == "hello bob" && opened.pubkey == toHex(alicePub) && opened.kind == 14, "rumor contents");
    Event stranger;
    CHECK(!nip59::unwrap(alice, wrap, stranger), "non-recipient cannot unwrap");

    Json parsed;
    CHECK(Json::parse("{\"a\":\"\\ud83d\\ude00\",\"b\":[1,2.5,true,null]}", parsed) && parsed["a"].str() == "\xF0\x9F\x98\x80", "surrogate pair decoding");
    CHECK(!Json::parse("[1,2", parsed), "reject truncated json");

    uint8_t key[32];
    uint8_t nonce[12];
    randomBytes(key, 32);
    randomBytes(nonce, 12);
    Bytes plain = {'f', 'i', 'l', 'e'};
    Bytes cipher;
    Bytes back;
    CHECK(aes256GcmEncrypt(key, nonce, 12, plain, cipher) && aes256GcmDecrypt(key, nonce, 12, cipher, back) && back == plain, "aes-gcm round trip");
    cipher[0] ^= 1;
    CHECK(!aes256GcmDecrypt(key, nonce, 12, cipher, back), "aes-gcm rejects tampering");
}

class CollectingListener : public RelayPoolListener {
public:
    std::mutex mutex;
    std::condition_variable cv;
    std::vector<Event> events;
    bool ok = false;
    bool eose = false;
    std::string okMessage;

    void onEvent(const std::string &, const Event &event, const std::string &) override {
        std::lock_guard<std::mutex> lock(mutex);
        events.push_back(event);
        cv.notify_all();
    }
    void onEose(const std::string &, const std::string &) override {
        std::lock_guard<std::mutex> lock(mutex);
        eose = true;
        cv.notify_all();
    }
    void onOk(const std::string &, bool accepted, const std::string &message, const std::string &) override {
        std::lock_guard<std::mutex> lock(mutex);
        ok = accepted;
        okMessage = message;
        cv.notify_all();
    }
    void onRelayState(const std::string &relay, int state) override {
        printf("relay %s state %d\n", relay.c_str(), state);
    }
};

static void testLiveRelay(const std::string &relay) {
    SecretKey alice;
    SecretKey bob;
    generateSecretKey(alice);
    generateSecretKey(bob);
    Hash32 alicePub;
    Hash32 bobPub;
    derivePublicKey(alice, alicePub);
    derivePublicKey(bob, bobPub);

    CollectingListener bobListener;
    RelayPool bobPool(&bobListener);
    bobPool.setIdentity(bob);
    bobPool.setRelays({relay});
    Json filter = Json::object();
    Json kinds = Json::array();
    kinds.push(Json(1059));
    filter.set("kinds", kinds);
    Json p = Json::array();
    p.push(Json(toHex(bobPub)));
    filter.set("#p", p);
    Json filters = Json::array();
    filters.push(filter);
    bobPool.subscribe("inbox", filters.dump(), {});

    CollectingListener aliceListener;
    RelayPool alicePool(&aliceListener);
    alicePool.setIdentity(alice);
    alicePool.setRelays({relay});

    Event rumor = nip59::makeRumor(toHex(alicePub), 14, {{"p", toHex(bobPub)}}, "live hello", 0);
    Event wrap;
    nip59::wrap(alice, rumor, toHex(bobPub), wrap);
    alicePool.publish(wrap, {});

    {
        std::unique_lock<std::mutex> lock(aliceListener.mutex);
        aliceListener.cv.wait_for(lock, std::chrono::seconds(20), [&] { return aliceListener.ok || !aliceListener.okMessage.empty(); });
        CHECK(aliceListener.ok, ("relay accepted gift wrap: " + aliceListener.okMessage).c_str());
    }
    {
        std::unique_lock<std::mutex> lock(bobListener.mutex);
        bobListener.cv.wait_for(lock, std::chrono::seconds(20), [&] {
            for (const auto &e : bobListener.events) if (e.id == wrap.id) return true;
            return false;
        });
        bool received = false;
        for (const auto &e : bobListener.events) {
            Event opened;
            if (e.id == wrap.id && nip59::unwrap(bob, e, opened) && opened.content == "live hello") received = true;
        }
        CHECK(received, "recipient received and decrypted gift wrap from relay");
    }
    printf("live relay test against %s done\n", relay.c_str());
}

static void testLiveBlossom(const std::string &server) {
    SecretKey key;
    generateSecretKey(key);
    std::string path = "/tmp/blossom_test_input.bin";
    {
        std::ofstream out(path, std::ios::binary);
        out << "blossom test payload " << unixNow();
    }
    blossom::UploadResult result;
    std::string error;
    bool uploaded = blossom::uploadFile(key, server, path, "text/plain", true, result, error);
    CHECK(uploaded, ("blossom upload: " + error).c_str());
    if (!uploaded) return;
    std::string outPath = "/tmp/blossom_test_output.bin";
    CHECK(blossom::downloadToFile(result.url, result.sha256, result.keyHex, result.nonceHex, outPath, error), ("blossom download: " + error).c_str());
    std::ifstream a(path, std::ios::binary), b(outPath, std::ios::binary);
    std::string sa((std::istreambuf_iterator<char>(a)), {}), sb((std::istreambuf_iterator<char>(b)), {});
    CHECK(sa == sb, "blossom round trip content");
    printf("blossom round trip via %s -> %s\n", server.c_str(), result.url.c_str());
}

int main(int argc, char **argv) {
    if (argc < 2) {
        fprintf(stderr, "usage: %s nip44.vectors.json [relay-url] [blossom-server]\n", argv[0]);
        return 2;
    }
    testNip44Vectors(argv[1]);
    testEventsAndGiftWrap();
    if (argc >= 3) testLiveRelay(argv[2]);
    if (argc >= 4) testLiveBlossom(argv[3]);
    printf("%d checks, %d failures\n", checks, failures);
    return failures == 0 ? 0 : 1;
}
