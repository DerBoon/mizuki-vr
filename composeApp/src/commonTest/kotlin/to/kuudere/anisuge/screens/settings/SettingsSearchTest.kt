package com.r3ap3redit.anisurgex.screens.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsSearchTest {
    @Test
    fun findsAliasesAcrossTitleAndKeywords() {
        assertEquals("backup", searchSettings("export library").first().id)
        assertEquals("player-enhancements", searchSettings("anime4k shader").first().id)
        assertTrue(searchSettings("dub").any { it.id == "audio-language" })
    }

    @Test
    fun requiresEverySearchTerm() {
        val results = searchSettings("download folder")
        assertTrue(results.any { it.id == "download-path" })
        assertTrue(results.none { it.id == "storage" })
    }

    @Test
    fun visibleExtensionsAndRepositoriesAreDiscoverableInSettingsSearch() {
        assertTrue(searchSettings("extensions").any { it.tab == SettingsTab.Extensions })
        assertTrue(searchSettings("repository providers").any { it.tab == SettingsTab.Extensions })
    }

    @Test
    fun blankSearchDoesNotReturnEverything() {
        assertTrue(searchSettings("   ").isEmpty())
    }
}
