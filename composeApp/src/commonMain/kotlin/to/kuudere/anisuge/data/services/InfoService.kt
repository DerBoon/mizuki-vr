package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyProjectRAuth
import com.r3ap3redit.anisurgex.data.services.DebugCaptureManager
import com.r3ap3redit.anisurgex.data.models.AnimeDetails
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.EpisodeListResponse
import com.r3ap3redit.anisurgex.data.models.RecommendationsResponse
import com.r3ap3redit.anisurgex.data.models.SuzuEmbedStream
import com.r3ap3redit.anisurgex.data.models.BffWatchProgressResponse
import com.r3ap3redit.anisurgex.data.models.AnimeThemesResponse
import com.r3ap3redit.anisurgex.data.models.AnimeThemeItem
import com.r3ap3redit.anisurgex.data.models.WatchInfoResponse
import com.r3ap3redit.anisurgex.data.services.builtin.MegaPlayStreamResolver
import com.r3ap3redit.anisurgex.utils.currentTimeMillis

class InfoService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val megaPlayResolver by lazy { MegaPlayStreamResolver(httpClient) }
    suspend fun getAnimeThemes(anilistId: Int): AnimeThemesResponse? {
        if (anilistId <= 0) return null
        // 1. Try Anisurge BFF endpoint
        try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/anime-themes/$anilistId")
            if (response.status.value in 200..299) {
                val data = response.body<AnimeThemesResponse>()
                if (data.themes.isNotEmpty()) {
                    return data.copy(themes = deduplicateThemes(data.themes))
                }
            }
        } catch (e: Exception) {
            println("[InfoService] getAnimeThemes BFF error: ${e.message}")
        }

        // 2. Direct api.animethemes.moe fallback
        return try {
            val url = "https://api.animethemes.moe/anime?filter[has]=resources&filter[site]=AniList&filter[external_id]=$anilistId&fields[anime]=name&fields[video]=id,basename,link,tags,resolution&fields[audio]=id,basename,link,size&include=animethemes.animethemeentries.videos,animethemes.animethemeentries.videos.audio,animethemes.song,animethemes.song.artists"
            val response = httpClient.get(url)
            if (response.status.value !in 200..299) return null
            val bodyText = response.bodyAsText()
            val jsonRoot = kotlinx.serialization.json.Json.parseToJsonElement(bodyText) as? kotlinx.serialization.json.JsonObject ?: return null
            val animeList = jsonRoot["anime"] as? kotlinx.serialization.json.JsonArray ?: return null
            val animeObj = animeList.firstOrNull() as? kotlinx.serialization.json.JsonObject ?: return null
            val animeName = (animeObj["name"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "AniList $anilistId"
            val animethemes = animeObj["animethemes"] as? kotlinx.serialization.json.JsonArray ?: return AnimeThemesResponse(anilistId, animeName, emptyList())

            val items = mutableListOf<AnimeThemeItem>()
            animethemes.forEachIndexed { index, el ->
                val themeObj = el as? kotlinx.serialization.json.JsonObject ?: return@forEachIndexed
                val typeRaw = (themeObj["type"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.uppercase() ?: "IN"
                val type = if (typeRaw == "OP" || typeRaw == "ED") typeRaw else "IN"
                val sequence = (themeObj["sequence"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                val songObj = themeObj["song"] as? kotlinx.serialization.json.JsonObject
                val songTitle = (songObj?.get("title") as? kotlinx.serialization.json.JsonPrimitive)?.content
                    ?: "$type ${sequence ?: (index + 1)}"
                val artistsArray = songObj?.get("artists") as? kotlinx.serialization.json.JsonArray
                val artists = artistsArray?.mapNotNull { (it as? kotlinx.serialization.json.JsonObject)?.get("name")?.let { p -> (p as? kotlinx.serialization.json.JsonPrimitive)?.content } } ?: emptyList()

                val entries = themeObj["animethemeentries"] as? kotlinx.serialization.json.JsonArray
                val firstEntry = entries?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                val videos = firstEntry?.get("videos") as? kotlinx.serialization.json.JsonArray
                val pickedVideo = videos?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                val videoUrl = (pickedVideo?.get("link") as? kotlinx.serialization.json.JsonPrimitive)?.content
                val audioObj = pickedVideo?.get("audio") as? kotlinx.serialization.json.JsonObject
                val audioUrl = (audioObj?.get("link") as? kotlinx.serialization.json.JsonPrimitive)?.content
                val resolution = (pickedVideo?.get("resolution") as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()

                if (!videoUrl.isNullOrBlank() || !audioUrl.isNullOrBlank()) {
                    items.add(
                        AnimeThemeItem(
                            id = (themeObj["id"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "$type-${sequence ?: (index + 1)}",
                            type = type,
                            sequence = sequence,
                            songTitle = songTitle,
                            artists = artists,
                            videoUrl = videoUrl,
                            audioUrl = audioUrl,
                            resolution = resolution,
                        )
                    )
                }
            }
            AnimeThemesResponse(anilistId, animeName, deduplicateThemes(items))
        } catch (e: Exception) {
            println("[InfoService] getAnimeThemes fallback error: ${e.message}")
            null
        }
    }

    private fun deduplicateThemes(themes: List<AnimeThemeItem>): List<AnimeThemeItem> {
        val result = mutableListOf<AnimeThemeItem>()
        // Group strictly by type (OP / ED / IN) and sequence number
        val byTypeAndSeq = themes.groupBy { "${it.type.uppercase()}-${it.sequence ?: it.id}" }
        for ((_, group) in byTypeAndSeq) {
            val best = group.maxByOrNull { item ->
                var score = 0
                val lowerTitle = item.songTitle.lowercase()
                if (lowerTitle.contains("theme") || lowerTitle.startsWith("op ") || lowerTitle.startsWith("ed ")) {
                    score -= 50
                }
                if (item.artists.isNotEmpty() && item.artists.any { it.isNotBlank() }) {
                    score += 200
                }
                if (!item.audioUrl.isNullOrBlank()) score += 50
                if (!item.videoUrl.isNullOrBlank()) score += 25
                score += (item.resolution ?: 0)
                score
            }
            if (best != null) {
                result.add(best)
            }
        }
        return result.sortedWith(compareBy<AnimeThemeItem>({ it.type }, { it.sequence ?: Int.MAX_VALUE }))
    }

    private data class CachedVideoStream(
        val storedAtMs: Long,
        val response: BatchScrapeResponse,
    )

    private val videoStreamCache = mutableMapOf<String, CachedVideoStream>()
    private val videoStreamCacheLock = Mutex()
    private val videoStreamCacheTtlMs = 3 * 60 * 1000L
    private val flixIpCacheLock = Mutex()
    private var flixIpCache: Pair<String, Long>? = null
    private val flixIpCacheTtlMs = 10 * 60 * 1000L

    suspend fun getAnimeDetails(
        slug: String,
        includeEpisodes: Boolean = true,
    ): AnimeDetails? {
        return try {
            val stored = sessionStore.get()
            val response = httpClient.projectRGet("/anime/$slug") {
                parameter("include_episodes", includeEpisodes)
                if (stored != null) applyProjectRAuth(stored)
            }
            if (response.status.value !in 200..299) return null
            val details = response.body<AnimeDetails>()
            details
        } catch (e: Exception) {
            System.err.println("[InfoService] getAnimeDetails error for slug=$slug: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    suspend fun getEpisodes(
        slug: String,
        limit: Int = 30,
        offset: Int = 0,
        filler: Boolean = true,
        recap: Boolean = true,
    ): EpisodeListResponse? {
        return try {
            val response = httpClient.projectRGet("/anime/$slug/episodes") {
                parameter("limit", limit)
                if (offset > 0) parameter("offset", offset)
                parameter("filler", filler)
                parameter("recap", recap)
            }
            response.body<EpisodeListResponse>()
        } catch (e: Exception) {
            println("[InfoService] getEpisodes error: ${e.message}")
            null
        }
    }

    suspend fun getWatchInfo(
        slug: String,
        ep: String? = null,
        nid: String? = null,
        tz: String? = null,
    ): WatchInfoResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val response = httpClient.projectRGet("/watch/$slug") {
                applyProjectRAuth(stored)
                ep?.let { parameter("ep", it) }
                nid?.let { parameter("nid", it) }
                tz?.let { parameter("tz", it) }
            }
            if (response.status.value !in 200..299) return null
            response.body<WatchInfoResponse>()
        } catch (e: Exception) {
            println("[InfoService] getWatchInfo error: ${e.message}")
            null
        }
    }

    suspend fun getRecommendations(slug: String): RecommendationsResponse? {
        return try {
            val response = httpClient.projectRGet("/anime/$slug/recommendations")
            response.body<RecommendationsResponse>()
        } catch (e: Exception) {
            println("[InfoService] getRecommendations error: ${e.message}")
            null
        }
    }

    /**
     * @param malId optional MAL id for MegaPlay `/stream/mal/...` fallback on the inbuilt
     * `anikoto-m3` path when AniList mapping is missing.
     */
    suspend fun getVideoStream(
        anilistId: Int,
        episodeNumber: Int,
        server: String,
        malId: Int? = null,
        requestedLanguage: String? = null,
    ): BatchScrapeResponse? {
        DebugCaptureManager.log("InfoService", "getVideoStream anilistId=$anilistId ep=$episodeNumber server=$server", "info")
        val normalizedServer = server.lowercase().removeSuffix("-dub").removeSuffix(":dub")
        // flix JWT and HD-2 tokens are IP-bound — without a public IP the playlist never opens.
        val clientIp = if (needsPublicClientIp(normalizedServer)) {
            resolveFlixClientIp(forceRefresh = false) ?: "0.0.0.0"
        } else {
            null
        }
        if (needsPublicClientIp(normalizedServer)) {
            println(
                "[InfoService] $normalizedServer using clientIp=${clientIp ?: "0.0.0.0"} for anilistId=$anilistId " +
                    "ep=$episodeNumber source=$normalizedServer",
            )
        }
        val cacheKey = buildString {
            append(anilistId)
            append(':')
            append(episodeNumber)
            append(':')
            append(normalizedServer)
            if (MegaPlayStreamResolver.isBuiltinSource(normalizedServer) && malId != null && malId > 0) {
                append(":mal:")
                append(malId)
            }
            if (!clientIp.isNullOrBlank()) {
                append(':')
                append(clientIp)
            }
        }
        val now = currentTimeMillis()
        videoStreamCacheLock.withLock {
            videoStreamCache[cacheKey]
                ?.takeIf { now - it.storedAtMs <= videoStreamCacheTtlMs && it.response.hasUsableStreams(requestedLanguage, now) }
                ?.response
        }?.let { return it }

        var nativeFallback: BatchScrapeResponse? = null
        // Inbuilt default: resolve MegaPlay on-device first (scraper independence), then batch_scrape.
        if (MegaPlayStreamResolver.isBuiltinSource(normalizedServer)) {
            val native = try {
                megaPlayResolver.resolveBatch(anilistId, episodeNumber, malId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[InfoService] MegaPlay native resolve error: ${e.message}")
                null
            }
            nativeFallback = native?.takeIf { it.hasUsableStreams(null, currentTimeMillis()) }
            val nativeHasStream = native?.hasUsableStreams(requestedLanguage, currentTimeMillis()) == true
            if (native != null && nativeHasStream) {
                println(
                    "[InfoService] anikoto-m3 native MegaPlay ok anilistId=$anilistId ep=$episodeNumber " +
                        "sub=${native.sub?.streams?.size ?: 0} dub=${native.dub?.streams?.size ?: 0}",
                )
                if (native.hasUsableStreams("sub", currentTimeMillis()) && native.hasUsableStreams("dub", currentTimeMillis())) {
                    cacheVideoStream(cacheKey, native)
                    return native
                }
                // Complete a partial native result from the shared API before offering a language switch.
            }
            println(
                "[InfoService] anikoto-m3 native miss — falling back to batch_scrape " +
                    "anilistId=$anilistId ep=$episodeNumber",
            )
        }

        val scraped = try {
            kotlinx.coroutines.withTimeoutOrNull(5_500L) {
                val response = httpClient.get(AppComponent.STREAMING_URL) {
                    parameter("action", "batch_scrape")
                    parameter("anilistId", anilistId)
                    parameter("episode", episodeNumber)
                    parameter("source", normalizedServer)
                    parameter("ip", clientIp ?: "0.0.0.0")
                }
                response.body<BatchScrapeResponse>()
            }?.also { body ->
                val subCount = body.sub?.streams?.size ?: 0
                val dubCount = body.dub?.streams?.size ?: 0
                DebugCaptureManager.log("InfoService", "batch_scrape ok anilistId=$anilistId ep=$episodeNumber server=$normalizedServer subStreams=$subCount dubStreams=$dubCount", "info")
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("[InfoService] getVideoStream error: ${e.message}")
            val detail = e.message.orEmpty()
            // A host that will not resolve is the user's network, and each server probe
            // reports it again: keep one report per host instead of one per episode/server.
            val unresolvableHost = detail.contains("Unable to resolve host") ||
                detail.contains("No address associated with hostname")
            DebugCaptureManager.log(
                "InfoService",
                "batch_scrape error anilistId=$anilistId ep=$episodeNumber server=$normalizedServer: $detail",
                "error",
                sentryMessage = if (unresolvableHost) "batch_scrape network error: $detail" else null,
            )
            null
        }
        val result = mergeStreamResponses(scraped, nativeFallback, currentTimeMillis())
        result?.let { cacheVideoStream(cacheKey, it) }
        return result
    }

    private suspend fun cacheVideoStream(cacheKey: String, body: BatchScrapeResponse) {
        if (!body.hasUsableStreams(null, currentTimeMillis())) return
        videoStreamCacheLock.withLock {
            videoStreamCache[cacheKey] = CachedVideoStream(currentTimeMillis(), body)
            if (videoStreamCache.size > 40) {
                videoStreamCache.minByOrNull { it.value.storedAtMs }?.key?.let(videoStreamCache::remove)
            }
        }
    }

    private val ipServices = listOf(
        "https://api.ipify.org",
        "https://ifconfig.me/ip",
        "https://icanhazip.com",
        "https://checkip.amazonaws.com",
        "https://ipinfo.io/ip",
    )

    private suspend fun fetchIp(service: String): String? = try {
        val raw = httpClient.get(service).bodyAsText()
        val ip = raw.trim().trim('\r', '\n', ' ', '\t')
        val isUsable = ip.isNotBlank() &&
                ip != "127.0.0.1" && ip != "0.0.0.0" &&
                !ip.startsWith("127.") &&
                !ip.startsWith("192.168.") &&
                !ip.startsWith("10.") &&
                !ip.startsWith("172.16.") && !ip.startsWith("172.17.") && !ip.startsWith("172.18.") &&
                !ip.startsWith("172.19.") && !ip.startsWith("172.20.") && !ip.startsWith("172.21.") &&
                !ip.startsWith("172.22.") && !ip.startsWith("172.23.") && !ip.startsWith("172.24.") &&
                !ip.startsWith("172.25.") && !ip.startsWith("172.26.") && !ip.startsWith("172.27.") &&
                !ip.startsWith("172.28.") && !ip.startsWith("172.29.") && !ip.startsWith("172.30.") &&
                !ip.startsWith("172.31.")
        if (!isUsable && ip.isNotBlank()) {
            println("[InfoService] resolveFlixClientIp $service returned unusable: ${ip.take(32)}")
        }
        ip.takeIf { isUsable }
    } catch (e: Exception) {
        println("[InfoService] resolveFlixClientIp $service error: ${e.message}")
        null
    }

    private fun needsPublicClientIp(server: String): Boolean {
        val id = server.lowercase().removeSuffix("-dub").removeSuffix(":dub")
        return id == "flix" || id == "flix-if" || id == "hd2" || id == "hd-2"
    }

    private fun isIpBoundCacheKey(key: String): Boolean {
        return key.contains(":flix") || key.contains(":hd2") || key.contains(":hd-2")
    }

    /** Drop IP-bound stream cache (flix / HD-2) after a failed open so the next try rebinds a fresh token. */
    suspend fun invalidateFlixStreamCache(anilistId: Int? = null, episodeNumber: Int? = null) {
        videoStreamCacheLock.withLock {
            if (anilistId == null) {
                videoStreamCache.keys.filter(::isIpBoundCacheKey).toList().forEach(videoStreamCache::remove)
            } else {
                val prefix = buildString {
                    append(anilistId)
                    append(':')
                    if (episodeNumber != null) {
                        append(episodeNumber)
                        append(':')
                    }
                }
                videoStreamCache.keys
                    .filter { it.startsWith(prefix) && isIpBoundCacheKey(it) }
                    .toList()
                    .forEach(videoStreamCache::remove)
            }
        }
        flixIpCacheLock.withLock { flixIpCache = null }
    }

    private suspend fun resolveFlixClientIp(forceRefresh: Boolean = false): String? {
        val now = currentTimeMillis()
        if (!forceRefresh) {
            flixIpCacheLock.withLock {
                flixIpCache?.takeIf { now - it.second <= flixIpCacheTtlMs }?.first
            }?.let { return it }
        }

        // First pass
        var ip = ipServices.firstNotNullOfOrNull { fetchIp(it) }

        // Second pass (some ip services can be flaky on mobile)
        if (ip.isNullOrBlank()) {
            kotlinx.coroutines.delay(300)
            ip = ipServices.firstNotNullOfOrNull { fetchIp(it) }
        }

        // Third pass with shuffled order
        if (ip.isNullOrBlank()) {
            kotlinx.coroutines.delay(400)
            ip = ipServices.shuffled().firstNotNullOfOrNull { fetchIp(it) }
        }

        if (!ip.isNullOrBlank()) {
            flixIpCacheLock.withLock {
                flixIpCache = ip to currentTimeMillis()
            }
            println("[InfoService] resolveFlixClientIp success: ${ip.take(8)}... (len=${ip.length})")
        } else {
            println("[InfoService] resolveFlixClientIp FAILED — all services returned null or private IP")
        }
        return ip
    }

    suspend fun fetchSuzuEmbedStreams(embedUrl: String): List<SuzuEmbedStream>? {
        return try {
            val response = httpClient.get(embedUrl)
            response.body<List<SuzuEmbedStream>>()
        } catch (e: Exception) {
            println("[InfoService] fetchSuzuEmbedStreams error: ${e.message}")
            null
        }
    }

    suspend fun prewarmStreamUrl(url: String) {
        try {
            httpClient.head(url)
        } catch (_: Exception) {
        }
    }

    suspend fun saveProgress(
        animeId: String,
        anilistId: Int? = null,
        malId: Int? = null,
        episodeId: String,
        currentTime: Double,
        duration: Double,
        server: String,
        language: String = "sub",
    ): BffWatchProgressResponse? {
        return try {
            val stored = sessionStore.get() ?: return null
            val payload = buildJsonObject {
                put("animeId", animeId)
                anilistId?.takeIf { it > 0 }?.let { put("anilistId", it) }
                malId?.takeIf { it > 0 }?.let { put("malId", it) }
                put("episodeId", episodeId)
                put("currentTime", currentTime)
                put("duration", duration)
                put("server", server)
                put("language", language)
            }
            val response = httpClient.post("${AnisurgeApi.v1Base}/watch/progress") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            if (response.status.value in 200..299) {
                response.body<BffWatchProgressResponse>()
            } else {
                val errBody = runCatching { response.body<String>() }.getOrNull()
                println(
                    "[InfoService] saveProgress failed HTTP ${response.status.value} " +
                            "anime=$animeId $episodeId: $errBody",
                )
                null
            }
        } catch (e: Exception) {
            println("[InfoService] saveProgress error anime=$animeId $episodeId: ${e.message}")
            null
        }
    }

    /**
     * When a batch_scrape response returns a single "auto" quality pointing to a master .m3u8,
     * fetch that playlist and extract per-resolution variant streams as individual quality entries
     * so the user can pick 360p/720p/1080p instead of just "auto" (and downloads inherit quality
     * selection as well).
     */
    suspend fun fetchHlsVariantQualities(masterUrl: String, headers: Map<String, String>?): List<Pair<String, String>> {
        return try {
            val response = httpClient.get(masterUrl) {
                headers?.forEach { (k, v) -> header(k, v) }
                header(
                    "User-Agent", headers?.get("User-Agent")
                        ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                )
            }
            // flixcloud may serve the master XOR-masked (embed-flow tokens); decode before parsing.
            val rawBody = response.bodyAsText()
            val body = HlsPngTsStrip.flixMaskedPlaylistToPlain(rawBody) ?: rawBody
            if (!body.trimStart().startsWith("#EXTM3U", ignoreCase = true)) return emptyList()
            HlsPngTsStrip.parseHlsVariantQualities(body, masterUrl)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("[InfoService] fetchHlsVariantQualities error for $masterUrl: ${e.message}")
            emptyList()
        }
    }

    suspend fun reportMegaplayMissing(anilistId: Int, episodeNumber: Int): Boolean {
        if (anilistId <= 0 || episodeNumber <= 0) return false
        return try {
            val payload = buildJsonObject {
                put("id_type", "AniList")
                put("external_id", anilistId)
                put("episode", episodeNumber.toString())
                put("message", "Missing AniList title reported from my app")
            }
            val response = httpClient.post("https://megaplay.buzz/api/mapping-request") {
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            val ok = response.status.value in 200..299
            if (!ok) {
                val errBody = runCatching { response.body<String>() }.getOrNull()
                println("[InfoService] reportMegaplayMissing failed HTTP ${response.status.value}: $errBody")
            }
            ok
        } catch (e: Exception) {
            println("[InfoService] reportMegaplayMissing error anilist=$anilistId episode=$episodeNumber: ${e.message}")
            false
        }
    }
}
