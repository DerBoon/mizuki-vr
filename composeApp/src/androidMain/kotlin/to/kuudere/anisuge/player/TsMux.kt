package com.r3ap3redit.anisurgex.player

import java.io.ByteArrayOutputStream

/**
 * Merges a video-only MPEG-TS segment and the matching audio-only TS segment(s) into one TS
 * segment (video + audio), so the Default Media Receiver gets a plain muxed HLS stream.
 * Packets are copied unchanged; only the audio PID is remapped and the PMT is rewritten.
 */
internal object TsMux {
    private const val TAG = "MizukiCastMux"
    private const val PKT = 188

    private data class Info(
        val pmtPid: Int, val programNumber: Int, val pcrPid: Int,
        val streams: List<Pair<Int, Int>>          // (stream_type, pid)
    )

    private fun pid(b: ByteArray, o: Int) = ((b[o + 1].toInt() and 0x1f) shl 8) or (b[o + 2].toInt() and 0xff)
    private fun pusi(b: ByteArray, o: Int) = (b[o + 1].toInt() and 0x40) != 0

    /** Offset of the section start inside the packet at o (after adaptation field + pointer field). */
    private fun sectionStart(b: ByteArray, o: Int): Int {
        val afc = (b[o + 3].toInt() shr 4) and 3
        var q = o + 4
        if (afc == 2 || afc == 3) q += 1 + (b[q].toInt() and 0xff)
        return q + 1 + (b[q].toInt() and 0xff)
    }

    private fun info(b: ByteArray): Info? {
        var pmtPid = -1
        var o = 0
        while (o + PKT <= b.size) {
            if (b[o] != 0x47.toByte()) { o++; continue }
            val p = pid(b, o)
            if (p == 0 && pusi(b, o) && pmtPid < 0) {
                val q = sectionStart(b, o)
                pmtPid = ((b[q + 10].toInt() and 0x1f) shl 8) or (b[q + 11].toInt() and 0xff)
            } else if (p == pmtPid && pusi(b, o)) {
                val q = sectionStart(b, o)
                val secLen = ((b[q + 1].toInt() and 0x0f) shl 8) or (b[q + 2].toInt() and 0xff)
                val prog = ((b[q + 3].toInt() and 0xff) shl 8) or (b[q + 4].toInt() and 0xff)
                val pcr = ((b[q + 8].toInt() and 0x1f) shl 8) or (b[q + 9].toInt() and 0xff)
                val progInfo = ((b[q + 10].toInt() and 0x0f) shl 8) or (b[q + 11].toInt() and 0xff)
                var e = q + 12 + progInfo
                val end = minOf(q + 3 + secLen - 4, o + PKT)
                val streams = mutableListOf<Pair<Int, Int>>()
                while (e + 5 <= end) {
                    val st = b[e].toInt() and 0xff
                    val ep = ((b[e + 1].toInt() and 0x1f) shl 8) or (b[e + 2].toInt() and 0xff)
                    val esInfo = ((b[e + 3].toInt() and 0x0f) shl 8) or (b[e + 4].toInt() and 0xff)
                    streams += st to ep
                    e += 5 + esInfo
                }
                return Info(pmtPid, prog, pcr, streams)
            }
            o += PKT
        }
        return null
    }

    private val VIDEO = setOf(0x1b, 0x24, 0x02)
    private val AUDIO = setOf(0x0f, 0x11, 0x03, 0x04, 0x81, 0x87)

    /** Returns the muxed segment, or the unchanged video segment if anything looks unexpected. */
    fun mux(video: ByteArray, audio: ByteArray, audioOffsetMs: Int = 0): ByteArray {
        val vi = info(video) ?: return video.also { println("[TsMux] no PMT in video") }
        val ai = info(audio) ?: return video.also { println("[TsMux] no PMT in audio") }
        val vs = vi.streams.firstOrNull { it.first in VIDEO } ?: return video
        val asr = ai.streams.firstOrNull { it.first in AUDIO } ?: return video
        if (vi.streams.any { it.first in AUDIO }) return video          // already muxed

        val used = mutableSetOf(0, 0x11, vi.pmtPid, vi.pcrPid) + vi.streams.map { it.second }
        var newAPid = 0x101
        while (newAPid in used) newAPid++

        val pmtBody = buildPmtSection(vi.programNumber, vi.pcrPid, listOf(vs.first to vs.second, asr.first to newAPid))

        // collect packets
        val vPk = ArrayList<Int>()
        var o = 0
        while (o + PKT <= video.size) { if (video[o] == 0x47.toByte()) { vPk += o; o += PKT } else o++ }
        val aPk = ArrayList<Int>()
        o = 0
        while (o + PKT <= audio.size) {
            if (audio[o] == 0x47.toByte()) { if (pid(audio, o) == asr.second) aPk += o; o += PKT } else o++
        }
        if (vPk.isEmpty() || aPk.isEmpty()) return video

        val out = ByteArrayOutputStream(video.size + aPk.size * PKT + PKT)
        var aDone = 0
        vPk.forEachIndexed { i, vo ->
            val p = pid(video, vo)
            if (p == vi.pmtPid) {
                if (pusi(video, vo)) out.write(pmtPacket(vi.pmtPid, video[vo + 3].toInt() and 0x0f, pmtBody))
                // non-start PMT continuation packets are dropped (our PMT fits in one packet)
            } else {
                out.write(video, vo, PKT)
            }
            // interleave audio proportionally to keep both tracks progressing together
            val target = ((i + 1).toLong() * aPk.size / vPk.size).toInt()
            while (aDone < target) {
                val ao = aPk[aDone++]
                val pkt = audio.copyOfRange(ao, ao + PKT)
                pkt[1] = ((pkt[1].toInt() and 0xE0) or ((newAPid shr 8) and 0x1f)).toByte()
                pkt[2] = (newAPid and 0xff).toByte()
                if (audioOffsetMs != 0 && pusi(pkt, 0)) shiftPts(pkt, 0, audioOffsetMs.toLong() * 90)
                out.write(pkt)
            }
        }
        return out.toByteArray()
    }

    /** Muxed segment: shift the PTS/DTS of its audio stream in place (for "Adjust audio sync"). */
    fun shiftAudio(seg: ByteArray, offsetMs: Int): Int {
        if (offsetMs == 0) return 0
        val i = info(seg) ?: return 0
        val aPid = i.streams.firstOrNull { it.first in AUDIO }?.second ?: return 0
        var n = 0
        var o = 0
        while (o + PKT <= seg.size) {
            if (seg[o] != 0x47.toByte()) { o++; continue }
            if (pid(seg, o) == aPid && pusi(seg, o)) { shiftPts(seg, o, offsetMs.toLong() * 90); n++ }
            o += PKT
        }
        return n
    }

    /** Shifts PTS/DTS of the PES header that starts in the packet at [base] (90 kHz ticks). */
    private fun shiftPts(b: ByteArray, base: Int, ticks: Long) {
        val afc = (b[base + 3].toInt() shr 4) and 3
        var q = 4
        if (afc == 2 || afc == 3) q += 1 + (b[base + 4].toInt() and 0xff)
        if (q + 14 > PKT) return
        q += base
        val p = b
        if (p[q] != 0.toByte() || p[q + 1] != 0.toByte() || p[q + 2] != 1.toByte()) return
        val flags = (p[q + 7].toInt() shr 6) and 3
        if ((flags and 2) != 0) writeTs(p, q + 9, readTs(p, q + 9) + ticks)
        if (flags == 3) writeTs(p, q + 14, readTs(p, q + 14) + ticks)
    }

    private fun readTs(p: ByteArray, o: Int): Long =
        (((p[o].toLong() shr 1) and 0x07) shl 30) or ((p[o + 1].toLong() and 0xff) shl 22) or
            (((p[o + 2].toLong() shr 1) and 0x7f) shl 15) or ((p[o + 3].toLong() and 0xff) shl 7) or
            ((p[o + 4].toLong() shr 1) and 0x7f)

    private fun writeTs(p: ByteArray, o: Int, v0: Long) {
        val v = v0 and 0x1FFFFFFFFL
        val marker = p[o].toInt() and 0xF0
        p[o] = (marker or (((v shr 30) and 0x07).toInt() shl 1) or 1).toByte()
        p[o + 1] = ((v shr 22) and 0xff).toByte()
        p[o + 2] = ((((v shr 15) and 0x7f).toInt() shl 1) or 1).toByte()
        p[o + 3] = ((v shr 7) and 0xff).toByte()
        p[o + 4] = (((v and 0x7f).toInt() shl 1) or 1).toByte()
    }

    private fun buildPmtSection(program: Int, pcrPid: Int, es: List<Pair<Int, Int>>): ByteArray {
        val s = ByteArrayOutputStream()
        val len = 9 + es.size * 5 + 4
        s.write(0x02)
        s.write(0xB0 or ((len shr 8) and 0x0f)); s.write(len and 0xff)
        s.write((program shr 8) and 0xff); s.write(program and 0xff)
        s.write(0xC1); s.write(0x00); s.write(0x00)
        s.write(0xE0 or ((pcrPid shr 8) and 0x1f)); s.write(pcrPid and 0xff)
        s.write(0xF0); s.write(0x00)
        es.forEach { (type, p) ->
            s.write(type); s.write(0xE0 or ((p shr 8) and 0x1f)); s.write(p and 0xff); s.write(0xF0); s.write(0x00)
        }
        val sec = s.toByteArray()
        val crc = crc32(sec)
        return sec + byteArrayOf((crc ushr 24).toByte(), (crc ushr 16).toByte(), (crc ushr 8).toByte(), crc.toByte())
    }

    private fun pmtPacket(pmtPid: Int, cc: Int, section: ByteArray): ByteArray {
        val p = ByteArray(PKT) { 0xFF.toByte() }
        p[0] = 0x47
        p[1] = (0x40 or ((pmtPid shr 8) and 0x1f)).toByte()
        p[2] = (pmtPid and 0xff).toByte()
        p[3] = (0x10 or (cc and 0x0f)).toByte()
        p[4] = 0                                       // pointer field
        System.arraycopy(section, 0, p, 5, section.size)
        return p
    }

    /** CRC-32/MPEG-2 */
    private fun crc32(d: ByteArray): Int {
        var crc = -1
        for (byte in d) {
            crc = crc xor ((byte.toInt() and 0xff) shl 24)
            repeat(8) { crc = if (crc and 0x80000000.toInt() != 0) (crc shl 1) xor 0x04C11DB7 else crc shl 1 }
        }
        return crc
    }
}
