package com.r3ap3redit.anisurgex.data.services

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class OwnedProgressEntriesTest {
    private fun entry(owner: String?, time: Double, saved: Long = 1) = LocalProgressStore.Entry("anime", "ep-1", time, 1400.0, "auto", "sub", saved, owner)

    @Test
    fun ownerScopeSeparatesProgressAndPreservesUnownedLegacyRows() {
        val entries = OwnedProgressEntries(listOf(entry(null, 100.0), entry("parent", 200.0), entry("child", 30.0)))
        assertEquals(200.0, entries.get("ANIME", "ep-1", "parent")?.currentTime)
        assertEquals(30.0, entries.get("anime", "ep-1", "child")?.currentTime)
        assertNull(entries.get("anime", "ep-1", null))
        assertEquals(0, entries.pending(null).size)
        entries.clear("child")
        assertEquals(2, entries.snapshot().size)
        assertEquals(1, entries.pending("parent").size)
    }

    @Test
    fun oldUploadAcknowledgementCannotRemoveNewerProgress() {
        val entries = OwnedProgressEntries(emptyList())
        val old = entries.save(entry("parent", 20.0))!!
        entries.save(entry("parent", 30.0))
        assertFalse(entries.remove(old))
        assertEquals(30.0, entries.get("anime", "ep-1", "parent")?.currentTime)
    }
}
