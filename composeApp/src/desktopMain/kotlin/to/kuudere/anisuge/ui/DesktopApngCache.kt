package com.r3ap3redit.anisurgex.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Canvas
import java.security.MessageDigest

/**
 * One shared budget includes pinned frames AND in-flight reservations. Decode is serialized
 * off the UI thread, so at most one capped source bitmap + small composition canvas is live.
 * Entries are shared while mounted, and closed promptly when their last lease is released.
 */
internal class DesktopApngCache(
    private val maxBytes: Long = DesktopApngLimits.MAX_DECODED_BYTES,
    private val animationBytes: Long = DesktopApngLimits.MAX_ANIMATION_BYTES,
    private val decoder: (DesktopApngPlan, () -> Unit) -> DesktopApngFrames = DesktopApngDecoder::decode,
) {
    internal data class Key(val content: String, val size: DesktopApngSize, val animated: Boolean)
    internal class Entry(val key: Key, val frames: DesktopApngFrames, var references: Int = 1)
    private val decodeMutex = Mutex()
    private val lock = Any()
    private val entries = mutableMapOf<Key, Entry>()
    private var allocated = 0L
    private var reserved = 0L
    val residentBytes: Long get() = synchronized(lock) { allocated + reserved }

    suspend fun acquire(bytes: ByteArray, width: Int, height: Int, animate: Boolean): Lease? {
        var acquired: Lease? = null
        try {
            // Assign before dispatching back: prompt coroutine cancellation must not leak a lease.
            withContext(Dispatchers.Default) {
                decodeMutex.withLock {
                    currentCoroutineContext().ensureActive()
                    acquired = acquireLocked(bytes, width, height, animate)
                }
            }
            return acquired
        } catch (failure: Throwable) {
            acquired?.close()
            throw failure
        }
    }

    private suspend fun acquireLocked(bytes: ByteArray, width: Int, height: Int, animate: Boolean): Lease? {
        if (width <= 0 || height <= 0 || bytes.size > DesktopApngLimits.MAX_ENCODED_BYTES) return null
        val plan = try {
            DesktopApngDecoder.plan(bytes, width, height, animate, animationBytes)
        } catch (_: IllegalArgumentException) {
            return null
        }
        // ByteArray.hashCode is object identity. Equal downloads/copies must share native frames.
        val content = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        var selected = plan
        var key = Key(content, selected.size, selected.animated)
        val existing = synchronized(lock) {
            fun cached(): Lease? = entries[key]?.let { it.references++; Lease(it) }
            cached()?.let { return@synchronized it }
            // Reserve half the pool for inexpensive static frames when many different previews play.
            if (selected.animated && allocated + selected.decodedBytes > maxBytes / 2) {
                selected = selected.firstFrame()
                key = Key(content, selected.size, false)
                cached()?.let { return@synchronized it }
            }
            if (allocated + selected.decodedBytes > maxBytes) return null
            reserved = selected.decodedBytes
            null
        }
        if (existing != null) return existing
        var decoded: DesktopApngFrames? = null
        try {
            val context = currentCoroutineContext()
            decoded = decoder(selected) { context.ensureActive() }
            context.ensureActive()
            check(decoded.decodedBytes <= reserved)
            return synchronized(lock) {
                val entry = Entry(key, decoded)
                entries[key] = entry
                allocated += decoded.decodedBytes
                reserved = 0
                decoded = null // Cache owns the images from here.
                Lease(entry)
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: IllegalArgumentException) {
            return null
        } catch (_: IllegalStateException) {
            return null
        } finally {
            decoded?.close()
            synchronized(lock) { reserved = 0 }
        }
    }

    internal inner class Lease internal constructor(private val entry: Entry) : AutoCloseable {
        private var released = false
        val frameCount: Int get() = entry.frames.frameCount
        val size: DesktopApngSize get() = entry.frames.size
        fun frameIndexAt(elapsedNanos: Long): Int = entry.frames.frameIndexAt(elapsedNanos)

        /**
         * Never expose an Image/Bitmap to a remembered painter. Drawing and releasing use the same
         * monitor. After drawImageRect returns, Skia pictures/GPU commands retain their OWN native
         * reference; closing our Image wrapper cannot invalidate a recorded Compose render.
         */
        fun draw(canvas: Canvas, width: Float, height: Float, frame: Int): Boolean = synchronized(lock) {
            !released && entry.frames.draw(canvas, width, height, frame)
        }

        override fun close() = synchronized(lock) {
            if (!released) {
                released = true
                if (--entry.references == 0) {
                    entries.remove(entry.key)
                    entry.frames.close()
                    allocated -= entry.frames.decodedBytes
                }
            }
        }
    }
}

internal val desktopApngCache = DesktopApngCache()
