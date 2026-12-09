package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.platform.AppBuildNumber
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.PlatformName
import com.r3ap3redit.anisurgex.platform.deviceSessionMeta
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.player.VideoPlayerState
import kotlin.time.Clock

/**
 * Sanitized, copy/pasteable snapshot of the current playback session for diagnosing streaming
 * issues. Never contains full URLs (only host + short path), query strings, headers, tokens,
 * account ids, or usernames.
 */
internal object PlaybackReport {

    private val urlRegex = Regex("""https?://[^\s"'<>)]+""", RegexOption.IGNORE_CASE)
    private val longTokenRegex = Regex("""[A-Za-z0-9_\-]{28,}""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")

    /** `https://user:pw@cdn.example.com/a/b/c.m3u8?token=x#y` → `cdn.example.com/a/b/…`. */
    fun sanitizeUrl(raw: String?): String? {
        val url = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (url.startsWith("file:") || url.startsWith("/") || url.startsWith("content:")) return "<local file>"
        val noScheme = url.substringAfter("://", url)
        val noQuery = noScheme.substringBefore('?').substringBefore('#')
        val noUserInfo = noQuery.substringAfter('@', noQuery)
        val host = noUserInfo.substringBefore('/')
        val segments = noUserInfo.substringAfter('/', "").split('/').filter { it.isNotEmpty() }
        val shownPath = segments.take(2).joinToString("/") { redactToken(it) }
        val more = if (segments.size > 2) "/…" else ""
        return if (shownPath.isEmpty()) host else "$host/$shownPath$more"
    }

    /** Scrubs free text (player errors etc.): URLs → host/path, emails and long token-like strings removed. */
    fun sanitizeText(raw: String?): String? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return text
            .replace(urlRegex) { sanitizeUrl(it.value) ?: "<url>" }
            .replace(emailRegex, "<email>")
            .replace(longTokenRegex, "<redacted>")
            .take(400)
    }

    private fun redactToken(segment: String): String =
        if (segment.length >= 28 && segment.all { it.isLetterOrDigit() || it == '_' || it == '-' }) "<id>" else segment

    private fun mmss(seconds: Double): String {
        val total = seconds.toInt().coerceAtLeast(0)
        return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
    }

    /** [displayTitle] is resolved by the caller (title resolution is locale/composable-bound). */
    fun build(state: WatchUiState, player: VideoPlayerState?, displayTitle: String): String = buildString {
        val title = displayTitle.ifBlank { state.offlineTitle.orEmpty() }
        val anilistId = state.streamingAnilistId
            ?: state.episodeData?.anime?.anilistId?.takeIf { it > 0 }
            ?: state.episodeData?.anilistId?.takeIf { it > 0 }
        val server = state.servers.firstOrNull { it.id.equals(state.currentServer, ignoreCase = true) }
        val engine = when {
            state.embedUrl != null -> "WebView (embed)"
            isDesktopPlatform -> "mpv"
            PlatformName == "Android" -> "mpv"
            else -> "unavailable"
        }
        val device = deviceSessionMeta()
        val streamUrl = state.streamingData?.m3u8_url ?: state.streamingData?.download_url

        appendLine("── Anisurge playback report ──")
        appendLine("Time (UTC): ${Clock.System.now()}")
        appendLine("App: $AppVersion (build $AppBuildNumber) on $PlatformName")
        appendLine("Device: ${device.deviceName} • ${device.os}")
        appendLine("Report: video-diag-3")
        appendLine()
        appendLine("Anime: ${title.ifBlank { "(unknown)" }}")
        appendLine("Anime id: ${state.animeId.ifBlank { "-" }}  •  AniList id: ${anilistId ?: "-"}")
        appendLine("Episode: ${state.currentEpisodeNumber}")
        appendLine()
        appendLine("Server: ${state.currentServer.ifBlank { "-" }}${server?.let { " (${it.label}, ${it.type})" }.orEmpty()}")
        appendLine("Server mode: ${if (state.autoServerMode) "Auto" else "Pinned"}")
        state.serverFailoverStatus?.let { appendLine("Failover: ${it.failedServer} → ${it.nextServer}") }
        if (state.noStreamServersThisEpisode.isNotEmpty()) {
            appendLine("Servers with no stream for this episode: ${state.noStreamServersThisEpisode.joinToString()}")
        }
        appendLine("Language: ${state.targetLang ?: if (state.defaultLang) "dub" else "sub"}")
        appendLine("Quality: ${state.currentQuality} (${state.availableQualities.size} available)")
        appendLine("Stream host: ${sanitizeUrl(streamUrl) ?: sanitizeUrl(state.embedUrl) ?: "-"}")
        appendLine("Sources: ${state.streamingData?.sources?.size ?: 0}  •  Offline: ${state.offlinePath != null}")
        appendLine()
        appendLine("Player: $engine")
        if (player != null) {
            appendLine("State: ${when {
                player.error != null -> "error"
                player.isBuffering -> "buffering"
                player.isPaused -> "paused"
                player.isPlaying -> "playing"
                else -> "idle"
            }}  •  loaded: ${player.hasLoadedMedia}")
            appendLine("Position: ${mmss(player.position)} / ${mmss(player.duration)}  •  buffered to ${mmss(player.bufferedPosition)}")
            appendLine("Speed: ${player.playbackSpeed}x  •  Scale: ${player.aspectRatio}")
            appendLine("Error: ${sanitizeText(player.error) ?: "none"}")
            appendLine("Audio tracks: ${player.audioTracks.joinToString { it.second }.ifBlank { "-" }}")
            val diag = player.playbackDiagnostics.trim()
            if (diag.isNotEmpty()) {
                appendLine("Decoder:")
                diag.lineSequence().forEach { appendLine("  $it") }
            } else {
                appendLine("Decoder: (not sampled yet — leave the episode open ~5s, then report again)")
            }
        } else {
            appendLine("State: player not initialised")
        }
        appendLine()
        val subs = state.availableSubtitles
        appendLine("Subtitles: ${if (state.subtitlesDisabled) "off" else if (state.currentSubtitleUrl != null) "on" else "none selected"}")
        appendLine("Subtitle tracks (${subs.size}): ${subs.joinToString { it.languageName ?: it.language ?: it.lang ?: it.title ?: "?" }.ifBlank { "-" }}")
        appendLine("Selected subtitle: ${sanitizeUrl(state.currentSubtitleUrl) ?: "-"}")
        if (player != null) {
            appendLine("Embedded sub tracks: ${player.subtitleTracks.joinToString { it.second }.ifBlank { "-" }}  •  selected: ${player.selectedSubtitleTrack ?: "-"}")
        }
    }.trimEnd()
}
