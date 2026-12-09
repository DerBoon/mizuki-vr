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
import com.r3ap3redit.anisurgex.data.models.BffAnimeGuessAnswerRequest
import com.r3ap3redit.anisurgex.data.models.BffAnimeGuessAnswerResponse
import com.r3ap3redit.anisurgex.data.models.BffAnimeGuessHintResponse
import com.r3ap3redit.anisurgex.data.models.BffAnimeGuessStartRequest
import com.r3ap3redit.anisurgex.data.models.BffAnimeGuessStartResponse
import com.r3ap3redit.anisurgex.data.models.BffCoinFlipRequest
import com.r3ap3redit.anisurgex.data.models.BffCoinFlipResponse
import com.r3ap3redit.anisurgex.data.models.BffCrashCashoutResponse
import com.r3ap3redit.anisurgex.data.models.BffCrashStartRequest
import com.r3ap3redit.anisurgex.data.models.BffCrashStartResponse
import com.r3ap3redit.anisurgex.data.models.BffEmptyGameRequest
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.BffGameIdRequest
import com.r3ap3redit.anisurgex.data.models.BffGameStatusResponse
import com.r3ap3redit.anisurgex.data.models.BffHigherLowerAnswerRequest
import com.r3ap3redit.anisurgex.data.models.BffHigherLowerAnswerResponse
import com.r3ap3redit.anisurgex.data.models.BffHigherLowerStartResponse
import com.r3ap3redit.anisurgex.data.models.BffMinesCashoutResponse
import com.r3ap3redit.anisurgex.data.models.BffMinesCreateRequest
import com.r3ap3redit.anisurgex.data.models.BffMinesCreateResponse
import com.r3ap3redit.anisurgex.data.models.BffMinesRevealRequest
import com.r3ap3redit.anisurgex.data.models.BffMinesRevealResponse
import com.r3ap3redit.anisurgex.data.models.BffTriviaAnswerRequest
import com.r3ap3redit.anisurgex.data.models.BffTriviaAnswerResponse
import com.r3ap3redit.anisurgex.data.models.BffTriviaStartResponse
import com.r3ap3redit.anisurgex.data.models.BffWheelSpinRequest
import com.r3ap3redit.anisurgex.data.models.BffWheelSpinResponse
import com.r3ap3redit.anisurgex.data.models.BffRetroAiRequest
import com.r3ap3redit.anisurgex.data.models.BffRetroAiResponse
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class BffGamesService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchStatus(): Result<BffGameStatusResponse> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/games/status") {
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

    suspend fun spinWheel(freeSpin: Boolean = true): Result<BffWheelSpinResponse> =
        postJson("/games/wheel/spin", BffWheelSpinRequest(freeSpin = freeSpin))

    suspend fun flipCoin(bet: Int, choice: String): Result<BffCoinFlipResponse> =
        postJson("/games/coin-flip", BffCoinFlipRequest(bet = bet, choice = choice))

    suspend fun createMines(bet: Int): Result<BffMinesCreateResponse> =
        postJson("/games/mines/create", BffMinesCreateRequest(bet = bet))

    suspend fun revealMinesTile(gameId: String, tileIndex: Int): Result<BffMinesRevealResponse> =
        postJson("/games/mines/reveal", BffMinesRevealRequest(gameId = gameId, tileIndex = tileIndex))

    suspend fun cashoutMines(gameId: String): Result<BffMinesCashoutResponse> =
        postJson("/games/mines/cashout", BffGameIdRequest(gameId = gameId))

    suspend fun startCrash(bet: Int): Result<BffCrashStartResponse> =
        postJson("/games/crash/start", BffCrashStartRequest(bet = bet))

    suspend fun cashoutCrash(gameId: String): Result<BffCrashCashoutResponse> =
        postJson("/games/crash/cashout", BffGameIdRequest(gameId = gameId))

    suspend fun startHigherLower(): Result<BffHigherLowerStartResponse> =
        postJson("/games/higher-lower/start", BffEmptyGameRequest)

    suspend fun answerHigherLower(gameId: String, answer: String): Result<BffHigherLowerAnswerResponse> =
        postJson("/games/higher-lower/answer", BffHigherLowerAnswerRequest(gameId = gameId, answer = answer))

    suspend fun startAnimeGuess(mode: String): Result<BffAnimeGuessStartResponse> =
        postJson("/games/guess/start", BffAnimeGuessStartRequest(mode = mode))

    suspend fun revealAnimeGuessHint(gameId: String): Result<BffAnimeGuessHintResponse> =
        postJson("/games/guess/hint", BffGameIdRequest(gameId = gameId))

    suspend fun answerAnimeGuess(gameId: String, answer: String = "", animeId: String? = null): Result<BffAnimeGuessAnswerResponse> =
        postJson("/games/guess/answer", BffAnimeGuessAnswerRequest(gameId = gameId, answer = answer, animeId = animeId))

    suspend fun startTrivia(): Result<BffTriviaStartResponse> =
        postJson("/games/trivia/start", BffEmptyGameRequest)

    suspend fun answerTrivia(gameId: String, choiceIndex: Int): Result<BffTriviaAnswerResponse> =
        postJson("/games/trivia/answer", BffTriviaAnswerRequest(gameId = gameId, choiceIndex = choiceIndex))

    suspend fun queryRetroAi(message: String): Result<BffRetroAiResponse> =
        postJson("/games/retro-ai", com.r3ap3redit.anisurgex.data.models.BffRetroAiRequest(message = message))

    private suspend inline fun <reified Request : Any, reified Response : Any> postJson(
        path: String,
        request: Request,
    ): Result<Response> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}$path") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(request)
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

    private fun errorMessage(body: String): String {
        return runCatching {
            json.decodeFromString<BffErrorResponse>(body).error
        }.getOrNull() ?: body.ifBlank { "Request failed" }
    }
}
