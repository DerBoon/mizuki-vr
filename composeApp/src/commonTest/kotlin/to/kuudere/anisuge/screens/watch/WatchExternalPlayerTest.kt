package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.player.ExternalPlayerSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WatchExternalPlayerTest {
    private val ready = WatchUiState(
        isLoading = false,
        isLoadingVideo = false,
        availableQualities = listOf("720p" to "https://example.com/episode.m3u8"),
        externalPlayerSettings = ExternalPlayerSettings(appId = "vlc", useByDefault = true),
    )

    @Test
    fun waitsForResolvedStreamBeforeHandoff() {
        assertFalse(ready.copy(isLoadingVideo = true).shouldOpenDefaultExternalPlayer())
        assertFalse(ready.copy(availableQualities = emptyList()).shouldOpenDefaultExternalPlayer())
        assertTrue(ready.shouldOpenDefaultExternalPlayer())
    }

    @Test
    fun defaultDisabledKeepsBuiltInPlayer() {
        val state = ready.copy(externalPlayerSettings = ExternalPlayerSettings())
        assertFalse(state.shouldOpenDefaultExternalPlayer())
        assertFalse(state.pauseForExternalPlayer())
    }

    @Test
    fun waitsForPreferencesWithoutPlayingBothPlayers() {
        val state = ready.copy(externalPlayerSettings = null)
        assertFalse(state.shouldOpenDefaultExternalPlayer())
        assertTrue(state.pauseForExternalPlayer())
    }

    @Test
    fun failedLaunchAllowsBuiltInPlaybackAndDoesNotLaunchAgain() {
        val state = ready.copy(externalPlayerLaunchAttempted = true)
        assertFalse(state.shouldOpenDefaultExternalPlayer())
        assertFalse(state.pauseForExternalPlayer())
    }

    @Test
    fun successfulHandoffKeepsBuiltInPausedAcrossRemounts() {
        val state = ready.copy(externalPlayerLaunchAttempted = true, externalPlayerActive = true)
        assertFalse(state.shouldOpenDefaultExternalPlayer())
        assertTrue(state.pauseForExternalPlayer())
        assertTrue(state.copy(externalPlayerSettings = ExternalPlayerSettings()).pauseForExternalPlayer())
    }

    @Test
    fun embedsRemainInBuiltInPlayer() {
        val state = ready.copy(embedUrl = "https://example.com/embed")
        assertFalse(state.shouldOpenDefaultExternalPlayer())
        assertFalse(state.pauseForExternalPlayer())
    }

    @Test
    fun sameEpisodeReloadPreservesAttemptButNewEpisodeResetsIt() {
        val state = ready.copy(currentEpisodeNumber = 3, externalPlayerLaunchAttempted = true)
        assertTrue(state.externalPlayerAttemptedForEpisode(3))
        assertFalse(state.externalPlayerAttemptedForEpisode(4))
        assertFalse(ready.externalPlayerAttemptedForEpisode(ready.currentEpisodeNumber))
    }

    @Test
    fun manualHandoffUsesLivePositionEvenAfterSeekingBackward() {
        assertEquals(300_000L, externalPlayerPositionMs(300.0, 1200.0))
        assertEquals(0L, externalPlayerPositionMs(0.0, 1200.0))
        assertEquals(1200_000L, externalPlayerPositionMs(null, 1200.0))
        assertEquals(1200_000L, externalPlayerPositionMs(Double.NaN, 1200.0))
        assertEquals(0L, externalPlayerPositionMs(null, -1.0))
    }

    @Test
    fun offlineFilesCanBeHandedOff() {
        val state = ready.copy(availableQualities = emptyList(), offlinePath = "/downloads/episode.mkv")
        assertTrue(state.shouldOpenDefaultExternalPlayer())
    }
}
