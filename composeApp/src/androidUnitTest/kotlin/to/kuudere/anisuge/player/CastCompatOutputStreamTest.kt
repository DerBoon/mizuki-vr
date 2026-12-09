package com.r3ap3redit.anisurgex.player

import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class CastCompatOutputStreamTest {
    private fun tsWithSps(level: Int, packets: Int = 3, spsPacket: Int = 1, offsetInPacket: Int = 20): ByteArray {
        val body = ByteArray(188 * packets)
        for (p in 0 until packets) body[p * 188] = 0x47
        val i = spsPacket * 188 + offsetInPacket
        // 00 00 01 | NAL 0x67 (SPS) | profile 100 | constraints | level
        body[i + 2] = 1; body[i + 3] = 0x67; body[i + 4] = 100; body[i + 6] = level.toByte()
        return body
    }

    private fun send(head: String, body: ByteArray, chunk: Int = 100): ByteArray {
        val sink = ByteArrayOutputStream()
        BufferedOutputStream(CastCompatOutputStream(sink)).apply {
            write(head.toByteArray())
            var o = 0
            while (o < body.size) { val n = minOf(chunk, body.size - o); write(body, o, n); o += n }
            flush()
        }
        return sink.toByteArray()
    }

    private fun tsHead(len: Int, extra: String = "") =
        "HTTP/1.1 200 OK\r\nContent-Type: video/mp2t\r\nContent-Length: $len\r\n$extra\r\n"

    @Test fun capsSpsLevelAbove42InTsSegments() {
        val body = tsWithSps(level = 0x32)
        val head = tsHead(body.size)
        val out = send(head, body)
        assertEquals(head.length + body.size, out.size)
        assertEquals(41, out[head.length + 188 + 20 + 6].toInt())
    }

    @Test fun keepsSupportedLevels() {
        val body = tsWithSps(level = 40)
        val head = tsHead(body.size)
        assertContentEquals(head.toByteArray() + body, send(head, body))
    }

    @Test fun ignoresSpsWhoseLevelByteCrossesAPacketBoundary() {
        val body = tsWithSps(level = 0x32, offsetInPacket = 184)
        val head = tsHead(body.size)
        assertContentEquals(head.toByteArray() + body, send(head, body))
    }

    @Test fun passesPartialResponsesThrough() {
        val body = tsWithSps(level = 0x32)
        val head = tsHead(body.size, "Content-Range: bytes 0-${body.size - 1}/9999\r\n")
        assertContentEquals(head.toByteArray() + body, send(head, body))
    }

    @Test fun capsAvcCodecsInPlaylistsWithoutChangingLength() {
        val pl = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1,CODECS=\"avc1.640032,mp4a.40.2\"\nv.m3u8\n"
        val head = "HTTP/1.1 200 OK\r\nContent-Type: application/vnd.apple.mpegurl\r\nContent-Length: ${pl.length}\r\n\r\n"
        val out = String(send(head, pl.toByteArray(), chunk = 7))
        assertEquals(head + pl.replace("avc1.640032", "avc1.640029"), out)
    }

    @Test fun leavesOtherContentTypesAlone() {
        val body = tsWithSps(level = 0x32)
        val head = "HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Length: ${body.size}\r\n\r\n"
        assertContentEquals(head.toByteArray() + body, send(head, body))
    }
}
