#include "mariagram_core.h"

#include <cstdlib>
#include <cstring>
#include <iostream>
#include <string>
#include <vector>

int main(int argc, char** argv) {
    if (argc < 2) {
        std::cout << "mariagram-cli v" << mg_core_version() << "\n"
                  << "Commands:\n"
                  << "  version\n"
                  << "  sha256 <text>\n"
                  << "  normalize <text>\n"
                  << "  validate-ice <url>\n"
                  << "  validate-pubkey <hex64>\n"
                  << "  quality <rttMs> <lossPct>\n"
                  << "  relay-score <latencyMs> <ok> <fail> <pinned0or1>\n"
                  << "  conf-url <baseHttp> <roomId> <title>\n";
        return 0;
    }

    const std::string cmd = argv[1];
    if (cmd == "version") {
        std::cout << mg_core_version() << "\n";
        return 0;
    }
    if (cmd == "sha256" && argc >= 3) {
        char hex[65];
        const char* s = argv[2];
        mg_sha256_hex(reinterpret_cast<const uint8_t*>(s), std::strlen(s), hex);
        std::cout << hex << "\n";
        return 0;
    }
    if (cmd == "normalize" && argc >= 3) {
        const size_t cap = std::strlen(argv[2]) + 16u;
        std::vector<char> buf(cap, '\0');
        mg_normalize_persian_arabic_utf8(argv[2], buf.data(), buf.size());
        std::cout << buf.data() << "\n";
        return 0;
    }
    if (cmd == "validate-ice" && argc >= 3) {
        const int ok = mg_validate_ice_url(argv[2]);
        std::cout << (ok ? "valid" : "invalid") << "\n";
        return ok ? 0 : 1;
    }
    if (cmd == "validate-pubkey" && argc >= 3) {
        const int ok = mg_is_valid_hex_pubkey(argv[2]);
        std::cout << (ok ? "valid" : "invalid") << "\n";
        return ok ? 0 : 1;
    }
    if (cmd == "quality" && argc >= 4) {
        const int rtt = std::atoi(argv[2]);
        const double loss = std::atof(argv[3]);
        const int q = mg_compute_call_quality(rtt, loss);
        const char* name = q == 0 ? "EXCELLENT" : q == 1 ? "GOOD" : q == 2 ? "WEAK" : "RECONNECTING";
        std::cout << name << "\n";
        return 0;
    }
    if (cmd == "relay-score" && argc >= 6) {
        std::cout << mg_compute_relay_score(
            std::atoi(argv[2]),
            std::atoi(argv[3]),
            std::atoi(argv[4]),
            std::atoi(argv[5])
        ) << "\n";
        return 0;
    }
    if (cmd == "conf-url" && argc >= 5) {
        char buf[1024];
        const size_t n = mg_build_conference_url(argv[2], argv[3], argv[4], buf, sizeof(buf));
        if (n == 0) return 1;
        std::cout << buf << "\n";
        return 0;
    }
    std::cerr << "Invalid command or missing arguments.\n";
    return 2;
}
