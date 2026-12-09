package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import com.r3ap3redit.anisurgex.data.models.SearchResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyProjectRAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class SearchService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    suspend fun search(
        q: String? = null,
        limit: Int = 20,
        offset: Int = 0,
        format: String? = null,
        status: String? = null,
        genre: String? = null,
        season: String? = null,
        year: Int? = null,
        sort: String? = null,
        country: String? = null,
        character: String? = null,
        staff: String? = null,
        studio: String? = null,
        watchlist: String? = null,
        facets: Boolean? = null,
        /** When true, catalog search includes adult/hentai titles (`include_adult=true`). */
        includeAdult: Boolean = false,
    ): SearchResponse? {
        val stored = sessionStore.get()
        val response = httpClient.projectRGet("/search") {
            q?.let { parameter("q", it) }
            parameter("limit", limit)
            if (offset > 0) parameter("offset", offset)
            format?.let { parameter("format", it) }
            status?.let { parameter("status", it) }
            genre?.let { parameter("genre", it) }
            season?.let { parameter("season", it) }
            year?.let { parameter("year", it) }
            sort?.let { parameter("sort", it) }
            country?.let { parameter("country", it) }
            character?.let { parameter("character", it) }
            staff?.let { parameter("staff", it) }
            studio?.let { parameter("studio", it) }
            watchlist?.let { parameter("watchlist", it) }
            facets?.let { parameter("facets", it) }
            if (includeAdult) parameter("include_adult", true)
            if (stored != null) applyProjectRAuth(stored)
        }
        return response.body<SearchResponse>()
    }

    suspend fun searchFacets(
        type: String,
        q: String? = null,
    ): Map<String, List<String>>? {
        return try {
            val response = httpClient.projectRGet("/search/facets/$type") {
                q?.let { parameter("q", it) }
            }
            response.body()
        } catch (e: Exception) {
            println("[SearchService] searchFacets error: ${e.message}")
            null
        }
    }
}
