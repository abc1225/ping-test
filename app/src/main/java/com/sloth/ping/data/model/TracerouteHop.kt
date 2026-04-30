package com.sloth.ping.data.model

data class TracerouteHop(
    val hopNumber: Int,
    val ipAddress: String?,
    val hostname: String?,
    val rttMs: Double?,
    val isTimeout: Boolean
) {
    init {
        require(hopNumber >= 0) { "hopNumber must be non-negative" }
        if (isTimeout) {
            require(ipAddress == null && hostname == null && rttMs == null) {
                "Timeout hops should have null ipAddress, hostname, and rttMs"
            }
        }
    }

    fun displayAddress(): String = hostname ?: ipAddress ?: "*"

    fun displayRtt(): String = rttMs?.let { "%.1fms".format(it) } ?: "timeout"
}
