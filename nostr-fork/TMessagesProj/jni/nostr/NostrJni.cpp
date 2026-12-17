/*
 * JNI surface of the Nostr engine for org.telegram.nostr.NostrNative.
 * Event payloads cross the boundary as standard UTF-8 byte arrays: JNI's modified UTF-8 would corrupt emoji.
 */

#include <jni.h>

#include <memory>
#include <mutex>

#include "blossom.h"
#include "nip44.h"
#include "nip59.h"
#include "relay_pool.h"
#include "tls_stream.h"
#include "../tgnet/ConnectionsManager.h"
#include "../tgnet/Defines.h"
#include "../tgnet/FileLog.h"

using namespace nostr;

static JavaVM *nostrVm = nullptr;
static jclass nativeClass = nullptr;
static jmethodID onEventMethod = nullptr;
static jmethodID onPrivateMessageMethod = nullptr;
static jmethodID onEoseMethod = nullptr;
static jmethodID onOkMethod = nullptr;

static JNIEnv *currentEnv() {
    JNIEnv *env = nullptr;
    if (nostrVm == nullptr) return nullptr;
    if (nostrVm->GetEnv((void **) &env, JNI_VERSION_1_6) != JNI_OK) {
        if (attachCurrentThread(nostrVm, &env) != JNI_OK) return nullptr;
    }
    return env;
}

static jbyteArray toBytes(JNIEnv *env, const std::string &value) {
    jbyteArray array = env->NewByteArray((jsize) value.size());
    if (array != nullptr && !value.empty()) {
        env->SetByteArrayRegion(array, 0, (jsize) value.size(), (const jbyte *) value.data());
    }
    return array;
}

static std::string fromBytes(JNIEnv *env, jbyteArray array) {
    if (array == nullptr) return "";
    jsize length = env->GetArrayLength(array);
    std::string value((size_t) length, '\0');
    if (length > 0) env->GetByteArrayRegion(array, 0, length, (jbyte *) &value[0]);
    return value;
}

static std::string fromJString(JNIEnv *env, jstring value) {
    if (value == nullptr) return "";
    const char *chars = env->GetStringUTFChars(value, nullptr);
    std::string result = chars != nullptr ? chars : "";
    if (chars != nullptr) env->ReleaseStringUTFChars(value, chars);
    return result;
}

static std::vector<std::string> fromStringArray(JNIEnv *env, jobjectArray array) {
    std::vector<std::string> result;
    if (array == nullptr) return result;
    jsize count = env->GetArrayLength(array);
    for (jsize i = 0; i < count; i++) {
        auto item = (jstring) env->GetObjectArrayElement(array, i);
        if (item != nullptr) {
            result.push_back(fromJString(env, item));
            env->DeleteLocalRef(item);
        }
    }
    return result;
}

class NostrAccount : public RelayPoolListener {
public:
    explicit NostrAccount(int32_t index) : index_(index), pool_(this) {}

    RelayPool &pool() { return pool_; }

    bool setIdentity(const std::string &secretHex) {
        SecretKey secret;
        Hash32 publicKey;
        if (!fromHex(secretHex, secret.bytes.data(), 32) || !isValidSecretKey(secret.bytes.data()) || !derivePublicKey(secret, publicKey)) {
            return false;
        }
        {
            std::lock_guard<std::mutex> lock(mutex_);
            secret_ = secret;
            publicHex_ = toHex(publicKey);
            hasSecret_ = true;
        }
        pool_.setIdentity(secret);
        return true;
    }

    void clearIdentity() {
        std::lock_guard<std::mutex> lock(mutex_);
        secureZero(secret_.bytes.data(), 32);
        publicHex_.clear();
        hasSecret_ = false;
    }

    bool secret(SecretKey &out, std::string &publicHex) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!hasSecret_) return false;
        out = secret_;
        publicHex = publicHex_;
        return true;
    }

    void onEvent(const std::string &subscriptionId, const Event &event, const std::string &relay) override {
        JNIEnv *env = currentEnv();
        if (env == nullptr) return;
        if (event.kind == 1059) {
            SecretKey key;
            std::string publicHex;
            Event rumor;
            if (!secret(key, publicHex) || !nip59::unwrap(key, event, rumor)) return;
            jbyteArray sub = toBytes(env, subscriptionId);
            jbyteArray rumorBytes = toBytes(env, rumor.toJsonString(false));
            jbyteArray wrapId = toBytes(env, event.id);
            jbyteArray relayBytes = toBytes(env, relay);
            env->CallStaticVoidMethod(nativeClass, onPrivateMessageMethod, index_, sub, rumorBytes, wrapId, relayBytes);
            env->DeleteLocalRef(sub);
            env->DeleteLocalRef(rumorBytes);
            env->DeleteLocalRef(wrapId);
            env->DeleteLocalRef(relayBytes);
        } else {
            jbyteArray sub = toBytes(env, subscriptionId);
            jbyteArray eventBytes = toBytes(env, event.toJsonString());
            jbyteArray relayBytes = toBytes(env, relay);
            env->CallStaticVoidMethod(nativeClass, onEventMethod, index_, sub, eventBytes, relayBytes);
            env->DeleteLocalRef(sub);
            env->DeleteLocalRef(eventBytes);
            env->DeleteLocalRef(relayBytes);
        }
        if (env->ExceptionCheck()) env->ExceptionClear();
    }

    void onEose(const std::string &subscriptionId, const std::string &relay) override {
        JNIEnv *env = currentEnv();
        if (env == nullptr) return;
        jbyteArray sub = toBytes(env, subscriptionId);
        jbyteArray relayBytes = toBytes(env, relay);
        env->CallStaticVoidMethod(nativeClass, onEoseMethod, index_, sub, relayBytes);
        env->DeleteLocalRef(sub);
        env->DeleteLocalRef(relayBytes);
        if (env->ExceptionCheck()) env->ExceptionClear();
    }

    void onOk(const std::string &eventId, bool accepted, const std::string &message, const std::string &relay) override {
        JNIEnv *env = currentEnv();
        if (env == nullptr) return;
        jbyteArray id = toBytes(env, eventId);
        jbyteArray msg = toBytes(env, message);
        jbyteArray relayBytes = toBytes(env, relay);
        env->CallStaticVoidMethod(nativeClass, onOkMethod, index_, id, (jboolean) accepted, msg, relayBytes);
        env->DeleteLocalRef(id);
        env->DeleteLocalRef(msg);
        env->DeleteLocalRef(relayBytes);
        if (env->ExceptionCheck()) env->ExceptionClear();
    }

    void onRelayState(const std::string &relay, int state) override {
        int connected = pool_.connectedCount();
        int total = (int) pool_.relayUrls().size();
        ConnectionsManager::getInstance(index_).onRelayConnectivityChanged(connected, total);
    }

    void onNotice(const std::string &relay, const std::string &message) override {
        if (LOGS_ENABLED) DEBUG_D("nostr notice from %s: %s", relay.c_str(), message.c_str());
    }

private:
    int32_t index_;
    std::mutex mutex_;
    SecretKey secret_;
    std::string publicHex_;
    bool hasSecret_ = false;
    RelayPool pool_;
};

static std::mutex accountsMutex;
static std::unique_ptr<NostrAccount> accounts[MAX_ACCOUNT_COUNT];

static NostrAccount *account(jint index) {
    if (index < 0 || index >= MAX_ACCOUNT_COUNT) return nullptr;
    std::lock_guard<std::mutex> lock(accountsMutex);
    if (!accounts[index]) accounts[index].reset(new NostrAccount(index));
    return accounts[index].get();
}

static void nativeInit(JNIEnv *env, jclass, jint index, jstring caDirectory, jobjectArray relays) {
    std::string ca = fromJString(env, caDirectory);
    if (!ca.empty()) setCaDirectory(ca);
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().setRelays(fromStringArray(env, relays));
}

static jboolean nativeSetIdentity(JNIEnv *env, jclass, jint index, jstring secretHex) {
    NostrAccount *acc = account(index);
    return (jboolean) (acc != nullptr && acc->setIdentity(fromJString(env, secretHex)));
}

static void nativeClearIdentity(JNIEnv *, jclass, jint index) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->clearIdentity();
}

static jstring nativeGenerateSecretKey(JNIEnv *env, jclass) {
    SecretKey secret;
    if (!generateSecretKey(secret)) return nullptr;
    return env->NewStringUTF(toHex(secret.bytes).c_str());
}

static jstring nativePublicKeyOf(JNIEnv *env, jclass, jstring secretHex) {
    SecretKey secret;
    Hash32 publicKey;
    if (!fromHex(fromJString(env, secretHex), secret.bytes.data(), 32) || !derivePublicKey(secret, publicKey)) return nullptr;
    return env->NewStringUTF(toHex(publicKey).c_str());
}

static jboolean nativeIsValidPublicKey(JNIEnv *env, jclass, jstring publicHex) {
    Hash32 publicKey;
    return (jboolean) (fromHex(fromJString(env, publicHex), publicKey.data(), 32) && isValidPublicKey(publicKey));
}

static void nativeSetRelays(JNIEnv *env, jclass, jint index, jobjectArray relays) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().setRelays(fromStringArray(env, relays));
}

static void nativeSubscribe(JNIEnv *env, jclass, jint index, jstring subscriptionId, jbyteArray filtersJson, jobjectArray relays) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().subscribe(fromJString(env, subscriptionId), fromBytes(env, filtersJson), fromStringArray(env, relays));
}

static void nativeUnsubscribe(JNIEnv *env, jclass, jint index, jstring subscriptionId) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().unsubscribe(fromJString(env, subscriptionId));
}

static jbyteArray nativePublish(JNIEnv *env, jclass, jint index, jint kind, jbyteArray tagsJson, jbyteArray content, jlong createdAt, jobjectArray relays) {
    NostrAccount *acc = account(index);
    if (acc == nullptr) return nullptr;
    Json tags;
    Event event;
    event.kind = kind;
    event.createdAt = createdAt > 0 ? createdAt : unixNow();
    event.content = fromBytes(env, content);
    if (!Json::parse(fromBytes(env, tagsJson), tags) || !tagsFromJson(tags, event.tags)) return nullptr;
    if (!acc->pool().signEvent(event)) return nullptr;
    acc->pool().publish(event, fromStringArray(env, relays));
    return toBytes(env, event.toJsonString());
}

// recipientsJson: [{"pubkey": hex, "relays": [url...]}]. Wraps one copy per recipient plus one for the sender.
static jbyteArray nativeSendPrivate(JNIEnv *env, jclass, jint index, jbyteArray recipientsJson, jint kind, jbyteArray tagsJson, jbyteArray content, jlong createdAt) {
    NostrAccount *acc = account(index);
    if (acc == nullptr) return nullptr;
    SecretKey secret;
    std::string selfHex;
    if (!acc->secret(secret, selfHex)) return nullptr;
    Json recipients;
    Json tagsJsonValue;
    Tags tags;
    if (!Json::parse(fromBytes(env, recipientsJson), recipients) || !recipients.isArray() ||
        !Json::parse(fromBytes(env, tagsJson), tagsJsonValue) || !tagsFromJson(tagsJsonValue, tags)) {
        return nullptr;
    }
    Event rumor = nip59::makeRumor(selfHex, kind, tags, fromBytes(env, content), createdAt);
    bool sentToSelf = false;
    for (const Json &recipient : recipients.items()) {
        if (!recipient["pubkey"].isString()) continue;
        std::string pubkey = recipient["pubkey"].str();
        std::vector<std::string> relays;
        for (const Json &relay : recipient["relays"].items()) {
            if (relay.isString()) relays.push_back(relay.str());
        }
        Event wrap;
        if (!nip59::wrap(secret, rumor, pubkey, wrap)) return nullptr;
        acc->pool().publish(wrap, relays);
        if (pubkey == selfHex) sentToSelf = true;
    }
    if (!sentToSelf) {
        Event wrap;
        if (nip59::wrap(secret, rumor, selfHex, wrap)) acc->pool().publish(wrap, {});
    }
    return toBytes(env, rumor.toJsonString(false));
}

static jbyteArray nativeBlossomUpload(JNIEnv *env, jclass, jint index, jstring server, jstring path, jstring mimeType, jboolean encrypt) {
    NostrAccount *acc = account(index);
    if (acc == nullptr) return nullptr;
    SecretKey secret;
    std::string selfHex;
    if (!acc->secret(secret, selfHex)) return nullptr;
    blossom::UploadResult result;
    std::string error;
    if (!blossom::uploadFile(secret, fromJString(env, server), fromJString(env, path), fromJString(env, mimeType), encrypt, result, error)) {
        if (LOGS_ENABLED) DEBUG_E("blossom upload failed: %s", error.c_str());
        return nullptr;
    }
    return toBytes(env, result.toJson().dump());
}

static jstring nativeBlossomDownload(JNIEnv *env, jclass, jstring url, jstring sha256Hex, jstring keyHex, jstring nonceHex, jstring outputPath) {
    std::string error;
    if (blossom::downloadToFile(fromJString(env, url), fromJString(env, sha256Hex), fromJString(env, keyHex), fromJString(env, nonceHex),
                                fromJString(env, outputPath), error)) {
        return nullptr;
    }
    return env->NewStringUTF(error.c_str());
}

static void nativePause(JNIEnv *, jclass, jint index) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().pause();
}

static void nativeResume(JNIEnv *, jclass, jint index) {
    NostrAccount *acc = account(index);
    if (acc != nullptr) acc->pool().resume();
}

static jint nativeConnectedRelayCount(JNIEnv *, jclass, jint index) {
    NostrAccount *acc = account(index);
    return acc != nullptr ? acc->pool().connectedCount() : 0;
}

static JNINativeMethod nostrMethods[] = {
        {"native_init", "(ILjava/lang/String;[Ljava/lang/String;)V", (void *) nativeInit},
        {"native_setIdentity", "(ILjava/lang/String;)Z", (void *) nativeSetIdentity},
        {"native_clearIdentity", "(I)V", (void *) nativeClearIdentity},
        {"native_generateSecretKey", "()Ljava/lang/String;", (void *) nativeGenerateSecretKey},
        {"native_publicKeyOf", "(Ljava/lang/String;)Ljava/lang/String;", (void *) nativePublicKeyOf},
        {"native_isValidPublicKey", "(Ljava/lang/String;)Z", (void *) nativeIsValidPublicKey},
        {"native_setRelays", "(I[Ljava/lang/String;)V", (void *) nativeSetRelays},
        {"native_subscribe", "(ILjava/lang/String;[B[Ljava/lang/String;)V", (void *) nativeSubscribe},
        {"native_unsubscribe", "(ILjava/lang/String;)V", (void *) nativeUnsubscribe},
        {"native_publish", "(II[B[BJ[Ljava/lang/String;)[B", (void *) nativePublish},
        {"native_sendPrivate", "(I[BI[B[BJ)[B", (void *) nativeSendPrivate},
        {"native_blossomUpload", "(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)[B", (void *) nativeBlossomUpload},
        {"native_blossomDownload", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", (void *) nativeBlossomDownload},
        {"native_pause", "(I)V", (void *) nativePause},
        {"native_resume", "(I)V", (void *) nativeResume},
        {"native_connectedRelayCount", "(I)I", (void *) nativeConnectedRelayCount},
};

extern "C" int registerNostrNatives(JavaVM *vm, JNIEnv *env) {
    nostrVm = vm;
    jclass clazz = env->FindClass("org/telegram/nostr/NostrNative");
    if (clazz == nullptr) return JNI_FALSE;
    nativeClass = (jclass) env->NewGlobalRef(clazz);
    if (env->RegisterNatives(clazz, nostrMethods, sizeof(nostrMethods) / sizeof(nostrMethods[0])) < 0) return JNI_FALSE;
    onEventMethod = env->GetStaticMethodID(clazz, "onEvent", "(I[B[B[B)V");
    onPrivateMessageMethod = env->GetStaticMethodID(clazz, "onPrivateMessage", "(I[B[B[B[B)V");
    onEoseMethod = env->GetStaticMethodID(clazz, "onEose", "(I[B[B)V");
    onOkMethod = env->GetStaticMethodID(clazz, "onOk", "(I[BZ[B[B)V");
    if (!onEventMethod || !onPrivateMessageMethod || !onEoseMethod || !onOkMethod) return JNI_FALSE;

    ThreadHooks hooks;
    hooks.onStart = [] {
        JNIEnv *threadEnv = nullptr;
        attachCurrentThread(nostrVm, &threadEnv);
    };
    hooks.onStop = [] { nostrVm->DetachCurrentThread(); };
    setThreadHooks(hooks);
    return JNI_TRUE;
}
