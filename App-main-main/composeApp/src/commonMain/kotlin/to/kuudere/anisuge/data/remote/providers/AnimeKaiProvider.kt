package com.r3ap3redit.anisurgex.data.remote.providers

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Native scraper for AnimeKai (anikai.cc) streaming provider.
 * Supports multi-title searches (English, Romaji, display title).
 */
class AnimeKaiProvider(private val httpClient: HttpClient) {
    data class Card(val slug: String, val title: String)
    data class Server(val language: String, val name: String, val videoUrl: String)

    suspend fun getStreamForAnime(
        titles: List<String>,
        episode: Int,
        audio: String = "sub",
    ): NativeStreamItem? = withContext(Dispatchers.Default) {
        val cleanTitles = titles.filter(String::isNotBlank).distinct()
        if (cleanTitles.isEmpty()) return@withContext null

        val base = MIRRORS.first()
        var cards = emptyList<Card>()
        for (query in cleanTitles) {
            cards = search(base, query)
            if (cards.isNotEmpty()) break
        }
        if (cards.isEmpty()) return@withContext null

        val bestCard = cards.maxByOrNull { card ->
            cleanTitles.maxOfOrNull { NativeProviderParsers.titleSelectionScore(it, card.title) } ?: 0.0
        } ?: cards.first()

        val epUrl = "$base/watch/${bestCard.slug}/ep-$episode"
        val html = runCatching { getPage(epUrl, "$base/") }.getOrNull() ?: return@withContext null

        val servers = parseServers(html)
        if (servers.isEmpty()) return@withContext null

        val targetLang = if (audio == "dub") listOf("dub") else listOf("hsub", "sub", "softsub")
        val pool = servers.filter { it.language in targetLang }
        if (pool.isEmpty()) return@withContext null

        for (server in pool) {
            val result = resolveEmbed(server, base, audio)
            if (result != null) return@withContext result
        }
        null
    }

    private suspend fun search(base: String, query: String): List<Card> {
        val url = "$base/browser?keyword=${encodeUriComponent(query)}"
        val html = runCatching { getPage(url, "$base/") }.getOrNull() ?: return emptyList()
        return parseCards(html)
    }

    private suspend fun resolveEmbed(
        server: Server,
        base: String,
        audio: String,
    ): NativeStreamItem? {
        var embed = absoluteUrl(base, server.videoUrl)
        if (embed.contains("anikai.cc/iframe/") || embed.contains("anikai.to/iframe/")) {
            val wrapper = runCatching { getPage(embed, "$base/") }.getOrNull() ?: return null
            val nested = Regex("""<iframe\b[^>]*src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(wrapper)?.groupValues?.get(1)
            if (!nested.isNullOrBlank()) embed = absoluteUrl(embed, nested)
        }

        val referer = "${getOrigin(embed)}/"
        val html = runCatching { getPage(embed, "$base/") }.getOrNull() ?: return null
        val hls = findHls(html)?.let { absoluteUrl(embed, it) } ?: return null
        val subs = parseSubtitles(html)

        return NativeStreamItem(
            url = hls,
            type = "hls",
            quality = "AnimeKai ${server.name}",
            referer = referer,
            subtitles = subs,
        )
    }

    private suspend fun getPage(url: String, referer: String): String {
        val response = httpClient.get(url) {
            header("User-Agent", USER_AGENT)
            header("Referer", referer)
            header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        }
        if (!response.status.isSuccess()) error("HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    private fun parseCards(html: String): List<Card> {
        val starts = Regex("""<div\b[^>]*class=["'][^"']*\baitem\b[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
            .findAll(html).toList()
        return starts.mapNotNull { match ->
            val end = starts.firstOrNull { it.range.first > match.range.first }?.range?.first
                ?: (match.range.first + 5_000).coerceAtMost(html.length)
            val block = html.substring(match.range.first, end)
            val href = Regex("""href=["'](/watch/[^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.get(1) ?: return@mapNotNull null
            val slug = Regex("""/watch/([a-z0-9][a-z0-9-]*)""", RegexOption.IGNORE_CASE)
                .find(href)?.groupValues?.get(1) ?: return@mapNotNull null
            val titleTag = Regex("""<a\b[^>]*class=["'][^"']*\btitle\b[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
                .find(block)?.value.orEmpty()
            val title = NativeProviderParsers.attr(titleTag, "data-en")
                .ifBlank { NativeProviderParsers.attr(titleTag, "title") }
                .ifBlank { slug.replace('-', ' ') }
            Card(slug, title)
        }.distinctBy(Card::slug)
    }

    private fun parseServers(html: String): List<Server> {
        val groupTags = Regex("""<[a-z0-9]+\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html)
            .filter { tag ->
                val classes = NativeProviderParsers.attr(tag.value, "class")
                Regex("""(?:^|\s)server-items(?:\s|$)""", RegexOption.IGNORE_CASE).containsMatchIn(classes) &&
                    NativeProviderParsers.attr(tag.value, "data-id").isNotBlank()
            }.toList()
        val servers = mutableListOf<Server>()
        groupTags.forEachIndexed { index, group ->
            val language = NativeProviderParsers.attr(group.value, "data-id").lowercase()
            val end = groupTags.getOrNull(index + 1)?.range?.first ?: html.length
            val block = html.substring(group.range.last + 1, end)
            Regex("""<(?:span|div|li|a)\b[^>]*\bdata-video\s*=\s*(["']).*?\1[^>]*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .findAll(block).forEach { tag ->
                    val video = NativeProviderParsers.attr(tag.value, "data-video")
                    if (video.isBlank()) return@forEach
                    val name = NativeProviderParsers.attr(tag.value, "data-name")
                        .ifBlank { NativeProviderParsers.attr(tag.value, "title") }
                        .ifBlank { "Server" }
                    servers += Server(language, name, video)
                }
        }
        return servers.distinctBy { "${it.language}:${it.videoUrl}" }
    }

    private fun findHls(html: String): String? {
        val patterns = listOf(
            Regex("""const\s+src\s*=\s*["']([^"']+\.m3u8[^"']*)["']""", RegexOption.IGNORE_CASE),
            Regex("""(?:["']file["']|file)\s*:\s*["']([^"']+\.m3u8[^"']*)["']""", RegexOption.IGNORE_CASE),
            Regex("""(https?://[^"'\s]+\.m3u8[^"'\s]*)""", RegexOption.IGNORE_CASE),
        )
        return patterns.firstNotNullOfOrNull { regex -> regex.find(html)?.groupValues?.get(1) }
    }

    private fun parseSubtitles(html: String): List<NativeSubtitleItem> {
        return Regex(
            """file\s*:\s*["']([^"']+\.vtt[^"']*)["'][\s\S]{0,100}?label\s*:\s*["']([^"']*)["']""",
            RegexOption.IGNORE_CASE,
        ).findAll(html).map { match ->
            val url = match.groupValues[1].replace("\\/", "/")
            val label = match.groupValues[2].ifBlank { "English" }
            NativeSubtitleItem(url, label, "en")
        }.distinctBy(NativeSubtitleItem::url).toList()
    }

    private fun absoluteUrl(base: String, relative: String): String {
        if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
        val b = base.trimEnd('/')
        val r = relative.trimStart('/')
        return "$b/$r"
    }

    private fun getOrigin(url: String): String {
        val scheme = url.substringBefore("://", "https")
        val host = url.substringAfter("://", "").substringBefore('/')
        return "$scheme://$host"
    }

    private fun encodeUriComponent(value: String): String =
        value.replace(" ", "%20").replace(":", "%3A").replace("&", "%26")

    companion object {
        private val MIRRORS = listOf(
            "https://www3.anikai.cc",
            "https://www1.anikai.cc",
            "https://www2.anikai.cc",
            "https://anikai.cc",
        )
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }
}
