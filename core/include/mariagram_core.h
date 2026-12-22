#ifndef MARIAGRAM_CORE_H
#define MARIAGRAM_CORE_H

#include <stddef.h>
#include <stdint.h>

#if defined(_WIN32) || defined(__CYGWIN__)
  #if defined(MARIAGRAM_CORE_STATIC)
    #define MG_API
  #elif defined(MARIAGRAM_CORE_EXPORTS)
    #define MG_API __declspec(dllexport)
  #else
    #define MG_API __declspec(dllimport)
  #endif
#elif defined(__GNUC__) || defined(__clang__)
  #define MG_API __attribute__((visibility("default")))
#else
  #define MG_API
#endif

#ifdef __cplusplus
extern "C" {
#endif

/* Call quality grades matching com.example.call.ConnectionQuality */
enum MgCallQuality {
    MG_QUALITY_EXCELLENT = 0,
    MG_QUALITY_GOOD = 1,
    MG_QUALITY_WEAK = 2,
    MG_QUALITY_RECONNECTING = 3
};

/** Returns semantic version string of the native Mariagram C++ core. */
MG_API const char* mg_core_version(void);

/** Returns 1 if hex is a valid 64-character hexadecimal Nostr pubkey/event id, else 0. */
MG_API int mg_is_valid_hex_pubkey(const char* hex);

/** Fast deterministic 64-bit FNV-1a hash (useful for avatar seeds, dedup, and routing). */
MG_API uint64_t mg_fast_fnv1a64(const uint8_t* data, size_t len);

/** Self-contained FIPS 180-4 SHA-256 returning 64 lowercase hex chars plus NUL terminator. */
MG_API void mg_sha256_hex(const uint8_t* data, size_t len, char out_hex[65]);

/** Computes relay health score (higher is better) for failover selection. */
MG_API int mg_compute_relay_score(
    int latency_ms,
    int success_count,
    int failure_count,
    int is_pinned
);

/** Computes WebRTC call quality grade from round-trip time (ms) and packet loss percent. */
MG_API int mg_compute_call_quality(int rtt_ms, double packet_loss_pct);

/** Returns 1 if url is a syntactically valid stun:/stuns:/turn:/turns: endpoint, else 0. */
MG_API int mg_validate_ice_url(const char* url);

/**
 * Normalizes Persian/Arabic UTF-8 text (unifies Arabic Yeh/Kaf, strips diacritics/tashkeel,
 * collapses redundant whitespace). Returns bytes written (excluding NUL), or 0 on bad args.
 */
MG_API size_t mg_normalize_persian_arabic_utf8(
    const char* input,
    char* out_buf,
    size_t out_cap
);

/**
 * Builds a percent-encoded cross-platform conference join URL:
 * <base_http>/conf?room=<room_id>&title=<title>
 * Returns bytes written (excluding NUL), or 0 on bad args / insufficient buffer.
 */
MG_API size_t mg_build_conference_url(
    const char* base_http,
    const char* room_id,
    const char* title,
    char* out_buf,
    size_t out_cap
);

#ifdef __cplusplus
}
#endif

#endif /* MARIAGRAM_CORE_H */
