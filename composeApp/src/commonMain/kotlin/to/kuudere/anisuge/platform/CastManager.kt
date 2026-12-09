package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * Cross-platform Cast (Chromecast) control surface.
 * Android implements Google Cast; other platforms are no-ops.
 *
 * Cast works with **direct stream URLs** (HLS / MP4) only.
 * Iframe/embed players cannot be cast with the default Cast receiver.
 */
@Stable
class CastManager(
    val isAvailable: Boolean,
    /** Open the system Cast device picker. */
    val showDevicePicker: () -> Unit,
    /** Load media on the connected Cast device (or connect first via picker). */
    val castMedia: (CastMediaRequest) -> Unit,
    val play: () -> Unit,
    val pause: () -> Unit,
    val seek: (positionSec: Double) -> Unit,
    val stop: () -> Unit,
    val disconnect: () -> Unit,
    /** Snapshot of remote session state (polled by the watch UI). */
    val state: () -> CastSessionState,
)

data class CastMediaRequest(
    val url: String,
    val headers: Map<String, String>? = null,
    val title: String = "Anime",
    val subtitle: String? = null,
    val startPositionSec: Double = 0.0,
    /** (url, language label, isDefault) — WebVTT/SRT preferred. */
    val subtitles: List<Triple<String, String, Boolean>> = emptyList(),
    val imageUrl: String? = null,
    /** Same meaning as mpv sub-delay: positive = later. Applied to the WebVTT sent to the receiver. */
    val subtitleDelaySec: Double = 0.0,
)

data class CastSessionState(
    val isConnected: Boolean = false,
    val isCasting: Boolean = false,
    val deviceName: String? = null,
    val positionSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    /** Receiver played the media to its natural end (idle reason FINISHED); media stays loaded. */
    val isFinished: Boolean = false,
    val error: String? = null,
)

@Composable
expect fun rememberCastManager(): CastManager
