package com.r3ap3redit.anisurgex.platform

data class DiscordPresenceButton(
    val label: String,
    val url: String,
)

data class DiscordPresenceActivity(
    val details: String,
    val state: String,
    val startTimestampMillis: Long? = null,
    val endTimestampMillis: Long? = null,
    val largeImageUrl: String? = null,
    val largeImageText: String = "Mizuki",
    val smallImageUrl: String? = null,
    val smallImageText: String? = null,
    val buttons: List<DiscordPresenceButton> = emptyList(),
)

data class DiscordPresenceAvailability(
    val supported: Boolean,
    val status: String,
)

expect object DiscordRichPresenceManager {
    val availability: DiscordPresenceAvailability
    val isAuthenticated: Boolean
    fun configure(enabled: Boolean)
    fun authenticate(token: String)
    fun authenticateUserToken(rawToken: String)
    fun logout()
    fun update(activity: DiscordPresenceActivity)
    fun clear()
    fun shutdown()
}
