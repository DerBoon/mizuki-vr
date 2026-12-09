package com.r3ap3redit.anisurgex.data.remote.providers

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/**
 * Native scraper for KickAssAnime (kaa.lt) streaming provider.
 */
class KickAssAnimeProvider(private val httpClient: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    data class Show(val slug: String, val title: String)

    suspend fun getStreamForAnime(
        titles: List<String>,
        episode: Int,
        audio: String = "sub",
    ): NativeStreamItem? = withContext(Dispatchers.Default) {
        val cleanTitles = titles.filter(String::isNotBlank).distinct()
        if (cleanTitles.isEmpty()) return@withContext null

        var candidates = emptyList<Show>()
        for (query in cleanTitles) {
            candidates = search(query)
            if (candidates.isNotEmpty()) break
        }
        if (candidates.isEmpty()) return@withContext null

        val chosen = candidates.maxByOrNull { show ->
            cleanTitles.maxOfOrNull { NativeProviderParsers.titleSelectionScore(it, show.title) } ?: 0.0
        } ?: candidates.first()

        val locale = if (audio.lowercase() == "dub") "en-US" else "ja-JP"
        val epsJson = runCatching { getText("$API/show/${chosen.slug}/episodes?ep=$episode&lang=$locale") }.getOrNull()
            ?: return@withContext null

        val epSlug = parseEpisodeSlug(epsJson, episode) ?: return@withContext null
        val detailJson = runCatching { getText("$API/show/${chosen.slug}/episode/ep-$episode-$epSlug") }.getOrNull()
            ?: return@withContext null

        val playerUrl = parseVidStreamingUrl(detailJson) ?: return@withContext null
        val playerId = parsePlayerId(playerUrl) ?: return@withContext null

        val label = if (audio.lowercase() == "dub") "KickAssAnime English" else "KickAssAnime Japanese"
        NativeStreamItem(
            url = "$HLS_BASE/$playerId/master.m3u8",
            type = "hls",
            quality = label,
            referer = "$PLAYER_ORIGIN/",
        )
    }

    private suspend fun search(query: String): List<Show> {
        val body = buildJsonObject { put("query", query) }.toString()
        val response = httpClient.post("$API/fsearch") {
            header("User-Agent", USER_AGENT)
            header("Referer", "$BASE/")
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        if (!response.status.isSuccess()) return emptyList()
        val text = response.bodyAsText()
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return emptyList()
        val result = (root["result"] as? JsonArray).orEmpty()
        return result.mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            val slug = (row["slug"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            val title = (row["title_en"] as? JsonPrimitive)?.contentOrNull
                ?: (row["title"] as? JsonPrimitive)?.contentOrNull
                ?: slug
            Show(slug, title)
        }
    }

    private suspend fun getText(url: String): String {
        val response = httpClient.get(url) {
            header("User-Agent", USER_AGENT)
            header("Referer", "$BASE/")
            header("Accept", "application/json,text/html,*/*")
        }
        if (!response.status.isSuccess()) error("HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    private fun parseEpisodeSlug(epsJson: String, episode: Int): String? {
        val root = runCatching { json.parseToJsonElement(epsJson) as? JsonObject }.getOrNull() ?: return null
        val result = (root["result"] as? JsonArray).orEmpty()
        for (element in result) {
            val row = element as? JsonObject ?: continue
            val num = (row["episode_number"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: continue
            if (num == episode) {
                return (row["slug"] as? JsonPrimitive)?.contentOrNull
            }
        }
        return null
    }

    private fun parseVidStreamingUrl(detailJson: String): String? {
        val root = runCatching { json.parseToJsonElement(detailJson) as? JsonObject }.getOrNull() ?: return null
        val servers = (root["servers"] as? JsonArray).orEmpty()
        for (element in servers) {
            val server = element as? JsonObject ?: continue
            val name = (server["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val src = (server["src"] as? JsonPrimitive)?.contentOrNull
            if (src != null && (name.equals("VidStreaming", true) || src.contains("source=vidstream", true))) {
                return src
            }
        }
        return null
    }

    private fun parsePlayerId(playerUrl: String): String? {
        val query = playerUrl.substringAfter('?', "")
        if (query.isBlank()) return null
        for (pair in query.split('&')) {
            val parts = pair.split('=', limit = 2)
            if (parts.size == 2 && parts[0] == "id" && parts[1].isNotBlank()) {
                return parts[1]
            }
        }
        return null
    }

    companion object {
        private const val BASE = "https://kaa.lt"
        private const val API = "$BASE/api"
        private const val PLAYER_ORIGIN = "https://krussdomi.com"
        private const val HLS_BASE = "https://hls.krussdomi.com/manifest"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }
}
