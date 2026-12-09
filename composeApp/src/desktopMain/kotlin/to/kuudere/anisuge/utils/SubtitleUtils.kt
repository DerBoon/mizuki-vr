package com.r3ap3redit.anisurgex.utils

/**
 * Port of Flutter's SubtitleUtils.dart.
 * Downloads, detects format (ASS/VTT/SRT), converts to styled ASS, and writes to a temp file.
 * Returns an absolute local path, or null on failure.
 */
object SubtitleUtils {

    /**
     * Downloads and converts a subtitle URL to a local temp File.
     * The CALLER is responsible for deleting the file when done.
     * Do NOT use deleteOnExit() here — files must outlive short temp scopes on episode changes.
     *
     * [headers] must include stream Referer (e.g. megaplay.buzz) for anikoto-m3 / lostproject VTT —
     * without it Cloudflare returns 403 HTML and captions never appear.
     */
    fun prepareSubtitleFile(url: String, headers: Map<String, String>? = null): java.io.File? {
        return try {
            val cleanUrl = url.lowercase().substringBefore('?')
            val ext = if (cleanUrl.endsWith(".sup") || url.lowercase().contains("format=sup")) ".sup" else ".ass"
            val tmp = java.io.File.createTempFile("anisuge_sub_", ext)
            // DO NOT call tmp.deleteOnExit() — caller manages the lifetime

            if (ext == ".sup") {
                when {
                    url.startsWith("file://") ->
                        fileFromFileUri(url).copyTo(tmp, overwrite = true)
                    url.startsWith("/") || (url.length > 2 && url[1] == ':') ->
                        java.io.File(url).copyTo(tmp, overwrite = true)
                    else ->
                        openUrlConnection(url, headers).getInputStream().use { it.copyTo(tmp.outputStream()) }
                }
                println("[SubtitleUtils] Prepared PGS subtitle → ${tmp.absolutePath}")
                return tmp
            }

            val content = when {
                url.startsWith("file://") -> fileFromFileUri(url).readText()
                // Offline sidecars / external picks: absolute filesystem path
                url.startsWith("/") || (url.length > 2 && url[1] == ':') -> java.io.File(url).readText()
                else -> openUrlConnection(url, headers).getInputStream().bufferedReader().readText()
            }

            val head = content.trimStart().take(80)
            if (head.startsWith("<!", ignoreCase = true) ||
                head.contains("<html", ignoreCase = true)
            ) {
                println("[SubtitleUtils] got HTML error page (missing Referer?) for ${url.take(80)}")
                tmp.delete()
                return null
            }

            val format = detectFormat(url, content)
            val assContent = when (format) {
                // Flix 9volt typesets need dialogue simplification on desktop too when
                // specialty fonts (Hiroshige/Aver/…) are missing from the host.
                SubtitleFormat.ASS -> AssSoftsubSimplify.forMobilePlayer(
                    content,
                    fontFamily = AssFontNormalize.familyForContent(content),
                )
                SubtitleFormat.SRT -> srtToAss(content)
                SubtitleFormat.VTT -> vttToAss(content)
                SubtitleFormat.PGS -> { tmp.delete(); return null }
                SubtitleFormat.UNKNOWN -> { tmp.delete(); return null }
            }

            if (!assContent.contains("Dialogue:", ignoreCase = true) &&
                format != SubtitleFormat.ASS
            ) {
                // Empty conversion (bad download) — don't load a blank track.
                if (!assContent.lineSequence().any { it.startsWith("Dialogue:") }) {
                    println("[SubtitleUtils] no dialogue cues after convert ($format)")
                }
            }

            tmp.writeText(assContent)
            println("[SubtitleUtils] Prepared subtitle ($format) → ${tmp.absolutePath}")
            tmp
        } catch (e: Exception) {
            println("[SubtitleUtils] Error: ${e.message}")
            null
        }
    }

    /** Convenience wrapper returning the absolute path (legacy callers). */
    fun prepareSubtitle(url: String, headers: Map<String, String>? = null): String? =
        prepareSubtitleFile(url, headers)?.absolutePath

    /**
     * `file://` URI → File. Tolerates unencoded URIs (legacy persisted paths with
     * spaces / non-ASCII) that `java.net.URI` would reject with URISyntaxException.
     */
    private fun fileFromFileUri(url: String): java.io.File {
        val rest = url.removePrefix("file://")
        return try {
            java.io.File(java.net.URI(url))
        } catch (_: Exception) {
            java.io.File(percentDecode(rest))
        }
    }

    /** Strict percent-decoding (unlike URLDecoder, '+' is preserved literally). */
    private fun percentDecode(s: String): String {
        val out = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 3 <= s.length) {
                val b = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (b != null) {
                    out.write(b)
                    i += 3
                    continue
                }
            }
            out.write(c.toString().toByteArray(Charsets.UTF_8))
            i++
        }
        return out.toString("UTF-8")
    }

    private fun openUrlConnection(url: String, headers: Map<String, String>?): java.net.URLConnection {
        val conn = networkUrl(url).openConnection()
        val ua = headers?.entries?.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        conn.setRequestProperty("User-Agent", ua)
        // lostproject / mewstream softsubs require megaplay Referer (force — other hosts 403 VTT).
        var referer = headers?.entries?.firstOrNull { it.key.equals("Referer", ignoreCase = true) }?.value
        if (url.contains("lostproject", ignoreCase = true)) {
            referer = "https://megaplay.buzz/"
        }
        referer?.let { conn.setRequestProperty("Referer", it) }
        headers?.entries?.firstOrNull { it.key.equals("Origin", ignoreCase = true) }?.value
            ?.let { conn.setRequestProperty("Origin", it) }
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        return conn
    }

    private fun assHeader() = """[Script Info]
ScriptType: v4.00+
PlayResX: 1920
PlayResY: 1080
ScaledBorderAndShadow: yes

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Default,Roboto,52,&H00FFFFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2.5,1.5,2,80,80,40,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
"""

    private fun srtToAss(srt: String): String {
        val sb = StringBuilder(assHeader())
        val lines = srt.lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.matches(Regex("""\d+"""))) {
                i++
                if (i < lines.size) {
                    val timeLine = lines[i].trim()
                    val m = Regex("""(\d{2}:\d{2}:\d{2},\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2},\d{3})""").find(timeLine)
                    if (m != null) {
                        val start = srtTimeToAss(m.groupValues[1])
                        val end = srtTimeToAss(m.groupValues[2])
                        i++
                        val textLines = mutableListOf<String>()
                        while (i < lines.size && lines[i].trim().isNotEmpty()) {
                            textLines.add(stripHtml(lines[i].trim()))
                            i++
                        }
                        if (textLines.isNotEmpty()) {
                            sb.appendLine("Dialogue: 0,$start,$end,Default,,0,0,0,,${textLines.joinToString("\\N")}")
                        }
                    }
                }
            } else {
                i++
            }
        }
        return sb.toString()
    }

    private fun vttToAss(vtt: String): String {
        val sb = StringBuilder(assHeader())
        val lines = vtt.lines()
        var i = 0
        val timingRe = Regex("""(\d{2}:\d{2}:\d{2}\.\d{3}|\d{2}:\d{2}\.\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}\.\d{3}|\d{2}:\d{2}\.\d{3})""")

        while (i < lines.size) {
            val line = lines[i].trim()
            // Skip WEBVTT header/NOTE/STYLE blocks
            if (line.startsWith("WEBVTT") || line.startsWith("NOTE") || line.startsWith("STYLE") || line.startsWith("REGION")) {
                while (i < lines.size && lines[i].trim().isNotEmpty()) i++
                i++
                continue
            }

            var found = false
            for (attempt in 0..1) {
                if (i + attempt >= lines.size) break
                val candidate = lines[i + attempt].trim()
                val m = timingRe.find(candidate)
                if (m != null) {
                    i += attempt + 1
                    val start = vttTimeToAss(m.groupValues[1])
                    val end = vttTimeToAss(m.groupValues[2])
                    val textLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim().isNotEmpty()) {
                        textLines.add(stripHtml(lines[i].trim()))
                        i++
                    }
                    if (textLines.isNotEmpty()) {
                        sb.appendLine("Dialogue: 0,$start,$end,Default,,0,0,0,,${textLines.joinToString("\\N")}")
                    }
                    found = true
                    break
                }
            }
            if (!found) i++
        }
        return sb.toString()
    }

    private fun srtTimeToAss(t: String): String {
        val (hms, msStr) = t.split(",")
        val ms = msStr.toInt()
        val cs = ms / 10
        val parts = hms.split(":")
        return "${parts[0].toInt()}:${parts[1]}:${parts[2]}.${cs.toString().padStart(2, '0')}"
    }

    private fun vttTimeToAss(t: String): String {
        val dotIdx = t.lastIndexOf('.')
        val hmsStr = t.substring(0, dotIdx)
        val ms = t.substring(dotIdx + 1).toInt()
        val cs = ms / 10
        val parts = hmsStr.split(":")
        return when (parts.size) {
            3 -> "${parts[0].toInt()}:${parts[1]}:${parts[2]}.${cs.toString().padStart(2, '0')}"
            else -> "0:${parts[0]}:${parts[1]}.${cs.toString().padStart(2, '0')}"
        }
    }

    private fun stripHtml(text: String): String {
        var t = text
        t = Regex("""<i>(.*?)</i>""", RegexOption.DOT_MATCHES_ALL).replace(t) { "{\\i1}${it.groupValues[1]}{\\i0}" }
        t = Regex("""<b>(.*?)</b>""", RegexOption.DOT_MATCHES_ALL).replace(t) { "{\\b1}${it.groupValues[1]}{\\b0}" }
        t = Regex("""<[^>]+>""").replace(t, "")
        return t.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&nbsp;", " ").replace("&#39;", "'").replace("&quot;", "\"")
    }

    private fun detectFormat(url: String, content: String): SubtitleFormat {
        val cleanUrl = url.lowercase().substringBefore('?')
        if (cleanUrl.endsWith(".ass") || cleanUrl.endsWith(".ssa")) return SubtitleFormat.ASS
        if (cleanUrl.endsWith(".vtt")) return SubtitleFormat.VTT
        if (cleanUrl.endsWith(".srt")) return SubtitleFormat.SRT
        if (cleanUrl.endsWith(".sup")) return SubtitleFormat.PGS
        if (content.contains("[Script Info]")) return SubtitleFormat.ASS
        if (content.trimStart().startsWith("WEBVTT")) return SubtitleFormat.VTT
        return SubtitleFormat.SRT
    }

    enum class SubtitleFormat { ASS, VTT, SRT, PGS, UNKNOWN }
}
