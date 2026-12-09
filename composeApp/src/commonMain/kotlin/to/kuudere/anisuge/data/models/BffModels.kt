package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

@Serializable
data class BffErrorResponse(
    val error: String? = null,
    val message: String? = null,
) {
    fun displayMessage(): String = error ?: message ?: "Request failed"
}

@Serializable
data class BffAuthResponse(
    val projectRToken: String = "",
    val anisurgeToken: String = "",
    val anisurgeUserId: String? = null,
    val user: BffPublicUser? = null,
    val library: BffLibraryCounts? = null,
    /** When true, login needs TOTP/backup code via [pendingToken]. */
    val requires2fa: Boolean = false,
    val pendingToken: String? = null,
)

@Serializable
data class BffLogin2faRequest(
    val pendingToken: String,
    val code: String,
)

@Serializable
data class Bff2faStatusResponse(
    val enabled: Boolean = false,
    val confirmedAt: String? = null,
)

@Serializable
data class Bff2faSetupRequest(
    val password: String,
)

@Serializable
data class Bff2faSetupResponse(
    val secret: String,
    val otpauthUrl: String,
)

@Serializable
data class Bff2faConfirmRequest(
    val code: String,
)

@Serializable
data class Bff2faConfirmResponse(
    val backupCodes: List<String> = emptyList(),
)

@Serializable
data class Bff2faDisableRequest(
    val password: String,
    val code: String,
)

@Serializable
data class BffLibraryCounts(
    val watchlistCount: Int = 0,
    val continueWatchingCount: Int = 0,
)

@Serializable
data class BffLibrarySyncResponse(
    val ok: Boolean = true,
    val library: BffLibraryCounts? = null,
)

@Serializable
data class BffMeResponse(
    val user: BffPublicUser,
)

@Serializable
data class BffPublicUser(
    val externalUserId: String,
    val username: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null,
    val displayName: String? = null,
    val bio: String? = null,
    val website: String? = null,
    val timezone: String? = null,
    val joinDate: String? = null,
    val role: String? = null,
    val emailVerified: Boolean? = null,
    val isPrivate: Boolean? = null,
    val showOnlineStatus: Boolean? = null,
    val reanimeSettings: JsonObject? = null,
    val customPfpUrl: String? = null,
    val nameColor: String? = null,
    val coins: Int = 0,
    val karmaPoints: Int = 0,
    val isStaff: Boolean = false,
    val isDev: Boolean = false,
    val equipped: JsonObject? = null,
    val profileExtra: JsonObject? = null,
    val premiumPlan: String? = null,
    val premiumExpiresAt: String? = null,
    val reanimeConnected: Boolean? = null,
    val reanimeUsername: String? = null,
    val totpEnabled: Boolean = false,
    val integrations: BffUserIntegrations? = null,
    val xp: Long = 0,
    val level: Int = 1,
    val xpToNext: Int = 0,
    val rankTitle: String? = null,
    val rankTier: String? = null,
    val perks: List<LevelPerkDto> = emptyList(),
    val canSendChatImages: Boolean = false,
)

@Serializable
data class BffUserIntegrations(
    val discord: BffDiscordIntegration? = null,
)

@Serializable
data class BffDiscordIntegration(
    val connected: Boolean = false,
    val username: String? = null,
    val globalName: String? = null,
)

fun BffPublicUser.toUserProfile(): UserProfile {
    val ago = (profileExtra?.get("ago") as? JsonPrimitive)?.contentOrNull
    val resolvedPremiumPlan = premiumPlan
        ?: (profileExtra?.get("premiumPlan") as? JsonPrimitive)?.contentOrNull
    val resolvedPremiumExpiresAt = premiumExpiresAt
        ?: (profileExtra?.get("premiumExpiresAt") as? JsonPrimitive)?.contentOrNull
    val isPremiumFlag = (profileExtra?.get("isPremium") as? JsonPrimitive)?.booleanOrNull == true
    val isPremiumFromExpiry = runCatching {
        val exp = resolvedPremiumExpiresAt?.trim()?.takeIf { it.isNotEmpty() } ?: return@runCatching false
        kotlin.time.Instant.parse(exp).toEpochMilliseconds() >
            kotlin.time.Clock.System.now().toEpochMilliseconds()
    }.getOrDefault(false)
    val isPremium = isPremiumFlag || isPremiumFromExpiry
    val animatedPfpUnlocked =
        (profileExtra?.get("animatedPfpUnlocked") as? JsonPrimitive)?.booleanOrNull == true
    val mp4PfpUnlocked =
        (profileExtra?.get("mp4PfpUnlocked") as? JsonPrimitive)?.booleanOrNull == true
    val chatProfilePrivate =
        (profileExtra?.get("chatProfilePrivate") as? JsonPrimitive)?.booleanOrNull == true
    val chatWallpaperPreset =
        (profileExtra?.get("chatWallpaperPreset") as? JsonPrimitive)?.contentOrNull
            ?.trim()?.takeIf { it.isNotEmpty() }
    val chatWallpaperUrl =
        (profileExtra?.get("chatWallpaperUrl") as? JsonPrimitive)?.contentOrNull
            ?.trim()?.takeIf { it.isNotEmpty() }
    val resolvedAvatar = customPfpUrl?.takeIf { it.isNotBlank() } ?: avatarUrl
    val equippedMap = equipped
    val frameUrl = equippedMap.stringField("chatAvatarFrame")
        ?: equippedMap.stringField("avatarFrame")
        ?: equippedMap.stringField("frame")
    val frameItemId = equippedMap.stringField("chatAvatarFrameItemId")
    val outerUrl = equippedMap.stringField("chatAvatarOuter")
        ?: equippedMap.stringField("avatarOuter")
        ?: equippedMap.stringField("outerFrame")
    return UserProfile(
        id = externalUserId,
        userId = externalUserId,
        username = username,
        email = email,
        pfp = resolvedAvatar,
        avatar = resolvedAvatar,
        displayName = displayName,
        bio = bio,
        website = website,
        timezone = timezone,
        joinDate = joinDate,
        ago = ago,
        isEmailVerified = emailVerified,
        coins = coins,
        karmaPoints = karmaPoints,
        isStaff = isStaff,
        isDev = isDev,
        equippedFrameUrl = frameUrl,
        equippedOuterFrameUrl = outerUrl,
        equippedFrameItemId = frameItemId,
        equipped = equippedMap,
        reanimeConnected = reanimeConnected == true,
        reanimeUsername = reanimeUsername,
        discordConnected = integrations?.discord?.connected == true,
        discordUsername = integrations?.discord?.globalName?.takeIf { it.isNotBlank() }
            ?: integrations?.discord?.username,
        isPremium = isPremium,
        premiumPlan = resolvedPremiumPlan,
        premiumExpiresAt = resolvedPremiumExpiresAt,
        animatedPfpUnlocked = animatedPfpUnlocked,
        mp4PfpUnlocked = mp4PfpUnlocked,
        chatProfilePrivate = chatProfilePrivate,
        chatWallpaperPreset = chatWallpaperPreset,
        chatWallpaperUrl = chatWallpaperUrl,
        xp = xp,
        level = level,
        xpToNext = xpToNext,
        rankTitle = rankTitle,
        rankTier = rankTier,
        perks = perks,
        canSendChatImages = canSendChatImages,
        nameColor = nameColor,
    )
}

@Serializable
data class BffConnectReanimeRequest(
    val email: String,
    val password: String,
)

@Serializable
data class BffConnectReanimeResponse(
    val success: Boolean,
    val projectRToken: String? = null,
    val user: BffPublicUser,
)

private fun JsonObject?.stringField(key: String): String? =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
