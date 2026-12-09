package com.r3ap3redit.anisurgex.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.data.services.OptionalPreloadPolicy

/** Warms APNG frame bytes for chat avatars in parallel (history, live messages, profile). */
object ChatFramePrefetch {
    /** Keep headroom so Coil can load profile photos while frames prefetch. */
    private const val CONCURRENCY = 3
    private val inFlightLock = Any()
    private val inFlightUrls = mutableSetOf<String>()

    fun entriesFrom(messages: Collection<ChatMessage>): List<Pair<String, String?>> {
        val seen = LinkedHashSet<String>()
        val entries = mutableListOf<Pair<String, String?>>()
        for (msg in messages) {
            // cacheKey null: do not bind APNG bytes to userId (equip swaps must re-fetch by URL).
            addEntry(entries, seen, msg.avatarFrameUrl, cacheKey = null)
            addEntry(entries, seen, msg.avatarOuterUrl, cacheKey = null)
        }
        return entries
    }

    fun entriesFromProfile(
        frameUrl: String?,
        outerFrameUrl: String?,
        userId: String?,
    ): List<Pair<String, String?>> {
        val seen = LinkedHashSet<String>()
        val entries = mutableListOf<Pair<String, String?>>()
        addEntry(entries, seen, frameUrl, cacheKey = null)
        addEntry(entries, seen, outerFrameUrl, cacheKey = null)
        return entries
    }

    private fun addEntry(
        out: MutableList<Pair<String, String?>>,
        seen: LinkedHashSet<String>,
        raw: String?,
        cacheKey: String?,
    ) {
        val resolved = resolveProfileMediaUrl(raw) ?: return
        if (!seen.add(resolved)) return
        out.add(resolved to cacheKey)
    }

    suspend fun prefetch(messages: Collection<ChatMessage>) {
        if (OptionalPreloadPolicy.deferredForMemory) return
        prefetchEntries(entriesFrom(messages))
    }

    suspend fun prefetchEntries(entries: List<Pair<String, String?>>) {
        if (entries.isEmpty() || OptionalPreloadPolicy.deferredForMemory) return
        val pending = entries.filter { (url, _) ->
            synchronized(inFlightLock) { inFlightUrls.add(url) }
        }
        if (pending.isEmpty()) return
        try {
            withContext(Dispatchers.Default) {
                AnimatedFrameBytesCache.prefetchEntries(pending, concurrency = CONCURRENCY)
            }
        } finally {
            synchronized(inFlightLock) {
                pending.forEach { (url, _) -> inFlightUrls.remove(url) }
            }
        }
    }
}
