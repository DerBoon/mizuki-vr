package com.r3ap3redit.anisurgex.navigation

data class NotificationLaunch(
    val id: Long,
    val type: String,
    val title: String,
    val body: String,
    val animeId: String? = null,
    val episodeNumber: Int? = null,
    val server: String? = null,
    val lang: String? = null,
    val actionUrl: String? = null,
    val actionLabel: String? = null,
    val mediaType: String? = null,
    val mediaUrl: String? = null,
    val imageUrl: String? = null,
    val referenceId: String? = null,
    val campaign: String? = null,
    /** Community chat message to highlight (reply / mention deep links). */
    val messageId: String? = null,
    /** Home bottom-nav tab name (Search, Bookmarks, Settings, …). */
    val homeTab: String? = null,
    /** Nested settings tab key (profile, extensions, berries, …). */
    val settingsTab: String? = null,
    /** Surge2Gether / W2G invite code. */
    val inviteCode: String? = null,
)
