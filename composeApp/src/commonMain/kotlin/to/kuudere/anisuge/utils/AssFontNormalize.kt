package com.r3ap3redit.anisurgex.utils

/**
 * Rewrite ASS Style Fontname / `\fn` tags so libass never asks for missing fansub faces.
 *
 * Real flix API packs use Impress BT, Helvetica Rounded, Gandhi Sans, etc. without shipping
 * fonts. On Android mpv with `sub-font-provider=none`, only fonts on [sub-fonts-dir] resolve.
 * We force every face onto [DEFAULT_FONT_FAMILY] ("Roboto") which matches the TTF
 * SubtitleFontsBootstrap installs (Roboto is on virtually every Android device).
 */
object AssFontNormalize {
    /**
     * Must match the family name inside the primary TTF we install.
     * Roboto > Noto Serif: Roboto is always present on Android; Noto Serif often is not.
     */
    const val DEFAULT_FONT_FAMILY = "Roboto"

    /** Installed via SubtitleFontsBootstrap from /system/fonts. */
    const val ARABIC_FONT_FAMILY = "Noto Naskh Arabic"
    const val THAI_FONT_FAMILY = "Noto Sans Thai"
    const val CJK_FONT_FAMILY = "Noto Sans CJK JP"

    /**
     * Pick a real installed face for the dominant script in [text].
     * Roboto has Latin/Cyrillic but **no Arabic/Thai**; CJK subfont has no Arabic either —
     * adb showed Glyph 0x627… missing for Arabic flix tracks (Tomb Raider King).
     */
    fun familyForContent(text: String, latinFallback: String = DEFAULT_FONT_FAMILY): String {
        var arabic = 0
        var thai = 0
        var cjk = 0
        for (ch in text) {
            val c = ch.code
            when {
                c in 0x0600..0x06FF || c in 0x0750..0x077F || c in 0x08A0..0x08FF ||
                    c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF -> arabic++
                c in 0x0E00..0x0E7F -> thai++
                c in 0x3040..0x30FF || c in 0x3400..0x4DBF || c in 0x4E00..0x9FFF ||
                    c in 0xAC00..0xD7AF -> cjk++
            }
        }
        // Need a clear majority of non-Latin script; avoid flipping on a single sign.
        return when {
            arabic >= 12 && arabic >= thai && arabic >= cjk -> ARABIC_FONT_FAMILY
            thai >= 12 && thai >= cjk -> THAI_FONT_FAMILY
            cjk >= 12 -> CJK_FONT_FAMILY
            else -> latinFallback
        }
    }

    /**
     * @param forceAll when true, rewrite *every* face onto [fallback]
     * so only one installed font is required. Default true for max reliability on Android.
     */
    fun forDevice(
        ass: String,
        fallback: String = DEFAULT_FONT_FAMILY,
        forceAll: Boolean = true,
    ): String {
        fun mapFont(raw: String): String {
            val name = raw.trim()
            if (name.isEmpty()) return fallback
            if (forceAll) return fallback
            val lower = name.lowercase()
            if (lower.startsWith("roboto") ||
                lower.startsWith("noto serif") ||
                lower.startsWith("noto sans") ||
                lower.startsWith("droid") ||
                lower == "arial" ||
                lower == "sans-serif" ||
                lower == "serif" ||
                lower == "dejavu sans" ||
                lower == "liberation sans"
            ) {
                return name
            }
            return fallback
        }

        val styleLine = Regex(
            """^(Style:\s*[^,]+,)([^,]+)(,.*)$""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
        )
        val fnTag = Regex("""\\fn([^\\}]+)""")

        var out = styleLine.replace(ass) { m ->
            m.groupValues[1] + mapFont(m.groupValues[2]) + m.groupValues[3]
        }
        out = fnTag.replace(out) { m ->
            "\\fn${mapFont(m.groupValues[1])}"
        }
        return out
    }
}
