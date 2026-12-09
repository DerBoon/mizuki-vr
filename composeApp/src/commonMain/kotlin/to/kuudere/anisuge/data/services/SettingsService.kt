package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.CurrentUserResponse
import com.r3ap3redit.anisurgex.data.models.NotificationCountResponse
import com.r3ap3redit.anisurgex.data.models.NotificationsResponse
import com.r3ap3redit.anisurgex.data.models.PasswordChangeRequest
import com.r3ap3redit.anisurgex.data.models.PasswordChangeResponse
import com.r3ap3redit.anisurgex.data.models.ProfileUpdateRequest
import com.r3ap3redit.anisurgex.data.models.ProfileUpdateResponse
import com.r3ap3redit.anisurgex.data.models.SessionInfo
import com.r3ap3redit.anisurgex.data.models.UserSettings
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyProjectRAuth

class SettingsService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getUserProfile(): CurrentUserResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.projectRGet("/user") {
                applyProjectRAuth(stored)
            }
            if (!response.status.isSuccess()) return null
            response.body<CurrentUserResponse>()
        } catch (e: Exception) {
            println("[SettingsService] getUserProfile error: ${e.message}")
            null
        }
    }

    suspend fun updateProfile(
        request: ProfileUpdateRequest,
    ): ProfileUpdateResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.projectRPatch("/user") {
                applyProjectRAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            if (!response.status.isSuccess()) return null
            response.body<ProfileUpdateResponse>()
        } catch (e: Exception) {
            println("[SettingsService] updateProfile error: ${e.message}")
            null
        }
    }

    /** Account settings are primary-only. Child playback preferences remain in SettingsStore. */
    suspend fun getSettings(): UserSettings? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.get("${AnisurgeApi.v1Base}/me/preferences") {
                applyAnisurgeAuth(stored)
            }
            if (!response.status.isSuccess()) {
                println("[SettingsService] getSettings HTTP ${response.status.value}")
                return null
            }
            response.body<UserSettings>()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            println("[SettingsService] getSettings error: ${e.message}")
            null
        }
    }

    suspend fun updateSettings(
        settings: UserSettings,
    ): UserSettings? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.patch("${AnisurgeApi.v1Base}/me/preferences") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                // PATCH must include defaults too: otherwise false -> true disappears
                // when the shared JSON client omits default-valued properties.
                setBody(buildJsonObject {
                    put("autoPlay", settings.autoPlay)
                    put("autoNext", settings.autoNext)
                    put("defaultLang", settings.defaultLang)
                    put("skipIntro", settings.skipIntro)
                    put("skipOutro", settings.skipOutro)
                    put("showComments", settings.showComments)
                    put("publicWatchlist", settings.publicWatchlist)
                    put("syncPercentage", settings.syncPercentage)
                })
            }
            if (!response.status.isSuccess()) return null
            response.body<UserSettings>()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            println("[SettingsService] updateSettings error: ${e.message}")
            null
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
    ): PasswordChangeResponse? {
        return try {
            val stored = sessionStore.get()
                ?: return PasswordChangeResponse(success = false, message = "Unlock the primary profile first")
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/password") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(PasswordChangeRequest(currentPassword, newPassword))
            }
            if (response.status.isSuccess()) {
                response.body<PasswordChangeResponse>()
            } else {
                val message = runCatching {
                    json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
                }.getOrElse { "Failed to change password (${response.status.value})" }
                PasswordChangeResponse(success = false, message = message)
                    
            }
        } catch (e: Exception) {
            println("[SettingsService] changePassword error: ${e.message}")
            PasswordChangeResponse(success = false, message = e.message ?: "Failed to change password")
        }
    }

    suspend fun getNotificationCount(): NotificationCountResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.projectRGet("/notifications/count") {
                applyProjectRAuth(stored)
            }
            if (!response.status.isSuccess()) return null
            response.body<NotificationCountResponse>()
        } catch (e: Exception) {
            println("[SettingsService] getNotificationCount error: ${e.message}")
            null
        }
    }

    suspend fun getNotifications(
        type: String,
        page: Int = 1,
        typeQuery: String? = null,
    ): NotificationsResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.projectRGet("/notifications/$type") {
                applyProjectRAuth(stored)
                parameter("page", page)
                typeQuery?.let { parameter("type", it) }
            }
            if (!response.status.isSuccess()) return null
            response.body<NotificationsResponse>()
        } catch (e: Exception) {
            println("[SettingsService] getNotifications error: ${e.message}")
            null
        }
    }

    suspend fun markAllNotificationsRead(
        type: String = "",
    ): Boolean {
        return try {
            val stored = sessionStore.get() ?: return false
            val body = buildJsonObject {
                if (type.isNotBlank()) put("type", type)
            }
            val response = httpClient.projectRPost("/notifications/mark-all-read") {
                applyProjectRAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            response.status.isSuccess()
        } catch (e: Exception) {
            println("[SettingsService] markAllNotificationsRead error: ${e.message}")
            false
        }
    }
}
