package com.r3ap3redit.anisurgex.screens.watch

import kotlin.test.Test
import kotlin.test.assertEquals

class WatchPlaybackGuardsTest {
    @Test
    fun effectiveDurationUsesPeakDurationWhenCurrentDurationIsMissing() {
        assertEquals(
            142.0,
            effectivePlaybackDuration(durationSec = 0.0, peakDurationSec = 142.0),
        )
    }
}
