/*
 * Minimal HTTPS client and Blossom (BUD-01/02) blob upload/download.
 * Files sent in private chats are AES-256-GCM encrypted before upload, as NIP-17 kind 15 messages describe.
 */

#ifndef NOSTR_BLOSSOM_H
#define NOSTR_BLOSSOM_H

#include "event.h"

#include <map>

namespace nostr {

struct HttpResponse {
    int status = 0;
    std::map<std::string, std::string> headers;
    Bytes body;
};

bool httpRequest(const std::string &method, const std::string &url, const std::vector<std::pair<std::string, std::string>> &headers,
                 const Bytes *body, size_t maxResponseBytes, HttpResponse &response, std::string &error);

namespace blossom {

struct UploadResult {
    std::string url;
    std::string sha256;
    std::string originalSha256;
    std::string keyHex;
    std::string nonceHex;
    std::string mimeType;
    size_t size = 0;
    Json toJson() const;
};

bool upload(const SecretKey &secret, const std::string &server, const Bytes &data, const std::string &mimeType, UploadResult &result, std::string &error);
bool uploadFile(const SecretKey &secret, const std::string &server, const std::string &path, const std::string &mimeType, bool encrypt,
                UploadResult &result, std::string &error);
bool download(const std::string &url, const std::string &expectedSha256, Bytes &data, std::string &error);
bool downloadToFile(const std::string &url, const std::string &expectedSha256, const std::string &keyHex, const std::string &nonceHex,
                    const std::string &outputPath, std::string &error);

}
}

#endif
