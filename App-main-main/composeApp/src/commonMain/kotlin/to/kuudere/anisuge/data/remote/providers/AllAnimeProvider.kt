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
import kotlinx.serialization.json.putJsonObject

/**
 * Native scraper for AllAnime streaming provider.
 */
class AllAnimeProvider(private val httpClient: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    data class Show(val id: String, val title: String, val englishTitle: String?)

    suspend fun getStreamForAnime(
        titles: List<String>,
        episode: Int,
        audio: String = "sub",
    ): NativeStreamItem? = withContext(Dispatchers.Default) {
        val cleanTitles = titles.filter(String::isNotBlank).distinct()
        if (cleanTitles.isEmpty()) return@withContext null

        var candidates = emptyList<Show>()
        for (query in cleanTitles) {
            candidates = search(query, audio)
            if (candidates.isNotEmpty()) break
        }
        if (candidates.isEmpty()) return@withContext null

        val chosen = candidates.maxByOrNull { show ->
            cleanTitles.maxOfOrNull {
                maxOf(
                    NativeProviderParsers.titleSelectionScore(it, show.title),
                    NativeProviderParsers.titleSelectionScore(it, show.englishTitle.orEmpty()),
                )
            } ?: 0.0
        } ?: candidates.first()

        val translationType = if (audio.lowercase() == "dub") "dub" else "sub"
        val variables = buildJsonObject {
            put("showId", chosen.id)
            put("translationType", translationType)
            put("episodeString", episode.toString())
        }
        val extensions = buildJsonObject {
            putJsonObject("persistedQuery") {
                put("version", 1)
                put("sha256Hash", EPISODE_HASH)
            }
        }

        val epUrl = "$API_BASE/api?variables=${encodeUri(variables.toString())}&extensions=${encodeUri(extensions.toString())}"
        val response = runCatching {
            httpClient.get(epUrl) {
                header("User-Agent", USER_AGENT)
                header("Referer", REFERER)
                header("Origin", ORIGIN)
            }
        }.getOrNull() ?: return@withContext null

        if (!response.status.isSuccess()) return@withContext null
        val epText = response.bodyAsText()

        val hlsUrl = findHlsUrl(epText) ?: return@withContext null
        NativeStreamItem(
            url = hlsUrl,
            type = "hls",
            quality = "AllAnime High-Speed",
            referer = REFERER,
        )
    }

    private suspend fun search(query: String, audio: String): List<Show> {
        val variables = buildJsonObject {
            putJsonObject("search") {
                put("allowAdult", false)
                put("allowUnknown", false)
                put("query", query)
            }
            put("limit", 20)
            put("page", 1)
            put("translationType", if (audio.lowercase() == "dub") "dub" else "sub")
            put("countryOrigin", "ALL")
        }
        val body = buildJsonObject {
            put("query", SEARCH_QUERY)
            put("variables", variables)
        }.toString()

        val response = runCatching {
            httpClient.post("$API_BASE/api") {
                header("User-Agent", USER_AGENT)
                header("Referer", REFERER)
                header("Origin", ORIGIN)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }.getOrNull() ?: return emptyList()

        if (!response.status.isSuccess()) return emptyList()
        val text = response.bodyAsText()
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return emptyList()
        val edges = (((root["data"] as? JsonObject)?.get("shows") as? JsonObject)?.get("edges") as? JsonArray).orEmpty()

        return edges.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val id = (item["_id"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            val name = (item["name"] as? JsonPrimitive)?.contentOrNull ?: id
            val eng = (item["englishName"] as? JsonPrimitive)?.contentOrNull
            Show(id, name, eng)
        }
    }

    private suspend fun findHlsUrl(jsonText: String): String? {
        val hexMatch = Regex(""""--([a-f0-9]+)"""", RegexOption.IGNORE_CASE).find(jsonText)?.groupValues?.get(1)
        if (hexMatch != null) {
            val clockPath = decodeHexPath(hexMatch)
            if (clockPath.contains("/clock")) {
                val clockUrl = "https://allanime.day$clockPath"
                val clockRes = runCatching {
                    httpClient.get(clockUrl) {
                        header("User-Agent", USER_AGENT)
                        header("Referer", "https://allanime.day/")
                    }
                }.getOrNull()
                if (clockRes?.status?.isSuccess() == true) {
                    val clockText = clockRes.bodyAsText()
                    val direct = Regex("""(https?://[^"']+\.m3u8[^"']*)""", RegexOption.IGNORE_CASE)
                        .find(clockText)?.groupValues?.get(1)
                    if (direct != null) return direct
                }
            }
        }
        return Regex("""(https?://[^"']+\.m3u8[^"']*)""", RegexOption.IGNORE_CASE)
            .find(jsonText)?.groupValues?.get(1)?.replace("\\/", "/")
    }

    private fun decodeHexPath(hex: String): String {
        val hexMap = mapOf(
            "79" to 'A', "7a" to 'B', "7b" to 'C', "7c" to 'D', "7d" to 'E', "7e" to 'F', "7f" to 'G',
            "70" to 'H', "71" to 'I', "72" to 'J', "73" to 'K', "74" to 'L', "75" to 'M', "76" to 'N',
            "77" to 'O', "68" to 'P', "69" to 'Q', "6a" to 'R', "6b" to 'S', "6c" to 'T', "6d" to 'U',
            "6e" to 'V', "6f" to 'W', "60" to 'X', "61" to 'Y', "62" to 'Z', "59" to 'a', "5a" to 'b',
            "5b" to 'c', "5c" to 'd', "5d" to 'e', "5e" to 'f', "5f" to 'g', "50" to 'h', "51" to 'i',
            "52" to 'j', "53" to 'k', "54" to 'l', "55" to 'm', "56" to 'n', "57" to 'o', "48" to 'p',
            "49" to 'q', "4a" to 'r', "4b" to 's', "4c" to 't', "4d" to 'u', "4e" to 'v', "4f" to 'w',
            "40" to 'x', "41" to 'y', "42" to 'z', "08" to '0', "09" to '1', "0a" to '2', "0b" to '3',
            "0c" to '4', "0d" to '5', "0e" to '6', "0f" to '7', "00" to '8', "01" to '9', "15" to '-',
            "16" to '.', "67" to '_', "46" to '~', "02" to ':', "17" to '/', "07" to '?', "1b" to '#',
        )
        return hex.chunked(2).mapNotNull(hexMap::get).joinToString("")
            .replace("/clock", "/clock.json")
    }

    private fun encodeUri(v: String): String = v.replace(" ", "%20").replace("\"", "%22").replace("{", "%7B").replace("}", "%7D")

    companion object {
        private const val API_BASE = "https://api.allanime.day"
        private const val REFERER = "https://allanime.to/"
        private const val ORIGIN = "https://allanime.to"
        private const val EPISODE_HASH = "4a849f7b15a6b0c266858e85f40e06001096"
        private const val SEARCH_QUERY =
            "query(\$search: SearchInput, \$limit: Int, \$page: Int, \$translationType: VaildTranslationTypeEnumType, \$countryOrigin: VaildCountryOriginEnumType) { shows(search: \$search, limit: \$limit, page: \$page, translationType: \$translationType, countryOrigin: \$countryOrigin) { edges { _id name englishName malId availableEpisodes } } }"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }
}
