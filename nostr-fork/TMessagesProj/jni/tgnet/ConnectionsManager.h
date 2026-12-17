/*
 * This is the source code of tgnet library v. 1.1
 * It is licensed under GNU GPL v. 2 or later.
 *
 * Nostr transport: MTProto (datacenters, handshakes, sessions, proxies) has been removed.
 * Requests that the Java Nostr bridge does not translate reach this class and fail with
 * NOSTR_METHOD_UNSUPPORTED. Connectivity reflects the account's relay pool (jni/nostr).
 */

#ifndef CONNECTIONSMANAGER_H
#define CONNECTIONSMANAGER_H

#include <atomic>
#include <condition_variable>
#include <deque>
#include <functional>
#include <jni.h>
#include <mutex>
#include <string>
#include <thread>
#include "Defines.h"
#include "TLObject.h"

class NativeByteBuffer;

class TL_api_request : public TLObject {
public:
    NativeByteBuffer *request = nullptr;
    uint32_t downloadSize = 0;
    ~TL_api_request();
};

class TL_api_response : public TLObject {
};

class TL_error : public TLObject {
public:
    int32_t code = 0;
    std::string text;
};

class ConnectionsManager {

public:
    explicit ConnectionsManager(int32_t instance);
    ~ConnectionsManager();

    static ConnectionsManager &getInstance(int32_t instanceNum);
    static void useJavaVM(JavaVM *vm, bool useJavaByteBuffers);

    int64_t getCurrentTimeMillis();
    int64_t getCurrentTimeMonotonicMillis();
    int32_t getCurrentTime();
    int32_t getCurrentPingTime();
    uint32_t getCurrentDatacenterId();
    int64_t getCurrentAuthKeyId();
    bool isTestBackend();
    int32_t getTimeDifference();

    void sendRequest(TLObject *object, onCompleteFunc onComplete, onQuickAckFunc onQuickAck, onWriteToSocketFunc onWriteToSocket,
                     onRequestClearFunc onClear, uint32_t flags, uint32_t datacenterId, ConnectionType connectionType, bool immediate, int32_t requestToken);
    void cancelRequest(int32_t token, bool notifyServer, onRequestCancelDoneFunc onCancelled);
    void failNotRunningRequest(int32_t token);
    void cleanUp(bool resetKeys, int32_t datacenterId);
    void cancelRequestsForGuid(int32_t guid);
    void bindRequestToGuid(int32_t requestToken, int32_t guid);
    void applyDatacenterAddress(uint32_t datacenterId, std::string ipAddress, uint32_t port);
    void setDelegate(ConnectiosManagerDelegate *connectiosManagerDelegate);
    ConnectionState getConnectionState();
    void setUserId(int64_t userId);
    void setUserPremium(bool premium);
    void switchBackend(bool restart);
    void resumeNetwork(bool partial);
    void pauseNetwork();
    void setNetworkAvailable(bool value, int32_t type, bool slow);
    void setIpStrategy(uint8_t value);
    void init(uint32_t version, int32_t layer, int32_t apiId, std::string deviceModel, std::string systemVersion, std::string appVersion,
              std::string langCode, std::string systemLangCode, std::string configPath, std::string logPath, std::string regId,
              std::string cFingerprint, std::string installerId, std::string packageId, int32_t timezoneOffset, int64_t userId,
              bool userPremium, bool isPaused, bool enablePushConnection, bool hasNetwork, int32_t networkType, int32_t performanceClass);
    void setProxySettings(std::string address, uint16_t port, std::string username, std::string password, std::string secret);
    void setLangCode(std::string langCode);
    void setRegId(std::string regId);
    void setSystemLangCode(std::string langCode);
    void updateDcSettings(uint32_t datacenterId, bool workaround, bool ifLoadingTryAgain);
    void moveToDatacenter(uint32_t datacenterId);
    void reconnect(int32_t datacentrId, int32_t connectionType);
    void setPushConnectionEnabled(bool value);
    void applyDnsConfig(NativeByteBuffer *buffer, std::string phone, int32_t date);
    void setRustEngineRequested(bool value);
    void receivedIntegrityCheckClassic(int32_t requestToken, std::string nonce, std::string token);
    void receivedCaptchaResult(int32_t requestToken, int32_t generation, std::string token);

    // Called by the Nostr engine whenever a relay of this account changes state.
    void onRelayConnectivityChanged(int32_t connectedRelays, int32_t totalRelays);
    void postToNetworkThread(std::function<void()> task);
    const std::string &getConfigPath() const { return configPath; }

private:
    void networkThreadLoop();
    void updateConnectionStateLocked();

    int32_t instanceNum;
    std::thread networkThread;
    std::mutex queueMutex;
    std::condition_variable queueCondition;
    std::deque<std::function<void()>> tasks;
    std::atomic<bool> running{false};

    ConnectiosManagerDelegate *delegate = nullptr;
    std::string configPath;
    bool networkAvailable = true;
    int32_t currentNetworkType = 0;
    int32_t connectedRelays = 0;
    int32_t totalRelays = 0;
    std::atomic<int32_t> connectionState{ConnectionStateConnecting};
    int64_t userId = 0;
};

// Android's jni.h takes JNIEnv** here, the desktop one void**; host builds compile this file for tests.
inline jint attachCurrentThread(JavaVM *vm, JNIEnv **env) {
#ifdef __ANDROID__
    return vm->AttachCurrentThread(env, nullptr);
#else
    return vm->AttachCurrentThread((void **) env, nullptr);
#endif
}

extern JavaVM *javaVm;
extern JNIEnv *jniEnv[MAX_ACCOUNT_COUNT];
extern jclass jclass_ByteBuffer;
extern jmethodID jclass_ByteBuffer_allocateDirect;

#endif
