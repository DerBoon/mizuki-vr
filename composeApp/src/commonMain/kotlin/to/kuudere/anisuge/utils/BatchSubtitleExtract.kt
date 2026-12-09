package com.r3ap3redit.anisurgex.utils

import io.ktor.http.decodeURLQueryComponent
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.StreamInfo
import com.r3ap3redit.anisurgex.data.models.StreamSubtitle
import com.r3ap3redit.anisurgex.data.models.SubtitleData

/**
 * batch_scrape subtitles: prefer per-stream `subtitles[]` from the scraper API (Anitaku),
 * then embed query captions (`caption_1=…vtt`), then legacy section-level URL string.
 */
object BatchSubtitleExtract {
    fun fromStreamSection(section: BatchScrapeStreamData?): List<SubtitleData> {
        if (section == null) return emptyList()
        val api = mergeStreamApiSubtitles(section.streams)
        if (api.isNotEmpty()) return api
        val embed = fromEmbedStreams(section.streams)
        if (embed.isNotEmpty()) return embed
        return fromStreams(section.streams, section.subtitles)
    }

    fun fromStream(stream: StreamInfo?): List<SubtitleData> {
        if (stream == null) return emptyList()
        val api = stream.subtitles.mapNotNull { it.toSubtitleData() }
        if (api.isNotEmpty()) return api
        return fromStreams(listOf(stream), legacySubtitlesUrl = null)
    }

    fun findStream(
        section: BatchScrapeStreamData?,
        quality: String? = null,
        m3u8Url: String? = null,
    ): StreamInfo? {
        if (section == null) return null
        m3u8Url?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
            section.streams.find { it.url == url }?.let { return it }
        }
        quality?.let { q ->
            section.streams.find { (it.quality ?: "Auto") == q }?.let { return it }
        }
        return section.streams.firstOrNull()
    }

    fun forPlayback(
        section: BatchScrapeStreamData?,
        quality: String?,
    ): List<SubtitleData> {
        // Always return ALL subtitles from the section, merged across all streams,
        // so the user sees every available subtitle option regardless of selected quality.
        return fromStreamSection(section)
    }

    fun languageCode(sub: SubtitleData): String? {
        return sequenceOf(sub.language, sub.lang, sub.languageName, sub.title)
            .mapNotNull { normalizeLanguage(it) }.firstOrNull()
            ?: Regex("""[_./-]([a-z]{3})_\d+\.(?:ass|srt|vtt)""", RegexOption.IGNORE_CASE)
                .find(sub.url.orEmpty())?.groupValues?.get(1)?.let(::normalizeLanguage)
    }

    fun normalizeLanguage(value: String?): String? {
        val text = value?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        val code = Regex("""\(([a-z]{2,3})\)""").find(text)?.groupValues?.get(1)
            ?: text.substringBefore('-').substringBefore('_').substringBefore(' ').substringBefore('·')
        val named = SubtitleTrackLabels.guessLangCode(text)
        if (named != "und") return named
        val known = SubtitleTrackLabels.guessLangCode(code)
        if (known != "und") return known
        return when (code) {
            "pt" -> "por"; "ar" -> "ara"; "ru" -> "rus"; "it" -> "ita"
            "pl" -> "pol"; "tr" -> "tur"; "id" -> "ind"; "vi" -> "vie"; "th" -> "tha"
            else -> code.takeIf { it.matches(Regex("[a-z]{3}")) && it !in setOf("und", "off") }
        }
    }

    fun defaultUrl(subtitles: List<SubtitleData>, preferredLanguage: String = "eng"): String? {
        val usable = subtitles.filter { !it.url.isNullOrBlank() }
        if (usable.isEmpty()) return null
        val preferred = normalizeLanguage(preferredLanguage) ?: "eng"
        val candidates = usable.filter { languageCode(it) == preferred }.ifEmpty {
            usable.filter { languageCode(it) == "eng" }
        }.ifEmpty { usable }
        fun nameOf(sub: SubtitleData) = (sub.title ?: sub.resolvedLang ?: "").trim()
        // Flix ships Signs/Songs first — that track is pure typesetting and shows as boxes
        // on mobile. Prefer full dialogue tracks (and plain SRT) over signs-only.
        fun score(sub: SubtitleData): Int {
            val n = nameOf(sub).lowercase()
            val url = sub.url.orEmpty().lowercase()
            var s = 0
            if (sub.is_default == true) s += 10
            if (n.contains("full")) s += 100
            if (n.contains("dialogue") || (n.contains("subtitle") && !n.contains("sign"))) s += 30
            if (url.endsWith(".srt") || url.contains(".srt?")) s += 20
            if (n.contains("sign") || n.contains("song") || n.contains("songs")) s -= 80
            if (n.contains("forced")) s -= 20
            return s
        }
        return candidates.maxByOrNull { score(it) }?.url
    }

    fun trackUrls(
        section: BatchScrapeStreamData?,
        quality: String? = null,
        m3u8Url: String? = null,
    ): List<Pair<String, String>> {
        // Always return ALL subtitles from the section, merged across all streams.
        val subs = fromStreamSection(section)
        return subs.mapNotNull { sub ->
            sub.url?.let { url -> url to (sub.title ?: sub.resolvedLang ?: "Default") }
        }
    }

    fun trackUrls(stream: StreamInfo?): List<Pair<String, String>> =
        fromStream(stream).mapNotNull { sub ->
            sub.url?.let { url -> url to (sub.title ?: sub.resolvedLang ?: "Default") }
        }

    /** Anitaku legacy: captions on embed URLs (`caption_1=…vtt`), not on vibeplayer HLS. */
    fun fromEmbedStreams(streams: List<StreamInfo>): List<SubtitleData> {
        val embedOnly = streams.filter { stream ->
            val q = stream.url.substringAfter('?', "")
            q.contains("caption_", ignoreCase = true) ||
                    stream.quality.orEmpty().contains("embed", ignoreCase = true)
        }
        return fromStreams(embedOnly, legacySubtitlesUrl = null)
    }

    fun fromStreams(
        streams: List<StreamInfo>,
        legacySubtitlesUrl: String? = null,
    ): List<SubtitleData> {
        val results = mutableListOf<SubtitleData>()
        val seen = mutableSetOf<String>()

        fun add(url: String, label: String, default: Boolean) {
            val normalized = url.trim()
            if (normalized.isBlank() || normalized in seen) return
            seen.add(normalized)
            val format = when {
                normalized.contains(".vtt", ignoreCase = true) -> "vtt"
                normalized.contains(".srt", ignoreCase = true) -> "srt"
                else -> "ass"
            }
            results.add(
                SubtitleData(
                    languageName = label,
                    title = label,
                    url = normalized,
                    format = format,
                    is_default = default,
                ),
            )
        }

        val legacy = legacySubtitlesUrl?.trim().orEmpty()
        if (legacy.isNotBlank()) {
            add(legacy, "English", default = true)
        }

        val captionPattern = Regex("""caption_(\d+)=([^&]+)""", RegexOption.IGNORE_CASE)
        val namePattern = Regex("""sub_(\d+)=([^&]+)""", RegexOption.IGNORE_CASE)

        for (stream in streams) {
            val query = stream.url.substringAfter('?', "")
            if (query.isEmpty()) continue

            val captions = captionPattern.findAll(query).associate { match ->
                match.groupValues[1] to decodeQueryValue(match.groupValues[2])
            }
            val names = namePattern.findAll(query).associate { match ->
                match.groupValues[1] to decodeQueryValue(match.groupValues[2])
            }

            captions.forEach { (index, captionUrl) ->
                val rawName = names[index]
                val label = if (rawName.isNullOrBlank() || !isLikelyLanguageName(rawName)) {
                    "English"
                } else {
                    rawName
                }
                add(captionUrl, label, default = results.isEmpty())
            }
        }

        return results
    }

    private fun mergeStreamApiSubtitles(streams: List<StreamInfo>): List<SubtitleData> {
        val results = mutableListOf<SubtitleData>()
        val seen = mutableSetOf<String>()
        for (stream in streams) {
            for (sub in fromStream(stream)) {
                val url = sub.url ?: continue
                if (url in seen) continue
                seen.add(url)
                results.add(sub)
            }
        }
        return results
    }

    private fun StreamSubtitle.toSubtitleData(): SubtitleData? {
        val normalized = url.trim()
        if (normalized.isBlank()) return null
        val name = label.ifBlank { "English" }
        val format = when {
            normalized.contains(".vtt", ignoreCase = true) -> "vtt"
            normalized.contains(".srt", ignoreCase = true) -> "srt"
            else -> "ass"
        }
        return SubtitleData(
            lang = lang,
            languageName = name,
            title = name,
            url = normalized,
            format = format,
            is_default = isDefault,
        )
    }

    private fun decodeQueryValue(raw: String): String =
        runCatching { raw.decodeURLQueryComponent() }.getOrDefault(raw)

    private fun isLikelyLanguageName(name: String): Boolean {
        val cleaned = name.trim().lowercase()
        if (cleaned.isEmpty()) return false
        if (cleaned.contains("://")) return false
        // Known non-language values that appear in sub_N query params
        if (cleaned in setOf("home", "default", "auto", "none", "na")) return false
        return true
    }
}
