package com.sloth.ping.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TracerouteTestFragmentTest {

    @Test
    fun tracerouteFragment_isNotNull() {
        val fragment = com.sloth.ping.ui.traceroute.TracerouteTestFragment()
        assertNotNull(fragment)
    }
}
