package com.sloth.ping.network

import com.sloth.ping.data.model.TracerouteEvent
import com.sloth.ping.data.model.TracerouteHop
import com.sloth.ping.data.model.TracerouteResult
import com.sloth.ping.util.Constants.MAX_HOPS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class TracerouteExecutor {

    fun executeTraceroute(
        target: String
    ): Flow<TracerouteEvent> = channelFlow {
        val hops = mutableListOf<TracerouteHop>()

        try {
            send(TracerouteEvent.HopDiscovered(
                TracerouteHop(
                    hopNumber = 0,
                    ipAddress = null,
                    hostname = "Starting traceroute to $target...",
                    rttMs = null,
                    isTimeout = false
                )
            ))

            val process = withContext(Dispatchers.IO) {
                val commands = listOf(
                    arrayOf("su", "-c", "traceroute -m $MAX_HOPS -w 3 $target"),
                    arrayOf("traceroute", "-m", MAX_HOPS.toString(), "-w", "3", target),
                    arrayOf("busybox", "traceroute", "-m", MAX_HOPS.toString(), "-w", "3", target)
                )
                
                var proc: Process? = null
                for (cmd in commands) {
                    try {
                        proc = Runtime.getRuntime().exec(cmd)
                        val exitCode = proc.waitFor()
                        if (exitCode == 0 || proc.inputStream.available() > 0) {
                            break
                        }
                    } catch (e: Exception) {
                        proc?.destroy()
                        proc = null
                    }
                }
                proc ?: throw Exception("No traceroute command available")
            }

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var line: String?
            var hopCounter = 0

            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line!!.trim()
                if (trimmedLine.isEmpty() || trimmedLine.startsWith("traceroute:")) {
                    continue
                }

                val event = OutputParser.parseTracerouteLine(trimmedLine, target)
                if (event != null) {
                    when (event) {
                        is TracerouteEvent.HopDiscovered -> {
                            val hop = event.hop
                            hopCounter++
                            val hopNum = if (hop.hopNumber > 0) hop.hopNumber else hopCounter
                            val numberedHop = if (hop.hopNumber > 0) hop else hop.copy(hopNumber = hopNum)
                            hops.add(numberedHop)
                            send(event)

                            if (numberedHop.ipAddress == target) {
                                val result = TracerouteResult(
                                    target = target,
                                    hops = hops.toList(),
                                    reachedDestination = true
                                )
                                send(TracerouteEvent.Complete(result))
                                return@channelFlow
                            }
                        }
                        is TracerouteEvent.Complete -> send(event)
                        is TracerouteEvent.Timeout -> send(event)
                    }
                }
            }

            reader.close()
            process.waitFor()

            if (hops.isNotEmpty()) {
                val lastHop = hops.last()
                val reachedDestination = lastHop.ipAddress == target && !lastHop.isTimeout
                val result = TracerouteResult(
                    target = target,
                    hops = hops.toList(),
                    reachedDestination = reachedDestination
                )
                send(TracerouteEvent.Complete(result))
            } else {
                val result = TracerouteResult(
                    target = target,
                    hops = emptyList(),
                    reachedDestination = false
                )
                send(TracerouteEvent.Complete(result))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            
            hops.add(TracerouteHop(
                hopNumber = 1,
                ipAddress = null,
                hostname = "Traceroute not available on this device",
                rttMs = null,
                isTimeout = false
            ))
            send(TracerouteEvent.HopDiscovered(hops.last()))
            
            val result = TracerouteResult(
                target = target,
                hops = hops.toList(),
                reachedDestination = false
            )
            send(TracerouteEvent.Complete(result))
        }
    }
}
