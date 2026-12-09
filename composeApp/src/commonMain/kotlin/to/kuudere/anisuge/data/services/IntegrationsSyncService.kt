package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.BffIntegrationsResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class IntegrationsSyncService(
    private val httpClient: HttpClient,
    private val sessionStore: SessionStore,
    private val settingsStore: SettingsStore,
) {
    private val json = Json { explicitNulls = true; encodeDefaults = true }

    suspend fun pushFromLocal(): Boolean {
        val payload = settingsStore.trackerCredentials() ?: return false
        return patchRaw(json.encodeToString(payload))
    }
    suspend fun clearMalOnServer() = patchRaw(
        """{"malAccessToken":null,"malRefreshToken":null,"malExpiresAt":null,"malUsername":null,"malId":null}""")
    suspend fun clearAnilistOnServer() = patchRaw(
        """{"anilistAccessToken":null,"anilistExpiresAt":null,"anilistUsername":null,"anilistId":null}""")
    suspend fun pushDiscordTokenToServer(token: String) =
        patchRaw("{\"discordToken\":${json.encodeToString(token)}}")
    suspend fun clearDiscordTokenOnServer() = patchRaw("""{"discordToken":null}""")
    suspend fun clearLunarOnServer() = patchRaw(
        """{"lunarAccessToken":null,"lunarRefreshToken":null,"lunarExpiresAt":null,"lunarUserId":null,"lunarUsername":null}""")

    suspend fun restoreFromServer(): Boolean {
        val session = sessionStore.get() ?: return false
        val payload = runCatching {
            httpClient.get("${AnisurgeApi.v1Base}/me/integrations") {
                applyAnisurgeAuth(session)
            }.body<BffIntegrationsResponse>().integrations
        }.getOrNull() ?: return false
        settingsStore.updateTrackerCredentials { payload }
        return true
    }

    private suspend fun patchRaw(body: String): Boolean {
        val session = sessionStore.get() ?: return false
        return try {
            val response = httpClient.patch("${AnisurgeApi.v1Base}/me/integrations") {
                applyAnisurgeAuth(session)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            response.status.isSuccess()
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { false }
    }
}
