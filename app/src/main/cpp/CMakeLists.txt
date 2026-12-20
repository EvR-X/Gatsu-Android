cmake_minimum_required(VERSION 3.22.1)
project(GatsuLibarchive LANGUAGES C CXX)

include(FetchContent)

FetchContent_Declare(
    libarchive_source
    URL https://github.com/libarchive/libarchive/archive/refs/tags/v3.8.11.tar.gz
    URL_HASH SHA256=6e9560b2e0659ff688c5efb7717a68bb06b28ef65a69addcd6c424eaf9c319b1
)

set(ENABLE_TEST OFF CACHE BOOL "" FORCE)
set(ENABLE_INSTALL OFF CACHE BOOL "" FORCE)
set(ENABLE_CPIO OFF CACHE BOOL "" FORCE)
set(ENABLE_CAT OFF CACHE BOOL "" FORCE)
set(ENABLE_TAR OFF CACHE BOOL "" FORCE)
set(ENABLE_XATTR OFF CACHE BOOL "" FORCE)
set(ENABLE_ACL OFF CACHE BOOL "" FORCE)
set(ENABLE_BZip2 OFF CACHE BOOL "" FORCE)
set(ENABLE_LZMA OFF CACHE BOOL "" FORCE)
set(ENABLE_ZSTD OFF CACHE BOOL "" FORCE)
set(ENABLE_LIBXML2 OFF CACHE BOOL "" FORCE)
set(ENABLE_EXPAT OFF CACHE BOOL "" FORCE)
set(ENABLE_LibGCC OFF CACHE BOOL "" FORCE)
set(ENABLE_OPENSSL OFF CACHE BOOL "" FORCE)
set(ENABLE_PCREPOSIX OFF CACHE BOOL "" FORCE)
set(ENABLE_REGEX OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

FetchContent_MakeAvailable(libarchive_source)

add_library(gatsu_rar SHARED gatsu_rar.cpp)
target_include_directories(gatsu_rar PRIVATE ${libarchive_source_SOURCE_DIR}/libarchive)
target_link_libraries(gatsu_rar archive_static log)

target_compile_options(gatsu_rar PRIVATE -O2 -fvisibility=hidden)
target_link_options(gatsu_rar PRIVATE
    -Wl,-z,max-page-size=16384
    -Wl,-z,common-page-size=16384
)
