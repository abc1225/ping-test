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

class TracerouteExecutor {

    private companion object {
        const val TIMEOUT_SECONDS = 3
    }

    fun executeTraceroute(
        target: String
    ): Flow<TracerouteEvent> = channelFlow {
        val hops = mutableListOf<TracerouteHop>()

        try {
            val nativeTraceroute = TracerouteNative.create()
            val results = withContext(Dispatchers.IO) {
                nativeTraceroute.performTraceroute(target, MAX_HOPS, TIMEOUT_SECONDS)
            }

            if (results.isEmpty()) {
                hops.add(TracerouteHop(
                    hopNumber = 1,
                    ipAddress = null,
                    hostname = null,
                    rttMs = null,
                    isTimeout = true
                ))
                send(TracerouteEvent.HopDiscovered(hops.last()))
            } else {
                for (hopData in results) {
                    val hop = if (hopData.isTimeout) {
                        TracerouteHop(
                            hopNumber = hopData.hopNumber,
                            ipAddress = null,
                            hostname = null,
                            rttMs = null,
                            isTimeout = true
                        )
                    } else {
                        TracerouteHop(
                            hopNumber = hopData.hopNumber,
                            ipAddress = hopData.ipAddress,
                            hostname = hopData.hostname,
                            rttMs = hopData.rttMs,
                            isTimeout = false
                        )
                    }
                    hops.add(hop)
                    send(TracerouteEvent.HopDiscovered(hop))

                    if (!hop.isTimeout && hop.ipAddress == target) {
                        val result = TracerouteResult(
                            target = target,
                            hops = hops.toList(),
                            reachedDestination = true
                        )
                        send(TracerouteEvent.Complete(result))
                        return@channelFlow
                    }
                }
            }

            val lastHop = hops.lastOrNull()
            val reachedDestination = lastHop?.ipAddress == target && !lastHop.isTimeout
            
            val result = TracerouteResult(
                target = target,
                hops = hops.toList(),
                reachedDestination = reachedDestination
            )
            send(TracerouteEvent.Complete(result))

        } catch (e: Exception) {
            e.printStackTrace()
            hops.add(TracerouteHop(
                hopNumber = 1,
                ipAddress = null,
                hostname = null,
                rttMs = null,
                isTimeout = true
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
