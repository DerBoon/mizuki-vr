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
import com.r3ap3redit.anisurgex.data.models.BffShopMeResponse
import com.r3ap3redit.anisurgex.data.models.BffShopPurchaseRequest
import com.r3ap3redit.anisurgex.data.models.BffShopPurchaseResponse
import com.r3ap3redit.anisurgex.data.models.BffShopItem
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.models.StickerMeResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class StickerService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchMine(): Result<StickerMeResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/stickers/me") {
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

    suspend fun fetchCatalog(
        catalogLimit: Int = 25,
        catalogOffset: Int = 0,
        sellOnly: Boolean = false,
    ): Result<BffShopMeResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get(
                "${AnisurgeApi.v1Base}/stickers/catalog?catalogLimit=$catalogLimit&catalogOffset=$catalogOffset&sellOnly=$sellOnly&updatedAt=${kotlin.time.Clock.System.now().toEpochMilliseconds()}",
            ) {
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

    suspend fun purchase(itemId: String): Result<BffShopPurchaseResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/stickers/purchase") {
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

    private fun errorMessage(raw: String): String = runCatching {
        json.decodeFromString<BffErrorResponse>(raw).displayMessage()
    }.getOrElse { "Request failed" }
}

fun BffShopItem.toSticker(): Sticker = Sticker(
    id = id,
    name = name,
    description = description,
    mediaType = mediaType,
    assetUrl = assetUrl,
    thumbnailUrl = thumbnailUrl,
    accessMode = accessMode,
    priceCoins = priceCoins,
    owned = owned,
)
