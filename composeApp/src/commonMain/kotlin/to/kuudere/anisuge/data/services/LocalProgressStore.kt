package com.r3ap3redit.anisurgex.data.services

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import com.r3ap3redit.anisurgex.utils.getCacheDirectory
import okio.buffer

/**
 * Persists watch progress locally for offline/downloaded episodes so progress is never lost
 * when the user is offline. On next online session, entries are synced to the BFF.
 *
 * In-memory first: saves during playback mutate the cache synchronously and a single
 * debounced flush writes the file on a background thread. The old implementation parsed
 * and rewrote the whole (pretty-printed) JSON file on the caller thread — the UI thread —
 * every 5 seconds of playback.
 */
object LocalProgressStore {
    private val persistenceFile = "${getCacheDirectory()}/local_progress.json"
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private const val FLUSH_DELAY_MS = 2_000L

    @Serializable
    data class Entry(
        val animeId: String,
        val episodeId: String,
        val currentTime: Double,
        val duration: Double,
        val server: String,
        val language: String,
        val savedAtMs: Long,
        /** Missing on older installations. Never adopt unowned progress into a signed-in profile. */
        val ownerKey: String? = null,
    )

    private val lock = Any()
    private val writeMutex = Mutex()
    private var cache: OwnedProgressEntries? = null
    private var flushScheduled = false

    const val ACCOUNT_OWNER_KEY = "account"
    fun currentOwnerKey(): String? = ACCOUNT_OWNER_KEY

    /** Save to the caller's captured owner, or the current known/unlocked profile. */
    fun save(
        animeId: String,
        episodeId: String,
        currentTime: Double,
        duration: Double,
        server: String,
        language: String,
        ownerKey: String? = currentOwnerKey(),
    ): Entry? {
        if (ownerKey.isNullOrBlank()) return null
        synchronized(lock) {
            val entries = loadLocked()
            val previous = entries.get(animeId, episodeId, ownerKey)
            val saved = entries.save(
                Entry(
                    animeId = animeId,
                    episodeId = episodeId,
                    currentTime = currentTime,
                    duration = duration,
                    server = server,
                    language = language,
                    savedAtMs = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                    ownerKey = ownerKey,
                )
            )
            if (saved != previous) scheduleFlushLocked()
            return saved
        }
    }

    fun get(animeId: String, episodeId: String, ownerKey: String? = currentOwnerKey()): Entry? =
        synchronized(lock) { loadLocked().get(animeId, episodeId, ownerKey) }

    fun getForAnime(animeId: String, ownerKey: String? = currentOwnerKey()): Map<Int, Entry> =
        synchronized(lock) { loadLocked().forAnime(animeId, ownerKey) }

    /** Supply the uploaded version so a completion cannot remove newer playback progress. */
    fun remove(
        animeId: String,
        episodeId: String,
        savedAtMs: Long? = null,
        ownerKey: String? = currentOwnerKey(),
    ) {
        synchronized(lock) {
            if (loadLocked().remove(animeId, episodeId, savedAtMs, ownerKey)) scheduleFlushLocked()
        }
    }

    /** Preferred after syncing a captured entry; checks both its owner and complete saved version. */
    fun remove(entry: Entry) {
        synchronized(lock) {
            if (loadLocked().remove(entry)) scheduleFlushLocked()
        }
    }

    fun allPending(ownerKey: String? = currentOwnerKey()): List<Entry> =
        synchronized(lock) { loadLocked().pending(ownerKey) }

    /** Clears only this owner, preserving all other profiles and unowned legacy data. */
    fun clear(ownerKey: String? = currentOwnerKey()) {
        synchronized(lock) {
            if (loadLocked().clear(ownerKey)) scheduleFlushLocked()
        }
    }

    // ---- internal ----

    /** Must hold [lock]. Lazy-loads the file once; afterwards everything is memory-only. */
    private fun loadLocked(): OwnedProgressEntries {
        cache?.let { return it }
        val loaded = try {
            if (!KmpFileSystem.exists(persistenceFile)) {
                emptyList()
            } else {
                val content = KmpFileSystem.source(persistenceFile).buffer().use { it.readUtf8() }
                json.decodeFromString<List<Entry>>(content)
            }
        } catch (e: Exception) {
            println("[LocalProgressStore] load error: ${e.message}")
            emptyList()
        }
        return OwnedProgressEntries(loaded).also { cache = it }
    }

    /** Must hold [lock]. Coalesces rapid saves into one background file write. */
    private fun scheduleFlushLocked() {
        if (flushScheduled) return
        flushScheduled = true
        scope.launch {
            delay(FLUSH_DELAY_MS)
            // Serialize snapshot+write, so a slower old flush never overwrites a newer save.
            writeMutex.withLock {
                val snapshot = synchronized(lock) {
                    flushScheduled = false
                    loadLocked().snapshot()
                }
                writeAll(snapshot)
            }
        }
    }

    private fun writeAll(entries: List<Entry>) {
        try {
            KmpFileSystem.write(persistenceFile, json.encodeToString(entries).encodeToByteArray())
        } catch (e: Exception) {
            println("[LocalProgressStore] write error: ${e.message}")
        }
    }
}

/** Pure storage policy, separate from disk/context for isolation and migration tests. */
internal class OwnedProgressEntries(initial: List<LocalProgressStore.Entry> = emptyList()) {
    private data class Key(val owner: String?, val anime: String, val episode: String)
    private fun key(animeId: String, episodeId: String, ownerKey: String?) =
        Key(ownerKey, animeId.lowercase(), episodeId.lowercase())

    private val entries = initial.associateByTo(linkedMapOf()) {
        key(it.animeId, it.episodeId, it.ownerKey)
    }

    fun snapshot(): List<LocalProgressStore.Entry> = entries.values.toList()

    fun get(animeId: String, episodeId: String, ownerKey: String?): LocalProgressStore.Entry? =
        ownerKey?.takeIf { it.isNotBlank() }?.let { entries[key(animeId, episodeId, it)] }

    fun pending(ownerKey: String?): List<LocalProgressStore.Entry> =
        if (ownerKey.isNullOrBlank()) emptyList() else entries.values.filter { it.ownerKey == ownerKey }

    fun forAnime(animeId: String, ownerKey: String?): Map<Int, LocalProgressStore.Entry> =
        pending(ownerKey).filter { it.animeId.equals(animeId, ignoreCase = true) }
            .mapNotNull { entry ->
                entry.episodeId.lowercase().removePrefix("ep-").toIntOrNull()?.let { it to entry }
            }.toMap()

    fun save(entry: LocalProgressStore.Entry): LocalProgressStore.Entry? {
        if (entry.ownerKey.isNullOrBlank() || !entry.currentTime.isFinite() || !entry.duration.isFinite()) return null
        val k = key(entry.animeId, entry.episodeId, entry.ownerKey)
        val previous = entries[k]
        // Never reduce a profile's furthest progress or known duration.
        if (previous != null && previous.currentTime >= entry.currentTime && previous.duration >= entry.duration) {
            return previous
        }
        val saved = entry.copy(
            currentTime = maxOf(previous?.currentTime ?: 0.0, entry.currentTime),
            duration = maxOf(previous?.duration ?: 0.0, entry.duration),
            savedAtMs = maxOf(entry.savedAtMs, (previous?.savedAtMs ?: 0L) + 1L),
        )
        entries[k] = saved
        return saved
    }

    fun remove(animeId: String, episodeId: String, savedAtMs: Long?, ownerKey: String?): Boolean {
        val entry = get(animeId, episodeId, ownerKey) ?: return false
        if (savedAtMs != null && entry.savedAtMs != savedAtMs) return false
        return entries.remove(key(animeId, episodeId, ownerKey)) != null
    }

    fun remove(entry: LocalProgressStore.Entry): Boolean {
        if (get(entry.animeId, entry.episodeId, entry.ownerKey) != entry) return false
        return remove(entry.animeId, entry.episodeId, entry.savedAtMs, entry.ownerKey)
    }

    fun clear(ownerKey: String?): Boolean {
        if (ownerKey.isNullOrBlank()) return false
        val keys = entries.keys.filter { it.owner == ownerKey }
        keys.forEach(entries::remove)
        return keys.isNotEmpty()
    }
}
