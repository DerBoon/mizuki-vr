package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import java.util.Collections

/**
 * Project-R (ReAnime) API mirrors. The app tries the declared order, skipping
 * hosts that failed recently, and marks a host down on network errors or
 * 502/503/504/524 so the next request goes straight to a healthy mirror.
 */
internal object ProjectRMirrors {
    val hosts = listOf(
        "https://reanime.cz/api/v1",
        "https://api.reanime.wtf/api/v1",
        "https://api.reanime.to/api/v1",
    )

    /** Primary mirror, kept for display/back-compat references. */
    val primary: String get() = hosts.first()

    private const val FAILURE_COOLDOWN_MS = 2 * 60 * 1000L
    private val lastFailure = Collections.synchronizedMap(HashMap<String, Long>())

    fun markFailed(host: String) {
        lastFailure[host] = System.currentTimeMillis()
    }

    fun isHealthy(host: String): Boolean {
        val failedAt = lastFailure[host] ?: return true
        return System.currentTimeMillis() - failedAt > FAILURE_COOLDOWN_MS
    }

    /** Declared order, but hosts that failed within the cooldown move to the back. */
    fun orderedHosts(): List<String> = hosts.sortedBy { if (isHealthy(it)) 0 else 1 }

    fun hostOf(url: String): String? = hosts.firstOrNull { url.startsWith(it) }

    /** True for any Project-R mirror URL (API or media paths). */
    fun isProjectRUrl(url: String): Boolean =
        url.contains("reanime.to") || url.contains("reanime.cz") || url.contains("reanime.wtf")

    private fun mediaOrigin(): String = orderedHosts().first().substringBefore("/api/v1")

    fun mediaUrl(path: String): String {
        val p = if (path.startsWith("/")) path else "/$path"
        return "${mediaOrigin()}$p"
    }

    fun posterUrl(imageUrl: String): String =
        if (imageUrl.startsWith("http")) imageUrl else mediaUrl("/img/poster/$imageUrl")

    fun bannerUrl(imageUrl: String): String =
        if (imageUrl.startsWith("http")) imageUrl else mediaUrl("/img/banner/$imageUrl")
}

private suspend fun HttpClient.projectRRequest(
    path: String,
    attempt: suspend HttpClient.(String) -> HttpResponse,
): HttpResponse {
    var lastResponse: HttpResponse? = null
    var lastError: Throwable? = null
    for (host in ProjectRMirrors.orderedHosts()) {
        try {
            val response = attempt(host)
            if (response.status.value in 502..504 || response.status.value == 524) {
                ProjectRMirrors.markFailed(host)
                lastResponse = response
                println("[ProjectRApi] $host returned ${response.status.value} for $path — trying next mirror")
                continue
            }
            return response
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            ProjectRMirrors.markFailed(host)
            lastError = e
            println("[ProjectRApi] $host failed for $path: ${e.javaClass.simpleName}: ${e.message}")
        }
    }
    // All mirrors failed: surface the last HTTP error response if we got one,
    // otherwise rethrow so callers' existing catch blocks behave as before.
    lastResponse?.let { return it }
    throw lastError ?: IllegalStateException("No Project-R mirror available for $path")
}

internal suspend fun HttpClient.projectRGet(
    path: String,
    block: HttpRequestBuilder.() -> Unit = {},
): HttpResponse = projectRRequest(path) { host -> get("$host$path", block) }

internal suspend fun HttpClient.projectRPost(
    path: String,
    block: HttpRequestBuilder.() -> Unit = {},
): HttpResponse = projectRRequest(path) { host -> post("$host$path", block) }

internal suspend fun HttpClient.projectRPatch(
    path: String,
    block: HttpRequestBuilder.() -> Unit = {},
): HttpResponse = projectRRequest(path) { host -> patch("$host$path", block) }

internal suspend fun HttpClient.projectRDelete(
    path: String,
    block: HttpRequestBuilder.() -> Unit = {},
): HttpResponse = projectRRequest(path) { host -> delete("$host$path", block) }

internal suspend fun HttpClient.projectRPut(
    path: String,
    block: HttpRequestBuilder.() -> Unit = {},
): HttpResponse = projectRRequest(path) { host -> put("$host$path", block) }
