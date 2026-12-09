package com.r3ap3redit.anisurgex.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ExternalPlayerSettingsTest {
    @Test
    fun defaultsKeepTheBuiltInPlayer() {
        assertEquals(ExternalPlayerSettings("", false), ExternalPlayerSettings().sanitized())
    }

    @Test
    fun blankAppCannotBeUsedByDefault() {
        listOf("", " ", "\t\n").forEach { appId ->
            assertEquals(ExternalPlayerSettings(), ExternalPlayerSettings(appId, true).sanitized())
        }
    }

    @Test
    fun trimsIdsWithoutChangingPlatformSpecificCase() {
        listOf("org.videolan.vlc", "mpv", "IINA", "future.player").forEach { appId ->
            assertEquals(
                ExternalPlayerSettings(appId, true),
                ExternalPlayerSettings(" $appId ", true).sanitized(),
            )
        }
    }

    @Test
    fun rememberedAppDoesNotEnableAutomaticPlayback() {
        val settings = ExternalPlayerSettings(" mpv ", false).sanitized()
        assertEquals("mpv", settings.appId)
        assertFalse(settings.useByDefault)
        assertEquals(settings, settings.sanitized())
    }
}
