package com.r3ap3redit.anisurgex.player

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Demand-driven, five-segment look-ahead shared by the Android and desktop proxies. */
internal class HlsSegmentBuffer {
    data class Segment(val bytes: ByteArray, val contentType: String)

    private data class Track(
        val session: String,
        val playlist: String,
        val urls: List<String>,
        val encrypted: Boolean,
    )

    private class Entry(val track: Track, val result: Deferred<Segment?>) {
        var readers = 0
        var bytes = 0
    }

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val permits = Semaphore(5)
    private val tracks = mutableListOf<Track>()
    private val entries = linkedMapOf<Pair<String, String>, Entry>()

    fun register(session: String, playlist: String, urls: List<String>, encrypted: Boolean) {
        if (urls.isEmpty()) return
        synchronized(lock) {
            // Replace the list on playlist refresh without starting downloads for unselected qualities.
            tracks.removeAll { it.session == session && it.playlist == playlist }
            tracks.add(Track(session, playlist, urls, encrypted))
        }
    }

    /** Start the first five segments as soon as this media playlist is chosen. */
    fun prime(session: String, playlist: String, fetch: suspend (url: String, encrypted: Boolean) -> Segment?) {
        val first = synchronized(lock) {
            tracks.lastOrNull { it.session == session && it.playlist == playlist }?.urls?.firstOrNull()
        } ?: return
        scope.launch { read(session, first, fetch) }
    }

    fun release(session: String) = synchronized(lock) {
        tracks.removeAll { it.session == session }
        entries.keys.filter { it.first == session }.forEach { key ->
            entries.remove(key)?.result?.cancel()
        }
    }

    suspend fun read(
        session: String,
        url: String,
        fetch: suspend (url: String, encrypted: Boolean) -> Segment?,
    ): Segment? {
        val key = session to url
        val entry = synchronized(lock) {
            val track = tracks.lastOrNull { it.session == session && url in it.urls } ?: return null
            val index = track.urls.indexOf(url)
            val window = track.urls.drop(index).take(5).toSet()
            // A seek drops speculative work at the old position; audio has its own window.
            entries.keys.filter { candidate ->
                val value = entries.getValue(candidate)
                value.track.session == session && value.track.playlist == track.playlist &&
                    candidate.second !in window && value.readers == 0
            }.forEach { candidate -> entries.remove(candidate)?.result?.cancel() }

            fun schedule(target: String): Entry {
                val targetKey = session to target
                return entries.getOrPut(targetKey) {
                    lateinit var pending: Entry
                    val result = scope.async(start = CoroutineStart.LAZY) {
                        val segment = try {
                            permits.withPermit { fetch(target, track.encrypted) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            // A speculative failure is retried by the normal proxy request.
                            null
                        }
                        synchronized(lock) {
                            pending.bytes = segment?.bytes?.size ?: 0
                            trim(targetKey)
                        }
                        segment
                    }
                    pending = Entry(track, result)
                    pending
                }
            }

            val demand = schedule(url)
            demand.readers++
            demand.result.start()
            window.filter { it != url }.forEach { schedule(it).result.start() }
            trim(key)
            demand
        }
        return try {
            entry.result.await().also { segment ->
                synchronized(lock) {
                    entry.bytes = segment?.bytes?.size ?: 0
                    if (segment == null && entries[key] === entry) entries.remove(key)
                    trim(key)
                }
            }
        } catch (_: CancellationException) {
            null
        } finally {
            synchronized(lock) { entry.readers-- }
        }
    }

    /** Bound retained segments as well as concurrent network requests on low-memory phones. */
    private fun trim(protectedKey: Pair<String, String>) {
        while (entries.size > 8 || entries.values.sumOf { it.bytes.toLong() } > 24L * 1024 * 1024) {
            val oldest = entries.entries.firstOrNull { it.key != protectedKey && it.value.readers == 0 }
                ?: break
            entries.remove(oldest.key)?.result?.cancel()
        }
    }
}
