cmake_minimum_required(VERSION 3.10)
project(nostr_host_tests CXX C)

set(CMAKE_CXX_STANDARD 17)
set(NOSTR_DIR ${CMAKE_CURRENT_SOURCE_DIR}/..)
set(SECP_DIR ${NOSTR_DIR}/../third_party/secp256k1)

find_package(OpenSSL REQUIRED)
find_package(Threads REQUIRED)

add_library(secp256k1_nostr STATIC
        ${SECP_DIR}/src/secp256k1.c
        ${SECP_DIR}/src/precomputed_ecmult.c
        ${SECP_DIR}/src/precomputed_ecmult_gen.c)
target_include_directories(secp256k1_nostr PUBLIC ${SECP_DIR}/include)
target_compile_definitions(secp256k1_nostr PRIVATE ENABLE_MODULE_SCHNORRSIG=1 ENABLE_MODULE_EXTRAKEYS=1 ENABLE_MODULE_ECDH=1)

add_executable(host_tests
        host_tests.cpp
        ${NOSTR_DIR}/json.cpp
        ${NOSTR_DIR}/crypto.cpp
        ${NOSTR_DIR}/keys.cpp
        ${NOSTR_DIR}/event.cpp
        ${NOSTR_DIR}/nip44.cpp
        ${NOSTR_DIR}/nip59.cpp
        ${NOSTR_DIR}/tls_stream.cpp
        ${NOSTR_DIR}/websocket.cpp
        ${NOSTR_DIR}/relay_pool.cpp
        ${NOSTR_DIR}/blossom.cpp)
target_compile_options(host_tests PRIVATE -Wall -Wextra -Wno-unused-parameter)
target_link_libraries(host_tests secp256k1_nostr OpenSSL::SSL OpenSSL::Crypto Threads::Threads)
