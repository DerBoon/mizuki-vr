package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

@Serializable
data class NowPlayingSettings(
    val enabled: Boolean = false,
    val key: String? = null,
    val username: String? = null,
)

class NowPlayingService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    suspend fun fetchSettings(): NowPlayingSettings? {
        val stored = sessionStore.get() ?: return null
        return runCatching {
            val response = httpClient.get("${AnisurgeApi.v1Base}/me/now-playing") {
                applyAnisurgeAuth(stored)
            }
            if (!response.status.isSuccess()) null else response.body<NowPlayingSettings>()
        }.getOrNull()
    }

    suspend fun updateSettings(enabled: Boolean, rotateKey: Boolean = false): NowPlayingSettings? {
        val stored = sessionStore.get() ?: return null
        return runCatching {
            val response = httpClient.patch("${AnisurgeApi.v1Base}/me/now-playing") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("enabled", enabled)
                    if (rotateKey) put("rotateKey", true)
                }.toString())
            }
            if (!response.status.isSuccess()) null else response.body<NowPlayingSettings>()
        }.getOrNull()
    }

    suspend fun heartbeat(
        watching: Boolean,
        paused: Boolean,
        animeTitle: String?,
        anilistId: Int?,
        episode: Int?,
        currentTime: Double?,
        duration: Double?,
        coverImage: String?,
    ) {
        val stored = sessionStore.get() ?: return
        runCatching {
            httpClient.post("${AnisurgeApi.v1Base}/me/now-playing/heartbeat") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("watching", watching)
                    put("paused", paused)
                    animeTitle?.let { put("animeTitle", it) }
                    anilistId?.takeIf { it > 0 }?.let { put("anilistId", it) }
                    episode?.takeIf { it > 0 }?.let { put("episode", it) }
                    currentTime?.let { put("currentTime", it) }
                    duration?.let { put("duration", it) }
                    coverImage?.let { put("coverImage", it) }
                }.toString())
            }
        }
    }
}
