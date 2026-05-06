package com.sloth.ping.network

import com.sloth.ping.data.model.PingEvent
import com.sloth.ping.data.model.PingResult
import com.sloth.ping.data.model.TracerouteEvent
import com.sloth.ping.data.model.TracerouteHop

object OutputParser {

    private val PING_REPLY_PATTERN = Regex("time[=<](\\d+(?:\\.\\d+)?)\\s*ms")
    private val TIMEOUT_PATTERNS = listOf(
        "Request timed out",
        "100% packet loss",
        "Destination Host Unreachable",
        "Destination Net Unreachable"
    )
    private val SUMMARY_PATTERN = Regex(
        "(?:rtt|round-trip)\\s+min/avg/max/(?:mdev|stddev)\\s*=\\s*(\\d+(?:\\.\\d+)?)/(\\d+(?:\\.\\d+)?)/(\\d+(?:\\.\\d+)?)/(\\d+(?:\\.\\d+)?)\\s*ms"
    )
    private val PACKET_LOSS_PATTERN = Regex("(\\d+(?:\\.\\d+)?)% packet loss")

    private val TRACEROUTE_LINE_PATTERN = Regex(
        "^\\s*(\\d+)\\s+(.+?)\\s+(\\d+(?:\\.\\d+)?)\\s*ms\\s+(\\d+(?:\\.\\d+)?)\\s*ms\\s+(\\d+(?:\\.\\d+)?)\\s*ms"
    )
    private val TRACEROUTE_SINGLE_RTT_PATTERN = Regex(
        "^\\s*(\\d+)\\s+(.+?)\\s+(\\d+(?:\\.\\d+)?)\\s*ms"
    )
    private val TRACEROUTE_TIMEOUT_PATTERN = Regex("^\\s*(\\d+)\\s+\\*")
    private val TRACEROUTE_IP_PATTERN = Regex("\\((\\d+\\.\\d+\\.\\d+\\.\\d+)\\)")
    private val TRACEROUTE_HOSTNAME_PATTERN = Regex("^(.*?)\\s*\\(")
    private val PING_TTL_REPLY_PATTERN = Regex("Reply from (\\d+\\.\\d+\\.\\d+\\.\\d+):.*time[=<](\\d+(?:\\.\\d+)?)\\s*ms")
    private val PING_TTL_TIMEOUT_PATTERN = Regex("Request timed out")

    fun parsePingLine(line: String): PingEvent? {
        val trimmed = line.trim()
        for (pattern in TIMEOUT_PATTERNS) {
            if (trimmed.contains(pattern, ignoreCase = true)) return null
        }
        val match = PING_REPLY_PATTERN.find(trimmed)
        return match?.let {
            val rtt = it.groupValues[1].toDoubleOrNull() ?: return@let null
            PingEvent.Success(0, rtt)
        }
    }

    fun parsePingSummary(output: String): PingResult? {
        val summaryMatch = SUMMARY_PATTERN.find(output) ?: return null
        val lossMatch = PACKET_LOSS_PATTERN.find(output)
        val min = summaryMatch.groupValues[1].toDoubleOrNull()
        val avg = summaryMatch.groupValues[2].toDoubleOrNull()
        val max = summaryMatch.groupValues[3].toDoubleOrNull()
        val packetLoss = lossMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        return PingResult(
            target = "", totalAttempts = 0, successfulReplies = 0,
            minLatencyMs = min, maxLatencyMs = max, avgLatencyMs = avg,
            packetLossPercent = packetLoss, isCompleted = true
        )
    }

    fun buildPingResult(
        target: String, totalAttempts: Int,
        rttValues: List<Double>, isCompleted: Boolean
    ): PingResult {
        val successfulReplies = rttValues.size
        val packetLoss = if (totalAttempts > 0) {
            (totalAttempts - successfulReplies).toDouble() / totalAttempts * 100.0
        } else 0.0
        return PingResult(
            target = target, totalAttempts = totalAttempts,
            successfulReplies = successfulReplies,
            minLatencyMs = rttValues.minOrNull(),
            maxLatencyMs = rttValues.maxOrNull(),
            avgLatencyMs = if (rttValues.isNotEmpty()) rttValues.average() else null,
            packetLossPercent = packetLoss, isCompleted = isCompleted
        )
    }

    fun parseTracerouteLine(line: String, target: String): TracerouteEvent? {
        val trimmed = line.trim()

        val ttlMatch = PING_TTL_REPLY_PATTERN.find(trimmed)
        if (ttlMatch != null) {
            val ip = ttlMatch.groupValues[1]
            val rtt = ttlMatch.groupValues[2].toDoubleOrNull()
            val reached = ip == target
            return TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = 0, ipAddress = ip,
                    hostname = null, rttMs = rtt, isTimeout = false
                )
            )
        }

        if (PING_TTL_TIMEOUT_PATTERN.containsMatchIn(trimmed)) {
            return TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = 0, ipAddress = null,
                    hostname = null, rttMs = null, isTimeout = true
                )
            )
        }

        // 先尝试匹配3个 RTT 的完整格式
        val hopMatch = TRACEROUTE_LINE_PATTERN.find(trimmed)
        if (hopMatch != null) {
            val hopNum = hopMatch.groupValues[1].toIntOrNull() ?: 0
            val rawInfo = hopMatch.groupValues[2].trim()
            val rtt = hopMatch.groupValues[3].toDoubleOrNull()  // 使用第一个 RTT

            val ipMatch = TRACEROUTE_IP_PATTERN.find(rawInfo)
            val ip = ipMatch?.groupValues?.get(1)

            val hostnameMatch = TRACEROUTE_HOSTNAME_PATTERN.find(rawInfo)
            val hostname = hostnameMatch?.groupValues?.get(1)?.trim()

            return TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = hopNum, ipAddress = ip,
                    hostname = hostname, rttMs = rtt, isTimeout = false
                )
            )
        }
        
        // 尝试匹配单个 RTT 的格式
        val singleRttMatch = TRACEROUTE_SINGLE_RTT_PATTERN.find(trimmed)
        if (singleRttMatch != null) {
            val hopNum = singleRttMatch.groupValues[1].toIntOrNull() ?: 0
            val rawInfo = singleRttMatch.groupValues[2].trim()
            val rtt = singleRttMatch.groupValues[3].toDoubleOrNull()

            val ipMatch = TRACEROUTE_IP_PATTERN.find(rawInfo)
            val ip = ipMatch?.groupValues?.get(1)

            val hostnameMatch = TRACEROUTE_HOSTNAME_PATTERN.find(rawInfo)
            val hostname = hostnameMatch?.groupValues?.get(1)?.trim()

            return TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = hopNum, ipAddress = ip,
                    hostname = hostname, rttMs = rtt, isTimeout = false
                )
            )
        }

        val timeoutMatch = TRACEROUTE_TIMEOUT_PATTERN.find(trimmed)
        if (timeoutMatch != null) {
            val hopNum = timeoutMatch.groupValues[1].toIntOrNull() ?: 0
            return TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = hopNum, ipAddress = null,
                    hostname = null, rttMs = null, isTimeout = true
                )
            )
        }

        return null
    }
}
