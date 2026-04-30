package com.sloth.ping.util

object Constants {
    const val DEFAULT_PING_COUNT = 20
    const val MAX_HOPS = 30
    const val MAX_HISTORY = 50
    const val HOP_TIMEOUT_MS = 3000L
    const val PING_TIMEOUT_MS = 3000L
    const val INVALID_TARGET_ERROR = "Invalid target address"
    const val NO_NETWORK_ERROR = "No network connection available"
    const val TARGET_UNREACHABLE = "Target host is unreachable"
    const val TRACEROUTE_TIMEOUT = "Traceroute timed out before reaching destination"
}
