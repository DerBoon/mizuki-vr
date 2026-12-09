package com.r3ap3redit.anisurgex.data.models

import kotlin.test.Test
import kotlin.test.assertEquals

class EpisodeItemTitleTest {
    @Test
    fun skipsBlankProviderTitlesAndUsesNextAvailableValue() {
        val episode = EpisodeItem(
            number = 12,
            title = "   ",
            titles = listOf("", "A Proper Episode Name"),
            titleJapanese = "日本語タイトル",
        )

        assertEquals("A Proper Episode Name", episode.resolvedTitle())
    }

    @Test
    fun supportsBothRomajiPayloadSpellings() {
        assertEquals(
            "Correct Romaji",
            EpisodeItem(number = 3, titleRomaji = "Correct Romaji").resolvedTitle(),
        )
        assertEquals(
            "Legacy Romanji",
            EpisodeItem(number = 4, titleRomanji = "Legacy Romanji").resolvedTitle(),
        )
    }

    @Test
    fun fallsBackToEpisodeNumberWhenEveryTitleIsMissing() {
        assertEquals("Episode 7", EpisodeItem(number = 7, title = "null").resolvedTitle())
    }
}
