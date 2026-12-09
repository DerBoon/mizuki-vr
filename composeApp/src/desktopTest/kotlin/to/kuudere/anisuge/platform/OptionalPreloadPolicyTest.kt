package com.r3ap3redit.anisurgex.platform

import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.data.services.OptionalPreloadPolicy
import com.r3ap3redit.anisurgex.ui.ChatFramePrefetch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OptionalPreloadPolicyTest {
    @Test
    fun pressureSkipsSpeculativeBatchesBeforeReadingDiskOrStartingRequests() = runBlocking {
        val unreadEntries = object : AbstractList<Pair<String, String?>>() {
            override val size: Int get() = error("Deferred prefetch examined its batch")
            override fun get(index: Int): Pair<String, String?> = error("Deferred prefetch read an entry")
        }
        val unreadUrls = object : AbstractList<String>() {
            override val size: Int get() = error("Deferred prefetch examined its batch")
            override fun get(index: Int): String = error("Deferred prefetch read a URL")
        }
        try {
            OptionalPreloadPolicy.setMemoryPressure(true)
            assertTrue(OptionalPreloadPolicy.deferredForMemory)
            AnimatedFrameBytesCache.prefetch(unreadUrls)
            AnimatedFrameBytesCache.prefetchEntries(unreadEntries)
            AnimatedFrameBytesCache.warmDiskOnly(unreadEntries)
        } finally {
            OptionalPreloadPolicy.setMemoryPressure(false)
        }
        assertFalse(OptionalPreloadPolicy.deferredForMemory)
        AnimatedFrameBytesCache.prefetchEntries(emptyList())
        ChatFramePrefetch.prefetchEntries(emptyList())
    }
}
