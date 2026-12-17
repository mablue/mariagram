/*
 * Relay pool: one worker thread per relay, NIP-01 REQ/EVENT/OK/EOSE/CLOSED, NIP-42 AUTH,
 * signature verification of every inbound event and reconnection with backoff.
 */

#ifndef NOSTR_RELAY_POOL_H
#define NOSTR_RELAY_POOL_H

#include "event.h"

#include <atomic>
#include <condition_variable>
#include <deque>
#include <functional>
#include <map>
#include <memory>
#include <mutex>
#include <set>
#include <thread>
#include <unordered_set>

namespace nostr {

enum RelayState {
    RelayDisconnected = 0,
    RelayConnecting = 1,
    RelayConnected = 2,
};

class RelayPoolListener {
public:
    virtual ~RelayPoolListener() = default;
    virtual void onEvent(const std::string &subscriptionId, const Event &event, const std::string &relay) = 0;
    virtual void onEose(const std::string &subscriptionId, const std::string &relay) = 0;
    virtual void onOk(const std::string &eventId, bool accepted, const std::string &message, const std::string &relay) = 0;
    virtual void onRelayState(const std::string &relay, int state) = 0;
    virtual void onNotice(const std::string &relay, const std::string &message) {}
};

// Called on every relay worker thread so the JNI layer can attach/detach it from the JVM.
struct ThreadHooks {
    std::function<void()> onStart;
    std::function<void()> onStop;
};
void setThreadHooks(ThreadHooks hooks);

class RelayPool;

class Relay {
public:
    Relay(std::string url, RelayPool *pool);
    ~Relay();

    void start();
    void stop();
    const std::string &url() const { return url_; }
    int state() const { return state_.load(); }

    void send(const std::string &message, bool queueWhileOffline);
    void setSubscription(const std::string &id, const std::string &request);
    void removeSubscription(const std::string &id);
    void wake();

private:
    void run();
    void sendSubscriptions(class WebSocket &socket);
    void handleMessage(class WebSocket &socket, const std::string &message);
    void waitBackoff(int seconds);

    std::string url_;
    RelayPool *pool_;
    std::thread thread_;
    std::atomic<bool> stopping_{false};
    std::atomic<int> state_{RelayDisconnected};
    std::mutex mutex_;
    std::condition_variable backoffCv_;
    std::deque<std::string> outbox_;
    std::map<std::string, std::string> subscriptions_;
    std::string pendingAuthEventId_;
    int wakePipe_[2] = {-1, -1};
};

class RelayPool {
public:
    explicit RelayPool(RelayPoolListener *listener);
    ~RelayPool();

    void setIdentity(const SecretKey &secret);
    bool hasIdentity() const;
    bool signEvent(Event &event) const;

    void setRelays(const std::vector<std::string> &urls);
    void ensureRelay(const std::string &url);
    void removeRelay(const std::string &url);
    std::vector<std::string> relayUrls() const;
    int connectedCount() const;

    void subscribe(const std::string &id, const std::string &filtersJsonArray, const std::vector<std::string> &relays);
    void unsubscribe(const std::string &id);
    void publish(const Event &event, const std::vector<std::string> &relays);

    void pause();
    void resume();
    void shutdown();

private:
    friend class Relay;
    void deliverEvent(const std::string &subscriptionId, const Event &event, const std::string &relay);
    RelayPoolListener *listener() { return listener_; }
    std::string buildRequest(const std::string &id, const std::string &filtersJsonArray) const;
    std::shared_ptr<Relay> relayFor(const std::string &url, bool create);

    RelayPoolListener *listener_;
    mutable std::mutex mutex_;
    SecretKey identity_;
    bool hasIdentity_ = false;
    bool paused_ = false;
    std::map<std::string, std::shared_ptr<Relay>> relays_;
    std::set<std::string> defaultRelays_;
    std::map<std::string, std::pair<std::string, std::vector<std::string>>> subscriptions_;

    std::mutex seenMutex_;
    std::unordered_set<std::string> seen_;
    std::deque<std::string> seenOrder_;
};

std::string normalizeRelayUrl(const std::string &url);

}

#endif
