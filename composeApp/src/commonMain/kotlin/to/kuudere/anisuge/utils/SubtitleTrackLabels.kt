package com.r3ap3redit.anisurgex.utils

/**
 * Human-readable labels for softsub tracks.
 *
 * Temp files from [SubtitleUtils] are named `anisuge_sub_*.ass` / `anisuge_cast_sub_*`.
 * When mpv's `sub-add` is called without a title, the track list shows those filenames —
 * this helper both detects garbage names and formats display labels from title/lang.
 */
object SubtitleTrackLabels {

    private val garbageTitle = Regex(
        """(?i)^(anisuge[_-]?sub|anisuge[_-]?cast[_-]?sub|anisurgex[_-]?sub)[_\-]?\w*$""",
    )
    private val tempFileTitle = Regex(
        """(?i)^(anisuge|anisurgex|tmp|temp|sub)[_\-].*\.(ass|ssa|srt|vtt)$""",
    )

    fun isGarbageTitle(title: String?): Boolean {
        val t = title?.trim().orEmpty()
        if (t.isEmpty()) return true
        if (garbageTitle.matches(t.substringBeforeLast('.'))) return true
        if (tempFileTitle.matches(t)) return true
        if (t.startsWith("anisuge_sub_", ignoreCase = true)) return true
        if (t.startsWith("anisurge_sub_", ignoreCase = true)) return true
        if (t.startsWith("anisuge-sub", ignoreCase = true)) return true
        return false
    }

    /** Prefer real language/title; never surface temp-file names in the UI. */
    fun displayLabel(
        title: String?,
        lang: String?,
        fallbackId: Int? = null,
    ): String {
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() && !isGarbageTitle(it) }
        val cleanLang = lang?.trim()?.takeIf {
            it.isNotEmpty() &&
                !it.equals("und", ignoreCase = true) &&
                !it.equals("unknown", ignoreCase = true) &&
                !isGarbageTitle(it)
        }
        return when {
            cleanTitle != null && cleanLang != null &&
                !cleanTitle.equals(cleanLang, ignoreCase = true) &&
                !cleanTitle.contains(cleanLang, ignoreCase = true) ->
                "$cleanLang · $cleanTitle"
            cleanTitle != null -> cleanTitle
            cleanLang != null -> cleanLang
            fallbackId != null -> "Subtitle $fallbackId"
            else -> "Subtitle"
        }
    }

    fun guessLangCode(label: String?): String {
        val l = label?.trim()?.lowercase().orEmpty()
        if (l.isEmpty()) return "und"
        return when {
            l == "en" || l.startsWith("en-") || l.startsWith("eng") || "english" in l -> "eng"
            l == "ja" || l == "jp" || l.startsWith("jpn") || "japanese" in l || "日本語" in l -> "jpn"
            l == "es" || l.startsWith("spa") || "spanish" in l || "español" in l -> "spa"
            l == "pt" || "portuguese" in l || "português" in l || "brazil" in l -> "por"
            l == "fr" || l.startsWith("fre") || l.startsWith("fra") || "french" in l -> "fra"
            l == "de" || l.startsWith("ger") || l.startsWith("deu") || "german" in l -> "deu"
            l == "ko" || l.startsWith("kor") || "korean" in l -> "kor"
            l == "zh" || "chinese" in l || "中文" in l || "mandarin" in l -> "zho"
            l == "ar" || "arabic" in l -> "ara"
            l == "ru" || "russian" in l -> "rus"
            l == "it" || "italian" in l -> "ita"
            l == "hi" || "hindi" in l -> "hin"
            l == "th" || "thai" in l -> "tha"
            l == "vi" || "vietnam" in l -> "vie"
            l == "id" || "indonesia" in l -> "ind"
            else -> "und"
        }
    }

    fun labelFromFileName(pathOrName: String): String {
        val base = pathOrName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .replace(Regex("""(?i)^subtitle[_\-\s]*"""), "")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return base.ifBlank { "External" }
    }
}
