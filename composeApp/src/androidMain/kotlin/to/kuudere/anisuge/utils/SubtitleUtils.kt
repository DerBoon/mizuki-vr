package com.r3ap3redit.anisurgex.utils

import okio.buffer
import com.r3ap3redit.anisurgex.platform.KmpFileSystem

/**
 * Port of Flutter's SubtitleUtils.dart.
 * Downloads, detects format (ASS/VTT/SRT), converts to styled ASS, and writes to a temp file.
 * Returns an absolute local path, or null on failure.
 */
object SubtitleUtils {

    fun prepareSubtitle(url: String, headers: Map<String, String>? = null): String? {
        return try {
            // PGS/SUP is a binary image-based format — download raw bytes and pass directly to mpv
            val cleanUrl = url.lowercase().substringBefore('?')
            if (cleanUrl.endsWith(".sup") || url.lowercase().contains("format=sup")) {
                val tmp = java.io.File.createTempFile("anisuge_sub_", ".sup")
                tmp.deleteOnExit()
                if (url.startsWith("file://")) {
                    fileFromFileUri(url).copyTo(tmp, overwrite = true)
                } else if (url.startsWith("content://")) {
                    KmpFileSystem.source(url).buffer().use { source ->
                        tmp.outputStream().use { output -> output.write(source.readByteArray()) }
                    }
                } else {
                    openUrlConnection(url, headers).getInputStream().use { it.copyTo(tmp.outputStream()) }
                }
                println("[SubtitleUtils] Prepared PGS subtitle → ${tmp.absolutePath}")
                return tmp.absolutePath
            }

            val content = readSubtitleText(url, headers) ?: return null
            val head = content.trimStart().take(80)
            // Cloudflare 403 pages must not be fed to mpv as "subtitles".
            if (head.startsWith("<!", ignoreCase = true) ||
                head.contains("<html", ignoreCase = true)
            ) {
                println("[SubtitleUtils] got HTML error page (need stream Referer) for ${url.take(80)}")
                return null
            }

            val format = detectFormat(url, content)
            // Always convert VTT/SRT → ASS for libmpv. Raw VTT often attaches with sub=0
            // on Android (anikoto-m3 / lostproject softsubs) even when download succeeds.
            // Desktop already converts; keep parity so CC toggle actually shows text.
            if (format == SubtitleFormat.VTT && !content.contains("-->")) {
                println("[SubtitleUtils] VTT has no cues for ${url.take(80)}")
                return null
            }

            // Script-aware face: Arabic tracks need Noto Naskh Arabic (Roboto/CJK = boxes).
            // See adb: Glyph 0x627 not found in font for (Roboto, 400, 0) + subfont=CJK.
            val latin = SubtitleFontsBootstrap.primaryFamily
                .ifBlank { AssFontNormalize.DEFAULT_FONT_FAMILY }
            val softsubFont = AssFontNormalize.familyForContent(content, latinFallback = latin)
            android.util.Log.i(
                "AnisugeSubs",
                "softsubFont=$softsubFont (latinFallback=$latin) sample=${content.take(80).replace('\n', ' ')}",
            )
            val assContent = when (format) {
                // Always rebuild ASS to one installed face (script-aware).
                SubtitleFormat.ASS -> AssSoftsubSimplify.forMobilePlayer(
                    content,
                    fontFamily = softsubFont,
                )
                SubtitleFormat.SRT -> srtToAss(content, fontFamily = softsubFont)
                SubtitleFormat.VTT -> vttToAss(content, fontFamily = softsubFont)
                SubtitleFormat.PGS -> {
                    println("[SubtitleUtils] PGS format should be handled earlier")
                    return null
                }
                SubtitleFormat.UNKNOWN -> {
                    println("[SubtitleUtils] Unknown format, skipping")
                    return null
                }
            }

            val tmp = java.io.File.createTempFile("anisuge_sub_", ".ass")
            tmp.deleteOnExit()
            tmp.writeText(assContent)
            val cueCount = assContent.lineSequence().count { it.startsWith("Dialogue:", ignoreCase = true) }
            println(
                "[SubtitleUtils] Prepared subtitle ($format) cues=$cueCount " +
                    "bytes=${assContent.length} → ${tmp.absolutePath}",
            )
            tmp.absolutePath
        } catch (e: Exception) {
            println("[SubtitleUtils] Error: ${e.message}")
            null
        }
    }

    /**
     * Downloads a subtitle and converts it to **WebVTT** for Google Cast
     * (default Cast receiver does not render ASS/SSA).
     * Returns an absolute local `.vtt` path, or null on failure.
     */
    fun prepareCastWebVtt(url: String, headers: Map<String, String>? = null): String? {
        return try {
            val cleanUrl = url.lowercase().substringBefore('?')
            if (cleanUrl.endsWith(".sup") || url.lowercase().contains("format=sup")) {
                println("[SubtitleUtils] PGS/SUP cannot be cast as text tracks")
                return null
            }
            val content = readSubtitleText(url, headers) ?: return null
            val format = detectFormat(url, content)
            val vtt = when (format) {
                SubtitleFormat.VTT -> ensureWebVttHeader(content)
                SubtitleFormat.SRT -> srtToVtt(content)
                SubtitleFormat.ASS -> assToVtt(content)
                SubtitleFormat.PGS, SubtitleFormat.UNKNOWN -> {
                    println("[SubtitleUtils] Cast: unsupported format $format for $url")
                    return null
                }
            }
            if (vtt.isBlank() || !vtt.contains("-->")) {
                println("[SubtitleUtils] Cast: converted VTT has no cues for $url")
                return null
            }
            val tmp = java.io.File.createTempFile("anisuge_cast_sub_", ".vtt")
            tmp.deleteOnExit()
            tmp.writeText(vtt)
            android.util.Log.i("AnisugeCastSubs", "Prepared Cast WebVTT ($format) → ${tmp.absolutePath} (${vtt.length} bytes)")
            println("[AnisugeCast] Prepared WebVTT ($format) bytes=${vtt.length} path=${tmp.absolutePath}")
            tmp.absolutePath
        } catch (e: Exception) {
            println("[AnisugeCast] prepareCastWebVtt error: ${e.message}")
            null
        }
    }

    /**
     * Text subtitle files are a few hundred KB at most. Reading without a cap let a
     * non-subtitle URL (or a video) balloon into a 250 MB String and kill the process
     * with OutOfMemoryError, so anything past this limit is treated as "not a subtitle".
     */
    private const val MAX_SUBTITLE_BYTES = 8 * 1024 * 1024

    private fun readSubtitleText(url: String, headers: Map<String, String>?): String? {
        return try {
            when {
                url.startsWith("file://") -> readBounded(fileFromFileUri(url).inputStream())
                url.startsWith("content://") -> KmpFileSystem.source(url).buffer().use { it.readUtf8() }
                url.startsWith("/") && java.io.File(url).isFile -> readBounded(java.io.File(url).inputStream())
                else -> openUrlConnection(url, headers).getInputStream().use { readBounded(it) }
            }
        } catch (e: Exception) {
            println("[SubtitleUtils] read failed: ${e.message}")
            null
        }
    }

    private fun readBounded(input: java.io.InputStream): String? =
        input.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            while (true) {
                val read = stream.read(chunk)
                if (read < 0) break
                if (buffer.size() + read > MAX_SUBTITLE_BYTES) {
                    println("[SubtitleUtils] subtitle exceeds $MAX_SUBTITLE_BYTES bytes, ignoring")
                    return@use null
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray().toString(Charsets.UTF_8)
        }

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

    private fun ensureWebVttHeader(content: String): String {
        val trimmed = content.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return if (trimmed.startsWith("WEBVTT", ignoreCase = true)) {
            content
        } else {
            "WEBVTT\n\n$content"
        }
    }

    private fun srtToVtt(srt: String): String {
        val sb = StringBuilder("WEBVTT\n\n")
        val lines = srt.lines()
        var i = 0
        var cue = 1
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.matches(Regex("""\d+"""))) {
                i++
                if (i < lines.size) {
                    val timeLine = lines[i].trim()
                    val m = Regex(
                        """(\d{2}:\d{2}:\d{2},\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2},\d{3})""",
                    ).find(timeLine)
                    if (m != null) {
                        val start = m.groupValues[1].replace(',', '.')
                        val end = m.groupValues[2].replace(',', '.')
                        i++
                        val textLines = mutableListOf<String>()
                        while (i < lines.size && lines[i].trim().isNotEmpty()) {
                            textLines.add(stripTagsForVtt(lines[i].trim()))
                            i++
                        }
                        if (textLines.isNotEmpty()) {
                            sb.appendLine(cue++)
                            sb.appendLine("$start --> $end")
                            textLines.forEach { sb.appendLine(it) }
                            sb.appendLine()
                        }
                    }
                }
            } else {
                i++
            }
        }
        return sb.toString()
    }

    /**
     * Minimal ASS → WebVTT: extracts Dialogue lines, strips override tags.
     * Styling is lost (Cast default receiver only supports plain VTT).
     */
    private fun assToVtt(ass: String): String {
        val sb = StringBuilder("WEBVTT\n\n")
        var cue = 1
        // Dialogue: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
        val dialogueRe = Regex(
            """^Dialogue:\s*[^,]*,\s*([^,]+),\s*([^,]+),[^,]*,[^,]*,[^,]*,[^,]*,[^,]*,[^,]*,(.*)$""",
            RegexOption.IGNORE_CASE,
        )
        for (raw in ass.lines()) {
            val line = raw.trim()
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val m = dialogueRe.find(line) ?: continue
            val start = assTimeToVtt(m.groupValues[1].trim()) ?: continue
            val end = assTimeToVtt(m.groupValues[2].trim()) ?: continue
            var text = m.groupValues[3]
            // Soft line breaks
            text = text.replace("\\N", "\n").replace("\\n", "\n").replace("\\h", " ")
            // Remove ASS override blocks {\...}
            text = Regex("""\{[^}]*\}""").replace(text, "")
            text = stripTagsForVtt(text).trim()
            if (text.isEmpty()) continue
            sb.appendLine(cue++)
            sb.appendLine("$start --> $end")
            text.lines().forEach { sb.appendLine(it.trim()) }
            sb.appendLine()
        }
        return sb.toString()
    }

    /** ASS H:MM:SS.CS (centiseconds) → VTT HH:MM:SS.mmm */
    private fun assTimeToVtt(t: String): String? {
        val parts = t.split(':')
        if (parts.size < 3) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val secParts = parts[2].split('.', ',')
        val s = secParts.getOrNull(0)?.toIntOrNull() ?: return null
        val frac = secParts.getOrNull(1).orEmpty()
        // centiseconds (2 digits) or milliseconds
        val ms = when {
            frac.length <= 2 -> (frac.padEnd(2, '0').toIntOrNull() ?: 0) * 10
            else -> frac.take(3).padEnd(3, '0').toIntOrNull() ?: 0
        }
        return "%02d:%02d:%02d.%03d".format(h, m, s, ms.coerceIn(0, 999))
    }

    private fun stripTagsForVtt(text: String): String {
        var t = text
        t = Regex("""<[^>]+>""").replace(t, "")
        return t.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&nbsp;", " ").replace("&#39;", "'").replace("&quot;", "\"")
    }

    private fun assHeader(fontFamily: String = AssFontNormalize.DEFAULT_FONT_FAMILY) = """[Script Info]
ScriptType: v4.00+
PlayResX: 1920
PlayResY: 1080
ScaledBorderAndShadow: yes

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Default,$fontFamily,52,&H00FFFFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2.5,1.5,2,80,80,40,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
"""

    private fun srtToAss(
        srt: String,
        fontFamily: String = AssFontNormalize.DEFAULT_FONT_FAMILY,
    ): String {
        val sb = StringBuilder(assHeader(fontFamily))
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

    private fun vttToAss(
        vtt: String,
        fontFamily: String = AssFontNormalize.DEFAULT_FONT_FAMILY,
    ): String {
        val sb = StringBuilder(assHeader(fontFamily))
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

    private fun openUrlConnection(url: String, headers: Map<String, String>?): java.net.URLConnection {
        val conn = java.net.URL(url).openConnection()
        val ua = headers?.entries?.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        conn.setRequestProperty("User-Agent", ua)
        var referer = headers?.entries?.firstOrNull { it.key.equals("Referer", ignoreCase = true) }?.value
        // anikoto-m3 / aniko-sc softsubs on lostproject always need megaplay Referer.
        // Force it even if stream headers carried a different host (megap.shiora.top etc.) —
        // those often 403 the VTT while megaplay.buzz works.
        if (url.contains("lostproject", ignoreCase = true)) {
            referer = "https://megaplay.buzz/"
        }
        // flix vault CDN softsubs
        if (referer.isNullOrBlank() && (
                url.contains("rundowncdn", ignoreCase = true) ||
                    url.contains("flixcloud", ignoreCase = true)
                )
        ) {
            referer = "https://flixcloud.cc/"
        }
        referer?.let { conn.setRequestProperty("Referer", it) }
        headers?.entries?.firstOrNull { it.key.equals("Origin", ignoreCase = true) }?.value
            ?.let { conn.setRequestProperty("Origin", it) }
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        return conn
    }
}
