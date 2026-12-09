package com.r3ap3redit.anisurgex.player

import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import java.lang.reflect.Proxy
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MpvPlayerLifecycleTest {
    @Test
    fun destroyWaitsForRenderAndDoesNotAcceptLateFrames() {
        val native = FakeMpv()
        val config = VideoPlayerConfig("memory-test.mp4", muted = true)
        val player = MpvPlayer(config, VideoPlayerState(config), lib = native.library)
        val workers = Executors.newSingleThreadExecutor()
        try {
            player.initAndPlay(config.url)
            native.blockRender = true
            val rendering = workers.submit<Boolean> { player.renderFrame(16, 16) {} }
            assertTrue(native.renderEntered.await(5, TimeUnit.SECONDS))
            player.destroy()
            player.destroy()
            assertFalse(native.renderFreed.await(100, TimeUnit.MILLISECONDS))
            native.releaseRender.countDown()
            assertTrue(rendering.get(5, TimeUnit.SECONDS))
            assertTrue(native.terminated.await(5, TimeUnit.SECONDS))
            assertEquals(1, native.freeCount.get())
            assertEquals(1, native.terminateCount.get())
            assertFalse(player.renderFrame(16, 16) { error("Disposed player published a frame") })
        } finally {
            native.releaseRender.countDown()
            player.destroy()
            workers.shutdownNow()
            native.terminated.await(5, TimeUnit.SECONDS)
            native.close()
        }
    }

    @Test
    fun unchangedPausedFramesAreSkippedButResizeRedraws() {
        val native = FakeMpv()
        val config = VideoPlayerConfig("memory-test.mp4", muted = true)
        val state = VideoPlayerState(config).apply { isPaused = true }
        val player = MpvPlayer(config, state, lib = native.library)
        try {
            player.initAndPlay(config.url)
            native.frameFlags = 0L
            assertTrue(player.renderFrame(16, 16) { assertEquals(16 * 16 * 4, it.size) })
            repeat(10) { assertFalse(player.renderFrame(16, 16) {}) }
            assertTrue(player.renderFrame(32, 16) { assertEquals(32 * 16 * 4, it.size) })
            assertEquals(2, native.renderCount.get())
        } finally {
            player.destroy()
            assertTrue(native.terminated.await(5, TimeUnit.SECONDS))
            native.close()
        }
    }

    @Test
    fun destroyDuringInitializationDoesNotResurrectPlayer() {
        val native = FakeMpv().apply { blockInitialize = true }
        val config = VideoPlayerConfig("memory-test.mp4", muted = true)
        val player = MpvPlayer(config, VideoPlayerState(config), lib = native.library)
        val workers = Executors.newSingleThreadExecutor()
        try {
            val initialization = workers.submit { player.initAndPlay(config.url) }
            assertTrue(native.initializeEntered.await(5, TimeUnit.SECONDS))
            player.destroy()
            native.releaseInitialize.countDown()
            initialization.get(5, TimeUnit.SECONDS)
            assertTrue(native.terminated.await(5, TimeUnit.SECONDS))
            player.initAndPlay(config.url)
            assertEquals(1, native.createCount.get())
            assertEquals(0, native.loadCount.get())
            assertFalse(player.renderFrame(16, 16) {})
        } finally {
            native.releaseInitialize.countDown()
            player.destroy()
            workers.shutdownNow()
            native.terminated.await(5, TimeUnit.SECONDS)
            native.close()
        }
    }

    private class FakeMpv : AutoCloseable {
        val createCount = AtomicInteger()
        val renderCount = AtomicInteger()
        val freeCount = AtomicInteger()
        val terminateCount = AtomicInteger()
        val loadCount = AtomicInteger()
        val renderEntered = CountDownLatch(1)
        val releaseRender = CountDownLatch(1)
        val renderFreed = CountDownLatch(1)
        val terminated = CountDownLatch(1)
        val initializeEntered = CountDownLatch(1)
        val releaseInitialize = CountDownLatch(1)
        @Volatile var blockRender = false
        @Volatile var blockInitialize = false
        @Volatile var frameFlags = 1L
        private val event = Memory(32).apply { clear() }

        val library = Proxy.newProxyInstance(
            LibMpv::class.java.classLoader,
            arrayOf(LibMpv::class.java),
        ) { _, method, args ->
            when (method.name) {
                "mpv_create" -> {
                    createCount.incrementAndGet()
                    Pointer(1)
                }
                "mpv_initialize" -> {
                    initializeEntered.countDown()
                    if (blockInitialize) check(releaseInitialize.await(5, TimeUnit.SECONDS))
                    0
                }
                "mpv_render_context_create" -> {
                    (args!![0] as PointerByReference).value = Pointer(2)
                    0
                }
                "mpv_render_context_update" -> frameFlags
                "mpv_render_context_render" -> {
                    renderCount.incrementAndGet()
                    renderEntered.countDown()
                    if (blockRender) check(releaseRender.await(5, TimeUnit.SECONDS))
                    0
                }
                "mpv_render_context_free" -> {
                    freeCount.incrementAndGet()
                    renderFreed.countDown()
                    null
                }
                "mpv_terminate_destroy" -> {
                    terminateCount.incrementAndGet()
                    terminated.countDown()
                    null
                }
                "mpv_command" -> {
                    if ((args!![1] as Array<*>).firstOrNull() == "loadfile") loadCount.incrementAndGet()
                    0
                }
                "mpv_wait_event" -> {
                    Thread.sleep(5)
                    event
                }
                "mpv_get_property_string" -> null
                "mpv_error_string" -> "test error"
                "mpv_free", "mpv_render_context_set_update_callback" -> null
                else -> 0
            }
        } as LibMpv

        override fun close() = event.close()
    }
}
