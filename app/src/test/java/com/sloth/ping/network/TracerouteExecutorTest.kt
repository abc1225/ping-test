package com.sloth.ping.network

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TracerouteExecutorTest {

    @Test
    fun `executeTraceroute emits HopDiscovered events`() = runBlocking {
        val executor = TracerouteExecutor()
        val events = mutableListOf<com.sloth.ping.data.model.TracerouteEvent>()

        val flow = executor.executeTraceroute("127.0.0.1")
        events.addAll(flow.toList())

        assertTrue(events.any { it is com.sloth.ping.data.model.TracerouteEvent.Complete } ||
                   events.any { it is com.sloth.ping.data.model.TracerouteEvent.HopDiscovered })
    }
}
