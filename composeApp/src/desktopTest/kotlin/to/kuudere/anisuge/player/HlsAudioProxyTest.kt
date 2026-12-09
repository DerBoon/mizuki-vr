package com.r3ap3redit.anisurgex.player

import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.networkUrl
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlin.test.*

class HlsAudioProxyTest {
    @Test fun proxyAppliesBothAudioAndQualitySelectorsBeforeRewritingChildUrls() {
        val master = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Japanese",DEFAULT=YES,LANGUAGE="ja",URI="ja.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="English",DEFAULT=NO,LANGUAGE="en",URI="en.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="French",DEFAULT=NO,LANGUAGE="fr",URI="fr.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=5000000,AUDIO="audio"
            1080.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,AUDIO="audio"
            720.m3u8
        """.trimIndent()
        val upstream = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        upstream.createContext("/") { exchange ->
            val body = if (exchange.requestURI.path == "/master.m3u8") master else
                "#EXTM3U\n#EXT-X-ENDLIST\n#${exchange.requestURI.path}"
            val bytes = body.toByteArray()
            exchange.responseHeaders.set("Content-Type", "application/vnd.apple.mpegurl")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        upstream.start()
        val original = HlsPngTsStrip.withHlsAudioPreference(
            "http://127.0.0.1:${upstream.address.port}/master.m3u8#anisurge-hls-variant=1", "dub")
        val proxy = LocalStreamProxy()
        try {
            val body = networkUrl(proxy.proxyUrl(original, emptyMap())).readText()
            assertTrue("NAME=\"English\"" in body)
            assertFalse("NAME=\"Japanese\"" in body)
            assertFalse("NAME=\"French\"" in body)
            val audioUrl = Regex("URI=\"([^\"]+)\"").find(body)!!.groupValues[1]
            assertTrue("#/en.m3u8" in networkUrl(audioUrl).readText())
            val videoUrl = body.lineSequence().single { it.startsWith("http") }
            assertTrue("#/720.m3u8" in networkUrl(videoUrl).readText())
        } finally {
            proxy.release(original)
            upstream.stop(0)
        }
    }
}
