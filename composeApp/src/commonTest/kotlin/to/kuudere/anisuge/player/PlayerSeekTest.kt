package com.r3ap3redit.anisurgex.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerSeekTest {
    @Test
    fun manualSkipAdvancesEightyFiveSecondsWithoutIntroTags() {
        assertEquals(205.0, manualSkipPosition(position = 120.0, duration = 1440.0))
    }

    @Test
    fun manualSkipStopsBeforeEpisodeEnd() {
        assertEquals(299.0, manualSkipPosition(position = 280.0, duration = 300.0))
    }

    @Test
    fun manualSkipWorksBeforeDurationIsKnown() {
        assertEquals(85.0, manualSkipPosition(position = 0.0, duration = 0.0))
    }
}
