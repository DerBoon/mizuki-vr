package com.r3ap3redit.anisurgex.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkUrlTest {
    @Test fun signedQueryAndEscapingArePreserved() {
        val url = "https://cdn.example/video%20one.m3u8?token=a%2Fb%3D&quality=HD+1"
        assertEquals(url, networkUrl(url).toExternalForm())
        assertEquals("token=a%2Fb%3D&quality=HD+1", networkUrl(url).query)
    }
    @Test fun legacyScraperPathsRetainUrlTolerance() {
        val url = "https://cdn.example/video one.m3u8"
        assertEquals(url, networkUrl(url).toExternalForm())
    }
}
