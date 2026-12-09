package com.r3ap3redit.anisurgex.utils

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.Base64
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FlixDownloadIntegrationTest {
    @Test
    fun encryptedMaskedAudioIsIncludedAndMissingAudioFails() = runBlocking {
        assumeTrue("Requires FFmpeg and ffprobe", available("ffmpeg") && available("ffprobe"))
        val dir = Files.createTempDirectory("flix-download-test").toFile()
        val pool = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = pool
        try {
            runCommand(listOf("ffmpeg", "-v", "error", "-f", "lavfi", "-i", "color=size=160x90:rate=24",
                "-t", "2", "-c:v", "libx264", "-f", "mpegts", File(dir, "video.ts").path))
            runCommand(listOf("ffmpeg", "-v", "error", "-f", "lavfi", "-i", "sine=frequency=440:sample_rate=44100",
                "-t", "2", "-ac", "2", "-c:a", "aac", "-f", "mpegts", File(dir, "audio.ts").path))

            val key = ByteArray(16) { it.toByte() }
            val iv = ByteArray(16) { (it + 16).toByte() }
            fun encrypt(bytes: ByteArray): ByteArray = Cipher.getInstance("AES/CBC/PKCS5Padding").run {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
                doFinal(bytes)
            }
            fun playlist(segment: String) = """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-TARGETDURATION:2
                #EXT-X-KEY:METHOD=AES-128,URI="key.bin",IV=0x101112131415161718191a1b1c1d1e1f
                #EXTINF:2.0,
                $segment
                #EXT-X-ENDLIST
            """.trimIndent()
            val mask = "f53c899a9f60202fc47f07bf45e1fe018a661446f8c1f31e1141f68419757638"
                .chunked(2).map { it.toInt(16) }
            val audio = playlist("audio.png").toByteArray()
            val maskedAudio = Base64.getEncoder().encode(ByteArray(audio.size) {
                (audio[it].toInt() xor mask[it % mask.size]).toByte()
            })
            val routes = mapOf(
                "/video.m3u8" to playlist("video.webp").toByteArray(),
                "/audio/native.m3u8" to maskedAudio,
                "/key.bin" to key, "/audio/key.bin" to key,
                "/video.webp" to encrypt(File(dir, "video.ts").readBytes()),
                "/audio/audio.png" to encrypt(File(dir, "audio.ts").readBytes()),
            )
            server.createContext("/") { exchange ->
                val headersOk = exchange.requestHeaders.getFirst("Referer") == "https://flixcloud.cc/" &&
                    exchange.requestHeaders.getFirst("Origin") == "https://flixcloud.cc"
                val bytes = routes[exchange.requestURI.path]
                val status = if (!headersOk) 403 else if (bytes == null) 404 else 200
                val response = if (status == 200) bytes!! else "unavailable".toByteArray()
                exchange.responseHeaders.set("Content-Type", if (exchange.requestURI.path.endsWith(".m3u8"))
                    "application/vnd.apple.mpegurl" else "application/octet-stream")
                exchange.sendResponseHeaders(status, response.size.toLong())
                exchange.responseBody.use { it.write(response) }
            }
            server.start()
            val base = "http://127.0.0.1:${server.address.port}"
            suspend fun mux(audioUrl: String, output: File) = muxToMkv(
                videoPath = "$base/video.m3u8", audioPath = audioUrl,
                subtitles = emptyList(), fonts = emptyList(), metadataPath = null,
                outputPath = output.path,
                inputHeaders = mapOf("Referer" to "https://flixcloud.cc/", "Origin" to "https://flixcloud.cc"),
            )
            val output = File(dir, "download.mkv")
            assertTrue(mux("$base/audio/native.m3u8", output))
            val codecs = runCommand(listOf("ffprobe", "-v", "error", "-show_entries", "stream=codec_type,codec_name",
                "-of", "csv=p=0", output.path))
            assertTrue(codecs.contains("h264,video"), codecs)
            assertTrue(codecs.contains("aac,audio"), codecs)
            assertFalse(mux("$base/missing.m3u8", File(dir, "missing-audio.mkv")))
        } finally {
            server.stop(0)
            pool.shutdownNow()
            dir.deleteRecursively()
        }
    }

    private fun available(command: String): Boolean = runCatching {
        ProcessBuilder(command, "-version").redirectErrorStream(true).start().let {
            it.inputStream.readBytes()
            it.waitFor() == 0
        }
    }.getOrDefault(false)

    private fun runCommand(args: List<String>): String {
        val process = ProcessBuilder(args).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { output }
        return output
    }
}
