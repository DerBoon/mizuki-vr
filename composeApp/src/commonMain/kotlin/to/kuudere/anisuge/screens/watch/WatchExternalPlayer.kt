package com.r3ap3redit.anisurgex.screens.watch

internal fun WatchUiState.externalPlayerUrl(): String? =
    availableQualities.find { it.first == currentQuality }?.second?.takeIf { it.isNotBlank() }
        ?: availableQualities.firstOrNull { it.second.isNotBlank() }?.second
        ?: offlinePath?.takeIf { it.isNotBlank() }

internal fun WatchUiState.shouldOpenDefaultExternalPlayer(): Boolean =
    externalPlayerSettings?.useByDefault == true &&
        !externalPlayerLaunchAttempted && !isLoadingVideo && embedUrl == null &&
        externalPlayerUrl() != null

internal fun WatchUiState.externalPlayerAttemptedForEpisode(episodeNumber: Int): Boolean =
    episodeNumber == currentEpisodeNumber && externalPlayerLaunchAttempted

internal fun externalPlayerPositionMs(livePosition: Double?, savedPosition: Double): Long {
    val position = livePosition?.takeIf { it.isFinite() && it >= 0.0 }
        ?: savedPosition.takeIf { it.isFinite() && it >= 0.0 }
        ?: 0.0
    return (position * 1000.0).toLong()
}

internal fun WatchUiState.pauseForExternalPlayer(): Boolean =
    externalPlayerActive || (embedUrl == null &&
        (externalPlayerSettings == null ||
            (externalPlayerSettings.useByDefault && !externalPlayerLaunchAttempted)))
