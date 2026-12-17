/*
 * This is the source code of tgnet library v. 1.1
 * It is licensed under GNU GPL v. 2 or later.
 *
 * Nostr transport replacement for the MTProto ConnectionsManager.
 */

#include "ConnectionsManager.h"

#include <chrono>
#include <ctime>
#include "BuffersStorage.h"
#include "FileLog.h"
#include "NativeByteBuffer.h"

JavaVM *javaVm = nullptr;
JNIEnv *jniEnv[MAX_ACCOUNT_COUNT];
jclass jclass_ByteBuffer = nullptr;
jmethodID jclass_ByteBuffer_allocateDirect = nullptr;

static const char *kUnsupportedError = "NOSTR_METHOD_UNSUPPORTED";

TL_api_request::~TL_api_request() {
    if (request != nullptr) {
        request->reuse();
        request = nullptr;
    }
}

ConnectionsManager &ConnectionsManager::getInstance(int32_t instanceNum) {
    static ConnectionsManager *instances[MAX_ACCOUNT_COUNT] = {};
    static std::mutex instancesMutex;
    std::lock_guard<std::mutex> lock(instancesMutex);
    if (instanceNum < 0 || instanceNum >= MAX_ACCOUNT_COUNT) {
        instanceNum = 0;
    }
    if (instances[instanceNum] == nullptr) {
        instances[instanceNum] = new ConnectionsManager(instanceNum);
    }
    return *instances[instanceNum];
}

ConnectionsManager::ConnectionsManager(int32_t instance) : instanceNum(instance) {
    jniEnv[instance] = nullptr;
}

ConnectionsManager::~ConnectionsManager() {
    running = false;
    queueCondition.notify_all();
    if (networkThread.joinable()) {
        networkThread.join();
    }
}

void ConnectionsManager::useJavaVM(JavaVM *vm, bool useJavaByteBuffers) {
    javaVm = vm;
    if (!useJavaByteBuffers) {
        return;
    }
    JNIEnv *env = nullptr;
    if (javaVm->GetEnv((void **) &env, JNI_VERSION_1_6) != JNI_OK) {
        if (LOGS_ENABLED) DEBUG_E("can't get jnienv");
        return;
    }
    jclass_ByteBuffer = (jclass) env->NewGlobalRef(env->FindClass("java/nio/ByteBuffer"));
    if (jclass_ByteBuffer == nullptr) {
        if (LOGS_ENABLED) DEBUG_E("can't find java ByteBuffer class");
        return;
    }
    jclass_ByteBuffer_allocateDirect = env->GetStaticMethodID(jclass_ByteBuffer, "allocateDirect", "(I)Ljava/nio/ByteBuffer;");
}

void ConnectionsManager::networkThreadLoop() {
    JNIEnv *env = nullptr;
    if (javaVm != nullptr) {
        attachCurrentThread(javaVm, &env);
    }
    jniEnv[instanceNum] = env;
    while (running) {
        std::function<void()> task;
        {
            std::unique_lock<std::mutex> lock(queueMutex);
            queueCondition.wait(lock, [this] { return !tasks.empty() || !running; });
            if (!running) {
                break;
            }
            task = std::move(tasks.front());
            tasks.pop_front();
        }
        task();
    }
    jniEnv[instanceNum] = nullptr;
    if (javaVm != nullptr) {
        javaVm->DetachCurrentThread();
    }
}

void ConnectionsManager::postToNetworkThread(std::function<void()> task) {
    {
        std::lock_guard<std::mutex> lock(queueMutex);
        tasks.push_back(std::move(task));
    }
    queueCondition.notify_one();
}

int64_t ConnectionsManager::getCurrentTimeMillis() {
    return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::system_clock::now().time_since_epoch()).count();
}

int64_t ConnectionsManager::getCurrentTimeMonotonicMillis() {
    return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch()).count();
}

int32_t ConnectionsManager::getCurrentTime() {
    return (int32_t) time(nullptr);
}

int32_t ConnectionsManager::getCurrentPingTime() {
    return 0;
}

uint32_t ConnectionsManager::getCurrentDatacenterId() {
    return 1;
}

int64_t ConnectionsManager::getCurrentAuthKeyId() {
    return 0;
}

bool ConnectionsManager::isTestBackend() {
    return false;
}

int32_t ConnectionsManager::getTimeDifference() {
    return 0;
}

void ConnectionsManager::sendRequest(TLObject *object, onCompleteFunc onComplete, onQuickAckFunc onQuickAck, onWriteToSocketFunc onWriteToSocket,
                                     onRequestClearFunc onClear, uint32_t flags, uint32_t datacenterId, ConnectionType connectionType, bool immediate, int32_t requestToken) {
    postToNetworkThread([this, object, onComplete, onClear, requestToken] {
        auto *request = static_cast<TL_api_request *>(object);
        if (LOGS_ENABLED && request->request != nullptr) {
            bool error = false;
            request->request->position(0);
            uint32_t constructor = (uint32_t) request->request->readInt32(&error);
            DEBUG_D("nostr: no relay mapping for request 0x%x (token %d)", constructor, requestToken);
        }
        delete request;
        TL_error error;
        error.code = 400;
        error.text = kUnsupportedError;
        if (onComplete != nullptr) {
            onComplete(nullptr, &error, currentNetworkType, getCurrentTimeMillis(), 0, 0);
        }
        if (onClear != nullptr) {
            onClear();
        }
    });
}

void ConnectionsManager::cancelRequest(int32_t token, bool notifyServer, onRequestCancelDoneFunc onCancelled) {
    if (onCancelled != nullptr) {
        postToNetworkThread([onCancelled] { onCancelled(); });
    }
}

void ConnectionsManager::failNotRunningRequest(int32_t token) {
}

void ConnectionsManager::cleanUp(bool resetKeys, int32_t datacenterId) {
}

void ConnectionsManager::cancelRequestsForGuid(int32_t guid) {
}

void ConnectionsManager::bindRequestToGuid(int32_t requestToken, int32_t guid) {
}

void ConnectionsManager::applyDatacenterAddress(uint32_t datacenterId, std::string ipAddress, uint32_t port) {
}

void ConnectionsManager::setDelegate(ConnectiosManagerDelegate *connectiosManagerDelegate) {
    delegate = connectiosManagerDelegate;
}

ConnectionState ConnectionsManager::getConnectionState() {
    return (ConnectionState) connectionState.load();
}

void ConnectionsManager::setUserId(int64_t id) {
    userId = id;
}

void ConnectionsManager::setUserPremium(bool premium) {
}

void ConnectionsManager::switchBackend(bool restart) {
}

void ConnectionsManager::resumeNetwork(bool partial) {
}

void ConnectionsManager::pauseNetwork() {
}

void ConnectionsManager::updateConnectionStateLocked() {
    ConnectionState next;
    if (!networkAvailable) {
        next = ConnectionStateWaitingForNetwork;
    } else if (connectedRelays > 0) {
        next = ConnectionStateConnected;
    } else {
        next = ConnectionStateConnecting;
    }
    if (connectionState.exchange(next) != next && delegate != nullptr) {
        delegate->onConnectionStateChanged(next, instanceNum);
    }
}

void ConnectionsManager::setNetworkAvailable(bool value, int32_t type, bool slow) {
    postToNetworkThread([this, value, type] {
        networkAvailable = value;
        currentNetworkType = type;
        updateConnectionStateLocked();
    });
}

void ConnectionsManager::onRelayConnectivityChanged(int32_t connected, int32_t total) {
    postToNetworkThread([this, connected, total] {
        connectedRelays = connected;
        totalRelays = total;
        updateConnectionStateLocked();
    });
}

void ConnectionsManager::setIpStrategy(uint8_t value) {
}

void ConnectionsManager::init(uint32_t version, int32_t layer, int32_t apiId, std::string deviceModel, std::string systemVersion, std::string appVersion,
                              std::string langCode, std::string systemLangCode, std::string configPath, std::string logPath, std::string regId,
                              std::string cFingerprint, std::string installerId, std::string packageId, int32_t timezoneOffset, int64_t userId,
                              bool userPremium, bool isPaused, bool enablePushConnection, bool hasNetwork, int32_t networkType, int32_t performanceClass) {
    this->configPath = configPath;
    this->userId = userId;
    networkAvailable = hasNetwork;
    currentNetworkType = networkType;
    if (!logPath.empty()) {
        FileLog::getInstance().init(logPath);
    }
    if (!running.exchange(true)) {
        networkThread = std::thread([this] { networkThreadLoop(); });
    }
    postToNetworkThread([this] { updateConnectionStateLocked(); });
}

void ConnectionsManager::setProxySettings(std::string address, uint16_t port, std::string username, std::string password, std::string secret) {
}

void ConnectionsManager::setLangCode(std::string langCode) {
}

void ConnectionsManager::setRegId(std::string regId) {
}

void ConnectionsManager::setSystemLangCode(std::string langCode) {
}

void ConnectionsManager::updateDcSettings(uint32_t datacenterId, bool workaround, bool ifLoadingTryAgain) {
}

void ConnectionsManager::moveToDatacenter(uint32_t datacenterId) {
}

void ConnectionsManager::reconnect(int32_t datacentrId, int32_t connectionType) {
}

void ConnectionsManager::setPushConnectionEnabled(bool value) {
}

void ConnectionsManager::applyDnsConfig(NativeByteBuffer *buffer, std::string phone, int32_t date) {
    if (buffer != nullptr) {
        buffer->reuse();
    }
}

void ConnectionsManager::setRustEngineRequested(bool value) {
}

void ConnectionsManager::receivedIntegrityCheckClassic(int32_t requestToken, std::string nonce, std::string token) {
}

void ConnectionsManager::receivedCaptchaResult(int32_t requestToken, int32_t generation, std::string token) {
}
