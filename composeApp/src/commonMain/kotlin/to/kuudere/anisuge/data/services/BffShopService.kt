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
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.BffShopDownloadAllResponse
import com.r3ap3redit.anisurgex.data.models.BffShopMeResponse
import com.r3ap3redit.anisurgex.data.models.BffShopPurchaseRequest
import com.r3ap3redit.anisurgex.data.models.BffShopPurchaseResponse
import com.r3ap3redit.anisurgex.data.models.BffShopRedeemRequest
import com.r3ap3redit.anisurgex.data.models.BffShopRedeemResponse
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.data.models.toUserProfile
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class BffShopService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchShopMe(
        catalogLimit: Int = 25,
        catalogOffset: Int = 0,
        kind: String = "avatar_frame",
    ): Result<BffShopMeResponse> = authedGet(
        "/shop/me?catalogLimit=$catalogLimit&catalogOffset=$catalogOffset&kind=$kind",
    ) { it.body() }

    /** Owned frames only — fast path for profile picker after install / login. */
    suspend fun fetchOwned(
        kind: String = "avatar_frame",
    ): Result<com.r3ap3redit.anisurgex.data.models.BffShopOwnedResponse> =
        authedGet("/shop/owned?kind=$kind") { it.body() }

    suspend fun redeem(code: String): Result<BffShopRedeemResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/shop/redeem") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(BffShopRedeemRequest(code.trim()))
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

    suspend fun purchase(itemId: String): Result<BffShopPurchaseResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/shop/purchase") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(BffShopPurchaseRequest(itemId))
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

    suspend fun fetchDownloadManifest(
        kind: String = "avatar_frame",
    ): Result<BffShopDownloadAllResponse> =
        authedGet("/shop/owned/download-all?kind=$kind") { it.body() }

    suspend fun downloadFrameBytes(url: String): Result<ByteArray> {
        return try {
            val response = httpClient.get(url)
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception("Download failed (${response.status.value})"))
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

    private fun errorMessage(raw: String): String = runCatching {
        json.decodeFromString<BffErrorResponse>(raw).displayMessage()
    }.getOrElse { "Request failed" }
}
