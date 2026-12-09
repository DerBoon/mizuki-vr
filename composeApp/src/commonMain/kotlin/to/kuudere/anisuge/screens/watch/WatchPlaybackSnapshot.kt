package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.data.models.SendPlaybackHandoffRequest

/** Ownership and catalog metadata captured by a playback surface, never looked up at disposal. */
data class WatchPlaybackSnapshot(
    val ownerKey: String,
    val playbackGeneration: Int,
    val routeAnimeId: String,
    val animeId: String,
    val episodeNumber: Int,
    val title: String,
    val genres: List<String> = emptyList(),
    val server: String? = null,
    val language: String? = null,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val offline: Boolean = false,
    val standalone: Boolean = false,
) {
    val episodeId: String get() = "ep-$episodeNumber"
    val isOnlineCatalog: Boolean get() = !offline && !standalone && episodeNumber > 0 && isCatalogIdentifier(animeId)

    fun matchesPlayback(generation: Int, animeId: String, episode: Int): Boolean =
        playbackGeneration == generation && routeAnimeId == animeId && episodeNumber == episode

    /** Only the actual observed position is accepted; no continue maxima, wall-clock estimates or media URLs. */
    fun handoffRequest(
        targetDeviceId: String,
        requestId: String,
        currentTime: Double,
        duration: Double,
    ): SendPlaybackHandoffRequest? {
        if (!isOnlineCatalog || targetDeviceId.isBlank() || requestId.isBlank() ||
            !currentTime.isFinite() || currentTime < 0.0 || !duration.isFinite() || duration <= 0.0 || currentTime > duration
        ) return null
        return SendPlaybackHandoffRequest(
            targetDeviceId = targetDeviceId,
            requestId = requestId,
            animeId = animeId,
            episodeId = episodeId,
            currentTime = currentTime,
            duration = duration,
            title = title,
            server = server?.takeIf(::isCatalogIdentifier),
            language = language?.takeIf { it == "sub" || it == "dub" },
        )
    }
}

private fun isCatalogIdentifier(value: String): Boolean = value.isNotBlank() && value.length <= 300 &&
    value.none { it == '/' || it == '\\' || it == ':' || it == '?' || it == '#' || it.isISOControl() }

/** A handoff at zero or fractional seconds is just as authoritative as any later timestamp. */
internal fun authoritativeResumePosition(seconds: Double?, authoritative: Boolean): Double? =
    seconds?.takeIf { authoritative && it.isFinite() && it >= 0.0 }

/** Preserve the pre-handoff normal resume rule; an exact handoff bypasses every retained/API maximum. */
internal fun resolveWatchResume(fromApi: Double?, retained: Double, authoritative: Double?): Double =
    authoritativeResumePosition(authoritative, true)
        ?: fromApi?.takeIf { it.isFinite() && it > 1.0 }
        ?: retained
