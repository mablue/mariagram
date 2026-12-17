#include "tls_stream.h"

#include <algorithm>
#include <cerrno>
#include <chrono>
#include <cstring>
#include <fcntl.h>
#include <mutex>
#include <netdb.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <openssl/err.h>
#include <openssl/ssl.h>
#include <openssl/x509v3.h>
#include <poll.h>
#include <sys/socket.h>
#include <unistd.h>

namespace nostr {

static std::mutex caMutex;
static std::string caDirectory;

void setCaDirectory(const std::string &path) {
    std::lock_guard<std::mutex> lock(caMutex);
    caDirectory = path;
}

static SSL_CTX *sharedContext() {
    static SSL_CTX *ctx = nullptr;
    static std::once_flag once;
    std::call_once(once, [] {
        ctx = SSL_CTX_new(TLS_client_method());
        SSL_CTX_set_min_proto_version(ctx, TLS1_2_VERSION);
        SSL_CTX_set_verify(ctx, SSL_VERIFY_PEER, nullptr);
        std::string dir;
        {
            std::lock_guard<std::mutex> lock(caMutex);
            dir = caDirectory;
        }
        if (!dir.empty()) {
            SSL_CTX_load_verify_locations(ctx, nullptr, dir.c_str());
        } else {
            SSL_CTX_set_default_verify_paths(ctx);
        }
    });
    return ctx;
}

bool Url::parse(const std::string &text, Url &out) {
    size_t schemeEnd = text.find("://");
    if (schemeEnd == std::string::npos) return false;
    std::string scheme = text.substr(0, schemeEnd);
    if (scheme == "wss" || scheme == "https") {
        out.secure = true;
        out.port = 443;
    } else if (scheme == "ws" || scheme == "http") {
        out.secure = false;
        out.port = 80;
    } else {
        return false;
    }
    size_t hostStart = schemeEnd + 3;
    size_t pathStart = text.find('/', hostStart);
    std::string authority = text.substr(hostStart, pathStart == std::string::npos ? std::string::npos : pathStart - hostStart);
    out.path = pathStart == std::string::npos ? "/" : text.substr(pathStart);
    size_t fragment = out.path.find('#');
    if (fragment != std::string::npos) out.path.resize(fragment);
    if (authority.empty() || authority.find('@') != std::string::npos) return false;
    if (authority[0] == '[') {
        size_t close = authority.find(']');
        if (close == std::string::npos) return false;
        out.host = authority.substr(1, close - 1);
        if (close + 1 < authority.size() && authority[close + 1] == ':') {
            out.port = atoi(authority.c_str() + close + 2);
        }
    } else {
        size_t colon = authority.rfind(':');
        if (colon != std::string::npos) {
            out.host = authority.substr(0, colon);
            out.port = atoi(authority.c_str() + colon + 1);
        } else {
            out.host = authority;
        }
    }
    return !out.host.empty() && out.port > 0 && out.port < 65536;
}

std::string Url::hostHeader() const {
    bool defaultPort = (secure && port == 443) || (!secure && port == 80);
    std::string host = this->host.find(':') != std::string::npos ? "[" + this->host + "]" : this->host;
    return defaultPort ? host : host + ":" + std::to_string(port);
}

TlsStream::~TlsStream() {
    close();
}

void TlsStream::close() {
    if (ssl_) {
        SSL_shutdown(ssl_);
        SSL_free(ssl_);
        ssl_ = nullptr;
    }
    if (fd_ >= 0) {
        ::close(fd_);
        fd_ = -1;
    }
}

bool TlsStream::waitFor(bool forWrite, int timeoutMs) {
    struct pollfd pfd;
    pfd.fd = fd_;
    pfd.events = forWrite ? POLLOUT : POLLIN;
    pfd.revents = 0;
    int result;
    do {
        result = poll(&pfd, 1, timeoutMs);
    } while (result < 0 && errno == EINTR);
    return result > 0 && (pfd.revents & (forWrite ? POLLOUT : POLLIN)) != 0;
}

bool TlsStream::connect(const Url &url, int timeoutMs, std::string &error) {
    close();
    struct addrinfo hints;
    memset(&hints, 0, sizeof(hints));
    hints.ai_family = AF_UNSPEC;
    hints.ai_socktype = SOCK_STREAM;
    struct addrinfo *results = nullptr;
    std::string port = std::to_string(url.port);
    int gai = getaddrinfo(url.host.c_str(), port.c_str(), &hints, &results);
    if (gai != 0 || !results) {
        error = std::string("dns: ") + gai_strerror(gai);
        return false;
    }
    for (struct addrinfo *ai = results; ai && fd_ < 0; ai = ai->ai_next) {
        int fd = socket(ai->ai_family, ai->ai_socktype, ai->ai_protocol);
        if (fd < 0) continue;
        fcntl(fd, F_SETFL, fcntl(fd, F_GETFL, 0) | O_NONBLOCK);
        int yes = 1;
        setsockopt(fd, IPPROTO_TCP, TCP_NODELAY, &yes, sizeof(yes));
#ifdef SO_NOSIGPIPE
        setsockopt(fd, SOL_SOCKET, SO_NOSIGPIPE, &yes, sizeof(yes));
#endif
        int rc = ::connect(fd, ai->ai_addr, ai->ai_addrlen);
        if (rc != 0 && errno != EINPROGRESS) {
            ::close(fd);
            continue;
        }
        fd_ = fd;
        if (rc != 0) {
            int soError = 0;
            socklen_t len = sizeof(soError);
            if (!waitFor(true, timeoutMs) || getsockopt(fd, SOL_SOCKET, SO_ERROR, &soError, &len) != 0 || soError != 0) {
                ::close(fd);
                fd_ = -1;
            }
        }
    }
    freeaddrinfo(results);
    if (fd_ < 0) {
        error = "tcp connect failed";
        return false;
    }
    if (!url.secure) {
        return true;
    }

    ssl_ = SSL_new(sharedContext());
    SSL_set_fd(ssl_, fd_);
    SSL_set_tlsext_host_name(ssl_, url.host.c_str());
    X509_VERIFY_PARAM *param = SSL_get0_param(ssl_);
    X509_VERIFY_PARAM_set_hostflags(param, X509_CHECK_FLAG_NO_PARTIAL_WILDCARDS);
    X509_VERIFY_PARAM_set1_host(param, url.host.c_str(), url.host.size());
    while (true) {
        int rc = SSL_connect(ssl_);
        if (rc == 1) break;
        int err = SSL_get_error(ssl_, rc);
        if (err == SSL_ERROR_WANT_READ && waitFor(false, timeoutMs)) continue;
        if (err == SSL_ERROR_WANT_WRITE && waitFor(true, timeoutMs)) continue;
        long verify = SSL_get_verify_result(ssl_);
        error = verify != X509_V_OK ? std::string("tls verify: ") + X509_verify_cert_error_string(verify) : "tls handshake failed";
        close();
        return false;
    }
    return true;
}

bool TlsStream::hasBufferedData() const {
    return ssl_ != nullptr && SSL_pending(ssl_) > 0;
}

int TlsStream::read(char *buffer, int length, int timeoutMs) {
    if (fd_ < 0) return -1;
    if (!ssl_) {
        if (!waitFor(false, timeoutMs)) return 0;
        ssize_t n = recv(fd_, buffer, (size_t) length, 0);
        if (n > 0) return (int) n;
        if (n < 0 && (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR)) return 0;
        return -1;
    }
    auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(timeoutMs);
    auto remaining = [&deadline]() {
        auto left = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now()).count();
        return (int) std::max<long long>(0, left);
    };
    while (true) {
        // A TLS record can arrive in pieces, and TLS 1.3 session tickets are consumed without yielding
        // application data, so WANT_READ means "wait again" until the deadline rather than "closed".
        if (SSL_pending(ssl_) == 0 && !waitFor(false, remaining())) return 0;
        ERR_clear_error();
        int n = SSL_read(ssl_, buffer, length);
        if (n > 0) return n;
        int err = SSL_get_error(ssl_, n);
        if (err == SSL_ERROR_WANT_READ) {
            if (remaining() == 0) return 0;
            continue;
        }
        if (err == SSL_ERROR_WANT_WRITE) {
            if (!waitFor(true, std::max(remaining(), 1000))) return -1;
            continue;
        }
        return -1;
    }
}

bool TlsStream::writeAll(const char *data, size_t length, int timeoutMs) {
    if (fd_ < 0) return false;
    size_t sent = 0;
    while (sent < length) {
        if (!ssl_) {
#ifdef MSG_NOSIGNAL
            ssize_t n = send(fd_, data + sent, length - sent, MSG_NOSIGNAL);
#else
            ssize_t n = send(fd_, data + sent, length - sent, 0);
#endif
            if (n > 0) { sent += (size_t) n; continue; }
            if (n < 0 && (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR)) {
                if (!waitFor(true, timeoutMs)) return false;
                continue;
            }
            return false;
        }
        ERR_clear_error();
        int n = SSL_write(ssl_, data + sent, (int) (length - sent));
        if (n > 0) { sent += (size_t) n; continue; }
        int err = SSL_get_error(ssl_, n);
        if (err == SSL_ERROR_WANT_WRITE && waitFor(true, timeoutMs)) continue;
        if (err == SSL_ERROR_WANT_READ && waitFor(false, timeoutMs)) continue;
        return false;
    }
    return true;
}

}
