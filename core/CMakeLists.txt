cmake_minimum_required(VERSION 3.20)
project(mariagram_core VERSION 1.0.0 LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

option(MARIAGRAM_BUILD_SHARED "Build mariagram_core as a shared library (.so/.dll/.dylib)" ON)
option(MARIAGRAM_BUILD_CLI "Build mariagram_cli desktop executable" ON)
option(MARIAGRAM_BUILD_TESTS "Build native C++ unit tests" ON)

set(CORE_SOURCES
    src/mariagram_core.cpp
)

if(ANDROID)
    list(APPEND CORE_SOURCES src/mariagram_jni.cpp)
endif()

if(MARIAGRAM_BUILD_SHARED AND NOT IOS)
    add_library(mariagram_core SHARED ${CORE_SOURCES})
    target_compile_definitions(mariagram_core PRIVATE MARIAGRAM_CORE_EXPORTS)
else()
    add_library(mariagram_core STATIC ${CORE_SOURCES})
    target_compile_definitions(mariagram_core PUBLIC MARIAGRAM_CORE_STATIC)
endif()

target_include_directories(mariagram_core PUBLIC
    ${CMAKE_CURRENT_SOURCE_DIR}/include
)

if(MSVC)
    target_compile_options(mariagram_core PRIVATE /W4 /EHsc)
else()
    target_compile_options(mariagram_core PRIVATE -Wall -Wextra -Wpedantic)
endif()

if(ANDROID)
    find_library(log-lib log)
    if(log-lib)
        target_link_libraries(mariagram_core PRIVATE ${log-lib})
    endif()
endif()

if(MARIAGRAM_BUILD_CLI AND NOT ANDROID AND NOT IOS)
    add_executable(mariagram_cli src/mariagram_cli.cpp)
    target_link_libraries(mariagram_cli PRIVATE mariagram_core)
endif()

if(MARIAGRAM_BUILD_TESTS AND NOT ANDROID AND NOT IOS)
    enable_testing()
    add_executable(mariagram_core_tests tests/core_tests.cpp)
    target_link_libraries(mariagram_core_tests PRIVATE mariagram_core)
    add_test(NAME mariagram_core_tests COMMAND mariagram_core_tests)
endif()
