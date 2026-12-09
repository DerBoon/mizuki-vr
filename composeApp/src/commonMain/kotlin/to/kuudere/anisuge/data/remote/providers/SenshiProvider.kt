package com.r3ap3redit.anisurgex.data.remote.providers

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Senshi (senshi.live) — pure JSON provider keyed directly by MyAnimeList ID.
 */
class SenshiProvider(private val httpClient: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getStreamForAnime(
        malId: Int?,
        episode: Int,
        audio: String = "sub",
    ): NativeStreamItem? = withContext(Dispatchers.Default) {
        if (malId == null || malId <= 0) return@withContext null

        val embedsUrl = "$BASE/episode-embeds/$malId/$episode"
        val text = runCatching { getText(embedsUrl) }.getOrNull() ?: return@withContext null
        val embeds = (runCatching { json.parseToJsonElement(text) as? JsonArray }.getOrNull())
            .orEmpty().mapNotNull { it as? JsonObject }

        if (embeds.isEmpty()) return@withContext null

        val isDubReq = audio.lowercase() == "dub"
        val source = embeds.firstOrNull { isDubEmbed(it) == isDubReq }
            ?: embeds.firstOrNull()
            ?: return@withContext null

        val hlsUrl = source.string("url")?.takeIf(String::isNotBlank)
            ?: source.string("server2")?.takeIf(String::isNotBlank)
            ?: source.string("serverFM")?.takeIf(String::isNotBlank)
            ?: return@withContext null

        val maskedBase = source.string("masked_base_url")?.trimEnd('/')
        val subs = if (!maskedBase.isNullOrBlank()) {
            fetchSidecarSubtitles(maskedBase, audio)
        } else emptyList()

        NativeStreamItem(
            url = hlsUrl,
            type = if (hlsUrl.contains(".m3u8")) "hls" else "embed",
            quality = "Senshi Stream",
            referer = "$BASE/",
            subtitles = subs,
        )
    }

    private suspend fun fetchSidecarSubtitles(base: String, audio: String): List<NativeSubtitleItem> {
        val prefix = if (audio == "dub") "dub" else "sub"
        val fileMoon = fetchSidecar("$base/${prefix}_filemoon.json", base)
        if (fileMoon.isNotEmpty()) return fileMoon
        return fetchSidecar("$base/${prefix}_artplayer.json", base)
    }

    private suspend fun fetchSidecar(url: String, base: String): List<NativeSubtitleItem> {
        val text = runCatching { getText(url) }.getOrNull() ?: return emptyList()
        val array = (runCatching { json.parseToJsonElement(text) as? JsonArray }.getOrNull()).orEmpty()
        return array.mapNotNull { it as? JsonObject }.mapNotNull { item ->
            val raw = item.string("src") ?: item.string("url") ?: return@mapNotNull null
            if (raw.isBlank() || raw.equals("none", ignoreCase = true)) return@mapNotNull null
            val fullUrl = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "$base/$raw"
            val label = item.string("label") ?: item.string("html") ?: "English"
            NativeSubtitleItem(fullUrl, label, "en")
        }.distinctBy { it.url }
    }

    private fun isDubEmbed(embed: JsonObject): Boolean =
        embed.string("status").equals("dub", ignoreCase = true)

    private suspend fun getText(url: String): String {
        val response = httpClient.get(url) {
            header("User-Agent", USER_AGENT)
            header("Referer", "$BASE/")
            header("Accept", "application/json, */*")
        }
        if (!response.status.isSuccess()) error("HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

    companion object {
        private const val BASE = "https://senshi.live"
        private const val USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64; rv:146.0) Gecko/20100101 Firefox/146.0"
    }
}
