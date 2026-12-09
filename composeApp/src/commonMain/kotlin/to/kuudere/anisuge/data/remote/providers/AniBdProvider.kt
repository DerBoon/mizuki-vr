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
 * AniBD (epeng.animeapps.top) — pure JSON provider keyed directly by AniList ID.
 */
class AniBdProvider(private val httpClient: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    data class Group(val audio: String, val episodes: Map<Int, String>)

    suspend fun getStreamForAnime(
        anilistId: Int?,
        titles: List<String>,
        episode: Int,
        audio: String = "sub",
    ): NativeStreamItem? = withContext(Dispatchers.Default) {
        if (anilistId == null || anilistId <= 0) return@withContext null

        val groups = runCatching { fetchGroups(anilistId) }.getOrNull() ?: return@withContext null
        val targetAudio = if (audio == "dub") "dub" else "sub"
        val link = groups.filter { it.audio == targetAudio }
            .firstNotNullOfOrNull { it.episodes[episode] }
            ?: groups.firstNotNullOfOrNull { it.episodes[episode] }
            ?: return@withContext null

        val apilinkUrl = "$BASE/apilink.php?data=$link"
        val apilinkJson = runCatching { getText(apilinkUrl, "$BASE/") }.getOrNull() ?: return@withContext null

        val players = (runCatching { json.parseToJsonElement(apilinkJson) as? JsonArray }.getOrNull())
            .orEmpty().mapNotNull { entry ->
                val obj = entry as? JsonObject ?: return@mapNotNull null
                val url = (obj["link"] as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
                    ?: return@mapNotNull null
                val server = (obj["server"] as? JsonPrimitive)?.contentOrNull ?: "AniBD"
                server to url
            }

        if (players.isEmpty()) return@withContext null

        val subs = mutableListOf<NativeSubtitleItem>()
        for ((server, playerUrl) in players.take(3)) {
            val origin = getOrigin(playerUrl)
            val html = runCatching { getText(playerUrl, "$origin/") }.getOrDefault("")
            val hls = parseVideoUrl(html, origin)
            if (hls != null) {
                subs += parseTrackSubtitles(html)
                return@withContext NativeStreamItem(
                    url = hls,
                    type = "hls",
                    quality = "AniBD $server",
                    referer = "$origin/",
                    subtitles = subs,
                )
            }
        }
        null
    }

    private suspend fun fetchGroups(anilistId: Int): List<Group> {
        val url = "$BASE/api2.php?epid=$anilistId"
        val text = getText(url, "$BASE/")
        val root = json.parseToJsonElement(text) as? JsonArray ?: return emptyList()
        return root.mapNotNull { it as? JsonObject }.map { group ->
            val name = (group["server_name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val audioKind = if (name.contains("dub", ignoreCase = true)) "dub" else "sub"
            val epMap = (group["server_data"] as? JsonArray).orEmpty()
                .mapNotNull { it as? JsonObject }
                .mapNotNull { ep ->
                    fun field(key: String): String? = (ep[key] as? JsonPrimitive)?.contentOrNull
                    val num = (field("name") ?: field("slug"))?.toIntOrNull()?.takeIf { it >= 1 }
                        ?: return@mapNotNull null
                    val lk = field("link")?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                    num to lk
                }.toMap()
            Group(audioKind, epMap)
        }.filter { it.episodes.isNotEmpty() }
    }

    private suspend fun getText(url: String, referer: String): String {
        val response = httpClient.get(url) {
            header("User-Agent", USER_AGENT)
            header("Referer", referer)
            header("Accept", "application/json, text/html, */*")
        }
        if (!response.status.isSuccess()) error("HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    private fun parseVideoUrl(html: String, origin: String): String? {
        val raw = Regex("""videoUrl\s*:\s*"([^"]+)"""").find(html)?.groupValues?.get(1) ?: return null
        return when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            raw.startsWith("/") -> "$origin$raw"
            else -> "$origin/$raw"
        }
    }

    private fun parseTrackSubtitles(html: String): List<NativeSubtitleItem> {
        val block = Regex("""tracks\s*:\s*\[([\s\S]*?)\]""").find(html)?.groupValues?.get(1) ?: return emptyList()
        return Regex("""\{[^{}]*\}""").findAll(block).mapNotNull { entry ->
            fun field(name: String): String? =
                Regex(""""$name"\s*:\s*"([^"]*)"""").find(entry.value)?.groupValues?.get(1)
            val file = field("file")?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
            val label = field("label")?.takeIf(String::isNotBlank) ?: "English"
            NativeSubtitleItem(file, label, "en")
        }.distinctBy { it.url }.toList()
    }

    private fun getOrigin(url: String): String {
        val scheme = url.substringBefore("://", "https")
        val host = url.substringAfter("://", "").substringBefore('/')
        return "$scheme://$host"
    }

    companion object {
        private const val BASE = "https://epeng.animeapps.top"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
