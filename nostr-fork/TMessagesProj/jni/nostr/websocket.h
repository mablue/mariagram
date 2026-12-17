/*
 * RFC 6455 client (text frames, ping/pong, close, fragmentation) over TlsStream.
 */

#ifndef NOSTR_WEBSOCKET_H
#define NOSTR_WEBSOCKET_H

#include "tls_stream.h"

#include <string>

namespace nostr {

class WebSocket {
public:
    enum class ReadResult { Message, Timeout, Closed };

    bool connect(const std::string &url, int timeoutMs, std::string &error);
    void close();
    bool isOpen() const { return stream_.isOpen(); }
    int fd() const { return stream_.fd(); }

    bool sendText(const std::string &text);
    ReadResult readMessage(std::string &message, int timeoutMs);
    bool hasBufferedData() const { return stream_.hasBufferedData() || !inbound_.empty(); }

private:
    bool sendFrame(uint8_t opcode, const std::string &payload);
    bool tryParseFrame(bool &fin, uint8_t &opcode, std::string &payload);

    static constexpr size_t kMaxMessageBytes = 4 * 1024 * 1024;

    TlsStream stream_;
    std::string inbound_;
    std::string fragmented_;
    uint8_t fragmentedOpcode_ = 0;
};

}

#endif
