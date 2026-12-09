package com.r3ap3redit.anisurgex.player

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import com.r3ap3redit.anisurgex.utils.networkUrl
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HlsSegmentPrefetchTest {
    @Test
    fun prefetchedImageSegmentsAreUnwrappedAndClientRangesUseTransportStreamOffsets() {
        val workers = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = workers
        val ts = ByteArray(188 * 4) { if (it % 188 == 0) 0x47 else (it % 128).toByte() }
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
            0, 0, 0, 0, 0x49, 0x45, 0x4e, 0x44, 0, 0, 0, 0)
        server.createContext("/") { exchange ->
            val playlist = exchange.requestURI.path.endsWith(".m3u8")
            val body = if (playlist) {
                "#EXTM3U\n#EXT-X-TARGETDURATION:6\n#EXTINF:6,\n0.image\n#EXTINF:6,\n1.image\n#EXT-X-ENDLIST\n".toByteArray()
            } else png + ts
            exchange.responseHeaders.set("Content-Type", if (playlist) "application/vnd.apple.mpegurl" else "image/png")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val original = "http://127.0.0.1:${server.address.port}/media.m3u8"
        val proxy = LocalStreamProxy()
        try {
            val media = networkUrl(proxy.proxyUrl(original, emptyMap())).readText().lineSequence()
                .filter { it.startsWith("http") }.toList()
            assertContentEquals(ts, networkUrl(media[0]).readBytes())
            val partial = networkUrl(media[1]).openConnection() as java.net.HttpURLConnection
            partial.setRequestProperty("Range", "bytes=188-375")
            try {
                assertEquals(206, partial.responseCode)
                assertEquals("bytes 188-375/${ts.size}", partial.getHeaderField("Content-Range"))
                assertContentEquals(ts.copyOfRange(188, 376), partial.inputStream.use { it.readBytes() })
            } finally {
                partial.disconnect()
            }
        } finally {
            proxy.release(original)
            server.stop(0)
            workers.shutdownNow()
        }
    }

    @Test
    fun fetchesFiveSegmentsTogetherReusesThemAndFollowsSeekWithHeadersAndEncryptedBytes() {
        val workers = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = workers
        val firstFiveStarted = CountDownLatch(5)
        val finishSegments = CountDownLatch(1)
        val requests = ConcurrentHashMap<Int, AtomicInteger>()
        val invalidHeaders = AtomicInteger()
        val keyRequests = AtomicInteger()
        fun payload(index: Int) = ByteArray(1024) { (it * 31 + index).toByte() }
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            if (exchange.requestHeaders.getFirst("Referer") != "https://flixcloud.cc/" ||
                exchange.requestHeaders.getFirst("Origin") != "https://flixcloud.cc"
            ) invalidHeaders.incrementAndGet()
            val body = when {
                path.endsWith(".m3u8") -> buildString {
                    append("#EXTM3U\n#EXT-X-TARGETDURATION:6\n")
                    append("#EXT-X-KEY:METHOD=AES-128,URI=\"key.bin\"\n")
                    repeat(15) { append("#EXTINF:6.0,\nseg-$it.webp\n") }
                    append("#EXT-X-ENDLIST\n")
                }.toByteArray()
                path.endsWith("key.bin") -> ByteArray(16).also { keyRequests.incrementAndGet() }
                else -> {
                    val index = path.substringAfterLast("seg-").substringBefore('.').toInt()
                    requests.getOrPut(index) { AtomicInteger() }.incrementAndGet()
                    if (index < 5) firstFiveStarted.countDown()
                    finishSegments.await(5, TimeUnit.SECONDS)
                    payload(index)
                }
            }
            exchange.responseHeaders.set("Content-Type", if (path.endsWith(".m3u8"))
                "application/vnd.apple.mpegurl" else "application/octet-stream")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val proxy = LocalStreamProxy()
        val original = "http://127.0.0.1:${server.address.port}/_v7/test/media.m3u8"
        try {
            val master = proxy.proxyUrl(original, mapOf("Referer" to "https://flixcloud.cc/", "Origin" to "https://flixcloud.cc"))
            val media = networkUrl(master).readText().lineSequence().filter { it.startsWith("http") }.toList()
            assertTrue(requests.size <= 5, "Only the first playback window may start with the playlist")
            val first = workers.submit<ByteArray> { networkUrl(media[0]).readBytes() }
            assertTrue(firstFiveStarted.await(5, TimeUnit.SECONDS), "Five upstream segments must start before any completes")
            assertEquals((0..4).toSet(), requests.keys.toSet())
            assertEquals(0, keyRequests.get(), "AES keys are fetched by the player, not the segment queue")
            finishSegments.countDown()
            assertContentEquals(payload(0), first.get(5, TimeUnit.SECONDS))
            for (index in 1..4) assertContentEquals(payload(index), networkUrl(media[index]).readBytes())
            for (index in 0..4) assertEquals(1, requests[index]?.get(), "Segment $index should be fetched once")
            // A jump must use the new segment window and never return cached bytes from the old one.
            assertContentEquals(payload(12), networkUrl(media[12]).readBytes())
            assertContentEquals(payload(14), networkUrl(media[14]).readBytes())
            assertEquals(0, invalidHeaders.get())
        } finally {
            finishSegments.countDown()
            proxy.release(original)
            server.stop(0)
            workers.shutdownNow()
        }
    }
}
