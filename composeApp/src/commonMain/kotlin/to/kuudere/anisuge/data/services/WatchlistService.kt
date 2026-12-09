package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.encodeURLPathPart
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import com.r3ap3redit.anisurgex.data.models.WatchlistResponse
import com.r3ap3redit.anisurgex.data.models.WatchlistUpdateResponse

data class WatchlistStatusChange(val animeId: String, val folder: String)

class WatchlistService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
    private val autoTrackingSyncService: AutoTrackingSyncService? = null,
) {
    private val _statusChanges = MutableSharedFlow<WatchlistStatusChange>(extraBufferCapacity = 64)
    val statusChanges = _statusChanges.asSharedFlow()

    suspend fun getWatchlist(
        limit: Int = 20,
        offset: Int = 0,
        folder: String? = null,
        q: String? = null,
        sort: String? = null,
        format: String? = null,
        status: String? = null,
        season: String? = null,
        year: Int? = null,
        genre: String? = null,
        tag: String? = null,
        minScore: Int? = null,
    ): WatchlistResponse? {
        val stored = sessionStore.get() ?: return null
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/watchlist") {
                applyAnisurgeAuth(stored)
                parameter("limit", limit)
                if (offset > 0) parameter("offset", offset)
                folder?.let { parameter("folder", it.toProjectRFolder()) }
                q?.takeIf { it.isNotBlank() }?.let { parameter("q", it) }
                sort?.let { parameter("sort", it) }
                format?.let { parameter("format", it) }
                status?.let { parameter("status", it) }
                season?.let { parameter("season", it) }
                year?.let { parameter("year", it) }
                genre?.let { parameter("genre", it) }
                tag?.let { parameter("tag", it) }
                minScore?.let { parameter("min_score", it) }
            }
            // Callers treat null as "could not load" and show their error state.
            // Throwing here crashed the app whenever the API answered with an error
            // status or a non-JSON body (Cloudflare error page, 502/503/524).
            if (!response.status.isSuccess()) {
                println("[WatchlistService] getWatchlist failed: ${response.status.value}")
                return null
            }
            response.body<WatchlistResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("[WatchlistService] getWatchlist error: ${e.message}")
            null
        }
    }

    @Serializable
    private data class UpdateWatchlistRequest(
        val animeId: String,
        val folder: String,
        val notes: String? = null,
        val anilistId: Int? = null,
        val malId: Int? = null,
    )

    suspend fun updateStatus(
        animeId: String,
        folder: String,
        notes: String? = null,
        anilistId: Int? = null,
        malId: Int? = null,
        suppressTrackerSync: Boolean = false,
    ): WatchlistUpdateResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val normalizedFolder = folder.toProjectRFolder()
            if (normalizedFolder == "REMOVE") {
                return if (removeFromWatchlist(
                        animeId,
                        anilistId,
                        malId,
                        suppressTrackerSync,
                    )
                ) WatchlistUpdateResponse(success = true) else null
            }
            val response = httpClient.post("${AnisurgeApi.v1Base}/watchlist") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(
                    UpdateWatchlistRequest(
                        animeId = animeId,
                        folder = normalizedFolder,
                        notes = notes,
                        anilistId = anilistId?.takeIf { it > 0 },
                        malId = malId?.takeIf { it > 0 },
                    )
                )
            }
            if (response.status.value in 200..299) {
                val result = response.body<WatchlistUpdateResponse>()
                if (result.success != false) {
                    _statusChanges.emit(WatchlistStatusChange(animeId, normalizedFolder))
                }
                if (!suppressTrackerSync) {
                    autoTrackingSyncService?.enqueueUpsert(
                        animeId = animeId,
                        malId = malId,
                        anilistId = anilistId,
                        status = normalizedFolder,
                        startedAt = result.data?.startedAt,
                        completedAt = result.data?.completedAt,
                    )
                }
                result
            } else null
        } catch (e: Exception) {
            println("[WatchlistService] updateStatus error: ${e.message}")
            null
        }
    }

    suspend fun removeFromWatchlist(
        animeId: String,
        anilistId: Int? = null,
        malId: Int? = null,
        suppressTrackerSync: Boolean = false,
    ): Boolean {
        return try {
            val stored = sessionStore.get() ?: return false
            val response = httpClient.delete("${AnisurgeApi.v1Base}/watchlist/${animeId.encodeURLPathPart()}") {
                applyAnisurgeAuth(stored)
            }
            val success = response.status.value in 200..299
            if (success) _statusChanges.emit(WatchlistStatusChange(animeId, "REMOVE"))
            if (success && !suppressTrackerSync) {
                autoTrackingSyncService?.enqueueDelete(animeId, malId, anilistId)
            }
            success
        } catch (e: Exception) {
            println("[WatchlistService] removeFromWatchlist error: ${e.message}")
            false
        }
    }

    private fun String.toProjectRFolder(): String = when (trim().uppercase()) {
        "CURRENT", "WATCHING" -> "WATCHING"
        "PLAN TO WATCH", "PLAN_TO_WATCH", "PLANNING" -> "PLANNING"
        "ON HOLD", "ON_HOLD", "PAUSED" -> "PAUSED"
        "COMPLETED" -> "COMPLETED"
        "DROPPED" -> "DROPPED"
        "REMOVE" -> "REMOVE"
        else -> trim().uppercase()
    }
}
