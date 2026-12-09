package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.StreamInfo
import kotlin.test.*

class StreamCachePolicyTest {
    private val now = 1_800_000_000_000L
    private fun section(lang: String, expiresAt: Long? = null) = BatchScrapeStreamData(
        streams = listOf(StreamInfo(url = "https://cdn.example/$lang/master.m3u8", expiresAt = expiresAt)))

    @Test fun sharedResponseCanBeReusedForSubThenDubWithoutAnotherScrape() {
        val response = BatchScrapeResponse(sub = section("sub"), dub = section("dub"))
        for (language in listOf("sub", "dub", "sub", "dub")) {
            assertTrue(response.hasUsableStreams(language, now))
        }
    }
    @Test fun cachedSubOnlyNeverBlocksFreshDubLookup() {
        val response = BatchScrapeResponse(sub = section("sub"), dub = BatchScrapeStreamData())
        assertTrue(response.hasUsableStreams("sub", now))
        assertFalse(response.hasUsableStreams("dub", now))
        assertTrue(response.hasUsableStreams(null, now))
    }
    @Test fun emptyAndBlankResponsesAreNotCacheHits() {
        assertFalse(BatchScrapeResponse().hasUsableStreams(null, now))
        val blank = BatchScrapeResponse(dub = BatchScrapeStreamData(streams = listOf(StreamInfo(url = " "))))
        assertFalse(blank.hasUsableStreams("dub", now))
    }
    @Test fun expiredDubDoesNotInvalidateStillValidSub() {
        val response = BatchScrapeResponse(sub = section("sub", now + 120_000), dub = section("dub", now - 1))
        assertTrue(response.hasUsableStreams("sub", now))
        assertFalse(response.hasUsableStreams("dub", now))
    }
    @Test fun nearlyExpiredLinksMustBeRefreshedBeforePlayback() {
        assertFalse(BatchScrapeResponse(dub = section("dub", now + 5_000)).hasUsableStreams("dub", now))
    }
    @Test fun sharedApiCompletesPartialNativeResultWithoutLosingEitherLanguage() {
        val native = BatchScrapeResponse(sub = section("native-sub"))
        val api = BatchScrapeResponse(dub = section("api-dub"))
        val merged = assertNotNull(mergeStreamResponses(api, native, now))
        assertTrue(merged.hasUsableStreams("sub", now))
        assertTrue(merged.hasUsableStreams("dub", now))
        assertEquals(native.sub, merged.sub)
        assertEquals(api.dub, merged.dub)
        assertEquals(native, mergeStreamResponses(null, native, now))
    }
}
