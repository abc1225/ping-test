package com.sloth.ping.network

import android.util.Log

class TracerouteNative {

    data class HopData(
        val hopNumber: Int,
        val ipAddress: String?,
        val hostname: String?,
        val rttMs: Double,
        val isTimeout: Boolean
    )

    external fun performTraceroute(target: String, maxHops: Int, timeout: Int): List<HopData>

    companion object {
        init {
            try {
                System.loadLibrary("traceroute_native")
                Log.i("TracerouteNative", "Native library loaded successfully")
            } catch (e: Exception) {
                Log.e("TracerouteNative", "Failed to load native library", e)
            }
        }

        fun create(): TracerouteNative {
            return TracerouteNative()
        }
    }
}
