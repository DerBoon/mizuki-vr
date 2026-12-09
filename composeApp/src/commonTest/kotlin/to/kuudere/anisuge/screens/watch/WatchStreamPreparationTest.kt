package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.data.models.*
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class WatchStreamPreparationTest {
    private fun master(language: String, episode: Int = 1) = BatchScrapeStreamData(
        episodeId = "$language-$episode",
        streams = listOf(StreamInfo("https://cdn.example/$language/$episode/master.m3u8?token=abc", "1080p",
            StreamHeaders(Referer = "https://player.example/"), listOf(StreamSubtitle("https://cdn.example/captions.vtt", "English")))),
        subtitles = "https://cdn.example/section-subtitles.vtt",
        fonts = listOf(FontData("Captions", "https://cdn.example/captions.ttf")),
        intro = SkipData(10.0, 90.0), outro = SkipData(1300.0, 1400.0),
    )
    private suspend fun variants(url: String, headers: Map<String, String>?): List<Pair<String, String>> {
        assertEquals("https://player.example/", headers?.get("Referer"))
        return listOf("720p" to url.replace("master.m3u8", "720.m3u8"), "1080p" to url.replace("master.m3u8", "1080.m3u8"))
    }

    @Test
    fun dubRemainsSelectedAfterQualityExpansionAndOnTheFollowingEpisode() = runBlocking {
        var language = "dub" // The saved default or a manual DUB selection.
        for (episode in 1..3) {
            val dub = master("dub", episode)
            val prepared = assertNotNull(prepareWatchStreamSection(master("sub", episode), dub,
                language == "dub", ::variants))
            assertNotSame(dub, prepared.section) // Reproduces the original identity-check failure.
            assertEquals("dub", prepared.language)
            assertTrue(prepared.qualities.all { "/dub/$episode/" in it.second })
            assertEquals(listOf("Auto", "720p", "1080p"), prepared.qualities.map { it.first })
            language = prepared.language // The value saved to player state and used by next/auto-next.
        }
    }

    @Test
    fun switchingBetweenSubAndDubUsesRequestedLanguageForBothCopies() = runBlocking {
        for (requestedDub in listOf(false, true, false, true)) {
            val expected = if (requestedDub) "dub" else "sub"
            val selected = assertNotNull(prepareWatchStreamSection(master("sub"), master("dub"), requestedDub, ::variants))
            assertEquals(expected, selected.language)
            assertTrue(selected.section.streams.all { "/$expected/" in it.url })
        }
    }

    @Test
    fun expansionKeepsCaptionsFontsSkipRangesAndVariantHeaders() = runBlocking {
        val original = master("dub")
        val selected = assertNotNull(prepareWatchStreamSection(null, original, true, ::variants))
        assertEquals(original.subtitles, selected.section.subtitles)
        assertEquals(original.fonts, selected.section.fonts)
        assertEquals(original.intro, selected.section.intro)
        assertEquals(original.outro, selected.section.outro)
        assertEquals(original.episodeId, selected.section.episodeId)
        selected.section.streams.forEach {
            assertEquals(original.streams.first().headers, it.headers)
            assertEquals(original.streams.first().subtitles, it.subtitles)
        }
    }

    @Test
    fun missingDubNeverSilentlyFallsBackToSub() = runBlocking {
        val fetch: suspend (String, Map<String, String>?) -> List<Pair<String, String>> = { _, _ -> error("No dub to probe") }
        assertNull(prepareWatchStreamSection(master("sub"), null, true, fetch))
        assertNull(prepareWatchStreamSection(master("sub"), BatchScrapeStreamData(), true, fetch))
    }

    @Test
    fun directStreamsAndAlreadyExpandedQualitiesKeepTheirLanguage() = runBlocking {
        val fetch: suspend (String, Map<String, String>?) -> List<Pair<String, String>> = { _, _ -> error("Not a master playlist") }
        for (streams in listOf(
            listOf(StreamInfo("https://cdn.example/dub.mp4", "720p")),
            listOf(StreamInfo("https://cdn.example/dub720.m3u8", "720p"), StreamInfo("https://cdn.example/dub1080.m3u8", "1080p")),
        )) {
            val original = BatchScrapeStreamData(streams = streams)
            val selected = assertNotNull(prepareWatchStreamSection(original, original, true, fetch))
            assertEquals("dub", selected.language)
            assertSame(original, selected.section)
            assertEquals(streams.map { (it.quality ?: "Auto") to it.url }, selected.qualities)
        }
    }
    @Test
    fun savedDubSurvivesMissingOrMislabelledDecoderAudio() {
        assertEquals("dub", watchProgressLanguage("dub", "sub", false))
        assertEquals("dub", watchProgressLanguage("dub", null, false))
        assertEquals("sub", watchProgressLanguage("sub", "dub", true))
        assertEquals("dub", watchProgressLanguage(null, null, true))
        assertEquals("sub", watchProgressLanguage(null, null, false))
        assertEquals("dub", watchProgressLanguage(null, "dub", false))
    }

    @Test
    fun slowQualityDiscoveryDoesNotPreventDubPlayback() = runBlocking {
        val original = master("dub")
        val selected = assertNotNull(prepareWatchStreamSection(null, original, true) { _, _ ->
            kotlinx.coroutines.delay(10_000)
            error("This manifest probe should have timed out")
        })
        assertEquals("dub", selected.language)
        assertEquals(original.streams.first().url, selected.qualities.single().second)
    }

    @Test
    fun changingLanguageCancelsPreviousManifestProbe() = runBlocking {
        var cancelled = false
        val result = kotlinx.coroutines.withTimeoutOrNull(50) {
            prepareWatchStreamSection(master("sub"), master("dub"), false) { _, _ ->
                try { kotlinx.coroutines.awaitCancellation() } finally { cancelled = true }
            }
        }
        assertNull(result)
        assertTrue(cancelled)
    }

}
