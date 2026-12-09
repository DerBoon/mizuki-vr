package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

@Serializable
data class XpStatsResponse(
    val xp: Long = 0,
    val level: Int = 1,
    val xpToNext: Int = 0,
    val rankTitle: String? = null,
    val rankTier: String? = null,
    val perks: List<com.r3ap3redit.anisurgex.data.models.LevelPerkDto> = emptyList(),
    val canSendChatImages: Boolean = false,
)

@Serializable
data class LevelClaimResponse(
    val ok: Boolean = false,
    val level: Int = 0,
    val reward: String? = null,
    val error: String? = null,
)

@Serializable
data class LevelLeaderboardResponse(
    val leaderboard: List<LevelLeaderboardEntry> = emptyList(),
)

@Serializable
data class LevelLeaderboardEntry(
    val rank: Int = 0,
    val userId: String = "",
    val level: Int = 1,
    val xp: Long = 0,
    val username: String? = null,
    val avatarUrl: String? = null,
    val rankTitle: String? = null,
    val rankTier: String? = null,
)

class LevelService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getXpStats(): Result<XpStatsResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/me/xp") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                val message = runCatching {
                    json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
                }.getOrElse { "Failed to load XP stats" }
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimLevelReward(level: Int): Result<LevelClaimResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/xp/claim/$level") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                val message = runCatching {
                    json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
                }.getOrElse { "Failed to claim reward" }
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLeaderboard(limit: Int = 50): Result<LevelLeaderboardResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/leaderboard/xp?limit=$limit") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                val message = runCatching {
                    json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
                }.getOrElse { "Failed to load leaderboard" }
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
