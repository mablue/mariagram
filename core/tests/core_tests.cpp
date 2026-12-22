#include "mariagram_core.h"

#include <cassert>
#include <cstring>
#include <iostream>
#include <string>

int main() {
    // 1. Version
    assert(std::string(mg_core_version()) == "1.0.0");

    // 2. Hex pubkey validation
    const char* valid_pk = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    assert(mg_is_valid_hex_pubkey(valid_pk) == 1);
    assert(mg_is_valid_hex_pubkey("1234") == 0);
    assert(mg_is_valid_hex_pubkey("zzzz456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef") == 0);

    // 3. FIPS 180-4 SHA-256 test vectors
    char hex[65];
    mg_sha256_hex(reinterpret_cast<const uint8_t*>(""), 0, hex);
    assert(std::string(hex) == "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");

    mg_sha256_hex(reinterpret_cast<const uint8_t*>("abc"), 3, hex);
    assert(std::string(hex) == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");

    // 4. FNV-1a determinism
    const uint64_t h1 = mg_fast_fnv1a64(reinterpret_cast<const uint8_t*>("mariagram"), 9);
    const uint64_t h2 = mg_fast_fnv1a64(reinterpret_cast<const uint8_t*>("mariagram"), 9);
    assert(h1 == h2 && h1 != 0);

    // 5. ICE URL validation
    assert(mg_validate_ice_url("turns:turn.example.com:443?transport=tcp") == 1);
    assert(mg_validate_ice_url("stun:stun.l.google.com:19302") == 1);
    assert(mg_validate_ice_url("http://bad.example.com") == 0);
    assert(mg_validate_ice_url("turn:turn.example.com:99999") == 0);

    // 6. Relay scoring & call quality
    const int fast_score = mg_compute_relay_score(80, 20, 0, 1);
    const int slow_score = mg_compute_relay_score(1200, 1, 5, 0);
    assert(fast_score > slow_score);
    assert(mg_compute_call_quality(65, 0.2) == MG_QUALITY_EXCELLENT);
    assert(mg_compute_call_quality(190, 2.0) == MG_QUALITY_GOOD);
    assert(mg_compute_call_quality(450, 8.0) == MG_QUALITY_WEAK);
    assert(mg_compute_call_quality(-1, 0.0) == MG_QUALITY_RECONNECTING);

    // 7. Persian/Arabic UTF-8 normalization (ي/ك -> ی/ک, strip diacritics)
    char norm[128];
    const size_t n = mg_normalize_persian_arabic_utf8("  سَلام   چطوري كابوس  ", norm, sizeof(norm));
    assert(n > 0);
    assert(std::string(norm) == "سلام چطوری کابوس");

    // 8. Conference URL builder
    char url[256];
    const size_t ulen = mg_build_conference_url("http://192.168.1.5:18080/", "team room", "Flamingo Sync", url, sizeof(url));
    assert(ulen > 0);
    assert(std::string(url) == "http://192.168.1.5:18080/conf?room=team+room&title=Flamingo+Sync");

    // 9. Regression checks: overflow, NaN/negative loss, IPv6/malformed ICE, alef maksura
    assert(mg_compute_relay_score(100, 1000000000, 0, 1) > 0);
    assert(mg_compute_call_quality(50, -3.0) == MG_QUALITY_EXCELLENT);
    assert(mg_compute_call_quality(50, 0.0 / 0.0) == MG_QUALITY_RECONNECTING);
    assert(mg_validate_ice_url("turns:[2001:db8::1]:443?transport=tcp") == 1);
    assert(mg_validate_ice_url("stun:[::1]:3478") == 1);
    assert(mg_validate_ice_url("turn:turn.example.com:") == 0);
    assert(mg_validate_ice_url("turn:a..b:3478") == 0);
    assert(mg_validate_ice_url("turn:.example.com:3478") == 0);
    assert(mg_normalize_persian_arabic_utf8("موسى", norm, sizeof(norm)) > 0);
    assert(std::string(norm) == "موسی");

    std::cout << "All mariagram_core C++17 tests passed!\n";
    return 0;
}
