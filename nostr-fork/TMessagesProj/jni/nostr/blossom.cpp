#include "blossom.h"

#include "tls_stream.h"

#include <algorithm>
#include <cstdio>

namespace nostr {

static const int kHttpTimeoutMs = 30000;
static const size_t kMaxBlobBytes = 256 * 1024 * 1024;

static std::string lower(std::string value) {
    std::transform(value.begin(), value.end(), value.begin(), [](unsigned char c) { return (char) tolower(c); });
    return value;
}

static bool readUntilClose(TlsStream &stream, Bytes &out, size_t maxBytes, std::string &error) {
    char buffer[32768];
    while (true) {
        int n = stream.read(buffer, sizeof(buffer), kHttpTimeoutMs);
        if (n < 0) return true;
        if (n == 0) {
            error = "http read timeout";
            return false;
        }
        if (out.size() + (size_t) n > maxBytes) {
            error = "http response too large";
            return false;
        }
        out.insert(out.end(), buffer, buffer + n);
    }
}

static bool decodeChunked(const Bytes &raw, Bytes &out, std::string &error) {
    size_t pos = 0;
    out.clear();
    while (pos < raw.size()) {
        size_t lineEnd = pos;
        while (lineEnd + 1 < raw.size() && !(raw[lineEnd] == '\r' && raw[lineEnd + 1] == '\n')) lineEnd++;
        if (lineEnd + 1 >= raw.size()) break;
        std::string sizeLine((const char *) raw.data() + pos, lineEnd - pos);
        size_t chunkSize = strtoul(sizeLine.c_str(), nullptr, 16);
        pos = lineEnd + 2;
        if (chunkSize == 0) return true;
        if (pos + chunkSize > raw.size()) {
            error = "truncated chunk";
            return false;
        }
        out.insert(out.end(), raw.begin() + pos, raw.begin() + pos + chunkSize);
        pos += chunkSize + 2;
    }
    error = "missing final chunk";
    return false;
}

static bool httpOnce(const std::string &method, const std::string &urlText, const std::vector<std::pair<std::string, std::string>> &headers,
                     const Bytes *body, size_t maxResponseBytes, HttpResponse &response, std::string &error) {
    Url url;
    if (!Url::parse(urlText, url)) {
        error = "invalid url";
        return false;
    }
    TlsStream stream;
    if (!stream.connect(url, kHttpTimeoutMs, error)) return false;
    std::string request = method + " " + url.path + " HTTP/1.1\r\nHost: " + url.hostHeader() +
                          "\r\nConnection: close\r\nUser-Agent: nostr-tgnet/1.0\r\nAccept-Encoding: identity\r\n";
    for (const auto &header : headers) request += header.first + ": " + header.second + "\r\n";
    if (body) request += "Content-Length: " + std::to_string(body->size()) + "\r\n";
    request += "\r\n";
    if (!stream.writeAll(request, kHttpTimeoutMs) || (body && !body->empty() && !stream.writeAll((const char *) body->data(), body->size(), kHttpTimeoutMs))) {
        error = "http write failed";
        return false;
    }
    Bytes raw;
    if (!readUntilClose(stream, raw, maxResponseBytes + 65536, error)) return false;
    std::string text((const char *) raw.data(), std::min(raw.size(), (size_t) 65536));
    size_t headerEnd = text.find("\r\n\r\n");
    if (headerEnd == std::string::npos || text.compare(0, 5, "HTTP/") != 0) {
        error = "malformed http response";
        return false;
    }
    size_t space = text.find(' ');
    response.status = atoi(text.c_str() + space + 1);
    response.headers.clear();
    size_t lineStart = text.find("\r\n") + 2;
    while (lineStart < headerEnd) {
        size_t lineEnd = text.find("\r\n", lineStart);
        std::string line = text.substr(lineStart, lineEnd - lineStart);
        size_t colon = line.find(':');
        if (colon != std::string::npos) {
            std::string value = line.substr(colon + 1);
            value.erase(0, value.find_first_not_of(' '));
            response.headers[lower(line.substr(0, colon))] = value;
        }
        lineStart = lineEnd + 2;
    }
    Bytes payload(raw.begin() + headerEnd + 4, raw.end());
    if (lower(response.headers["transfer-encoding"]).find("chunked") != std::string::npos) {
        if (!decodeChunked(payload, response.body, error)) return false;
    } else {
        response.body.swap(payload);
        auto length = response.headers.find("content-length");
        if (length != response.headers.end()) {
            size_t expected = strtoull(length->second.c_str(), nullptr, 10);
            if (response.body.size() < expected) {
                error = "truncated http body";
                return false;
            }
            response.body.resize(expected);
        }
    }
    if (response.body.size() > maxResponseBytes) {
        error = "http response too large";
        return false;
    }
    return true;
}

bool httpRequest(const std::string &method, const std::string &url, const std::vector<std::pair<std::string, std::string>> &headers,
                 const Bytes *body, size_t maxResponseBytes, HttpResponse &response, std::string &error) {
    std::string current = url;
    for (int redirect = 0; redirect < 4; redirect++) {
        if (!httpOnce(method, current, headers, body, maxResponseBytes, response, error)) return false;
        if (response.status < 300 || response.status >= 400 || method != "GET") return true;
        auto location = response.headers.find("location");
        if (location == response.headers.end()) return true;
        std::string next = location->second;
        if (next.rfind("https://", 0) != 0) {
            error = "refusing non-https redirect";
            return false;
        }
        current = next;
    }
    error = "too many redirects";
    return false;
}

namespace blossom {

Json UploadResult::toJson() const {
    Json json = Json::object();
    json.set("url", Json(url));
    json.set("x", Json(sha256));
    if (!originalSha256.empty()) json.set("ox", Json(originalSha256));
    if (!keyHex.empty()) json.set("key", Json(keyHex));
    if (!nonceHex.empty()) json.set("nonce", Json(nonceHex));
    json.set("mime", Json(mimeType));
    json.set("size", Json((int64_t) size));
    return json;
}

static std::string trimSlash(std::string server) {
    while (!server.empty() && server.back() == '/') server.pop_back();
    return server;
}

bool upload(const SecretKey &secret, const std::string &server, const Bytes &data, const std::string &mimeType, UploadResult &result, std::string &error) {
    std::string hash = toHex(sha256(data.data(), data.size()));
    Event auth;
    auth.kind = 24242;
    auth.createdAt = unixNow();
    auth.content = "Upload blob";
    auth.tags.push_back({"t", "upload"});
    auth.tags.push_back({"x", hash});
    auth.tags.push_back({"expiration", std::to_string(unixNow() + 600)});
    if (!auth.sign(secret)) {
        error = "sign failed";
        return false;
    }
    std::string authJson = auth.toJsonString();
    std::vector<std::pair<std::string, std::string>> headers = {
            {"Authorization", "Nostr " + base64Encode((const uint8_t *) authJson.data(), authJson.size())},
            {"Content-Type", mimeType.empty() ? "application/octet-stream" : mimeType},
            {"X-SHA-256", hash},
    };
    HttpResponse response;
    if (!httpRequest("PUT", trimSlash(server) + "/upload", headers, &data, 1024 * 1024, response, error)) return false;
    if (response.status < 200 || response.status >= 300) {
        auto reason = response.headers.find("x-reason");
        error = "upload rejected: " + std::to_string(response.status) + (reason != response.headers.end() ? " " + reason->second : "");
        return false;
    }
    Json descriptor;
    if (!Json::parse(std::string(response.body.begin(), response.body.end()), descriptor) || !descriptor["url"].isString()) {
        error = "invalid blob descriptor";
        return false;
    }
    if (descriptor["sha256"].isString() && descriptor["sha256"].str() != hash) {
        error = "server hash mismatch";
        return false;
    }
    result.url = descriptor["url"].str();
    result.sha256 = hash;
    result.size = data.size();
    result.mimeType = mimeType;
    return true;
}

static bool readFile(const std::string &path, Bytes &out, std::string &error) {
    FILE *file = fopen(path.c_str(), "rb");
    if (!file) {
        error = "cannot open file";
        return false;
    }
    fseek(file, 0, SEEK_END);
    long size = ftell(file);
    fseek(file, 0, SEEK_SET);
    if (size < 0 || (size_t) size > kMaxBlobBytes) {
        fclose(file);
        error = "file too large";
        return false;
    }
    out.resize((size_t) size);
    size_t read = size > 0 ? fread(out.data(), 1, (size_t) size, file) : 0;
    fclose(file);
    if (read != (size_t) size) {
        error = "short read";
        return false;
    }
    return true;
}

bool uploadFile(const SecretKey &secret, const std::string &server, const std::string &path, const std::string &mimeType, bool encrypt,
                UploadResult &result, std::string &error) {
    Bytes plain;
    if (!readFile(path, plain, error)) return false;
    if (!encrypt) return upload(secret, server, plain, mimeType, result, error);

    uint8_t key[32];
    uint8_t nonce[12];
    if (!randomBytes(key, sizeof(key)) || !randomBytes(nonce, sizeof(nonce))) {
        error = "rng failure";
        return false;
    }
    Bytes cipher;
    if (!aes256GcmEncrypt(key, nonce, sizeof(nonce), plain, cipher)) {
        error = "encrypt failed";
        return false;
    }
    std::string originalHash = toHex(sha256(plain.data(), plain.size()));
    secureZero(plain.data(), plain.size());
    if (!upload(secret, server, cipher, "application/octet-stream", result, error)) return false;
    result.originalSha256 = originalHash;
    result.keyHex = toHex(key, sizeof(key));
    result.nonceHex = toHex(nonce, sizeof(nonce));
    result.mimeType = mimeType;
    secureZero(key, sizeof(key));
    return true;
}

bool download(const std::string &url, const std::string &expectedSha256, Bytes &data, std::string &error) {
    HttpResponse response;
    if (!httpRequest("GET", url, {}, nullptr, kMaxBlobBytes, response, error)) return false;
    if (response.status != 200) {
        error = "download failed: " + std::to_string(response.status);
        return false;
    }
    if (!expectedSha256.empty() && toHex(sha256(response.body.data(), response.body.size())) != expectedSha256) {
        error = "blob hash mismatch";
        return false;
    }
    data.swap(response.body);
    return true;
}

bool downloadToFile(const std::string &url, const std::string &expectedSha256, const std::string &keyHex, const std::string &nonceHex,
                    const std::string &outputPath, std::string &error) {
    Bytes data;
    if (!download(url, expectedSha256, data, error)) return false;
    if (!keyHex.empty()) {
        uint8_t key[32];
        Bytes nonce;
        if (!fromHex(keyHex, key, sizeof(key)) || !fromHex(nonceHex, nonce) || nonce.empty()) {
            error = "invalid file key";
            return false;
        }
        Bytes plain;
        bool ok = aes256GcmDecrypt(key, nonce.data(), nonce.size(), data, plain);
        secureZero(key, sizeof(key));
        if (!ok) {
            error = "decrypt failed";
            return false;
        }
        data.swap(plain);
    }
    std::string tmp = outputPath + ".part";
    FILE *file = fopen(tmp.c_str(), "wb");
    if (!file) {
        error = "cannot write file";
        return false;
    }
    size_t written = data.empty() ? 0 : fwrite(data.data(), 1, data.size(), file);
    fclose(file);
    if (written != data.size() || rename(tmp.c_str(), outputPath.c_str()) != 0) {
        remove(tmp.c_str());
        error = "write failed";
        return false;
    }
    return true;
}

}
}
