package com.sloth.ping.data.model

data class TracerouteResult(
    val target: String,
    val hops: List<TracerouteHop>,
    val reachedDestination: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    init {
        require(hops.isNotEmpty() || !reachedDestination) {
            "hops list must be non-empty if test produced any output"
        }
        if (reachedDestination && hops.isNotEmpty()) {
            val lastHop = hops.last()
            require(!lastHop.isTimeout) {
                "reachedDestination is true only if the final hop responded"
            }
        }
    }

    fun toSummary(): String {
        val hopCount = hops.size
        val reached = if (reachedDestination) "reached" else "not reached"
        return "$hopCount hops, $reached"
    }
}

sealed class TracerouteEvent {
    data class HopDiscovered(val hop: TracerouteHop) : TracerouteEvent()
    data class Complete(val result: TracerouteResult) : TracerouteEvent()
    data object Timeout : TracerouteEvent()
}
