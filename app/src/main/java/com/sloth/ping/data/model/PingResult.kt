package com.sloth.ping.data.model

data class PingResult(
    val target: String,
    val totalAttempts: Int,
    val successfulReplies: Int,
    val minLatencyMs: Double?,
    val maxLatencyMs: Double?,
    val avgLatencyMs: Double?,
    val packetLossPercent: Double,
    val isCompleted: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    init {
        require(totalAttempts >= 1) { "totalAttempts must be >= 1" }
        require(successfulReplies in 0..totalAttempts) { "successfulReplies must be between 0 and totalAttempts" }
        require(packetLossPercent in 0.0..100.0) { "packetLossPercent must be between 0 and 100" }
    }

    fun toSummary(): String {
        val avg = avgLatencyMs?.let { "avg=%.0fms".format(it) } ?: "avg=N/A"
        val loss = "loss=%.1f%%".format(packetLossPercent)
        return "$avg, $loss, $successfulReplies/$totalAttempts"
    }
}

sealed class PingEvent {
    data class InFlight(val attemptNumber: Int, val total: Int) : PingEvent()
    data class Success(val attemptNumber: Int, val rttMs: Double) : PingEvent()
    data class Timeout(val attemptNumber: Int) : PingEvent()
    data class Complete(val result: PingResult) : PingEvent()
}
