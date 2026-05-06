cmake_minimum_required(VERSION 3.18.1)

project("traceroute_native")

add_library(
    traceroute_native
    SHARED
    traceroute_native.cpp
)

find_library(
    log-lib
    log
)

target_link_libraries(
    traceroute_native
    ${log-lib}
)
