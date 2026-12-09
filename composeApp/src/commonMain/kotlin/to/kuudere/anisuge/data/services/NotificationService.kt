package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.getPushNotificationToken
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform

class NotificationService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class DeviceRequest(
        val token: String,
        val platform: String,
        val timezone: String,
        val appVersion: String,
    )

    @Serializable
    private data class PreferencesRequest(
        val enabled: Boolean,
        val newEpisodes: Boolean,
        val reminderMinutes: Int,
    )

    @Serializable
    private data class DeviceStatusResponse(
        val success: Boolean = false,
        @SerialName("hasDevice") val hasDevice: Boolean = false,
        @SerialName("enabledCount") val enabledCount: Int = 0,
        @SerialName("totalCount") val totalCount: Int = 0,
    )

    /**
     * Call on app open / resume / login.
     * 1) Ask BFF if this account already has an FCM device
     * 2) If not (or force), obtain FCM token (with retries) and register
     * 3) Always refresh prefs
     */
    suspend fun ensureRegisteredOnAppOpen(
        enabled: Boolean,
        newEpisodes: Boolean,
        reminderMinutes: Int,
        force: Boolean = false,
    ): Boolean {
        if (!isAndroidPlatform || isAndroidTvPlatform) return false
        val session = sessionStore.get()
        if (session == null || session.anisurgeToken.isNullOrBlank()) {
            println("[NotificationService] ensure skipped: no Anisurge session")
            return false
        }

        val status = fetchDeviceStatus()
        val alreadyOk = status != null && status.hasDevice && status.enabledCount > 0
        if (alreadyOk && !force) {
            // Still push prefs + refresh lastSeen via lightweight re-register when we have a token.
            println(
                "[NotificationService] BFF already has device " +
                    "(enabled=${status.enabledCount}/${status.totalCount}) — refreshing registration",
            )
        } else {
            println(
                "[NotificationService] need FCM register " +
                    "(hasDevice=${status?.hasDevice} enabled=${status?.enabledCount} force=$force)",
            )
        }

        // Retry: FCM token is often not ready in the first second after cold start.
        var lastOk = false
        repeat(6) { attempt ->
            lastOk = sync(
                enabled = enabled,
                newEpisodes = newEpisodes,
                reminderMinutes = reminderMinutes,
            )
            if (lastOk) {
                println("[NotificationService] ensure OK on attempt ${attempt + 1}")
                return true
            }
            println("[NotificationService] ensure attempt ${attempt + 1}/6 failed — retrying")
            delay(1_500L * (attempt + 1))
        }
        println("[NotificationService] ensure failed after retries")
        return false
    }

    private suspend fun fetchDeviceStatus(): DeviceStatusResponse? {
        val session = sessionStore.get() ?: return null
        if (session.anisurgeToken.isNullOrBlank()) return null
        return runCatching {
            val response = httpClient.get("${AnisurgeApi.v1Base}/notifications/devices/status") {
                applyAnisurgeAuth(session)
            }
            if (!response.status.isSuccess()) {
                println("[NotificationService] device status HTTP ${response.status.value}")
                return@runCatching null
            }
            json.decodeFromString<DeviceStatusResponse>(response.bodyAsText())
        }.onFailure {
            println("[NotificationService] device status error: ${it.message}")
        }.getOrNull()
    }

    suspend fun sync(
        enabled: Boolean,
        newEpisodes: Boolean,
        reminderMinutes: Int,
        knownToken: String? = null,
    ): Boolean {
        if (!isAndroidPlatform || isAndroidTvPlatform) {
            println("[NotificationService] sync skipped: not phone Android")
            return false
        }
        val session = sessionStore.get()
        if (session == null) {
            println("[NotificationService] sync skipped: no session")
            return false
        }
        if (session.anisurgeToken.isNullOrBlank()) {
            println("[NotificationService] sync skipped: missing Anisurge JWT — re-login required")
            return false
        }
        // Always try to obtain/register token so the BFF can push chat reply/mention.
        // Preference "enabled=false" still registers the device row but marks prefs off.
        val token = knownToken ?: getPushNotificationToken()
        if (token.isNullOrBlank()) {
            println(
                "[NotificationService] sync skipped: no FCM token " +
                    "(Google Play Services / Firebase not available on this device/build)",
            )
            return false
        }
        println("[NotificationService] registering Android device tokenLen=${token.length} enabled=$enabled")
        return runCatching {
            val deviceResponse = httpClient.post("${AnisurgeApi.v1Base}/notifications/devices") {
                applyAnisurgeAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    DeviceRequest(
                        token = token,
                        platform = "android",
                        timezone = TimeZone.currentSystemDefault().id,
                        appVersion = AppVersion,
                    )
                )
            }
            if (!deviceResponse.status.isSuccess()) {
                println(
                    "[NotificationService] device registration failed: ${deviceResponse.status.value} " +
                        deviceResponse.bodyAsText().take(500)
                )
                return@runCatching false
            }
            println("[NotificationService] device registration OK")
            val preferencesResponse = httpClient.patch("${AnisurgeApi.v1Base}/notifications/preferences") {
                applyAnisurgeAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    PreferencesRequest(
                        enabled = enabled,
                        newEpisodes = newEpisodes,
                        reminderMinutes = reminderMinutes.coerceIn(0, 60),
                    )
                )
            }
            preferencesResponse.status.isSuccess().also { success ->
                println(
                    "[NotificationService] preference sync ${if (success) "completed" else "failed"}: " +
                        preferencesResponse.status.value
                )
            }
        }.onFailure {
            println("[NotificationService] sync error: ${it.message}")
        }.getOrDefault(false)
    }

    @Serializable
    data class AnimeNotificationRead(
        val animeId: String = "",
        val episodeNumber: Int = 0,
    )

    @Serializable
    private data class AnimeReadsResponse(
        val reads: List<AnimeNotificationRead> = emptyList(),
    )

    @Serializable
    private data class AnimeReadRequest(
        val animeId: String,
        val episodeNumber: Int = 0,
    )

    @Serializable
    private data class AnimeReadAllRequest(
        val items: List<AnimeReadRequest>,
    )

    suspend fun fetchAnimeReads(): List<AnimeNotificationRead> {
        val session = sessionStore.get() ?: return emptyList()
        if (session.anisurgeToken.isNullOrBlank()) return emptyList()
        return runCatching {
            val response = httpClient.get("${AnisurgeApi.v1Base}/notifications/anime-reads") {
                applyAnisurgeAuth(session)
            }
            if (!response.status.isSuccess()) return@runCatching emptyList()
            json.decodeFromString<AnimeReadsResponse>(response.bodyAsText()).reads
                .filter { it.animeId.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    suspend fun markAnimeRead(animeId: String, episodeNumber: Int): Boolean {
        val session = sessionStore.get() ?: return false
        if (session.anisurgeToken.isNullOrBlank() || animeId.isBlank()) return false
        return runCatching {
            val response = httpClient.post("${AnisurgeApi.v1Base}/notifications/anime-reads") {
                applyAnisurgeAuth(session)
                contentType(ContentType.Application.Json)
                setBody(AnimeReadRequest(animeId = animeId, episodeNumber = episodeNumber.coerceAtLeast(0)))
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun markAnimeReads(items: List<AnimeNotificationRead>): Boolean {
        val session = sessionStore.get() ?: return false
        if (session.anisurgeToken.isNullOrBlank()) return false
        val payload = items
            .map { AnimeReadRequest(it.animeId.trim(), it.episodeNumber.coerceAtLeast(0)) }
            .filter { it.animeId.isNotBlank() }
            .distinctBy { it.animeId }
        if (payload.isEmpty()) return true
        return runCatching {
            val response = httpClient.post("${AnisurgeApi.v1Base}/notifications/anime-reads/all") {
                applyAnisurgeAuth(session)
                contentType(ContentType.Application.Json)
                setBody(AnimeReadAllRequest(payload))
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun unregisterCurrentDevice(): Boolean {
        if (!isAndroidPlatform || isAndroidTvPlatform) return false
        val session = sessionStore.get() ?: return false
        val token = getPushNotificationToken() ?: return false
        return runCatching {
            httpClient.delete(
                "${AnisurgeApi.v1Base}/notifications/devices/${token.encodeURLPathPart()}"
            ) {
                applyAnisurgeAuth(session)
            }.status.isSuccess()
        }.getOrDefault(false)
    }
}
