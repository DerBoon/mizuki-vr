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
import com.r3ap3redit.anisurgex.data.models.Bff2faConfirmRequest
import com.r3ap3redit.anisurgex.data.models.Bff2faConfirmResponse
import com.r3ap3redit.anisurgex.data.models.Bff2faDisableRequest
import com.r3ap3redit.anisurgex.data.models.Bff2faSetupRequest
import com.r3ap3redit.anisurgex.data.models.Bff2faSetupResponse
import com.r3ap3redit.anisurgex.data.models.Bff2faStatusResponse
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class TwoFactorService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun parseError(response: io.ktor.client.statement.HttpResponse): String {
        return runCatching {
            json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
        }.getOrElse { "Request failed (${response.status.value})" }
    }

    suspend fun status(): Result<Bff2faStatusResponse> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/me/2fa") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setup(password: String): Result<Bff2faSetupResponse> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/2fa/setup") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(Bff2faSetupRequest(password))
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun confirm(code: String): Result<Bff2faConfirmResponse> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/2fa/confirm") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(Bff2faConfirmRequest(code.trim()))
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun disable(password: String, code: String): Result<Unit> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/2fa/disable") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(Bff2faDisableRequest(password = password, code = code.trim()))
            }
            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun regenerateBackupCodes(code: String): Result<Bff2faConfirmResponse> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/me/2fa/backup-codes/regenerate") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(Bff2faConfirmRequest(code.trim()))
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
