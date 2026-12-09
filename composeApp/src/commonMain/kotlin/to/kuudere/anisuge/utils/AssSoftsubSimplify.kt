package com.r3ap3redit.anisurgex.utils

/**
 * Flix (and other) ASS softsubs ship specialty faces (Impress BT, Helvetica Rounded,
 * Gandhi Sans, Aver, Hiroshige, …) that are **never** on the device. With Android mpv
 * `sub-font-provider=none` that becomes empty boxes over the video.
 *
 * Always collapse every ASS track into a **dialogue-only** softsub:
 * - Keeps any line with real spoken/song text (including styles named OP/ED/Subs)
 * - Drops vector drawings (`\p1`…), clip-only art, and letter-by-letter karaoke crumbs
 * - Strips override tags except line breaks
 * - Uses a single on-device font face ([AssFontNormalize.DEFAULT_FONT_FAMILY] by default)
 */
object AssSoftsubSimplify {
    private val dialogueLine = Regex(
        """^Dialogue:\s*(\d+)\s*,\s*([^,]*),\s*([^,]*),\s*([^,]*),\s*([^,]*),\s*([^,]*),\s*([^,]*),\s*([^,]*),\s*([^,]*),(.*)$""",
        RegexOption.IGNORE_CASE,
    )
    private val playResX = Regex("""^PlayResX:\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val playResY = Regex("""^PlayResY:\s*(\d+)""", RegexOption.IGNORE_CASE)

    /**
     * Always rebuild a clean single-font ASS. Heavy typesets and "simple" flix packs both
     * need this — real API samples use Impress BT / Helvetica Rounded with zero drawings.
     */
    fun forMobilePlayer(
        ass: String,
        fontFamily: String = AssFontNormalize.DEFAULT_FONT_FAMILY,
    ): String {
        var resX = 1920
        var resY = 1080
        val kept = mutableListOf<KeptLine>()
        val seen = linkedSetOf<String>()

        for (raw in ass.lineSequence()) {
            val line = raw.trimEnd('\r')
            playResX.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { resX = it }
            playResY.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { resY = it }

            val m = dialogueLine.find(line) ?: continue
            val start = m.groupValues[2].trim()
            val end = m.groupValues[3].trim()
            val style = m.groupValues[4].trim()
            val body = m.groupValues[10]
            if (start.isEmpty() || end.isEmpty()) continue

            if (isDrawingHeavy(body)) continue

            val plain = plainText(body)
            if (plain.isBlank()) continue
            if (isKaraokeCrumb(plain, body)) continue
            if (looksLikeGarbageToken(plain)) continue

            val styleKey = style.lowercase()
            val top = styleKey.contains("top") ||
                styleKey.contains("title") ||
                styleKey.contains("tittle") ||
                styleKey.contains("sign")

            val durMs = (assTimeToMs(end) - assTimeToMs(start)).coerceAtLeast(0L)
            // Frame-by-frame typesetting flashes — not captions.
            if (durMs in 1 until 250 && plain.replace("\\N", "").length <= 2) continue

            val key = "$start|$end|${plain.lowercase()}"
            if (!seen.add(key)) continue

            kept.add(
                KeptLine(
                    start = start,
                    end = end,
                    text = plain.replace("\n", "\\N"),
                    top = top && !styleKey.contains("sub"),
                ),
            )
        }

        if (kept.isEmpty()) {
            // Last resort: only rewrite Style/\fn faces on the original.
            return AssFontNormalize.forDevice(ass, fallback = fontFamily, forceAll = true)
        }

        kept.sortWith(compareBy({ assTimeToMs(it.start) }, { assTimeToMs(it.end) }))
        return buildCleanAss(kept, resX, resY, fontFamily)
    }

    /** True when the file is a large fansub typeset (drawings / specialty faces). */
    fun looksLikeHeavyTypeset(ass: String): Boolean {
        var dialogue = 0
        var drawings = 0
        var pos = 0
        var specialtyFn = 0
        for (line in ass.lineSequence()) {
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            dialogue++
            if (line.contains("\\p1") || line.contains("\\p2") || line.contains("\\p3")) drawings++
            if (line.contains("\\pos(") || line.contains("\\move(")) pos++
            if (line.contains("\\fnHiroshige", ignoreCase = true) ||
                line.contains("\\fnAver", ignoreCase = true) ||
                line.contains("\\fnMasqualero", ignoreCase = true) ||
                line.contains("\\fnGrain", ignoreCase = true) ||
                line.contains("Footlight", ignoreCase = true) ||
                line.contains("FOT-Matisse", ignoreCase = true) ||
                line.contains("Impress BT", ignoreCase = true) ||
                line.contains("Helvetica Rounded", ignoreCase = true) ||
                line.contains("Gandhi Sans", ignoreCase = true)
            ) {
                specialtyFn++
            }
            if (dialogue > 200 && (drawings > 50 || pos > 100 || specialtyFn > 50)) return true
        }
        return dialogue >= 30 && (drawings * 2 > dialogue || pos * 2 > dialogue || specialtyFn * 3 > dialogue)
    }

    private data class KeptLine(
        val start: String,
        val end: String,
        val text: String,
        val top: Boolean,
    )

    private fun isDrawingHeavy(body: String): Boolean {
        if (Regex("""\\p[1-9]""").containsMatchIn(body)) return true
        val plain = plainText(body)
        if (Regex("""^m\s+-?\d""").containsMatchIn(plain)) return true
        if ((body.contains("\\clip(", ignoreCase = true) || body.contains("\\iclip(", ignoreCase = true)) &&
            plain.length < 3
        ) {
            return true
        }
        return false
    }

    private fun isKaraokeCrumb(plain: String, body: String): Boolean {
        val compact = plain.replace("\\N", "").replace("\n", "").trim()
        // Per-syllable karaoke tags
        if (Regex("""\\[kK][fo]?\d""").containsMatchIn(body) && compact.length <= 3) return true
        if (compact.length <= 2 && (body.contains("\\pos(") || body.contains("\\move("))) return true
        if (compact.length <= 3 && body.contains("\\t(") && body.contains("\\pos(")) return true
        if (compact.length <= 6 && body.contains("\\pos(") && body.contains("\\t(")) return true
        return false
    }

    private fun looksLikeGarbageToken(plain: String): Boolean {
        val compact = plain.replace("\\N", "").replace("\n", "").replace(" ", "")
        if (compact.length < 6) return false
        val alnum = compact.count { it.isLetterOrDigit() }
        if (alnum < compact.length * 0.7) return false
        val letters = compact.count { it.isLetter() }
        val digits = compact.count { it.isDigit() }
        val upper = compact.count { it.isUpperCase() }
        val lower = compact.count { it.isLowerCase() }
        val vowels = compact.count { it.lowercaseChar() in "aeiou" }
        if (digits >= 1 && upper >= 2 && lower >= 2 && vowels * 3 < letters) return true
        if (digits >= 2 && letters >= 6 && vowels * 4 < letters) return true
        return false
    }

    private fun plainText(body: String): String {
        var t = body
        t = Regex("""\{[^}]*\}""").replace(t, "")
        t = t.replace("\\h", " ")
            .replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\t", "\t")
        t = Regex("""\bm\s+-?\d[\d.\s\-lLbBcCsS]*""").replace(t, "")
        t = t.lines().joinToString("\n") { it.trim() }
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        return t
    }

    private fun assTimeToMs(t: String): Long {
        val parts = t.trim().split(':', limit = 3)
        if (parts.size < 3) return 0L
        val h = parts[0].toLongOrNull() ?: 0L
        val m = parts[1].toLongOrNull() ?: 0L
        val secParts = parts[2].split('.', limit = 2)
        val s = secParts[0].toLongOrNull() ?: 0L
        val cs = secParts.getOrNull(1)?.padEnd(2, '0')?.take(2)?.toLongOrNull() ?: 0L
        return ((h * 3600 + m * 60 + s) * 1000) + cs * 10
    }

    private fun buildCleanAss(
        lines: List<KeptLine>,
        resX: Int,
        resY: Int,
        fontFamily: String,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("[Script Info]")
        sb.appendLine("ScriptType: v4.00+")
        sb.appendLine("PlayResX: $resX")
        sb.appendLine("PlayResY: $resY")
        sb.appendLine("WrapStyle: 0")
        sb.appendLine("ScaledBorderAndShadow: yes")
        sb.appendLine()
        sb.appendLine("[V4+ Styles]")
        sb.appendLine(
            "Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, " +
                "BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, " +
                "BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding",
        )
        // Single normal face — must match a real TTF on sub-fonts-dir (Android) or system (desktop).
        sb.appendLine(
            "Style: Default,$fontFamily,52,&H00FFFFFF,&H000000FF,&H00000000,&H80000000," +
                "0,0,0,0,100,100,0,0,1,2.4,1.2,2,60,60,48,1",
        )
        sb.appendLine(
            "Style: Top,$fontFamily,52,&H00FFFFFF,&H000000FF,&H00000000,&H80000000," +
                "0,0,0,0,100,100,0,0,1,2.4,1.2,8,60,60,48,1",
        )
        sb.appendLine()
        sb.appendLine("[Events]")
        sb.appendLine("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
        for (line in lines) {
            val style = if (line.top) "Top" else "Default"
            sb.appendLine("Dialogue: 0,${line.start},${line.end},$style,,0,0,0,,${line.text}")
        }
        return sb.toString()
    }
}
