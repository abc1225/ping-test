package com.sloth.ping.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TestType {
    PING,
    TRACEROUTE
}

@Entity(tableName = "test_records")
data class TestRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val testType: TestType,
    val target: String,
    val timestamp: Long,
    val summary: String,
    val minLatencyMs: Double? = null,
    val maxLatencyMs: Double? = null,
    val avgLatencyMs: Double? = null,
    val packetLossPercent: Double? = null,
    val hopCount: Int? = null,
    val reachedDestination: Boolean? = null
) {
    init {
        require(summary.isNotBlank()) { "summary must not be empty" }
        require(timestamp > 0) { "timestamp must be positive" }
    }
}
