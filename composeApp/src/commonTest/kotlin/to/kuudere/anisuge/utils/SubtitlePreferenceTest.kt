package com.r3ap3redit.anisurgex.utils

import com.r3ap3redit.anisurgex.data.models.StreamInfo
import com.r3ap3redit.anisurgex.data.models.SubtitleData
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings
import com.r3ap3redit.anisurgex.player.mpvProperties
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val testJson = Json { ignoreUnknownKeys = true }

class SubtitlePreferenceTest {
    private val english = SubtitleData(lang = "eng", title = "CC", url = "https://cdn/english.srt")
    private val arabic = SubtitleData(lang = "ara", title = "Track 6 (ARA)", url = "https://cdn/arabic.ass", is_default = true)

    @Test
    fun englishBeatsProviderDefaultInAnotherLanguage() {
        assertEquals(english.url, BatchSubtitleExtract.defaultUrl(listOf(arabic, english)))
    }

    @Test
    fun savedLanguageWinsAndUnavailableLanguageFallsBackToEnglish() {
        assertEquals(arabic.url, BatchSubtitleExtract.defaultUrl(listOf(english, arabic), "ar"))
        assertEquals(english.url, BatchSubtitleExtract.defaultUrl(listOf(arabic, english), "jpn"))
        assertEquals(arabic.url, BatchSubtitleExtract.defaultUrl(listOf(arabic), "jpn"))
        assertNull(BatchSubtitleExtract.defaultUrl(emptyList()))
    }

    @Test
    fun fullDialoguePreferredToForcedOrSignsWithinLanguage() {
        val forced = english.copy(title = "Forced", url = "https://cdn/forced.ass", is_default = true)
        val signs = english.copy(title = "Signs & Songs", url = "https://cdn/signs.ass")
        assertEquals(english.url, BatchSubtitleExtract.defaultUrl(listOf(forced, signs, english)))
    }

    @Test
    fun scraperMetadataSurvivesExtractionForOpaqueTrackLabels() {
        val stream = testJson.decodeFromString<StreamInfo>("""
            {"url":"https://cdn/master.m3u8","subtitles":[
              {"label":"Track 6 (ARA)","lang":"ara","default":true,"url":"https://cdn/ar.ass"},
              {"label":"CC","lang":"eng","default":false,"url":"https://cdn/en.srt"}
            ]}
        """.trimIndent())
        val subs = BatchSubtitleExtract.fromStream(stream)
        assertEquals("ara", subs[0].lang)
        assertEquals(true, subs[0].is_default)
        assertEquals("https://cdn/en.srt", BatchSubtitleExtract.defaultUrl(subs))
    }

    @Test
    fun preferenceSurvivesSerializationAndOldSettingsDefaultToEnglish() {
        val json = Json { encodeDefaults = true }
        val selected = PlayerUtilitySettings(preferredSubtitleLanguage = "ara")
        val restored = json.decodeFromString<PlayerUtilitySettings>(json.encodeToString(PlayerUtilitySettings.serializer(), selected))
        assertEquals("ara", restored.preferredSubtitleLanguage)
        assertEquals("ara,eng", restored.mpvProperties(64)["slang"])
        assertEquals("eng", json.decodeFromString<PlayerUtilitySettings>("{}").preferredSubtitleLanguage)
    }

    @Test
    fun trackLabelsAndLanguageAliasesAreRecognized() {
        assertEquals("eng", BatchSubtitleExtract.normalizeLanguage("en-US"))
        assertEquals("eng", BatchSubtitleExtract.normalizeLanguage("Track 3 (ENG)"))
        assertEquals("ara", BatchSubtitleExtract.normalizeLanguage("ara · Track 6"))
        assertEquals("por", BatchSubtitleExtract.normalizeLanguage("Portuguese"))
        assertNull(BatchSubtitleExtract.normalizeLanguage("Unknown"))
    }
}
