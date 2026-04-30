package com.sloth.ping.network

import org.junit.Assert.*
import org.junit.Test

class OutputParserTest {

    @Test
    fun `parsePingLine extracts RTT from valid ping reply`() {
        val line = "64 bytes from 8.8.8.8: icmp_seq=1 ttl=117 time=23.4 ms"
        val event = OutputParser.parsePingLine(line)
        assertTrue(event is PingEvent.Success)
        assertEquals(23.4, (event as PingEvent.Success).rttMs, 0.01)
    }

    @Test
    fun `parsePingLine handles time equals format`() {
        val line = "64 bytes from 8.8.8.8: icmp_seq=1 ttl=117 time=45.2 ms"
        val event = OutputParser.parsePingLine(line)
        assertTrue(event is PingEvent.Success)
        assertEquals(45.2, (event as PingEvent.Success).rttMs, 0.01)
    }

    @Test
    fun `parsePingLine returns null for timeout`() {
        val line = "Request timed out."
        val event = OutputParser.parsePingLine(line)
        assertNull(event)
    }

    @Test
    fun `parsePingLine returns null for 100% packet loss`() {
        val line = "100% packet loss"
        val event = OutputParser.parsePingLine(line)
        assertNull(event)
    }

    @Test
    fun `parsePingLine returns null for Destination Host Unreachable`() {
        val line = "Destination Host Unreachable"
        val event = OutputParser.parsePingLine(line)
        assertNull(event)
    }

    @Test
    fun `parsePingSummary extracts min avg max from summary line`() {
        val output = """
            --- 8.8.8.8 ping statistics ---
            5 packets transmitted, 5 received, 0% packet loss, time 4005ms
            rtt min/avg/max/mdev = 12.3/15.6/20.1/2.8 ms
        """.trimIndent()
        val result = OutputParser.parsePingSummary(output)
        assertNotNull(result)
        assertEquals(12.3, result!!.minLatencyMs, 0.01)
        assertEquals(15.6, result.avgLatencyMs, 0.01)
        assertEquals(20.1, result.maxLatencyMs, 0.01)
        assertEquals(0.0, result.packetLossPercent, 0.01)
    }

    @Test
    fun `parsePingSummary extracts packet loss`() {
        val output = """
            --- 8.8.8.8 ping statistics ---
            5 packets transmitted, 3 received, 40% packet loss, time 4005ms
            rtt min/avg/max/mdev = 12.3/15.6/20.1/2.8 ms
        """.trimIndent()
        val result = OutputParser.parsePingSummary(output)
        assertNotNull(result)
        assertEquals(40.0, result!!.packetLossPercent, 0.01)
    }

    @Test
    fun `buildPingResult calculates correct statistics`() {
        val rttValues = listOf(10.0, 20.0, 30.0)
        val result = OutputParser.buildPingResult("8.8.8.8", 5, rttValues, true)
        assertEquals("8.8.8.8", result.target)
        assertEquals(5, result.totalAttempts)
        assertEquals(3, result.successfulReplies)
        assertEquals(10.0, result.minLatencyMs, 0.01)
        assertEquals(30.0, result.maxLatencyMs, 0.01)
        assertEquals(20.0, result.avgLatencyMs, 0.01)
        assertEquals(40.0, result.packetLossPercent, 0.01)
        assertTrue(result.isCompleted)
    }

    @Test
    fun `buildPingResult handles zero replies`() {
        val result = OutputParser.buildPingResult("8.8.8.8", 5, emptyList(), true)
        assertEquals(0, result.successfulReplies)
        assertEquals(100.0, result.packetLossPercent, 0.01)
        assertNull(result.minLatencyMs)
        assertNull(result.avgLatencyMs)
        assertNull(result.maxLatencyMs)
    }
}
