package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

@Serializable
data class AuthDeviceSession(
    val id: String = "",
    @SerialName("deviceName") val deviceName: String = "",
    val os: String = "",
    @SerialName("appVersion") val appVersion: String? = null,
    @SerialName("ipAddress") val ipAddress: String? = null,
    @SerialName("locationLabel") val locationLabel: String? = null,
    @SerialName("createdAt") val createdAt: String = "",
    @SerialName("lastSeenAt") val lastSeenAt: String = "",
    val current: Boolean = false,
)

@Serializable
private data class SessionsResponse(
    val sessions: List<AuthDeviceSession> = emptyList(),
)

@Serializable
private data class RevokeSessionResponse(
    val ok: Boolean = false,
    @SerialName("revokedCurrent") val revokedCurrent: Boolean = false,
    val revoked: Int = 0,
)

class SessionDevicesService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun parseError(response: io.ktor.client.statement.HttpResponse): String {
        return runCatching {
            json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
        }.getOrElse { "Request failed (${response.status.value})" }
    }

    suspend fun listSessions(): Result<List<AuthDeviceSession>> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/me/sessions") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body<SessionsResponse>().sessions)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun revokeSession(sessionId: String): Result<Boolean> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.delete("${AnisurgeApi.v1Base}/me/sessions/$sessionId") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                val body = runCatching { response.body<RevokeSessionResponse>() }.getOrNull()
                Result.success(body?.revokedCurrent == true)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun revokeOthers(): Result<Int> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/sessions/revoke-others") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                val body = runCatching { response.body<RevokeSessionResponse>() }.getOrNull()
                Result.success(body?.revoked ?: 0)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
