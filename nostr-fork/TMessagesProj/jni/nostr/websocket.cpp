#include "websocket.h"

#include "crypto.h"

#include <algorithm>
#include <openssl/sha.h>

namespace nostr {

static const int kIoTimeoutMs = 10000;

static std::string lowercase(std::string value) {
    std::transform(value.begin(), value.end(), value.begin(), [](unsigned char c) { return (char) tolower(c); });
    return value;
}

bool WebSocket::connect(const std::string &urlText, int timeoutMs, std::string &error) {
    Url url;
    if (!Url::parse(urlText, url)) {
        error = "invalid relay url";
        return false;
    }
    if (!stream_.connect(url, timeoutMs, error)) return false;

    uint8_t nonce[16];
    randomBytes(nonce, sizeof(nonce));
    std::string key = base64Encode(nonce, sizeof(nonce));
    std::string request =
            "GET " + url.path + " HTTP/1.1\r\n"
            "Host: " + url.hostHeader() + "\r\n"
            "Upgrade: websocket\r\n"
            "Connection: Upgrade\r\n"
            "Sec-WebSocket-Key: " + key + "\r\n"
            "Sec-WebSocket-Version: 13\r\n"
            "User-Agent: nostr-tgnet/1.0\r\n\r\n";
    if (!stream_.writeAll(request, timeoutMs)) {
        error = "handshake write failed";
        stream_.close();
        return false;
    }

    std::string response;
    char buffer[4096];
    size_t headerEnd = std::string::npos;
    while (headerEnd == std::string::npos) {
        int n = stream_.read(buffer, sizeof(buffer), timeoutMs);
        if (n <= 0) {
            error = "handshake read failed";
            stream_.close();
            return false;
        }
        response.append(buffer, (size_t) n);
        headerEnd = response.find("\r\n\r\n");
        if (response.size() > 16384) {
            error = "handshake too large";
            stream_.close();
            return false;
        }
    }
    std::string headers = response.substr(0, headerEnd);
    inbound_ = response.substr(headerEnd + 4);
    if (headers.compare(0, 12, "HTTP/1.1 101") != 0) {
        error = "upgrade refused: " + headers.substr(0, headers.find("\r\n"));
        stream_.close();
        return false;
    }
    std::string expectedInput = key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    uint8_t digest[SHA_DIGEST_LENGTH];
    SHA1((const uint8_t *) expectedInput.data(), expectedInput.size(), digest);
    std::string expectedAccept = base64Encode(digest, sizeof(digest));
    std::string lower = lowercase(headers);
    size_t acceptPos = lower.find("\r\nsec-websocket-accept:");
    if (acceptPos == std::string::npos) {
        error = "missing accept header";
        stream_.close();
        return false;
    }
    size_t valueStart = headers.find(':', acceptPos) + 1;
    size_t valueEnd = headers.find("\r\n", valueStart);
    std::string accept = headers.substr(valueStart, valueEnd == std::string::npos ? std::string::npos : valueEnd - valueStart);
    accept.erase(0, accept.find_first_not_of(' '));
    accept.erase(accept.find_last_not_of(' ') + 1);
    if (accept != expectedAccept) {
        error = "bad accept header";
        stream_.close();
        return false;
    }
    fragmented_.clear();
    return true;
}

void WebSocket::close() {
    if (stream_.isOpen()) {
        sendFrame(0x8, "");
    }
    stream_.close();
    inbound_.clear();
    fragmented_.clear();
}

bool WebSocket::sendFrame(uint8_t opcode, const std::string &payload) {
    std::string frame;
    frame.reserve(payload.size() + 14);
    frame.push_back((char) (0x80 | opcode));
    size_t length = payload.size();
    if (length < 126) {
        frame.push_back((char) (0x80 | length));
    } else if (length <= 0xFFFF) {
        frame.push_back((char) (0x80 | 126));
        frame.push_back((char) (length >> 8));
        frame.push_back((char) (length & 0xFF));
    } else {
        frame.push_back((char) (0x80 | 127));
        for (int i = 7; i >= 0; i--) frame.push_back((char) ((uint64_t) length >> (i * 8)));
    }
    uint8_t mask[4];
    randomBytes(mask, sizeof(mask));
    frame.append((const char *) mask, 4);
    size_t offset = frame.size();
    frame.append(payload);
    for (size_t i = 0; i < length; i++) frame[offset + i] = (char) (frame[offset + i] ^ mask[i % 4]);
    return stream_.writeAll(frame, kIoTimeoutMs);
}

bool WebSocket::sendText(const std::string &text) {
    return sendFrame(0x1, text);
}

bool WebSocket::tryParseFrame(bool &fin, uint8_t &opcode, std::string &payload) {
    if (inbound_.size() < 2) return false;
    const uint8_t *p = (const uint8_t *) inbound_.data();
    fin = (p[0] & 0x80) != 0;
    opcode = p[0] & 0x0F;
    bool masked = (p[1] & 0x80) != 0;
    uint64_t length = p[1] & 0x7F;
    size_t header = 2;
    if (length == 126) {
        if (inbound_.size() < 4) return false;
        length = ((uint64_t) p[2] << 8) | p[3];
        header = 4;
    } else if (length == 127) {
        if (inbound_.size() < 10) return false;
        length = 0;
        for (int i = 0; i < 8; i++) length = (length << 8) | p[2 + i];
        header = 10;
    }
    if (length > kMaxMessageBytes) {
        payload.clear();
        opcode = 0xFF;
        return true;
    }
    size_t maskOffset = header;
    if (masked) header += 4;
    if (inbound_.size() < header + length) return false;
    payload.assign(inbound_, header, (size_t) length);
    if (masked) {
        for (size_t i = 0; i < payload.size(); i++) payload[i] = (char) (payload[i] ^ p[maskOffset + (i % 4)]);
    }
    inbound_.erase(0, header + (size_t) length);
    return true;
}

WebSocket::ReadResult WebSocket::readMessage(std::string &message, int timeoutMs) {
    char buffer[16384];
    while (true) {
        bool fin;
        uint8_t opcode;
        std::string payload;
        while (tryParseFrame(fin, opcode, payload)) {
            switch (opcode) {
                case 0x0:
                    if (fragmentedOpcode_ == 0 || fragmented_.size() + payload.size() > kMaxMessageBytes) {
                        stream_.close();
                        return ReadResult::Closed;
                    }
                    fragmented_ += payload;
                    if (fin) {
                        message.swap(fragmented_);
                        fragmented_.clear();
                        fragmentedOpcode_ = 0;
                        return ReadResult::Message;
                    }
                    break;
                case 0x1:
                case 0x2:
                    if (fin) {
                        message.swap(payload);
                        return ReadResult::Message;
                    }
                    fragmented_ = payload;
                    fragmentedOpcode_ = opcode;
                    break;
                case 0x8:
                    stream_.close();
                    return ReadResult::Closed;
                case 0x9:
                    if (!sendFrame(0xA, payload)) return ReadResult::Closed;
                    break;
                case 0xA:
                    break;
                default:
                    stream_.close();
                    return ReadResult::Closed;
            }
        }
        int n = stream_.read(buffer, sizeof(buffer), timeoutMs);
        if (n < 0) {
            stream_.close();
            return ReadResult::Closed;
        }
        if (n == 0) return ReadResult::Timeout;
        inbound_.append(buffer, (size_t) n);
        timeoutMs = 0;
    }
}

}
