/*
 * Blocking-with-timeout TCP/TLS stream used by the relay WebSocket and the Blossom HTTP client.
 */

#ifndef NOSTR_TLS_STREAM_H
#define NOSTR_TLS_STREAM_H

#include <string>

typedef struct ssl_st SSL;
typedef struct ssl_ctx_st SSL_CTX;

namespace nostr {

struct Url {
    bool secure = true;
    std::string host;
    int port = 443;
    std::string path = "/";

    static bool parse(const std::string &text, Url &out);
    std::string hostHeader() const;
};

// Directory of trusted CA certificates; set once at startup (Android: /system/etc/security/cacerts).
void setCaDirectory(const std::string &path);

class TlsStream {
public:
    TlsStream() = default;
    ~TlsStream();
    TlsStream(const TlsStream &) = delete;
    TlsStream &operator=(const TlsStream &) = delete;

    bool connect(const Url &url, int timeoutMs, std::string &error);
    void close();
    bool isOpen() const { return fd_ >= 0; }
    int fd() const { return fd_; }

    // Returns bytes read, 0 when no data arrived within timeoutMs, -1 on close or failure.
    int read(char *buffer, int length, int timeoutMs);
    bool hasBufferedData() const;
    bool writeAll(const char *data, size_t length, int timeoutMs);
    bool writeAll(const std::string &data, int timeoutMs) { return writeAll(data.data(), data.size(), timeoutMs); }

private:
    bool waitFor(bool forWrite, int timeoutMs);

    int fd_ = -1;
    SSL *ssl_ = nullptr;
};

}

#endif
