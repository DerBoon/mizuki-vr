package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class SessionInfo(
    /** Project-R session token (project_r_ prefix). */
    val token: String,
    /** Anisurge BFF JWT for versioned API routes. */
    val anisurgeToken: String? = null,
    val anisurgeUserId: String? = null,
)

@Serializable
data class LoginRequest(
    val identifier: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
)

@Serializable
data class ForgotPasswordRequest(
    val identifier: String,
)

@Serializable
data class ResetPasswordRequest(
    val identifier: String,
    val otp: String,
    val newPassword: String,
)

@Serializable
data class BasicApiResponse(
    val success: Boolean? = null,
    val message: String? = null,
)

@Serializable
data class TvPairingRequest(
    val nonce: String,
    val session: SessionInfo,
)

@Serializable
data class TvPairingResponse(
    val success: Boolean,
    val message: String? = null,
)

/** BFF cloud TV pairing — start response. */
@Serializable
data class TvCloudPairStartResponse(
    val pairId: String = "",
    val userCode: String = "",
    val pollSecret: String = "",
    val qrPayload: String = "",
    val expiresAt: String = "",
    val expiresInSeconds: Int = 300,
    val deviceName: String = "",
)

/** BFF cloud TV pairing — poll (pending / ready tokens / terminal). */
@Serializable
data class TvCloudPairPollResponse(
    val status: String = "pending",
    val expiresAt: String? = null,
    val deviceName: String? = null,
    val projectRToken: String = "",
    val anisurgeToken: String = "",
    val anisurgeUserId: String? = null,
)

@Serializable
data class TvCloudPairApproveRequest(
    val userCode: String,
)

@Serializable
data class TvCloudPairApproveResponse(
    val ok: Boolean = false,
    val deviceName: String = "",
    val userCode: String = "",
    val expiresAt: String = "",
)

@Serializable
data class AuthResponse(
    val success: Boolean? = null,
    val message: String? = null,
    val token: String? = null,
    val user: UserProfile? = null,
)

@Serializable
data class UserProfile(
    val id: String? = null,
    val userId: String? = null,
    val username: String? = null,
    val email: String? = null,
    val avatar: String? = null,
    val name: String? = null,
    val pfp: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val displayName: String? = null,
    val joinDate: String? = null,
    val ago: String? = null,
    val isEmailVerified: Boolean? = null,
    val timezone: String? = null,
    val website: String? = null,
    val coins: Int = 0,
    val karmaPoints: Int = 0,
    val isStaff: Boolean = false,
    val isDev: Boolean = false,
    val equippedFrameUrl: String? = null,
    val equippedOuterFrameUrl: String? = null,
    val equippedFrameItemId: String? = null,
    val equipped: JsonObject? = null,
    val reanimeConnected: Boolean = false,
    val reanimeUsername: String? = null,
    val discordConnected: Boolean = false,
    val discordUsername: String? = null,
    val isPremium: Boolean = false,
    val premiumPlan: String? = null,
    val premiumExpiresAt: String? = null,
    val animatedPfpUnlocked: Boolean = false,
    val mp4PfpUnlocked: Boolean = false,
    val chatProfilePrivate: Boolean = false,
    /** Premium community chat wallpaper preset (`default`, `midnight`, …, `custom`). */
    val chatWallpaperPreset: String? = null,
    /** Premium custom wallpaper image URL when preset is `custom`. */
    val chatWallpaperUrl: String? = null,
    val nameColor: String? = null,
    val xp: Long = 0,
    val level: Int = 1,
    val xpToNext: Int = 0,
    /** One Piece–themed rank title from BFF (optional; client can derive from level). */
    val rankTitle: String? = null,
    /** bronze | silver | gold | diamond */
    val rankTier: String? = null,
    val perks: List<LevelPerkDto> = emptyList(),
    val canSendChatImages: Boolean = false,
) {
    val effectiveId: String? get() = id ?: userId
    val effectiveAvatar: String? get() = pfp ?: avatar

    /**
     * True if BFF says premium or [premiumExpiresAt] is still in the future.
     * Used by the temporary pre-release premium-only login gate.
     */
    fun hasActivePremium(): Boolean {
        if (isPremium) return true
        val exp = premiumExpiresAt?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return runCatching {
            val ms = kotlin.time.Instant.parse(exp).toEpochMilliseconds()
            ms > kotlin.time.Clock.System.now().toEpochMilliseconds()
        }.getOrDefault(false)
    }
}

@Serializable
data class CurrentUserResponse(
    val success: Boolean? = null,
    val user: UserProfile? = null,
)

@Serializable
data class UpdateFileInfo(
    val key: String? = null,
    val label: String? = null,
    val url: String? = null,
    val size: Long? = null,
    val sha256: String? = null,
    val arch: String? = null,
    val installerType: String? = null,
)

@Serializable
data class UpdateResponse(
    val success: Boolean? = true,
    val updateAvailable: Boolean? = null,
    val required: Boolean? = null,
    val critical: Boolean? = false,
    val message: List<String>? = null,
    val version: String? = null,
    val latestVersion: String? = null,
    val build: Int? = null,
    val buildNumber: Int? = null,
    val minimumBuildNumber: Int? = null,
    val title: String? = null,
    val releaseNotes: String? = null,
    val changelog: List<String>? = null,
    val downloadUrl: String? = null,
    val files: Map<String, UpdateFileInfo>? = null,
    val fileList: List<UpdateFileInfo>? = null,
    val social: SocialLinks? = null,
)

@Serializable
data class SocialLinks(
    val discord: String? = null,
    val telegram: String? = null,
    val reddit: String? = null,
)

sealed interface SessionCheckResult {
    data object NoSession : SessionCheckResult
    data object Expired : SessionCheckResult
    data object NetworkError : SessionCheckResult

    /** Initial state before session check has completed — do NOT treat as logged-out. */
    data object Checking : SessionCheckResult
    data class Valid(val session: SessionInfo, val user: UserProfile? = null) : SessionCheckResult
}

@Serializable
data class LevelPerkDto(
    val level: Int = 0,
    val name: String = "",
    val type: String = "",
)

@Serializable
data class WatchXpResponse(
    val ok: Boolean = false,
    val granted: Int = 0,
    val totalXp: Long = 0,
    val level: Int = 1,
    val xpToNext: Int = 0,
    val didLevelUp: Boolean = false,
)
