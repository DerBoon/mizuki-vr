package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.BffBerryCheckoutSessionResponse
import com.r3ap3redit.anisurgex.data.models.BffBerryPacksResponse
import com.r3ap3redit.anisurgex.data.models.BffDailyClaimResponse
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.BffRewardsStatusResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class BffRewardsService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchStatus(): Result<BffRewardsStatusResponse> = authedGet("/rewards/status") {
        it.body()
    }

    suspend fun fetchBerryPacks(): Result<BffBerryPacksResponse> = authedGet("/berries/packs") {
        it.body()
    }

    suspend fun createBerryCheckoutSession(packId: String): Result<BffBerryCheckoutSessionResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/berries/checkout-session") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(BffBerryCheckoutRequest(packId = packId))
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(errorMessage(response.bodyAsText())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimDaily(): Result<BffDailyClaimResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/rewards/daily-claim") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(errorMessage(response.bodyAsText())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend inline fun <T> authedGet(
        path: String,
        parse: (io.ktor.client.statement.HttpResponse) -> T,
    ): Result<T> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}$path") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(parse(response))
            } else {
                Result.failure(Exception(errorMessage(response.bodyAsText())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun errorMessage(body: String): String {
        return runCatching {
            json.decodeFromString<BffErrorResponse>(body).error
        }.getOrNull() ?: body.ifBlank { "Request failed" }
    }
}

@Serializable
private data class BffBerryCheckoutRequest(
    val packId: String,
)
