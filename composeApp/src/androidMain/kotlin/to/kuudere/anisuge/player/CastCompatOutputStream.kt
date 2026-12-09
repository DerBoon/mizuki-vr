package com.r3ap3redit.anisurgex.player

import java.io.ByteArrayOutputStream
import java.io.FilterOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

/**
 * Wraps the socket of a LAN (Chromecast) client of [LocalStreamProxy] and makes responses
 * acceptable for older Cast receivers such as the Chromecast HD (Chromecast with Google TV):
 *
 *  - MPEG-TS bodies: H.264 SPS with level 4.3 .. 6.2 (e.g. avc1.640032 = level 5.0) are rewritten
 *    to level 4.1. The receiver refuses such streams up front although the 1080p content decodes
 *    fine. The byte is patched in place, so lengths never change.
 *  - HLS playlists: CODECS="avc1.xxxxYY" above level 4.1 is capped the same way (same length).
 *
 * The proxy writes one complete HTTP response per connection. This stream passes the header block
 * through unchanged, looks at Content-Type / Content-Range and then filters the body. Partial
 * (Content-Range) bodies are passed through untouched.
 */
internal class CastCompatOutputStream(out: OutputStream) : FilterOutputStream(out) {
    private enum class Mode { HEADERS, TS, PLAYLIST, PASS }

    private var mode = Mode.HEADERS
    private val headerBuf = ByteArrayOutputStream(1024)

    // TS: buffer whole packets, patch, write. bodyPos = TS body bytes already written.
    private val tsBuf = ByteArray(TS_PACKET * 64)
    private var tsLen = 0
    private var bodyPos = 0L
    private var patched = 0

    // Playlist: small text with Content-Length; rewrite when complete (or on flush).
    private val playlistBuf = ByteArrayOutputStream()
    private var contentLength = -1L

    override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

    override fun write(b: ByteArray, off: Int, len: Int) {
        var o = off
        var l = len
        if (mode == Mode.HEADERS) {
            val used = consumeHeader(b, o, l)
            o += used; l -= used
        }
        if (l <= 0) return
        when (mode) {
            Mode.TS -> writeTs(b, o, l)
            Mode.PLAYLIST -> {
                playlistBuf.write(b, o, l)
                if (contentLength in 0..playlistBuf.size().toLong()) emitPlaylist()
            }
            Mode.PASS -> out.write(b, o, l)
            Mode.HEADERS -> Unit
        }
    }

    /** Copies header bytes until the blank line, then picks the body mode. Returns bytes consumed. */
    private fun consumeHeader(b: ByteArray, off: Int, len: Int): Int {
        for (i in 0 until len) {
            headerBuf.write(b[off + i].toInt())
            val h = headerBuf.size()
            if (h >= 4 && b[off + i] == LF) {
                val a = headerBuf.toByteArray()
                if (a[h - 4] == CR && a[h - 3] == LF && a[h - 2] == CR) {
                    out.write(a)
                    val head = String(a, StandardCharsets.ISO_8859_1).lowercase()
                    fun header(name: String) = head.lineSequence()
                        .firstOrNull { it.startsWith("$name:") }?.substringAfter(':')?.trim().orEmpty()
                    val type = header("content-type")
                    contentLength = header("content-length").toLongOrNull() ?: -1L
                    mode = when {
                        header("content-range").isNotEmpty() -> Mode.PASS
                        type.contains("mp2t") -> Mode.TS
                        type.contains("mpegurl") && contentLength in 1..MAX_PLAYLIST -> Mode.PLAYLIST
                        else -> Mode.PASS
                    }
                    return i + 1
                }
            }
        }
        return len
    }

    private fun writeTs(b: ByteArray, off: Int, len: Int) {
        var o = off
        var l = len
        while (l > 0) {
            val n = minOf(l, tsBuf.size - tsLen)
            System.arraycopy(b, o, tsBuf, tsLen, n)
            tsLen += n; o += n; l -= n
            if (bodyPos == 0L && tsLen > 0 && tsBuf[0] != SYNC) {
                // Not plain TS from byte 0 (should not happen after PNG strip): leave it alone.
                mode = Mode.PASS
                out.write(tsBuf, 0, tsLen); tsLen = 0
                if (l > 0) out.write(b, o, l)
                return
            }
            if (tsLen == tsBuf.size) emitTs(all = false)
        }
    }

    /** Writes buffered TS bytes; [all] = also the trailing partial packet. */
    private fun emitTs(all: Boolean) {
        if (tsLen == 0) return
        // Keep packet alignment relative to the body start.
        val misalign = (bodyPos % TS_PACKET).toInt()
        val wholeEnd = if (misalign == 0) tsLen - tsLen % TS_PACKET else 0
        if (wholeEnd > 0) patched += patchH264Level(tsBuf, wholeEnd)
        val n = if (all || misalign != 0) tsLen else wholeEnd
        if (n == 0) return
        out.write(tsBuf, 0, n)
        System.arraycopy(tsBuf, n, tsBuf, 0, tsLen - n)
        tsLen -= n
        bodyPos += n
    }

    private fun emitPlaylist() {
        if (mode != Mode.PLAYLIST) return
        val text = playlistBuf.toString(Charsets.UTF_8.name())
        out.write(capPlaylistCodecs(text).toByteArray(Charsets.UTF_8))
        playlistBuf.reset()
        mode = Mode.PASS
    }

    /** The proxy flushes once per response at the end; write everything that is still held back. */
    override fun flush() {
        when (mode) {
            Mode.TS -> emitTs(all = true)
            Mode.PLAYLIST -> emitPlaylist()
            Mode.HEADERS -> if (headerBuf.size() > 0) { out.write(headerBuf.toByteArray()); headerBuf.reset() }
            Mode.PASS -> Unit
        }
        if (patched > 0) {
            println("[CastCompat] patched H.264 level in $patched SPS")
            patched = 0
        }
        out.flush()
    }

    override fun close() {
        try { flush() } finally { super.close() }
    }

    companion object {
        private const val TS_PACKET = 188
        private const val MAX_PLAYLIST = 4L * 1024 * 1024
        private const val SYNC = 0x47.toByte()
        private const val CR = '\r'.code.toByte()
        private const val LF = '\n'.code.toByte()
        private const val MAX_LEVEL = 41 // 4.1
        private val AVC1 = Regex("avc1\\.([0-9a-fA-F]{4})([0-9a-fA-F]{2})")

        /** Patches SPS level bytes in [b] (whole TS packets, 0 until [len]); returns how many changed. */
        fun patchH264Level(b: ByteArray, len: Int = b.size): Int {
            var n = 0
            var i = 0
            while (i < len - 7) {
                if (b[i] == 0.toByte() && b[i + 1] == 0.toByte() && b[i + 2] == 1.toByte() &&
                    (b[i + 3].toInt() and 0x1f) == 7 && (b[i + 3].toInt() and 0x80) == 0
                ) {
                    // profile_idc..level_idc must sit in the same TS packet as the start code
                    val pktEnd = i - (i % TS_PACKET) + TS_PACKET
                    if (i + 6 < pktEnd) {
                        val level = b[i + 6].toInt() and 0xff
                        if (level in 43..62) { b[i + 6] = MAX_LEVEL.toByte(); n++ }
                    }
                    i += 7
                } else {
                    i++
                }
            }
            return n
        }

        /** CODECS="avc1.6400xx": cap the advertised level at 4.1 (same string length). */
        fun capPlaylistCodecs(text: String): String =
            if (!text.contains("avc1.")) text
            else AVC1.replace(text) { m ->
                val level = m.groupValues[2].toInt(16)
                if (level in 43..62) "avc1.${m.groupValues[1]}29" else m.value
            }
    }
}
