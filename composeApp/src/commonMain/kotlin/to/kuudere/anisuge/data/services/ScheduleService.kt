package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import com.r3ap3redit.anisurgex.data.models.ScheduleApiResponse
import kotlinx.coroutines.CancellationException

class ScheduleService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    suspend fun fetchSchedule(
        tz: String = "UTC",
        year: Int? = null,
        month: Int? = null,
    ): ScheduleApiResponse {
        return try {
            val response = httpClient.projectRGet("/schedule") {
                parameter("tz", tz)
                year?.let { parameter("year", it) }
                month?.let { parameter("month", it) }
            }
            response.body<ScheduleApiResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("[ScheduleService] fetchSchedule error: ${e.message}")
            ScheduleApiResponse()
        }
    }
}
