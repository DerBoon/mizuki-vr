package com.r3ap3redit.anisurgex.utils

import kotlin.test.*

class HlsAudioPreferenceTest {
    private val master = """
        #EXTM3U
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aac",NAME="Japanese",DEFAULT=YES,AUTOSELECT=YES,LANGUAGE="ja",URI="audio/ja/index.m3u8"
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aac",NAME="English",DEFAULT=NO,AUTOSELECT=NO,LANGUAGE="en",URI="audio/en/index.m3u8"
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aac",NAME="French",DEFAULT=NO,AUTOSELECT=NO,LANGUAGE="fr",URI="audio/fr/index.m3u8"
        #EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080,AUDIO="aac"
        video1080.m3u8
        #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720,AUDIO="aac"
        video720.m3u8
    """.trimIndent()

    @Test fun dubSelectsEnglishEvenWhenJapaneseIsDefault() {
        val url = HlsPngTsStrip.withHlsAudioPreference("https://cdn.test/master.m3u8?token=abc", "dub")
        val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(master, url))
        assertTrue("audio/en/index.m3u8" in selected.first)
        assertFalse("audio/ja/" in selected.first)
        assertFalse("audio/fr/" in selected.first)
        assertTrue("DEFAULT=YES,AUTOSELECT=YES,LANGUAGE=\"en\"" in selected.first)
        assertTrue("video1080.m3u8" in selected.first && "video720.m3u8" in selected.first)
        assertEquals("https://cdn.test/master.m3u8?token=abc", selected.second)
    }
    @Test fun audioAndQualitySelectorsWorkTogether() {
        val url = HlsPngTsStrip.withHlsAudioPreference("https://cdn.test/master.m3u8#anisurge-hls-variant=1", "dub")
        val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(master, url)).first
        assertTrue("video720.m3u8" in selected)
        assertFalse("video1080.m3u8" in selected)
        assertFalse("audio/ja/" in selected)
        assertTrue("audio/en/" in selected)
    }
    @Test fun switchingBackToSubReplacesTheAudioSelector() {
        val dub = HlsPngTsStrip.withHlsAudioPreference("https://cdn.test/master.m3u8", "dub")
        val sub = HlsPngTsStrip.withHlsAudioPreference(dub, "sub")
        assertFalse("anisurge-audio=en" in sub)
        val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(master, sub)).first
        assertTrue("audio/ja/" in selected)
        assertFalse("audio/en/" in selected)
    }
    @Test fun originalLanguageFallbackKeepsChineseInsteadOfForcingJapanese() {
        val chinese = master.replace("Japanese", "Chinese").replace("LANGUAGE=\"ja\"", "LANGUAGE=\"zh\"")
        val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(chinese,
            HlsPngTsStrip.withHlsAudioPreference("https://cdn.test/master.m3u8", "sub"))).first
        assertTrue("LANGUAGE=\"zh\"" in selected)
        assertFalse("LANGUAGE=\"en\"" in selected)
    }
    @Test fun subKeepsOriginalAudioEvenWhenEnglishIsDefault() {
        val sharedMaster = master
            .replace("NAME=\"Japanese\",DEFAULT=YES,AUTOSELECT=YES,LANGUAGE=\"ja\"", "NAME=\"Chinese\",DEFAULT=NO,AUTOSELECT=NO,LANGUAGE=\"zh\"")
            .replace("NAME=\"English\",DEFAULT=NO", "NAME=\"English\",DEFAULT=YES")
        val url = "https://cdn.test/master.m3u8"
        for ((mode, language) in listOf("sub" to "zh", "dub" to "en", "sub" to "zh")) {
            val selected = assertNotNull(HlsPngTsStrip.selectHlsMasterVariant(sharedMaster,
                HlsPngTsStrip.withHlsAudioPreference(url, mode))).first
            val audio = selected.lineSequence().single { "TYPE=AUDIO" in it }
            assertTrue("LANGUAGE=\"$language\"" in audio)
        }
    }

    @Test fun localFilesAndDirectVideosStayUnchanged() {
        for (url in listOf("file:///tmp/video.m3u8", "https://cdn.test/video.mp4"))
            assertEquals(url, HlsPngTsStrip.withHlsAudioPreference(url, "dub"))
    }
}
