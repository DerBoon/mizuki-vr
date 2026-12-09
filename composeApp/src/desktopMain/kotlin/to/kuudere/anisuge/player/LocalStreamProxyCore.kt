package com.r3ap3redit.anisurgex.player

import com.r3ap3redit.anisurgex.utils.networkUrl
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.ProgressiveStreamAccel

internal class LocalStreamProxy {
    private companion object {
        init {
            // Also cover direct IDE/test launches before the first URL connection.
            // Packaged launches set this at JVM startup in compose.desktop.jvmArgs.
            System.setProperty("sun.net.http.allowRestrictedHeaders", "true")
        }
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }

    private data class Session(val headers: Map<String, String>)

    private val sessions = ConcurrentHashMap<String, Session>()
    private val urls = ConcurrentHashMap<String, String>()
    private val targets = ConcurrentHashMap<String, String>()
    private val segmentBuffer = HlsSegmentBuffer()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var serverPort: Int = 0

    /** Shared pool for parallel byte-range prefetch on slow progressive-MP4 CDNs. */
    private val rangeFetchPool = Executors.newCachedThreadPool { runnable ->
        thread(start = false, name = "anisurge-stream-range", isDaemon = true) { runnable.run() }
    }

    fun proxyUrl(url: String, headers: Map<String, String>?): String {
        val sessionId = UUID.randomUUID().toString()
        // Some HLS providers (notably anikoto-m3/mewstream) do not require custom
        // headers, but their segments still need the local proxy to disable broken
        // Range handling and unwrap fake-extension MPEG-TS responses.
        sessions[sessionId] = Session(headers.orEmpty())
        urls[url] = sessionId
        ensureStarted()
        return proxiedUrl(sessionId, url)
    }

    fun release(url: String) {
        urls.remove(url)?.let { sessionId ->
            sessions.remove(sessionId)
            segmentBuffer.release(sessionId)
            targets.keys.removeAll { it.startsWith("$sessionId:") }
        }
    }

    private fun ensureStarted() {
        System.setProperty("http.keepAlive", "true")
        System.setProperty("http.maxConnections", "30")
        if (serverSocket != null) return
        synchronized(this) {
            if (serverSocket != null) return
            val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            serverPort = socket.localPort
            thread(name = "anisurge-stream-proxy", isDaemon = true) {
                while (!socket.isClosed) {
                    try {
                        val client = socket.accept()
                        thread(name = "anisurge-stream-proxy-client", isDaemon = true) {
                            try {
                                handleClient(client)
                            } catch (_: SocketException) {
                            } catch (_: Exception) {
                            }
                        }
                    } catch (_: Exception) {
                        if (!socket.isClosed) stop()
                    }
                }
            }
        }
    }

    private fun stop() {
        synchronized(this) {
            try {
                serverSocket?.close()
            } catch (_: Exception) {
            }
            serverSocket = null
            serverPort = 0
        }
    }

    private fun handleClient(client: java.net.Socket) {
        client.use { socket ->
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2 || parts[0] != "GET") {
                writeStatus(output, 405, "Method Not Allowed")
                return
            }

            val requestHeaders = mutableMapOf<String, String>()
            while (true) {
                val line = readLine(input) ?: return
                if (line.isEmpty()) break
                val separator = line.indexOf(':')
                if (separator > 0) {
                    requestHeaders[line.substring(0, separator).trim().lowercase()] =
                        line.substring(separator + 1).trim()
                }
            }

            val path = parts[1]
            val pathParts = path.substringBefore('?').substringAfter("/proxy/", "").split('/')
            val sessionId = pathParts.getOrNull(0).orEmpty()
            val targetId = pathParts.getOrNull(1).orEmpty()
            val targetUrl = targets["$sessionId:$targetId"]
            val session = sessions[sessionId]
            if (session == null || targetUrl == null) {
                println(
                    "[LocalStreamProxy] 404 session=$sessionId target=$targetId " +
                        "knownSessions=${sessions.size} path=$path",
                )
                writeStatus(output, 404, "Not Found")
                return
            }

            try {
                proxyRequest(output, targetUrl, sessionId, session, requestHeaders["range"])
            } catch (e: Exception) {
                println("[LocalStreamProxy] proxyRequest error: ${e.message} url=$targetUrl")
                e.printStackTrace()
                try {
                    writeStatus(output, 502, "Bad Gateway")
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun proxyRequest(
        output: BufferedOutputStream,
        targetUrl: String,
        sessionId: String,
        session: Session,
        range: String?
    ) {
        // Slow progressive-MP4 CDNs (All anime / Wix / fast4speed) bottleneck on a single
        // connection. Fetch the requested range in parallel 1 MiB chunks instead.
        if (ProgressiveStreamAccel.shouldAccelerate(targetUrl)) {
            if (proxyAcceleratedRange(output, targetUrl, session, range)) return
        }

        if (serveBufferedSegment(output, targetUrl, sessionId, session, range)) return

        val connection = (networkUrl(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            session.headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (session.headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                setRequestProperty("User-Agent", DEFAULT_USER_AGENT)
            }
            if (session.headers.keys.none { it.equals("Accept", ignoreCase = true) }) {
                setRequestProperty("Accept", "*/*")
            }
            val skipUpstreamRange = HlsPngTsStrip.needsFullSegmentFetch(targetUrl)
            if (!skipUpstreamRange) {
                range?.let { setRequestProperty("Range", it) }
            }
        }

        try {
            val status = connection.responseCode
            val contentType = connection.contentType.orEmpty()
            // Automatic redirect-following updates connection.url to the final resolved location
            // (e.g. aniko-sc's mt.nekostream.site/segment/* 302s to the disguised p1.ipstatp.com CDN).
            // Check both the pre- and post-redirect URL so disguised PNG+TS payloads are still stripped.
            val resolvedUrl = runCatching { connection.url?.toString() }.getOrNull() ?: targetUrl
            val isDisguised = HlsPngTsStrip.isDisguisedTsCdnHost(targetUrl) ||
                    HlsPngTsStrip.isDisguisedTsCdnHost(resolvedUrl)
            val needsFullFetch = isDisguised ||
                    HlsPngTsStrip.needsFullSegmentFetch(targetUrl) ||
                    HlsPngTsStrip.needsFullSegmentFetch(resolvedUrl) ||
                    HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(targetUrl) ||
                    HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(resolvedUrl)
            val source = if (status >= 400) connection.errorStream else connection.inputStream
            if (source == null) {
                writeStatus(output, status, connection.responseMessage ?: "OK")
                return
            }

            // Anikage serves HLS masters as `…/index.txt` with text/plain — URL/type checks alone miss them.
            // Sniff #EXTM3U so we rewrite segment URIs through this proxy (Referer/Origin on every hop).
            if (isPlaylist(targetUrl, contentType) || isLikelyHlsMasterUrl(targetUrl, resolvedUrl)) {
                val body = source.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                // flixcloud masks some playlists (audio sub-playlists always) as base64 XOR;
                // decode to plain m3u8 before the format check and rewriting.
                val decodedFlix = HlsPngTsStrip.flixMaskedPlaylistToPlain(body)
                if (decodedFlix != null) {
                    println("[LocalStreamProxy] flix masked playlist decoded bytes=${body.length} path=${targetUrl.substringBefore('?').takeLast(50)}")
                }
                val plain = decodedFlix ?: body
                if (plain.trimStart().startsWith("#EXTM3U")) {
                    val baseForRewrite = if (HlsPngTsStrip.hasHlsSelection(targetUrl)) targetUrl else resolvedUrl.ifBlank { targetUrl }
                    val rewritten = rewritePlaylist(plain, baseForRewrite, sessionId)
                    val bytes = rewritten.toByteArray(StandardCharsets.UTF_8)
                    println(
                        "[LocalStreamProxy] HLS playlist rewrite ok bytes=${bytes.size} " +
                            "base=${baseForRewrite.takeLast(60)}",
                    )
                    writeHeaders(output, 200, "OK", "application/vnd.apple.mpegurl", bytes.size.toLong())
                    output.write(bytes)
                    output.flush()
                    return
                }
                println(
                    "[LocalStreamProxy] expected playlist but body not #EXTM3U " +
                        "ct=$contentType head=${plain.take(80).replace("\n", " ")}",
                )
                // Not actually a playlist — fall through with raw body bytes
                val bytes = plain.toByteArray(StandardCharsets.UTF_8)
                writeHeaders(
                    output,
                    status,
                    connection.responseMessage ?: "OK",
                    proxiedContentType(targetUrl, contentType),
                    bytes.size.toLong(),
                )
                output.write(bytes)
                output.flush()
            } else if (isDisguised) {
                if (range.isNullOrBlank() && connection.contentLengthLong > 0) {
                    val headBuffer = ByteArray(16384)
                    var headBytesRead = 0
                    source.use { src ->
                        while (headBytesRead < headBuffer.size) {
                            val r = src.read(headBuffer, headBytesRead, headBuffer.size - headBytesRead)
                            if (r < 0) break
                            headBytesRead += r
                        }
                        val tsOffset = HlsPngTsStrip.findTsStartOffset(headBuffer, headBytesRead)
                        val adjustedLength = connection.contentLengthLong - tsOffset
                        writeHeaders(
                            output,
                            status,
                            connection.responseMessage ?: "OK",
                            proxiedContentType(resolvedUrl, contentType),
                            adjustedLength,
                            listOfNotNull(
                                connection.getHeaderField("Accept-Ranges")?.let { "Accept-Ranges" to it }
                            )
                        )
                        if (headBytesRead > tsOffset) {
                            output.write(headBuffer, tsOffset, headBytesRead - tsOffset)
                        }
                        val transferBuffer = ByteArray(16384)
                        while (true) {
                            val r = src.read(transferBuffer)
                            if (r < 0) break
                            output.write(transferBuffer, 0, r)
                        }
                    }
                } else {
                    val maxSeg = com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES
                    val raw = source.use { readBytesCapped(it, maxSeg) }
                    val payload = HlsPngTsStrip.stripPngTsWrapper(raw)
                    val slice = sliceForClientRange(payload, range)
                    val responseHeaders = buildSegmentResponseHeaders(
                        upstreamStatus = status,
                        clientRange = range,
                        payloadSize = payload.size,
                        upstreamAcceptRanges = connection.getHeaderField("Accept-Ranges"),
                    )
                    writeHeaders(
                        output,
                        responseHeaders.status,
                        responseHeaders.message,
                        proxiedContentType(resolvedUrl, contentType),
                        slice.size.toLong(),
                        responseHeaders.extra,
                    )
                    output.write(slice)
                }
            } else if (needsFullFetch) {
                val maxSeg = com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES
                val contentLen = connection.contentLengthLong
                if (contentLen > maxSeg) {
                    writeHeaders(
                        output,
                        status,
                        connection.responseMessage ?: "OK",
                        proxiedContentType(resolvedUrl, contentType),
                        contentLen,
                        listOf("Accept-Ranges" to "bytes"),
                    )
                    source.use { it.copyTo(output) }
                } else {
                    val raw = source.use { readBytesCapped(it, maxSeg) }
                    val slice = sliceForClientRange(raw, range)
                    val responseHeaders = buildSegmentResponseHeaders(
                        upstreamStatus = status,
                        clientRange = range,
                        payloadSize = raw.size,
                        upstreamAcceptRanges = "bytes",
                    )
                    writeHeaders(
                        output,
                        responseHeaders.status,
                        responseHeaders.message,
                        proxiedContentType(resolvedUrl, contentType),
                        slice.size.toLong(),
                        responseHeaders.extra,
                    )
                    output.write(slice)
                }
            } else {
                val responseHeaders = listOfNotNull(
                    connection.getHeaderField("Content-Range")?.let { "Content-Range" to it },
                    connection.getHeaderField("Accept-Ranges")?.let { "Accept-Ranges" to it },
                )
                writeHeaders(
                    output,
                    status,
                    connection.responseMessage ?: "OK",
                    proxiedContentType(resolvedUrl, contentType),
                    connection.contentLengthLong,
                    responseHeaders,
                )
                source.use { it.copyTo(output) }
            }
            output.flush()
        } catch (_: SocketException) {
        } catch (_: Exception) {
            try {
                writeStatus(output, 502, "Bad Gateway")
            } catch (_: Exception) {
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Fetch the requested segment and four successors concurrently, retaining headers and AES bytes. */
    private fun serveBufferedSegment(
        output: BufferedOutputStream,
        targetUrl: String,
        sessionId: String,
        session: Session,
        range: String?,
    ): Boolean {
        val segment = runBlocking {
            segmentBuffer.read(sessionId, targetUrl) { url, encrypted ->
                fetchBufferedSegment(session, url, encrypted)
            }
        } ?: return false
        val slice = sliceForClientRange(segment.bytes, range)
        val headers = buildSegmentResponseHeaders(200, range, segment.bytes.size, "bytes")
        writeHeaders(output, headers.status, headers.message, segment.contentType, slice.size.toLong(), headers.extra)
        output.write(slice)
        output.flush()
        return true
    }

    private fun fetchBufferedSegment(session: Session, url: String, encrypted: Boolean): HlsSegmentBuffer.Segment? {
        val upstream = (networkUrl(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            applySessionHeaders(session)
        }
        try {
            if (upstream.responseCode != 200 ||
                upstream.contentLengthLong > com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES
            ) return null
            val raw = upstream.inputStream.use {
                readBytesCapped(it, com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES + 1)
            }
            if (raw.isEmpty() ||
                raw.size > com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES
            ) return null
            val resolved = upstream.url.toString()
            val disguised = HlsPngTsStrip.isDisguisedTsCdnHost(url) ||
                HlsPngTsStrip.isDisguisedTsCdnHost(resolved)
            val payload = if (!encrypted && disguised) HlsPngTsStrip.stripPngTsWrapper(raw) else raw
            return HlsSegmentBuffer.Segment(payload, proxiedContentType(resolved, upstream.contentType.orEmpty()))
        } finally {
            upstream.disconnect()
        }
    }

    private data class ProbeResult(val totalSize: Long, val contentType: String)

    /** Apply session + default headers to an upstream connection. */
    private fun HttpURLConnection.applySessionHeaders(session: Session) {
        session.headers.forEach { (name, value) -> setRequestProperty(name, value) }
        if (session.headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            setRequestProperty("User-Agent", DEFAULT_USER_AGENT)
        }
        if (session.headers.keys.none { it.equals("Accept", ignoreCase = true) }) {
            setRequestProperty("Accept", "*/*")
        }
    }

    /**
     * Stream [targetUrl] to [output] using parallel ranged GETs so slow progressive-MP4 CDNs are
     * not bottlenecked by a single connection. Chunks are fetched a few at a time and written in
     * order; the ordered write blocks on the player socket once mpv's cache is full, which throttles
     * prefetch (peak buffering ≈ PARALLELISM × CHUNK_SIZE).
     *
     * Returns true if the request was handled. Returns false only when nothing has been written yet
     * (e.g. the CDN ignores Range), so the caller can fall back to the single-connection path.
     */
    private fun proxyAcceleratedRange(
        output: BufferedOutputStream,
        targetUrl: String,
        session: Session,
        range: String?,
    ): Boolean {
        val probe = probeRangeSupport(targetUrl, session) ?: return false
        val totalSize = probe.totalSize
        if (totalSize <= 0) return false

        val isPartial = !range.isNullOrBlank()
        val (start, endInclusive) = if (isPartial) {
            parseHttpRangeLong(range, totalSize) ?: return false
        } else {
            0L to (totalSize - 1)
        }

        val contentLength = endInclusive - start + 1
        if (contentLength <= 0) return false

        val chunkStarts = buildList {
            var pos = start
            while (pos <= endInclusive) {
                add(pos)
                pos += ProgressiveStreamAccel.CHUNK_SIZE
            }
        }

        val extra = mutableListOf("Accept-Ranges" to "bytes")
        val status: Int
        val message: String
        if (isPartial) {
            status = 206
            message = "Partial Content"
            extra.add("Content-Range" to "bytes $start-$endInclusive/$totalSize")
        } else {
            status = 200
            message = "OK"
        }

        // Once headers are written we are committed (no fall-back).
        writeHeaders(
            output,
            status,
            message,
            proxiedContentType(targetUrl, probe.contentType),
            contentLength,
            extra,
        )

        val futures = HashMap<Int, Future<ByteArray>>()
        var nextToSchedule = 0
        var nextToWrite = 0

        fun schedule(index: Int) {
            val chunkStart = chunkStarts[index]
            val chunkEnd = minOf(chunkStart + ProgressiveStreamAccel.CHUNK_SIZE - 1, endInclusive)
            futures[index] = rangeFetchPool.submit(
                Callable { fetchRangeChunk(targetUrl, session, chunkStart, chunkEnd) }
            )
        }

        try {
            while (nextToSchedule < chunkStarts.size && nextToSchedule < ProgressiveStreamAccel.PARALLELISM) {
                schedule(nextToSchedule)
                nextToSchedule++
            }
            while (nextToWrite < chunkStarts.size) {
                val future = futures.remove(nextToWrite) ?: break
                val bytes = future.get()
                output.write(bytes)
                nextToWrite++
                if (nextToSchedule < chunkStarts.size) {
                    schedule(nextToSchedule)
                    nextToSchedule++
                }
            }
            output.flush()
        } catch (_: SocketException) {
            // Player closed the connection (seek / episode change) — stop quietly.
        } catch (_: Exception) {
            // Mid-stream upstream failure after headers were sent; nothing to fall back to.
        } finally {
            futures.values.forEach { it.cancel(true) }
        }
        return true
    }

    /** 1-byte ranged probe: confirms Range support and reads total size + content type. */
    private fun probeRangeSupport(targetUrl: String, session: Session): ProbeResult? {
        val connection = (networkUrl(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            applySessionHeaders(session)
            setRequestProperty("Range", "bytes=0-0")
        }
        return try {
            val status = connection.responseCode
            if (status != 206) return null
            val contentRange = connection.getHeaderField("Content-Range") ?: return null
            val total = contentRange.substringAfterLast('/', "").trim().toLongOrNull() ?: return null
            runCatching { connection.inputStream.use { it.readBytes() } }
            ProbeResult(total, connection.contentType.orEmpty())
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchRangeChunk(
        targetUrl: String,
        session: Session,
        start: Long,
        endInclusive: Long,
    ): ByteArray {
        val connection = (networkUrl(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            applySessionHeaders(session)
            setRequestProperty("Range", "bytes=$start-$endInclusive")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("range chunk HTTP $status")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseHttpRangeLong(range: String, totalSize: Long): Pair<Long, Long>? {
        if (!range.startsWith("bytes=", ignoreCase = true) || totalSize <= 0) return null
        val spec = range.substringAfter("bytes=").substringBefore(',').trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startText = spec.substring(0, dash).trim()
        val endText = spec.substring(dash + 1).trim()
        val start: Long
        val endInclusive: Long
        if (startText.isEmpty()) {
            val suffix = endText.toLongOrNull() ?: return null
            start = (totalSize - suffix).coerceAtLeast(0)
            endInclusive = totalSize - 1
        } else {
            start = startText.toLongOrNull() ?: return null
            endInclusive = if (endText.isEmpty()) totalSize - 1 else (endText.toLongOrNull() ?: return null)
        }
        if (start < 0 || endInclusive < start || start >= totalSize) return null
        return start to minOf(endInclusive, totalSize - 1)
    }

    private fun rewritePlaylist(body: String, baseUrl: String, sessionId: String): String {
        val selection = HlsPngTsStrip.selectHlsMasterVariant(body, baseUrl)
        val playlistBody = selection?.first ?: body
        val playlistBaseUrl = selection?.second ?: baseUrl.substringBefore('#')

        // Zen/flix encrypted playlists (fetch9.flixcloud.cc): segments must stay on their image
        // extension so the CDN returns the AES ciphertext the declared EXT-X-KEY expects; its
        // .ts twin is plain MPEG-TS and decrypting it yields garbage.
        val declaresEncryption = playlistBody.lineSequence().any {
            it.trimStart().startsWith("#EXT-X-KEY", ignoreCase = true)
        }
        // Byte-range/fMP4 and subtitle playlists retain the original streaming path.
        // Register only media playlists, so loading a master never fetches every quality.
        val mediaLines = playlistBody.lines().map { it.trim() }
        if (mediaLines.any { it.startsWith("#EXTINF:") } &&
            mediaLines.none { it.startsWith("#EXT-X-BYTERANGE") || it.startsWith("#EXT-X-MAP") }
        ) {
            val segmentUrls = mediaLines.filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
                val resolved = URI(playlistBaseUrl).resolve(line).toString()
                if (declaresEncryption) resolved else HlsPngTsStrip.zenDisguisedSegmentToTs(resolved)
            }
            if (segmentUrls.none { it.substringBefore('?').endsWith(".vtt", ignoreCase = true) }) {
                segmentBuffer.register(sessionId, playlistBaseUrl, segmentUrls, declaresEncryption)
                sessions[sessionId]?.let { session ->
                    segmentBuffer.prime(sessionId, playlistBaseUrl) { url, encrypted ->
                        fetchBufferedSegment(session, url, encrypted)
                    }
                }
            }
        }
        val rewritten = playlistBody.lineSequence().joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> line
                trimmed.startsWith("#") && trimmed.contains("URI=\"") ->
                    rewriteUriAttribute(line, playlistBaseUrl, sessionId, declaresEncryption)
                trimmed.startsWith("#") -> line
                // Playlist media lines are always segments (or nested playlists).
                else -> proxiedUrl(
                    sessionId,
                    URI(playlistBaseUrl).resolve(trimmed).toString(),
                    fromPlaylistLine = true,
                    applyZenSegmentToTs = !declaresEncryption,
                )
            }
        }
        // Completed Mewstream episodes can omit EXT-X-ENDLIST. Without it, mpv treats
        // the playlist as live and reloads the final segment indefinitely.
        return if (HlsPngTsStrip.isMewstreamHlsHost(playlistBaseUrl) &&
            !rewritten.lines().any { it.trim().equals("#EXT-X-ENDLIST", ignoreCase = true) }
        ) rewritten.trimEnd() + "\n#EXT-X-ENDLIST\n" else rewritten
    }

    private fun rewriteUriAttribute(
        line: String,
        baseUrl: String,
        sessionId: String,
        applyZenSegmentToTs: Boolean = true,
    ): String {
        val marker = "URI=\""
        val start = line.indexOf(marker)
        if (start < 0) return line
        val uriStart = start + marker.length
        val uriEnd = line.indexOf('"', uriStart)
        if (uriEnd < 0) return line
        val original = line.substring(uriStart, uriEnd)
        val rewritten = proxiedUrl(
            sessionId,
            URI(baseUrl).resolve(original).toString(),
            fromPlaylistLine = true,
            applyZenSegmentToTs = applyZenSegmentToTs,
        )
        return line.substring(0, uriStart) + rewritten + line.substring(uriEnd)
    }

    private fun proxiedUrl(
        sessionId: String,
        targetUrl: String,
        fromPlaylistLine: Boolean = false,
        applyZenSegmentToTs: Boolean = true,
    ): String {
        val targetId = UUID.randomUUID().toString()
        val upstream =
            if (applyZenSegmentToTs) HlsPngTsStrip.zenDisguisedSegmentToTs(targetUrl) else targetUrl
        if (upstream != targetUrl) {
            println("[LocalStreamProxy] zen segment un-disguised → ${upstream.substringAfterLast('/').substringBefore('?')}")
        }
        targets["$sessionId:$targetId"] = upstream
        return "http://127.0.0.1:$serverPort/proxy/$sessionId/$targetId" +
            proxyPathSuffix(upstream, fromPlaylistLine = fromPlaylistLine)
    }

    /**
     * Path suffix is only a hint for mpv/lavf demuxer selection.
     * **Never** label an Anikage/HLS **master** entry as `/segment.ts` — lavf then demuxes the
     * m3u8 body as MPEG-TS (`avformat_open_input() failed`) and playback hangs forever.
     * Segment lines rewritten from playlists still use `/segment.ts` for fake .jpg/.js CDNs.
     */
    private fun proxyPathSuffix(targetUrl: String, fromPlaylistLine: Boolean = false): String {
        val lowerUrl = targetUrl.substringBefore('#').substringBefore('?').lowercase()
        return when {
            lowerUrl.endsWith(".m3u8") ||
                lowerUrl.endsWith("index.txt") ||
                lowerUrl.endsWith("/index.txt") ||
                (HlsPngTsStrip.isAnikageHlsHost(targetUrl) && lowerUrl.endsWith(".txt")) ->
                "/playlist.m3u8"
            lowerUrl.endsWith(".vtt") || lowerUrl.endsWith(".webvtt") -> "/subs.vtt"
            lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") || lowerUrl.endsWith(".webm") ||
                lowerUrl.endsWith(".mp3") || lowerUrl.endsWith(".m4a") -> "/stream"
            lowerUrl.endsWith(".ts") || lowerUrl.endsWith(".m4s") || lowerUrl.endsWith(".cmfv") ->
                "/segment.ts"
            // Known segment CDNs (PNG+TS / lookaround fake extensions)
            HlsPngTsStrip.isDisguisedTsCdnHost(targetUrl) ||
                HlsPngTsStrip.isLookaroundSegmentHost(targetUrl) ||
                HlsPngTsStrip.isObfuscatedTsSegmentUrl(targetUrl) -> "/segment.ts"
            // Nested playlist lines that look like obfuscated segments
            fromPlaylistLine && (
                HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(targetUrl) ||
                    lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                    lowerUrl.endsWith(".image")
                ) && !lowerUrl.endsWith(".txt") -> "/segment.ts"
            // Top-level masters (Anikage etc.) often omit .m3u8 — force HLS demuxer name
            HlsPngTsStrip.isAnikageHlsHost(targetUrl) ||
                HlsPngTsStrip.isVibeplayerHlsHost(targetUrl) ||
                HlsPngTsStrip.isMewstreamHlsHost(targetUrl) ||
                HlsPngTsStrip.isNekostreamHlsHost(targetUrl) -> "/playlist.m3u8"
            // Ambiguous fake extensions on the *entry* URL: prefer HLS over TS demux
            !fromPlaylistLine && HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(targetUrl) ->
                "/playlist.m3u8"
            // Extension-less entry URLs (common for Anikage/VidPlay masters) → HLS, not raw TS
            !fromPlaylistLine && !lowerUrl.substringAfterLast('/').contains('.') ->
                "/playlist.m3u8"
            else -> "/stream"
        }
    }

    private fun isPlaylist(url: String, contentType: String): Boolean {
        val lowerUrl = url.substringBefore('#').substringBefore('?').lowercase()
        val lowerType = contentType.lowercase()
        return lowerUrl.endsWith(".m3u8") ||
            lowerType.contains("mpegurl") ||
            lowerType.contains("application/vnd.apple") ||
            isLikelyHlsMasterUrl(url, null)
    }

    /** Anikage (and similar) expose HLS masters as text/plain `index.txt`. */
    private fun isLikelyHlsMasterUrl(url: String, resolvedUrl: String?): Boolean {
        fun check(u: String): Boolean {
            if (u.isBlank()) return false
            val lower = u.substringBefore('?').lowercase()
            if (lower.endsWith(".m3u8")) return true
            if (lower.endsWith("index.txt") || lower.endsWith("/index.txt")) return true
            if (HlsPngTsStrip.isAnikageHlsHost(u) &&
                (lower.endsWith(".txt") || lower.contains("/index."))
            ) {
                return true
            }
            return false
        }
        return check(url) || check(resolvedUrl.orEmpty())
    }

    private fun proxiedContentType(url: String, contentType: String): String {
        val lowerUrl = url.substringBefore('#').substringBefore('?').lowercase()
        return when {
            HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(url) ||
                HlsPngTsStrip.isLookaroundSegmentHost(url) ||
                HlsPngTsStrip.isBytedanceImageSegment(url) ||
                lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                lowerUrl.endsWith(".image") -> "video/mp2t"
            HlsPngTsStrip.isDisguisedTsCdnHost(url) -> "video/mp2t"
            else -> contentType.ifBlank { "application/octet-stream" }
        }
    }

    private fun readBytesCapped(source: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(minOf(maxBytes, 64 * 1024).coerceAtLeast(4096))
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buf.size, maxBytes - total)
            val r = source.read(buf, 0, toRead)
            if (r < 0) break
            out.write(buf, 0, r)
            total += r
        }
        return out.toByteArray()
    }

    private data class SegmentResponseHeaders(
        val status: Int,
        val message: String,
        val extra: List<Pair<String, String>>,
    )

    private fun buildSegmentResponseHeaders(
        upstreamStatus: Int,
        clientRange: String?,
        payloadSize: Int,
        upstreamAcceptRanges: String?,
    ): SegmentResponseHeaders {
        val extra = mutableListOf<Pair<String, String>>()
        upstreamAcceptRanges?.let { extra.add("Accept-Ranges" to it) }

        if (clientRange.isNullOrBlank()) {
            return SegmentResponseHeaders(
                status = if (upstreamStatus in 200..299) upstreamStatus else 200,
                message = "OK",
                extra = extra,
            )
        }

        val (start, endInclusive) = parseHttpRange(clientRange, payloadSize) ?: return SegmentResponseHeaders(
            status = if (upstreamStatus in 200..299) upstreamStatus else 200,
            message = "OK",
            extra = extra,
        )
        extra.add("Content-Range" to "bytes $start-$endInclusive/$payloadSize")
        return SegmentResponseHeaders(
            status = 206,
            message = "Partial Content",
            extra = extra,
        )
    }

    private fun sliceForClientRange(payload: ByteArray, range: String?): ByteArray {
        if (range.isNullOrBlank()) return payload
        val (start, endInclusive) = parseHttpRange(range, payload.size) ?: return payload
        return payload.copyOfRange(start, endInclusive + 1)
    }

    private fun parseHttpRange(range: String, totalSize: Int): Pair<Int, Int>? {
        if (!range.startsWith("bytes=", ignoreCase = true) || totalSize <= 0) return null
        val spec = range.substringAfter("bytes=").substringBefore(',').trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startText = spec.substring(0, dash).trim()
        val endText = spec.substring(dash + 1).trim()
        val start = if (startText.isEmpty()) {
            (totalSize - (endText.toLongOrNull() ?: return null)).toInt()
        } else {
            startText.toIntOrNull() ?: return null
        }
        val endInclusive = if (endText.isEmpty()) {
            totalSize - 1
        } else {
            endText.toIntOrNull() ?: return null
        }
        if (start < 0 || endInclusive < start || start >= totalSize) return null
        return start to minOf(endInclusive, totalSize - 1)
    }

    private fun writeHeaders(
        output: BufferedOutputStream,
        status: Int,
        message: String,
        contentType: String,
        contentLength: Long,
        extraHeaders: List<Pair<String, String>> = emptyList()
    ) {
        output.write("HTTP/1.1 $status $message\r\n".toByteArray())
        output.write("Content-Type: $contentType\r\n".toByteArray())
        if (contentLength >= 0) output.write("Content-Length: $contentLength\r\n".toByteArray())
        extraHeaders.forEach { (name, value) -> output.write("$name: $value\r\n".toByteArray()) }
        output.write("Connection: keep-alive\r\n".toByteArray())
        output.write("Access-Control-Allow-Origin: *\r\n".toByteArray())
        output.write("\r\n".toByteArray())
    }

    private fun writeStatus(output: BufferedOutputStream, status: Int, message: String) {
        val bytes = message.toByteArray(StandardCharsets.UTF_8)
        writeHeaders(output, status, message, "text/plain; charset=utf-8", bytes.size.toLong())
        output.write(bytes)
        output.flush()
    }

    private fun readLine(input: BufferedInputStream): String? {
        val bytes = mutableListOf<Byte>()
        while (true) {
            val value = input.read()
            if (value == -1) return if (bytes.isEmpty()) null else bytes.toByteArray().toString(StandardCharsets.UTF_8)
            if (value == '\n'.code) break
            if (value != '\r'.code) bytes.add(value.toByte())
        }
        return bytes.toByteArray().toString(StandardCharsets.UTF_8)
    }

    private fun String.urlEncode(): String = URLEncoder.encode(this, StandardCharsets.UTF_8.name())
    private fun String.urlDecode(): String = URLDecoder.decode(this, StandardCharsets.UTF_8.name())
}
