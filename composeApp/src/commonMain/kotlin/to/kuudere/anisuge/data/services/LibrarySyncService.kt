package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.parameter
import kotlin.time.Clock
import com.r3ap3redit.anisurgex.data.models.BffLibrarySyncResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

enum class LibrarySyncDirection(val wireValue: String) {
    Merge("merge"),
    Import("import"),
    Export("export"),
}

/**
 * Merges watchlist + continue watching with ReAnime via the BFF
 * (pull remote changes, push newer local rows).
 */
class LibrarySyncService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private var lastSync: Long? = null

    suspend fun syncWithReanime(
        force: Boolean = false,
        direction: LibrarySyncDirection = LibrarySyncDirection.Merge,
    ): Boolean {
        val session = sessionStore.get() ?: return false
        if (!sessionStore.isValid(session)) return false

        val now = Clock.System.now().toEpochMilliseconds()
        if (!force && lastSync?.let { now - it < MIN_INTERVAL_MS } == true) return false

        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/library/sync") {
                applyAnisurgeAuth(session)
                parameter("direction", direction.wireValue)
            }
            if (response.status.value in 200..299) {
                response.body<BffLibrarySyncResponse>()
                lastSync = now
                true
            } else {
                println("[LibrarySyncService] sync failed: HTTP ${response.status.value}")
                false
            }
        } catch (e: Exception) {
            println("[LibrarySyncService] sync error: ${e.message}")
            false
        }
    }

    companion object {
        private const val MIN_INTERVAL_MS = 60_000L
    }
}
