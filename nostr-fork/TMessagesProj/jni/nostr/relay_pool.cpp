#include "relay_pool.h"

#include "websocket.h"

#include <algorithm>
#include <cerrno>
#include <fcntl.h>
#include <poll.h>
#include <unistd.h>

namespace nostr {

static std::mutex hooksMutex;
static ThreadHooks threadHooks;

void setThreadHooks(ThreadHooks hooks) {
    std::lock_guard<std::mutex> lock(hooksMutex);
    threadHooks = std::move(hooks);
}

static ThreadHooks currentHooks() {
    std::lock_guard<std::mutex> lock(hooksMutex);
    return threadHooks;
}

static const size_t kMaxOutbox = 512;
static const size_t kMaxSeen = 20000;
static const int kConnectTimeoutMs = 15000;
static const int kIdlePollMs = 30000;

std::string normalizeRelayUrl(const std::string &input) {
    std::string url = input;
    url.erase(0, url.find_first_not_of(" \t\r\n"));
    url.erase(url.find_last_not_of(" \t\r\n") + 1);
    size_t schemeEnd = url.find("://");
    if (schemeEnd != std::string::npos) {
        size_t authorityEnd = url.find('/', schemeEnd + 3);
        if (authorityEnd == std::string::npos) authorityEnd = url.size();
        std::transform(url.begin(), url.begin() + authorityEnd, url.begin(), [](unsigned char c) { return (char) tolower(c); });
    }
    while (url.size() > 6 && url.back() == '/') url.pop_back();
    return url;
}

Relay::Relay(std::string url, RelayPool *pool) : url_(std::move(url)), pool_(pool) {
    if (pipe(wakePipe_) == 0) {
        fcntl(wakePipe_[0], F_SETFL, O_NONBLOCK);
        fcntl(wakePipe_[1], F_SETFL, O_NONBLOCK);
    }
}

Relay::~Relay() {
    stop();
    if (wakePipe_[0] >= 0) close(wakePipe_[0]);
    if (wakePipe_[1] >= 0) close(wakePipe_[1]);
}

void Relay::start() {
    if (thread_.joinable()) return;
    stopping_ = false;
    thread_ = std::thread([this] {
        ThreadHooks hooks = currentHooks();
        if (hooks.onStart) hooks.onStart();
        run();
        if (hooks.onStop) hooks.onStop();
    });
}

void Relay::stop() {
    stopping_ = true;
    backoffCv_.notify_all();
    wake();
    if (thread_.joinable()) {
        if (thread_.get_id() == std::this_thread::get_id()) {
            thread_.detach();
        } else {
            thread_.join();
        }
    }
}

void Relay::wake() {
    if (wakePipe_[1] >= 0) {
        char b = 1;
        (void) !write(wakePipe_[1], &b, 1);
    }
}

void Relay::send(const std::string &message, bool queueWhileOffline) {
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!queueWhileOffline && state_ != RelayConnected) return;
        if (outbox_.size() >= kMaxOutbox) outbox_.pop_front();
        outbox_.push_back(message);
    }
    wake();
}

void Relay::setSubscription(const std::string &id, const std::string &request) {
    {
        std::lock_guard<std::mutex> lock(mutex_);
        subscriptions_[id] = request;
        if (state_ == RelayConnected) outbox_.push_back(request);
    }
    wake();
}

void Relay::removeSubscription(const std::string &id) {
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (subscriptions_.erase(id) && state_ == RelayConnected) {
            Json close = Json::array();
            close.push(Json("CLOSE"));
            close.push(Json(id));
            outbox_.push_back(close.dump());
        }
    }
    wake();
}

void Relay::waitBackoff(int seconds) {
    std::unique_lock<std::mutex> lock(mutex_);
    backoffCv_.wait_for(lock, std::chrono::seconds(seconds), [this] { return stopping_.load(); });
}

void Relay::sendSubscriptions(WebSocket &socket) {
    std::vector<std::string> requests;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        for (const auto &entry : subscriptions_) requests.push_back(entry.second);
    }
    for (const auto &request : requests) socket.sendText(request);
}

void Relay::handleMessage(WebSocket &socket, const std::string &message) {
    Json json;
    if (!Json::parse(message, json) || !json.isArray() || json.size() < 2 || !json[0].isString()) return;
    const std::string &type = json[0].str();
    RelayPoolListener *listener = pool_->listener();
    if (type == "EVENT" && json.size() >= 3 && json[1].isString()) {
        Event event;
        if (!Event::fromJson(json[2], event) || !event.verify()) return;
        pool_->deliverEvent(json[1].str(), event, url_);
    } else if (type == "EOSE" && json[1].isString()) {
        listener->onEose(json[1].str(), url_);
    } else if (type == "OK" && json.size() >= 3 && json[1].isString()) {
        std::string id = json[1].str();
        bool accepted = json[2].isBool() && json[2].boolean();
        std::string reason = json[3].isString() ? json[3].str() : "";
        bool authAck = false;
        {
            std::lock_guard<std::mutex> lock(mutex_);
            if (!pendingAuthEventId_.empty() && id == pendingAuthEventId_) {
                pendingAuthEventId_.clear();
                authAck = true;
            }
        }
        if (authAck) {
            if (accepted) sendSubscriptions(socket);
        } else {
            listener->onOk(id, accepted, reason, url_);
        }
    } else if (type == "AUTH" && json[1].isString()) {
        Event auth;
        auth.kind = 22242;
        auth.createdAt = unixNow();
        auth.tags.push_back({"relay", url_});
        auth.tags.push_back({"challenge", json[1].str()});
        if (pool_->signEvent(auth)) {
            {
                std::lock_guard<std::mutex> lock(mutex_);
                pendingAuthEventId_ = auth.id;
            }
            Json reply = Json::array();
            reply.push(Json("AUTH"));
            reply.push(auth.toJson());
            socket.sendText(reply.dump());
        }
    } else if (type == "CLOSED" && json[1].isString()) {
        std::string reason = json[2].isString() ? json[2].str() : "";
        if (reason.rfind("auth-required:", 0) != 0) {
            listener->onEose(json[1].str(), url_);
        }
    } else if (type == "NOTICE" && json[1].isString()) {
        listener->onNotice(url_, json[1].str());
    }
}

void Relay::run() {
    int failures = 0;
    RelayPoolListener *listener = pool_->listener();
    while (!stopping_) {
        state_ = RelayConnecting;
        listener->onRelayState(url_, RelayConnecting);
        WebSocket socket;
        std::string error;
        if (!socket.connect(url_, kConnectTimeoutMs, error)) {
            state_ = RelayDisconnected;
            listener->onRelayState(url_, RelayDisconnected);
            failures = std::min(failures + 1, 6);
            waitBackoff(1 << failures);
            continue;
        }
        failures = 0;
        state_ = RelayConnected;
        listener->onRelayState(url_, RelayConnected);
        sendSubscriptions(socket);

        while (!stopping_ && socket.isOpen()) {
            std::deque<std::string> pending;
            {
                std::lock_guard<std::mutex> lock(mutex_);
                pending.swap(outbox_);
            }
            bool writeFailed = false;
            while (!pending.empty()) {
                if (!socket.sendText(pending.front())) {
                    writeFailed = true;
                    break;
                }
                pending.pop_front();
            }
            if (writeFailed) {
                std::lock_guard<std::mutex> lock(mutex_);
                for (auto it = pending.rbegin(); it != pending.rend(); ++it) outbox_.push_front(*it);
                break;
            }

            if (!socket.hasBufferedData()) {
                struct pollfd fds[2];
                fds[0].fd = socket.fd();
                fds[0].events = POLLIN;
                fds[0].revents = 0;
                fds[1].fd = wakePipe_[0];
                fds[1].events = POLLIN;
                fds[1].revents = 0;
                int rc = poll(fds, 2, kIdlePollMs);
                if (rc < 0 && errno != EINTR) break;
                if (fds[1].revents & POLLIN) {
                    char drain[64];
                    while (read(wakePipe_[0], drain, sizeof(drain)) > 0) {}
                }
                if (!(fds[0].revents & (POLLIN | POLLHUP | POLLERR))) continue;
            }
            while (!stopping_) {
                std::string message;
                WebSocket::ReadResult result = socket.readMessage(message, 0);
                if (result == WebSocket::ReadResult::Message) {
                    handleMessage(socket, message);
                    continue;
                }
                break;
            }
        }
        socket.close();
        state_ = RelayDisconnected;
        listener->onRelayState(url_, RelayDisconnected);
        if (!stopping_) waitBackoff(2);
    }
}

RelayPool::RelayPool(RelayPoolListener *listener) : listener_(listener) {}

RelayPool::~RelayPool() {
    shutdown();
}

void RelayPool::setIdentity(const SecretKey &secret) {
    std::lock_guard<std::mutex> lock(mutex_);
    identity_ = secret;
    hasIdentity_ = true;
}

bool RelayPool::hasIdentity() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return hasIdentity_;
}

bool RelayPool::signEvent(Event &event) const {
    SecretKey secret;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!hasIdentity_) return false;
        secret = identity_;
    }
    return event.sign(secret);
}

std::shared_ptr<Relay> RelayPool::relayFor(const std::string &url, bool create) {
    auto it = relays_.find(url);
    if (it != relays_.end()) return it->second;
    if (!create) return nullptr;
    auto relay = std::make_shared<Relay>(url, this);
    relays_[url] = relay;
    for (const auto &entry : subscriptions_) {
        const auto &targets = entry.second.second;
        if (targets.empty() || std::find(targets.begin(), targets.end(), url) != targets.end()) {
            relay->setSubscription(entry.first, buildRequest(entry.first, entry.second.first));
        }
    }
    if (!paused_) relay->start();
    return relay;
}

void RelayPool::setRelays(const std::vector<std::string> &urls) {
    std::vector<std::shared_ptr<Relay>> removed;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        std::set<std::string> wanted;
        for (const auto &url : urls) wanted.insert(normalizeRelayUrl(url));
        for (const auto &url : defaultRelays_) {
            if (!wanted.count(url)) {
                auto it = relays_.find(url);
                if (it != relays_.end()) {
                    removed.push_back(it->second);
                    relays_.erase(it);
                }
            }
        }
        defaultRelays_ = wanted;
        for (const auto &url : wanted) relayFor(url, true);
    }
    for (auto &relay : removed) relay->stop();
}

void RelayPool::ensureRelay(const std::string &url) {
    std::lock_guard<std::mutex> lock(mutex_);
    relayFor(normalizeRelayUrl(url), true);
}

void RelayPool::removeRelay(const std::string &url) {
    std::shared_ptr<Relay> relay;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        std::string normalized = normalizeRelayUrl(url);
        auto it = relays_.find(normalized);
        if (it == relays_.end()) return;
        relay = it->second;
        relays_.erase(it);
        defaultRelays_.erase(normalized);
    }
    relay->stop();
}

std::vector<std::string> RelayPool::relayUrls() const {
    std::lock_guard<std::mutex> lock(mutex_);
    std::vector<std::string> urls;
    for (const auto &entry : relays_) urls.push_back(entry.first);
    return urls;
}

int RelayPool::connectedCount() const {
    std::lock_guard<std::mutex> lock(mutex_);
    int count = 0;
    for (const auto &entry : relays_) {
        if (entry.second->state() == RelayConnected) count++;
    }
    return count;
}

std::string RelayPool::buildRequest(const std::string &id, const std::string &filtersJsonArray) const {
    Json filters;
    Json request = Json::array();
    request.push(Json("REQ"));
    request.push(Json(id));
    if (Json::parse(filtersJsonArray, filters) && filters.isArray()) {
        for (const auto &filter : filters.items()) request.push(filter);
    } else if (filters.isObject()) {
        request.push(filters);
    }
    return request.dump();
}

void RelayPool::subscribe(const std::string &id, const std::string &filtersJsonArray, const std::vector<std::string> &relays) {
    std::lock_guard<std::mutex> lock(mutex_);
    std::vector<std::string> targets;
    for (const auto &url : relays) targets.push_back(normalizeRelayUrl(url));
    subscriptions_[id] = {filtersJsonArray, targets};
    std::string request = buildRequest(id, filtersJsonArray);
    if (targets.empty()) {
        for (const auto &entry : relays_) entry.second->setSubscription(id, request);
    } else {
        for (const auto &url : targets) relayFor(url, true)->setSubscription(id, request);
    }
}

void RelayPool::unsubscribe(const std::string &id) {
    std::lock_guard<std::mutex> lock(mutex_);
    subscriptions_.erase(id);
    for (const auto &entry : relays_) entry.second->removeSubscription(id);
}

void RelayPool::publish(const Event &event, const std::vector<std::string> &relays) {
    Json message = Json::array();
    message.push(Json("EVENT"));
    message.push(event.toJson());
    std::string text = message.dump();
    std::lock_guard<std::mutex> lock(mutex_);
    if (relays.empty()) {
        for (const auto &url : defaultRelays_) relayFor(url, true)->send(text, true);
    } else {
        for (const auto &url : relays) relayFor(normalizeRelayUrl(url), true)->send(text, true);
    }
}

void RelayPool::deliverEvent(const std::string &subscriptionId, const Event &event, const std::string &relay) {
    std::string key = subscriptionId + ":" + event.id;
    {
        std::lock_guard<std::mutex> lock(seenMutex_);
        if (!seen_.insert(key).second) return;
        seenOrder_.push_back(key);
        if (seenOrder_.size() > kMaxSeen) {
            seen_.erase(seenOrder_.front());
            seenOrder_.pop_front();
        }
    }
    listener_->onEvent(subscriptionId, event, relay);
}

void RelayPool::pause() {
    std::vector<std::shared_ptr<Relay>> relays;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (paused_) return;
        paused_ = true;
        for (const auto &entry : relays_) relays.push_back(entry.second);
    }
    for (auto &relay : relays) relay->stop();
}

void RelayPool::resume() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!paused_) return;
    paused_ = false;
    std::map<std::string, std::shared_ptr<Relay>> fresh;
    for (const auto &entry : relays_) fresh[entry.first] = nullptr;
    relays_.clear();
    for (const auto &entry : fresh) relayFor(entry.first, true);
}

void RelayPool::shutdown() {
    std::map<std::string, std::shared_ptr<Relay>> relays;
    {
        std::lock_guard<std::mutex> lock(mutex_);
        relays.swap(relays_);
    }
    for (auto &entry : relays) entry.second->stop();
}

}
