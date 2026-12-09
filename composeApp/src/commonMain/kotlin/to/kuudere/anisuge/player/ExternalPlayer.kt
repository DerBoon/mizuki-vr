package com.r3ap3redit.anisurgex.player

data class ExternalPlayRequest(
    val url: String,
    val title: String,
    val isLocalFile: Boolean,
    val mimeType: String,
    val headers: Map<String, String>?,
    val subtitlePaths: List<Pair<String, String>>,
    val startPositionMs: Long,
    /** Package name (Android) or command id (desktop) to open directly. */
    val preferredAppId: String? = null,
    /** False requires a preferred app and forbids alternate apps or a system picker. */
    val allowFallback: Boolean = true,
)

data class ExternalPlayerApp(
    val name: String,
    val id: String,
    val installed: Boolean,
)

expect object ExternalPlayer {
    /** Reports launch dispatch only; external media playback cannot be confirmed. */
    fun open(request: ExternalPlayRequest): Boolean
    fun supportedApps(): List<ExternalPlayerApp>
    /** External playback is over (user is back in the built-in player): release background keep-alive. */
    fun playbackEnded()
}
