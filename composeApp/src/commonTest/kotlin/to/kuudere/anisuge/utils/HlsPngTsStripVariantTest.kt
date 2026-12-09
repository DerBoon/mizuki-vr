package com.r3ap3redit.anisurgex.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HlsPngTsStripVariantTest {
    @Test
    fun flixSeparateAudioKeepsPlaybackOnMaster() {
        val master = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",LANGUAGE="jpn",NAME="Native",DEFAULT=YES,AUTOSELECT=YES,URI="audio/native.m3u8?token=audio"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",LANGUAGE="eng",NAME="English",DEFAULT=NO,AUTOSELECT=YES,URI="audio/english.m3u8?token=audio"
            #EXT-X-STREAM-INF:BANDWIDTH=5184,RESOLUTION=1920x1080,AUDIO="audio",CODECS="avc1.64001f,mp4a.40.2"
            video.m3u8?token=video
        """.trimIndent()

        val url = "https://fetch9.flixcloud.cc/_v7/example/master.m3u8?token=master"
        val qualities = HlsPngTsStrip.parseHlsVariantQualities(master, url)
        assertEquals(listOf("1080p" to "$url#anisurge-hls-variant=0"), qualities)
        val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(master, qualities.single().second))
        assertEquals(url, selected.second)
        assertTrue(selected.first.contains("audio/native.m3u8?token=audio"))
        assertTrue(selected.first.contains("audio/english.m3u8?token=audio"))
        assertTrue(selected.first.contains("video.m3u8?token=video"))
        assertNull(HlsPngTsStrip.selectHlsMasterVariant(master, "$url#anisurge-hls-variant=99"))
        assertNull(HlsPngTsStrip.selectHlsMasterVariant(master, "$url#unrelated=0"))
    }

    @Test
    fun inBandAudioStillAllowsQualitySelection() {
        val master = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Native",DEFAULT=YES
            #EXT-X-STREAM-INF:BANDWIDTH=1372970,RESOLUTION=1920x1080,AUDIO="audio"
            muxed.m3u8
        """.trimIndent()

        assertEquals(
            listOf("1080p" to "https://cdn.example/muxed.m3u8"),
            HlsPngTsStrip.parseHlsVariantQualities(master, "https://cdn.example/master.m3u8"),
        )
    }

    @Test
    fun masterPlaylistExpandsToResolutionLabelsHighestFirst() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:PROGRAM-ID=1,BANDWIDTH=1372970,RESOLUTION=1920x1080
            index-f1-v1-a1.m3u8
            #EXT-X-STREAM-INF:PROGRAM-ID=1,BANDWIDTH=700000,RESOLUTION=1280x720
            index-f2-v1-a1.m3u8
            #EXT-X-I-FRAME-STREAM-INF:BANDWIDTH=25565,RESOLUTION=640x360,URI="iframes.m3u8"
        """.trimIndent()

        val qualities = HlsPngTsStrip.parseHlsVariantQualities(
            master,
            "https://cdn.example/anime/0123/4567/master.m3u8",
        )

        // I-frame entries are not selectable qualities.
        assertEquals(listOf("1080p", "720p"), qualities.map { it.first })
        assertEquals("https://cdn.example/anime/0123/4567/index-f1-v1-a1.m3u8", qualities[0].second)
    }

    @Test
    fun signedMasterKeepsTokenOnRelativeVariants() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:PROGRAM-ID=1,BANDWIDTH=1372970,RESOLUTION=1920x1080
            index-f1-v1-a1.m3u8
        """.trimIndent()

        val qualities = HlsPngTsStrip.parseHlsVariantQualities(
            master,
            "https://fetch.example/anime/0123/4567/master.m3u8?token=abc.def",
        )

        assertEquals(1, qualities.size)
        assertEquals(
            "https://fetch.example/anime/0123/4567/index-f1-v1-a1.m3u8?token=abc.def",
            qualities[0].second,
        )
    }

    @Test
    fun mediaPlaylistHasNoSelectableVariants() {
        val media = """
            #EXTM3U
            #EXT-X-TARGETDURATION:10
            #EXTINF:10.0,
            seg-1.ts
        """.trimIndent()

        assertTrue(
            HlsPngTsStrip.parseHlsVariantQualities(
                media,
                "https://cdn.example/anime/0123/4567/index.m3u8",
            ).isEmpty(),
        )
    }
}
