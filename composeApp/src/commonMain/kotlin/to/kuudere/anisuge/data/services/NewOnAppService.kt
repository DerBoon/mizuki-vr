package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import com.r3ap3redit.anisurgex.data.models.LatestAiredResponse

class NewOnAppService(
    private val httpClient: HttpClient,
) {
    suspend fun getNewOnSite(
        limit: Int = 100,
        cursor: String? = null,
    ): LatestAiredResponse? {
        return try {
            val response = httpClient.projectRGet("/home/new-on-site") {
                parameter("limit", limit)
                cursor?.let { parameter("cursor", it) }
            }
            response.body<LatestAiredResponse>()
        } catch (e: Exception) {
            println("[NewOnAppService] getNewOnSite error: ${e.message}")
            null
        }
    }
}
