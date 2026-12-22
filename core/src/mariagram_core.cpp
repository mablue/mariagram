#include "mariagram_core.h"

#include <algorithm>
#include <array>
#include <cctype>
#include <cstring>
#include <string>
#include <string_view>

namespace {

constexpr const char* kCoreVersion = "1.0.0";
constexpr const char* kHexLower = "0123456789abcdef";
constexpr const char* kHexUpper = "0123456789ABCDEF";

constexpr std::array<uint32_t, 64> kSha256K = {
    0x428a2f98u, 0x71374491u, 0xb5c0fbcfu, 0xe9b5dba5u,
    0x3956c25bu, 0x59f111f1u, 0x923f82a4u, 0xab1c5ed5u,
    0xd807aa98u, 0x12835b01u, 0x243185beu, 0x550c7dc3u,
    0x72be5d74u, 0x80deb1feu, 0x9bdc06a7u, 0xc19bf174u,
    0xe49b69c1u, 0xefbe4786u, 0x0fc19dc6u, 0x240ca1ccu,
    0x2de92c6fu, 0x4a7484aau, 0x5cb0a9dcu, 0x76f988dau,
    0x983e5152u, 0xa831c66du, 0xb00327c8u, 0xbf597fc7u,
    0xc6e00bf3u, 0xd5a79147u, 0x06ca6351u, 0x14292967u,
    0x27b70a85u, 0x2e1b2138u, 0x4d2c6dfcu, 0x53380d13u,
    0x650a7354u, 0x766a0abbu, 0x81c2c92eu, 0x92722c85u,
    0xa2bfe8a1u, 0xa81a664bu, 0xc24b8b70u, 0xc76c51a3u,
    0xd192e819u, 0xd6990624u, 0xf40e3585u, 0x106aa070u,
    0x19a4c116u, 0x1e376c08u, 0x2748774cu, 0x34b0bcb5u,
    0x391c0cb3u, 0x4ed8aa4au, 0x5b9cca4fu, 0x682e6ff3u,
    0x748f82eeu, 0x78a5636fu, 0x84c87814u, 0x8cc70208u,
    0x90befffau, 0xa4506cebu, 0xbef9a3f7u, 0xc67178f2u
};

inline uint32_t rotr(uint32_t x, uint32_t n) {
    return (x >> n) | (x << (32u - n));
}

class Sha256 {
public:
    Sha256() { reset(); }

    void reset() {
        h_[0] = 0x6a09e667u;
        h_[1] = 0xbb67ae85u;
        h_[2] = 0x3c6ef372u;
        h_[3] = 0xa54ff53au;
        h_[4] = 0x510e527fu;
        h_[5] = 0x9b05688cu;
        h_[6] = 0x1f83d9abu;
        h_[7] = 0x5be0cd19u;
        total_bytes_ = 0;
        buf_len_ = 0;
    }

    void update(const uint8_t* data, size_t len) {
        if (!data || len == 0) return;
        total_bytes_ += len;
        size_t i = 0;
        while (i < len) {
            const size_t take = std::min(len - i, 64u - buf_len_);
            std::memcpy(buf_.data() + buf_len_, data + i, take);
            buf_len_ += take;
            i += take;
            if (buf_len_ == 64u) {
                compress(buf_.data());
                buf_len_ = 0;
            }
        }
    }

    std::array<uint8_t, 32> finalize() {
        const uint64_t bit_len = total_bytes_ * 8ULL;
        buf_[buf_len_++] = 0x80u;
        if (buf_len_ > 56u) {
            while (buf_len_ < 64u) buf_[buf_len_++] = 0u;
            compress(buf_.data());
            buf_len_ = 0;
        }
        while (buf_len_ < 56u) buf_[buf_len_++] = 0u;
        for (int s = 7; s >= 0; --s) {
            buf_[buf_len_++] = static_cast<uint8_t>((bit_len >> (s * 8)) & 0xFFu);
        }
        compress(buf_.data());

        std::array<uint8_t, 32> digest{};
        for (size_t i = 0; i < 8; ++i) {
            digest[i * 4 + 0] = static_cast<uint8_t>((h_[i] >> 24) & 0xFFu);
            digest[i * 4 + 1] = static_cast<uint8_t>((h_[i] >> 16) & 0xFFu);
            digest[i * 4 + 2] = static_cast<uint8_t>((h_[i] >> 8) & 0xFFu);
            digest[i * 4 + 3] = static_cast<uint8_t>(h_[i] & 0xFFu);
        }
        return digest;
    }

private:
    void compress(const uint8_t block[64]) {
        uint32_t w[64]{};
        for (size_t i = 0; i < 16; ++i) {
            w[i] = (static_cast<uint32_t>(block[i * 4 + 0]) << 24) |
                   (static_cast<uint32_t>(block[i * 4 + 1]) << 16) |
                   (static_cast<uint32_t>(block[i * 4 + 2]) << 8) |
                   static_cast<uint32_t>(block[i * 4 + 3]);
        }
        for (size_t i = 16; i < 64; ++i) {
            const uint32_t s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >> 3);
            const uint32_t s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >> 10);
            w[i] = w[i - 16] + s0 + w[i - 7] + s1;
        }
        uint32_t a = h_[0], b = h_[1], c = h_[2], d = h_[3];
        uint32_t e = h_[4], f = h_[5], g = h_[6], hh = h_[7];
        for (size_t i = 0; i < 64; ++i) {
            const uint32_t S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
            const uint32_t ch = (e & f) ^ ((~e) & g);
            const uint32_t temp1 = hh + S1 + ch + kSha256K[i] + w[i];
            const uint32_t S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
            const uint32_t maj = (a & b) ^ (a & c) ^ (b & c);
            const uint32_t temp2 = S0 + maj;
            hh = g;
            g = f;
            f = e;
            e = d + temp1;
            d = c;
            c = b;
            b = a;
            a = temp1 + temp2;
        }
        h_[0] += a; h_[1] += b; h_[2] += c; h_[3] += d;
        h_[4] += e; h_[5] += f; h_[6] += g; h_[7] += hh;
    }

    uint32_t h_[8]{};
    uint64_t total_bytes_ = 0;
    std::array<uint8_t, 64> buf_{};
    size_t buf_len_ = 0;
};

inline bool is_hex_char(char c) {
    return (c >= '0' && c <= '9') ||
           (c >= 'a' && c <= 'f') ||
           (c >= 'A' && c <= 'F');
}

inline bool starts_with_ci(std::string_view text, std::string_view prefix) {
    if (text.size() < prefix.size()) return false;
    for (size_t i = 0; i < prefix.size(); ++i) {
        if (std::tolower(static_cast<unsigned char>(text[i])) !=
            std::tolower(static_cast<unsigned char>(prefix[i]))) {
            return false;
        }
    }
    return true;
}

inline void append_utf8(std::string& out, uint32_t cp) {
    if (cp <= 0x7Fu) {
        out.push_back(static_cast<char>(cp));
    } else if (cp <= 0x7FFu) {
        out.push_back(static_cast<char>(0xC0u | (cp >> 6)));
        out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
    } else if (cp <= 0xFFFFu) {
        out.push_back(static_cast<char>(0xE0u | (cp >> 12)));
        out.push_back(static_cast<char>(0x80u | ((cp >> 6) & 0x3Fu)));
        out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
    } else {
        out.push_back(static_cast<char>(0xF0u | (cp >> 18)));
        out.push_back(static_cast<char>(0x80u | ((cp >> 12) & 0x3Fu)));
        out.push_back(static_cast<char>(0x80u | ((cp >> 6) & 0x3Fu)));
        out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
    }
}

inline std::string url_encode(std::string_view input) {
    std::string out;
    out.reserve(input.size() * 2);
    for (unsigned char c : input) {
        if (std::isalnum(c) || c == '-' || c == '_' || c == '.' || c == '~') {
            out.push_back(static_cast<char>(c));
        } else if (c == ' ') {
            out.push_back('+');
        } else {
            out.push_back('%');
            out.push_back(kHexUpper[(c >> 4) & 0x0Fu]);
            out.push_back(kHexUpper[c & 0x0Fu]);
        }
    }
    return out;
}

inline size_t copy_to_buf(const std::string& s, char* out_buf, size_t out_cap) {
    if (!out_buf || out_cap == 0) return 0;
    if (s.size() + 1 > out_cap) return 0;
    std::memcpy(out_buf, s.data(), s.size());
    out_buf[s.size()] = '\0';
    return s.size();
}

} // namespace

extern "C" {

MG_API const char* mg_core_version(void) {
    return kCoreVersion;
}

MG_API int mg_is_valid_hex_pubkey(const char* hex) {
    if (!hex) return 0;
    size_t len = 0;
    while (hex[len] != '\0') {
        if (len >= 64 || !is_hex_char(hex[len])) return 0;
        ++len;
    }
    return len == 64 ? 1 : 0;
}

MG_API uint64_t mg_fast_fnv1a64(const uint8_t* data, size_t len) {
    uint64_t hash = 14695981039346656037ULL;
    if (!data) return hash;
    for (size_t i = 0; i < len; ++i) {
        hash ^= static_cast<uint64_t>(data[i]);
        hash *= 1099511628211ULL;
    }
    return hash;
}

MG_API void mg_sha256_hex(const uint8_t* data, size_t len, char out_hex[65]) {
    if (!out_hex) return;
    Sha256 sha;
    sha.update(data, len);
    const auto digest = sha.finalize();
    for (size_t i = 0; i < 32; ++i) {
        out_hex[i * 2 + 0] = kHexLower[(digest[i] >> 4) & 0x0Fu];
        out_hex[i * 2 + 1] = kHexLower[digest[i] & 0x0Fu];
    }
    out_hex[64] = '\0';
}

MG_API int mg_compute_relay_score(
    int latency_ms,
    int success_count,
    int failure_count,
    int is_pinned
) {
    const int64_t safe_ok = success_count > 0 ? static_cast<int64_t>(success_count) : 0;
    const int64_t safe_fail = failure_count > 0 ? static_cast<int64_t>(failure_count) : 0;
    const int64_t total = safe_ok + safe_fail;
    const int64_t reliability_pct = total > 0 ? (safe_ok * 100LL) / total : 60LL;
    const int64_t safe_lat = latency_ms > 0 ? std::min<int64_t>(latency_ms, 10000LL) : 1200LL;
    const int64_t latency_penalty = safe_lat / 40LL;
    const int64_t fail_penalty = std::min<int64_t>(safe_fail * 8LL, 100000LL);
    const int64_t pin_bonus = is_pinned ? 150LL : 0LL;
    const int64_t score = reliability_pct * 2LL - latency_penalty - fail_penalty + pin_bonus;
    return static_cast<int>(std::max<int64_t>(-1000000LL, std::min<int64_t>(1000000LL, score)));
}

MG_API int mg_compute_call_quality(int rtt_ms, double packet_loss_pct) {
    if (rtt_ms < 0 || !(packet_loss_pct == packet_loss_pct)) return MG_QUALITY_RECONNECTING;
    const double safe_loss = packet_loss_pct < 0.0 ? 0.0 : packet_loss_pct;
    if (rtt_ms <= 120 && safe_loss < 1.5) return MG_QUALITY_EXCELLENT;
    if (rtt_ms <= 280 && safe_loss < 4.5) return MG_QUALITY_GOOD;
    return MG_QUALITY_WEAK;
}

MG_API int mg_validate_ice_url(const char* url) {
    if (!url) return 0;
    std::string_view sv(url);
    while (!sv.empty() && std::isspace(static_cast<unsigned char>(sv.front()))) sv.remove_prefix(1);
    while (!sv.empty() && std::isspace(static_cast<unsigned char>(sv.back()))) sv.remove_suffix(1);
    if (sv.empty()) return 0;

    for (unsigned char c : sv) {
        if (std::isspace(c)) return 0;
    }

    size_t prefix_len = 0;
    if (starts_with_ci(sv, "turns:")) prefix_len = 6;
    else if (starts_with_ci(sv, "stuns:")) prefix_len = 6;
    else if (starts_with_ci(sv, "turn:")) prefix_len = 5;
    else if (starts_with_ci(sv, "stun:")) prefix_len = 5;
    else return 0;

    sv.remove_prefix(prefix_len);
    const size_t qpos = sv.find('?');
    if (qpos != std::string_view::npos) sv = sv.substr(0, qpos);
    const size_t spos = sv.find('/');
    if (spos != std::string_view::npos) sv = sv.substr(0, spos);
    if (sv.empty()) return 0;

    std::string_view host;
    std::string_view port_str;
    bool has_port = false;

    if (sv.front() == '[') {
        // RFC 7064/7065 bracketed IPv6 literal: [::1]:3478
        const size_t close_br = sv.find(']');
        if (close_br == std::string_view::npos || close_br <= 1) return 0;
        host = sv.substr(1, close_br - 1);
        if (host.find(':') == std::string_view::npos) return 0;
        for (unsigned char c : host) {
            const bool ok = std::isxdigit(c) || c == ':' || c == '.';
            if (!ok) return 0;
        }
        const std::string_view rest = sv.substr(close_br + 1);
        if (!rest.empty()) {
            if (rest.front() != ':') return 0;
            has_port = true;
            port_str = rest.substr(1);
        }
    } else {
        const size_t colon = sv.find(':');
        host = (colon == std::string_view::npos) ? sv : sv.substr(0, colon);
        if (host.empty() || host.find('.') == std::string_view::npos) return 0;
        if (host.front() == '.' || host.back() == '.' || host.find("..") != std::string_view::npos) return 0;
        if (colon != std::string_view::npos) {
            has_port = true;
            port_str = sv.substr(colon + 1);
        }
    }

    if (has_port) {
        if (port_str.empty()) return 0;
        int port = 0;
        for (unsigned char c : port_str) {
            if (!std::isdigit(c)) return 0;
            port = port * 10 + (c - '0');
            if (port > 65535) return 0;
        }
        if (port < 1) return 0;
    }
    return 1;
}

MG_API size_t mg_normalize_persian_arabic_utf8(
    const char* input,
    char* out_buf,
    size_t out_cap
) {
    if (!input || !out_buf || out_cap == 0) return 0;
    const unsigned char* p = reinterpret_cast<const unsigned char*>(input);
    std::string out;
    bool prev_space = true;

    while (*p != '\0') {
        uint32_t cp = 0;
        if ((*p & 0x80u) == 0u) {
            cp = *p++;
        } else if ((*p & 0xE0u) == 0xC0u && (p[1] & 0xC0u) == 0x80u) {
            cp = ((*p & 0x1Fu) << 6) | (p[1] & 0x3Fu);
            p += 2;
            if (cp < 0x80u) continue;
        } else if ((*p & 0xF0u) == 0xE0u && (p[1] & 0xC0u) == 0x80u && (p[2] & 0xC0u) == 0x80u) {
            cp = ((*p & 0x0Fu) << 12) | ((p[1] & 0x3Fu) << 6) | (p[2] & 0x3Fu);
            p += 3;
            if (cp < 0x800u || (cp >= 0xD800u && cp <= 0xDFFFu)) continue;
        } else if ((*p & 0xF8u) == 0xF0u && (p[1] & 0xC0u) == 0x80u && (p[2] & 0xC0u) == 0x80u && (p[3] & 0xC0u) == 0x80u) {
            cp = ((*p & 0x07u) << 18) | ((p[1] & 0x3Fu) << 12) | ((p[2] & 0x3Fu) << 6) | (p[3] & 0x3Fu);
            p += 4;
            if (cp < 0x10000u || cp > 0x10FFFFu) continue;
        } else {
            ++p;
            continue;
        }

        // Strip Arabic diacritics / tashkeel and tatweel
        if ((cp >= 0x064Bu && cp <= 0x065Fu) || cp == 0x0670u || cp == 0x0640u) {
            continue;
        }
        // Unify Arabic Yeh / Alef Maksura / Kaf / Teh Marbuta to Persian forms
        if (cp == 0x064Au || cp == 0x0649u) cp = 0x06CCu; // ي / ى -> ی
        if (cp == 0x0643u) cp = 0x06A9u; // ك -> ک
        if (cp == 0x0629u) cp = 0x0647u; // ة -> ه

        const bool is_ws = (cp == ' ' || cp == '\t' || cp == '\n' || cp == '\r');
        if (is_ws) {
            if (!prev_space) {
                out.push_back(' ');
                prev_space = true;
            }
            continue;
        }
        if (cp < 0x80u) {
            cp = static_cast<uint32_t>(std::tolower(static_cast<unsigned char>(cp)));
        }
        append_utf8(out, cp);
        prev_space = false;
    }

    if (!out.empty() && out.back() == ' ') out.pop_back();
    return copy_to_buf(out, out_buf, out_cap);
}

MG_API size_t mg_build_conference_url(
    const char* base_http,
    const char* room_id,
    const char* title,
    char* out_buf,
    size_t out_cap
) {
    if (!base_http || !out_buf || out_cap == 0) return 0;
    std::string base(base_http);
    while (!base.empty() && base.back() == '/') base.pop_back();
    if (base.empty()) return 0;

    std::string room = (room_id && room_id[0] != '\0') ? room_id : "main";
    std::string label = (title && title[0] != '\0') ? title : "Mariagram Conference";

    std::string full = base;
    full += "/conf?room=";
    full += url_encode(room);
    full += "&title=";
    full += url_encode(label);
    return copy_to_buf(full, out_buf, out_cap);
}

} // extern "C"
