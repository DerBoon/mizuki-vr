package com.r3ap3redit.anisurgex.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopResidentMemoryTest {
    @Test
    fun readsResidentNotVirtualOrPeakMemory() {
        val status = """
            Name: Mizuki
            VmPeak: 24000000 kB
            VmSize: 22000000 kB
            VmHWM: 1048576 kB
            VmRSS:  512000 kB
            RssAnon: 400000 kB
        """.trimIndent()
        assertEquals(512000L * 1024, DesktopResidentMemory.parseStatus(status))
    }

    @Test
    fun rejectsMissingMalformedAndOverflowingValues() {
        for (text in listOf(
            "VmSize: 10000 kB", "VmRSS: nope kB", "VmRSS: -1 kB", "VmRSS: 0 kB",
            "VmRSS: 42 MB", "VmRSS: 9223372036854775807 kB", "VmRSS:",
        )) {
            assertNull(DesktopResidentMemory.parseStatus(text), text)
        }
    }

    @Test
    fun samplesTheActualLinuxProcessWhenSupported() {
        if (!DesktopResidentMemory.supported) return
        assertTrue((DesktopResidentMemory.readBytes() ?: 0) > 0)
    }
}
