package com.r3ap3redit.anisurgex.platform

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopMemoryGuardTest {
    @Test
    fun trimsOnlyOnPressureAndLeavesOptionalWorkEnabledAfterRecovery() {
        var now = 0L
        var resident = 1024L * 1024 * 1024 + 1
        var deferred = false
        var imageTrims = 0
        var frameTrims = 0
        val messages = mutableListOf<String>()
        val guard = DesktopMemoryGuard(
            trimImageCache = { imageTrims++ },
            trimFrameCache = { frameTrims++ },
            readResidentBytes = { resident },
            nowMillis = { now },
            setPreloadPressure = { deferred = it },
            log = messages::add,
        )
        guard.checkMemory()
        assertFalse(deferred)
        now = 30_000
        guard.checkMemory()
        assertTrue(deferred)
        assertEquals(1, imageTrims)
        assertEquals(1, frameTrims)
        now = 35_000
        guard.checkMemory()
        assertEquals(1, imageTrims)
        resident = 700L * 1024 * 1024
        now = 40_000
        guard.checkMemory()
        now = 70_000
        guard.checkMemory()
        assertFalse(deferred)
        assertEquals(2, messages.size)
        assertTrue(messages.first().contains("RSS=1024MiB"))
        assertTrue(messages.last().contains("recovered"))
    }

    @Test
    fun cacheFailureDoesNotSkipOtherCacheOrCauseRetryLoop() {
        var now = 0L
        var frameTrims = 0
        var imageAttempts = 0
        val guard = DesktopMemoryGuard(
            trimImageCache = { imageAttempts++; error("unavailable") },
            trimFrameCache = { frameTrims++ },
            readResidentBytes = { 2L * 1024 * 1024 * 1024 },
            nowMillis = { now },
            setPreloadPressure = {},
            log = {},
        )
        guard.checkMemory()
        now = 30_000
        guard.checkMemory()
        assertEquals(1, imageAttempts)
        assertEquals(1, frameTrims)
        now = 35_000
        guard.checkMemory()
        assertEquals(1, imageAttempts)
    }

    @Test
    fun missingProcessMemoryDoesNotTrim() {
        var trims = 0
        val guard = DesktopMemoryGuard(
            trimImageCache = { trims++ },
            trimFrameCache = { trims++ },
            readResidentBytes = { throw IllegalStateException("proc unavailable") },
            setPreloadPressure = { assertFalse(it) },
            log = {},
        )
        repeat(10) { guard.checkMemory() }
        assertEquals(0, trims)
    }

    @Test
    fun cancellationRestoresPreloadPolicy() = runBlocking {
        val policy = DesktopMemoryPressurePolicy()
        val high = 2L * 1024 * 1024 * 1024
        policy.sample(high, 0)
        val pressureEntered = CompletableDeferred<Unit>()
        val pressureLeft = CompletableDeferred<Unit>()
        val guard = DesktopMemoryGuard(
            trimImageCache = {},
            trimFrameCache = {},
            readResidentBytes = { high },
            nowMillis = { 30_000 },
            setPreloadPressure = { if (it) pressureEntered.complete(Unit) else pressureLeft.complete(Unit) },
            policy = policy,
            log = {},
        )
        val job = launch { guard.run() }
        try {
            withTimeout(5_000) { pressureEntered.await() }
        } finally {
            job.cancelAndJoin()
        }
        assertTrue(pressureLeft.isCompleted)
    }
}
