package com.sloth.ping.network

import com.sloth.ping.data.model.PingEvent
import com.sloth.ping.data.model.PingResult
import com.sloth.ping.util.Constants.DEFAULT_PING_COUNT
import com.sloth.ping.util.Constants.PING_TIMEOUT_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class PingExecutor {

    fun executePing(
        target: String,
        count: Int = DEFAULT_PING_COUNT,
        isInfinite: Boolean = false,
        isRunning: () -> Boolean = { true }
    ): Flow<PingEvent> = channelFlow {
        val actualCount = if (isInfinite) Int.MAX_VALUE else count
        var attempt = 0
        val rttValues = mutableListOf<Double>()

        while (attempt < actualCount && isRunning()) {
            attempt++
            send(PingEvent.InFlight(attempt, if (isInfinite) -1 else count))

            try {
                val processResult = withContext(Dispatchers.IO) {
                    val process = Runtime.getRuntime().exec("ping -c 1 -W 3 $target")

                    val reader = BufferedReader(InputStreamReader(process.inputStream))
                    var line: String?
                    var foundRtt: Double? = null

                    while (reader.readLine().also { line = it } != null) {
                        val event = OutputParser.parsePingLine(line!!)
                        if (event is PingEvent.Success) {
                            foundRtt = event.rttMs
                        }
                    }

                    reader.close()
                    process.waitFor()

                    foundRtt
                }

                if (processResult != null) {
                    rttValues.add(processResult)
                    send(PingEvent.Success(attempt, processResult))
                } else {
                    send(PingEvent.Timeout(attempt))
                }
            } catch (e: Exception) {
                send(PingEvent.Timeout(attempt))
            }

            if (!isInfinite) {
                delay(100)
            } else {
                delay(1000)
            }
        }

        val result = OutputParser.buildPingResult(
            target = target,
            totalAttempts = attempt,
            rttValues = rttValues.toList(),
            isCompleted = !isInfinite || !isRunning()
        )
        send(PingEvent.Complete(result))
    }
}
