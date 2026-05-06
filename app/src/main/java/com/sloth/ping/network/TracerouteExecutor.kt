package com.sloth.ping.network

import com.sloth.ping.data.model.TracerouteEvent
import com.sloth.ping.data.model.TracerouteResult
import com.wandroid.traceroute.SimpleTraceRouteCallback
import com.wandroid.traceroute.TraceRoute
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TracerouteExecutor {

    private var isCancelled = false

    fun executeTraceroute(target: String): Flow<TracerouteEvent> = callbackFlow {
        val hops = mutableListOf<com.sloth.ping.data.model.TracerouteHop>()
        isCancelled = false
        
        var currentHopNumber: Int? = null
        var currentHopInfo: String? = null

        fun processCurrentHop() {
            if (currentHopNumber != null && currentHopInfo != null) {
                val fullLine = "$currentHopNumber ${currentHopInfo!!.trim()}"
                val event = OutputParser.parseTracerouteLine(fullLine, target)
                if (event is TracerouteEvent.HopDiscovered) {
                    hops.add(event.hop)
                    trySend(event)
                }
                currentHopNumber = null
                currentHopInfo = null
            }
        }

        val callback = SimpleTraceRouteCallback()
        
        callback.update { text ->
            if (isCancelled) return@update
            
            val trimmed = text.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("traceroute to")) {
                return@update
            }
            
            if (trimmed.matches(Regex("^\\d+$"))) {
                processCurrentHop()
                currentHopNumber = trimmed.toInt()
                return@update
            }
            
            if (currentHopNumber != null) {
                currentHopInfo = if (currentHopInfo == null) trimmed else "${currentHopInfo} $trimmed"
            }
        }

        callback.success {
            if (isCancelled) {
                close()
                return@success
            }
            processCurrentHop()
            val actuallyReached = hops.isNotEmpty() && !hops.last().isTimeout
            trySend(TracerouteEvent.Complete(TracerouteResult(target, hops.toList(), actuallyReached)))
            close()
        }

        callback.failed { _, _ ->
            if (isCancelled) {
                close()
                return@failed
            }
            processCurrentHop()
            trySend(TracerouteEvent.Complete(TracerouteResult(target, hops.toList(), false)))
            close()
        }

        TraceRoute.setCallback(callback)
        TraceRoute.traceRoute(target, async = true)

        awaitClose {
            isCancelled = true
            TraceRoute.cancel()
        }
    }

    fun cancel() {
        isCancelled = true
        TraceRoute.cancel()
    }
}
