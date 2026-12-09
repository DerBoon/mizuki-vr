package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import com.r3ap3redit.anisurgex.data.models.LatestAiredResponse

class LatestService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    suspend fun getLatestAired(
        lang: String? = null,
        limit: Int = 100,
        cursor: String? = null,
    ): LatestAiredResponse? {
        return try {
            val response = httpClient.projectRGet("/home/latest-aired") {
                lang?.let { parameter("lang", it) }
                parameter("limit", limit)
                cursor?.let { parameter("cursor", it) }
            }
            response.body<LatestAiredResponse>()
        } catch (e: Exception) {
            println("[LatestService] getLatestAired error: ${e.message}")
            null
        }
    }
}
