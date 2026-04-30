package com.sloth.ping.network

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PingExecutorTest {

    @Test
    fun `executePing emits InFlight event before each attempt`() = runBlocking {
        val executor = PingExecutor()
        val events = mutableListOf<com.sloth.ping.data.model.PingEvent>()

        val flow = executor.executePing(
            target = "127.0.0.1",
            count = 1,
            isInfinite = false
        )

        events.addAll(flow.toList())

        assertTrue(events.any { it is com.sloth.ping.data.model.PingEvent.InFlight })
        assertTrue(events.any { it is com.sloth.ping.data.model.PingEvent.Complete })
    }

    @Test
    fun `executePing respects isRunning flag for cancellation`() = runBlocking {
        val executor = PingExecutor()
        var running = true

        val flow = executor.executePing(
            target = "127.0.0.1",
            count = 10,
            isInfinite = false,
            isRunning = { running }
        )

        val events = mutableListOf<com.sloth.ping.data.model.PingEvent>()
        var count = 0
        flow.collect { event ->
            events.add(event)
            count++
            if (count >= 3) {
                running = false
            }
        }

        assertTrue(events.any { it is com.sloth.ping.data.model.PingEvent.Complete })
    }
}
