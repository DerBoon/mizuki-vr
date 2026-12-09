package com.r3ap3redit.anisurgex.platform

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopMemoryPressurePolicyTest {
    private val high = 1024L * 1024 * 1024 + 1
    private val low = 700L * 1024 * 1024

    @Test
    fun shortSpikeDoesNotDeferOrTrim() {
        val policy = DesktopMemoryPressurePolicy()
        assertFalse(policy.sample(high, 0).deferPreloads)
        assertFalse(policy.sample(high + 1, 25_000).trimCaches)
        assertFalse(policy.sample(low, 29_000).deferPreloads)
        assertFalse(policy.sample(high, 30_000).trimCaches)
        assertFalse(policy.sample(high, 59_000).trimCaches)
        assertTrue(policy.sample(high, 60_000).trimCaches)
    }

    @Test
    fun sustainedPressureTriggersOnceThenHonorsCooldown() {
        val policy = DesktopMemoryPressurePolicy()
        policy.sample(high, 0)
        val start = policy.sample(high, 30_000)
        assertTrue(start.deferPreloads)
        assertTrue(start.trimCaches)
        assertTrue(start.pressureChanged)
        for (time in 35_000L..145_000L step 5_000L) {
            val next = policy.sample(high, time)
            assertTrue(next.deferPreloads)
            assertFalse(next.trimCaches)
            assertFalse(next.pressureChanged)
        }
        assertTrue(policy.sample(high, 150_000).trimCaches)
        assertFalse(policy.sample(high, 155_000).trimCaches)
    }

    @Test
    fun recoveryRequiresSustainedLowerThreshold() {
        val policy = DesktopMemoryPressurePolicy()
        policy.sample(high, 0)
        policy.sample(high, 30_000)
        val middle = policy.sample(900L * 1024 * 1024, 150_000)
        assertTrue(middle.deferPreloads)
        assertFalse(middle.trimCaches)
        assertTrue(policy.sample(low, 155_000).deferPreloads)
        assertTrue(policy.sample(800L * 1024 * 1024, 180_000).deferPreloads)
        assertTrue(policy.sample(low, 185_000).deferPreloads)
        assertTrue(policy.sample(low, 210_000).deferPreloads)
        val recovered = policy.sample(low, 215_000)
        assertFalse(recovered.deferPreloads)
        assertFalse(recovered.trimCaches)
        assertTrue(recovered.pressureChanged)
        assertFalse(policy.sample(low, 220_000).pressureChanged)
    }

    @Test
    fun retriggerAfterRecoveryCannotBypassCooldown() {
        val policy = DesktopMemoryPressurePolicy()
        policy.sample(high, 0)
        policy.sample(high, 30_000)
        policy.sample(low, 35_000)
        assertFalse(policy.sample(low, 65_000).deferPreloads)
        policy.sample(high, 70_000)
        val reentered = policy.sample(high, 100_000)
        assertTrue(reentered.deferPreloads)
        assertTrue(reentered.pressureChanged)
        assertFalse(reentered.trimCaches)
        assertFalse(policy.sample(high, 149_000).trimCaches)
        assertTrue(policy.sample(high, 150_000).trimCaches)
    }

    @Test
    fun newSpikeAfterCooldownStillNeedsSustainedHighMemory() {
        val policy = DesktopMemoryPressurePolicy()
        policy.sample(high, 0)
        assertTrue(policy.sample(high, 30_000).trimCaches)
        assertTrue(policy.sample(900L * 1024 * 1024, 150_000).deferPreloads)
        assertFalse(policy.sample(high, 155_000).trimCaches)
        assertFalse(policy.sample(high, 180_000).trimCaches)
        assertTrue(policy.sample(high, 185_000).trimCaches)
    }

    @Test
    fun exactThresholdsDoNotEnterOrRecoverPressure() {
        val policy = DesktopMemoryPressurePolicy()
        val threshold = 1024L * 1024 * 1024
        val recovery = 768L * 1024 * 1024
        policy.sample(threshold, 0)
        assertFalse(policy.sample(threshold, 30_000).deferPreloads)
        policy.sample(high, 35_000)
        assertTrue(policy.sample(high, 65_000).trimCaches)
        policy.sample(recovery, 70_000)
        assertTrue(policy.sample(recovery, 100_000).deferPreloads)
        policy.sample(recovery - 1, 105_000)
        assertFalse(policy.sample(recovery - 1, 135_000).deferPreloads)
    }

    @Test
    fun unavailableSamplesDoNotTriggerOrFalselyRecover() {
        val policy = DesktopMemoryPressurePolicy()
        policy.sample(high, 0)
        assertFalse(policy.sample(null, 25_000).trimCaches)
        assertFalse(policy.sample(high, 30_000).trimCaches)
        assertTrue(policy.sample(high, 60_000).trimCaches)
        policy.sample(low, 65_000)
        assertTrue(policy.sample(null, 90_000).deferPreloads)
        assertTrue(policy.sample(low, 95_000).deferPreloads)
        assertTrue(policy.sample(low, 120_000).deferPreloads)
        assertFalse(policy.sample(low, 125_000).deferPreloads)
        assertFalse(policy.sample(-1, 140_000).deferPreloads)
        assertFalse(policy.sample(0, 150_000).trimCaches)
    }
}
