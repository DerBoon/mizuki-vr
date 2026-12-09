package com.r3ap3redit.anisurgex.data.services.builtin

import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.SkipData
import com.r3ap3redit.anisurgex.data.models.StreamHeaders
import com.r3ap3redit.anisurgex.data.models.StreamInfo
import com.r3ap3redit.anisurgex.data.models.StreamSubtitle
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.currentTimeMillis
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import com.r3ap3redit.anisurgex.data.services.hasUsableStreams
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * In-app MegaPlay resolver (port of scraper `anikoto-m3`).
 *
 * Chain:
 * 1. `GET /stream/ani/{anilistId}/{ep}/{sub|dub}` (or `/stream/mal/...`)
 * 2. Parse `#megaplay-player` `data-id`
 * 3. `GET /stream/getSources?id={dataId}` → master m3u8 + VTT tracks (+ intro/outro)
 *
 * Does **not** call anikotoapi.site (server-side only / rate-limited).
 */
class MegaPlayStreamResolver(
    private val httpClient: HttpClient,
) {
    companion object {
        const val SOURCE_ID = "anikoto-m3"
        private const val BASE = "https://megaplay.buzz"
        private const val UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        private const val CACHE_TTL_MS = 3 * 60 * 1000L
        private const val MAX_CACHE = 64

        private val DATA_ID_REGEX =
            Regex("""id="megaplay-player"[^>]*data-id="(\d+)"""")
        private val DATA_ID_LOOSE_REGEX =
            Regex("""data-id="(\d+)"""")

        fun isBuiltinSource(serverId: String): Boolean =
            serverId.equals(SOURCE_ID, ignoreCase = true) ||
                serverId.equals("$SOURCE_ID-dub", ignoreCase = true)
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private data class CacheEntry(val storedAtMs: Long, val response: BatchScrapeResponse)

    private val cache = mutableMapOf<String, CacheEntry>()
    private val cacheLock = Mutex()

    /**
     * Resolve sub + dub slots for [anilistId] / [episode].
     * On AniList miss for a slot, retries with [malId] when provided.
     */
    suspend fun resolveBatch(
        anilistId: Int,
        episode: Int,
        malId: Int? = null,
    ): BatchScrapeResponse? {
        if (anilistId <= 0 || episode <= 0) return null
        val cacheKey = "ani:$anilistId:ep:$episode:mal:${malId ?: 0}"
        val now = currentTimeMillis()
        cacheLock.withLock {
            cache[cacheKey]
                ?.takeIf { now - it.storedAtMs <= CACHE_TTL_MS && it.response.hasUsableStreams(null, now) }
                ?.response
        }?.let { return it }

        return try {
            coroutineScope {
                val subDeferred = async {
                    withTimeoutOrNull(3_000L) { resolveSlot(
                        anilistId = anilistId,
                        episode = episode,
                        lang = "sub",
                        malId = malId,
                    ) }
                }
                val dubDeferred = async {
                    withTimeoutOrNull(3_000L) { resolveSlot(
                        anilistId = anilistId,
                        episode = episode,
                        lang = "dub",
                        malId = malId,
                    ) }
                }
                val sub = subDeferred.await()
                val dub = dubDeferred.await()
                if (sub == null && dub == null) return@coroutineScope null

                val response = BatchScrapeResponse(
                    sub = sub ?: emptySlot(anilistId, episode, "sub"),
                    dub = dub ?: emptySlot(anilistId, episode, "dub"),
                )
                cacheLock.withLock {
                    cache[cacheKey] = CacheEntry(currentTimeMillis(), response)
                    if (cache.size > MAX_CACHE) {
                        cache.minByOrNull { it.value.storedAtMs }?.key?.let(cache::remove)
                    }
                }
                response
            }
        } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
            println("[MegaPlayStreamResolver] resolveBatch error: ${e.message}")
            null
        }
    }

    private fun emptySlot(anilistId: Int, episode: Int, lang: String) =
        BatchScrapeStreamData(
            providerId = anilistId.toString(),
            episodeId = "$anilistId|$episode|$lang",
            streams = emptyList(),
        )

    private suspend fun resolveSlot(
        anilistId: Int,
        episode: Int,
        lang: String,
        malId: Int?,
    ): BatchScrapeStreamData? {
        resolveFromPath("ani", anilistId, episode, lang)?.let { return it }
        val mal = malId?.takeIf { it > 0 }
        if (mal != null) {
            resolveFromPath("mal", mal, episode, lang)?.let { return it }
        }
        return null
    }

    private suspend fun resolveFromPath(
        kind: String,
        id: Int,
        episode: Int,
        lang: String,
    ): BatchScrapeStreamData? {
        val embedUrl = "$BASE/stream/$kind/$id/$episode/$lang"
        val html = fetchText(
            url = embedUrl,
            accept = "text/html, */*",
            extraHeaders = emptyMap(),
        ) ?: return null
        val dataId = extractDataId(html) ?: return null

        val sourcesUrl = "$BASE/stream/getSources?id=$dataId"
        val sourcesBody = fetchText(
            url = sourcesUrl,
            accept = "application/json, text/plain, */*",
            extraHeaders = mapOf("X-Requested-With" to "XMLHttpRequest"),
        ) ?: return null

        val payload = runCatching {
            json.decodeFromString<MegaPlaySourcesResponse>(sourcesBody)
        }.getOrNull() ?: return null

        val m3u8 = payload.sources?.file?.takeIf { it.isNotBlank() } ?: return null
        val rawTracks = payload.tracks.orEmpty()
        val subtitles = rawTracks.mapNotNull { track ->
            val rawUrl = track.file?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val url = HlsPngTsStrip.resolvePlaylistUrl("$BASE/", rawUrl)
            val label = track.label?.takeIf { it.isNotBlank() } ?: "Unknown"
            println("[MegaPlayResolver] subtitle track: rawUrl=$rawUrl resolved=$url label=$label")
            StreamSubtitle(url = url, label = label)
        }
        if (rawTracks.isNotEmpty()) {
            println("[MegaPlayResolver] tracks=${rawTracks.size} subtitles=${subtitles.size} kind=${kind}/$id ep=$episode lang=$lang")
        }
        val headers = StreamHeaders(
            Referer = "$BASE/",
            userAgent = UA,
        )
        val stream = StreamInfo(
            url = m3u8,
            quality = "auto",
            headers = headers,
            subtitles = subtitles,
        )
        return BatchScrapeStreamData(
            providerId = id.toString(),
            episodeId = "$kind|$id|$episode|$lang",
            streams = listOf(stream),
            intro = payload.intro?.toSkipData(),
            outro = payload.outro?.toSkipData(),
        )
    }

    private suspend fun fetchText(
        url: String,
        accept: String,
        extraHeaders: Map<String, String>,
    ): String? = try {
        val response = httpClient.get(url) {
            header("User-Agent", UA)
            header("Referer", "$BASE/")
            header("Accept", accept)
            extraHeaders.forEach { (k, v) -> header(k, v) }
        }
        if (!response.status.isSuccess()) {
            println("[MegaPlayStreamResolver] HTTP ${response.status} for ${url.takeLast(60)}")
            null
        } else {
            response.bodyAsText()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        println("[MegaPlayStreamResolver] fetch error: ${e.message}")
        null
    }

    private fun extractDataId(html: String): String? {
        DATA_ID_REGEX.find(html)?.groupValues?.getOrNull(1)?.let { return it }
        // Fallback when attribute order differs
        if (html.contains("megaplay-player", ignoreCase = true)) {
            return DATA_ID_LOOSE_REGEX.find(html)?.groupValues?.getOrNull(1)
        }
        return null
    }
}

@Serializable
private data class MegaPlaySourcesResponse(
    val sources: MegaPlaySourceFile? = null,
    val tracks: List<MegaPlayTrack>? = null,
    val intro: MegaPlaySkipRange? = null,
    val outro: MegaPlaySkipRange? = null,
    val server: Int? = null,
)

@Serializable
private data class MegaPlaySourceFile(
    val file: String? = null,
)

@Serializable
private data class MegaPlayTrack(
    val file: String? = null,
    val label: String? = null,
    val kind: String? = null,
    @SerialName("default") val isDefault: Boolean? = null,
)

@Serializable
private data class MegaPlaySkipRange(
    val start: Double? = null,
    val end: Double? = null,
) {
    fun toSkipData(): SkipData? {
        val s = start ?: return null
        val e = end ?: return null
        if (e <= s) return null
        return SkipData(start = s, end = e)
    }
}
