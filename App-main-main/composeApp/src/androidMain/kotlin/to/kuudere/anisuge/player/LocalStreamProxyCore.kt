package com.r3ap3redit.anisurgex.player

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
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.ProgressiveStreamAccel

internal class LocalStreamProxy {
    private companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        const val RELEASE_GRACE_SECONDS = 60L
    }

    private data class Session(val headers: Map<String, String>)

    private val sessions = ConcurrentHashMap<String, Session>()
    private val urls = ConcurrentHashMap<String, String>()
    private val targets = ConcurrentHashMap<String, String>()
    private val pendingReleases = ConcurrentHashMap<String, ScheduledFuture<*>>()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var serverPort: Int = 0

    /** Second listener on 0.0.0.0 so Chromecast / LAN devices can pull proxied streams. */
    @Volatile
    private var lanServerSocket: ServerSocket? = null

    @Volatile
    private var lanServerPort: Int = 0

    @Volatile
    private var lanHost: String? = null

    /** Shared pool for parallel byte-range prefetch on slow progressive-MP4 CDNs. */
    private val rangeFetchPool = Executors.newCachedThreadPool { runnable ->
        thread(start = false, name = "anisurge-stream-range", isDaemon = true) { runnable.run() }
    }
    private val releaseScheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
        thread(start = false, name = "anisurge-stream-release", isDaemon = true) { runnable.run() }
    }

    fun proxyUrl(url: String, headers: Map<String, String>?): String {
        pendingReleases.remove(url)?.cancel(false)
        val sessionId = urls[url] ?: UUID.randomUUID().toString().also { urls[url] = it }
        // Some HLS providers (notably anikoto-m3/mewstream) do not require custom
        // headers, but their segments still need the local proxy to disable broken
        // Range handling and unwrap fake-extension MPEG-TS responses.
        sessions[sessionId] = Session(headers.orEmpty())
        ensureStarted()
        return proxiedUrl(sessionId, url, host = "127.0.0.1", port = serverPort)
    }

    /**
     * URL reachable by Chromecast / other devices on the same Wi‑Fi.
     * Always routes through the LAN proxy so Referer/Origin and PNG‑TS strip apply.
     * Returns null if no usable LAN IPv4 address is available.
     */
    fun castProxyUrl(url: String, headers: Map<String, String>?): String? {
        val lanIp = resolveLanIpv4() ?: return null
        pendingReleases.remove(url)?.cancel(false)
        val sessionId = urls[url] ?: UUID.randomUUID().toString().also { urls[url] = it }
        sessions[sessionId] = Session(headers.orEmpty())
        ensureStarted()
        ensureLanStarted(lanIp)
        return proxiedUrl(sessionId, url, host = lanIp, port = lanServerPort)
    }

    fun release(url: String) {
        pendingReleases.remove(url)?.cancel(false)
        pendingReleases[url] = releaseScheduler.schedule({
            pendingReleases.remove(url)
            urls.remove(url)?.let { sessionId ->
                sessions.remove(sessionId)
                targets.keys.removeAll { it.startsWith("$sessionId:") }
            }
        }, RELEASE_GRACE_SECONDS, TimeUnit.SECONDS)
        // Do not stop the local server here — mpv may still be reading the previous
        // session's proxied URLs; stopping changes the port and causes HLS open failures.
    }

    private fun ensureStarted() {
        if (serverSocket != null) return
        synchronized(this) {
            if (serverSocket != null) return
            val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            serverPort = socket.localPort
            thread(name = "anisurge-stream-proxy", isDaemon = true) {
                acceptLoop(socket, rewriteHost = "127.0.0.1", rewritePort = { serverPort })
            }
        }
    }

    private fun ensureLanStarted(lanIp: String) {
        lanHost = lanIp
        if (lanServerSocket != null) return
        synchronized(this) {
            if (lanServerSocket != null) return
            val socket = ServerSocket(0, 50, InetAddress.getByName("0.0.0.0"))
            lanServerSocket = socket
            lanServerPort = socket.localPort
            println("[LocalStreamProxy] LAN cast proxy listening on $lanIp:$lanServerPort")
            thread(name = "anisurge-cast-proxy", isDaemon = true) {
                acceptLoop(socket, rewriteHost = lanIp, rewritePort = { lanServerPort })
            }
        }
    }

    private fun acceptLoop(
        socket: ServerSocket,
        rewriteHost: String,
        rewritePort: () -> Int,
    ) {
        while (!socket.isClosed) {
            try {
                val client = socket.accept()
                // Prefer live LAN IP for playlist rewrites (Wi‑Fi IP can change).
                val host = lanHost?.takeIf { rewriteHost != "127.0.0.1" } ?: rewriteHost
                val port = rewritePort()
                thread(name = "anisurge-stream-proxy-client", isDaemon = true) {
                    try {
                        handleClient(client, rewriteHost = host, rewritePort = port)
                    } catch (_: SocketException) {
                    } catch (e: Exception) {
                        println("[LocalStreamProxy] handleClient failed: ${e.javaClass.simpleName}: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                println("[LocalStreamProxy] accept loop failed closed=${socket.isClosed}: ${e.javaClass.simpleName}: ${e.message}")
                if (!socket.isClosed) {
                    if (socket === serverSocket) stopLocal() else stopLan()
                }
            }
        }
    }

    private fun stopLocal() {
        synchronized(this) {
            try {
                serverSocket?.close()
            } catch (_: Exception) {
            }
            serverSocket = null
            serverPort = 0
        }
    }

    private fun stopLan() {
        synchronized(this) {
            try {
                lanServerSocket?.close()
            } catch (_: Exception) {
            }
            lanServerSocket = null
            lanServerPort = 0
        }
    }

    private fun resolveLanIpv4(): String? {
        return try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                for (addr in nif.inetAddresses) {
                    if (addr is java.net.Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        // Prefer typical private ranges; skip link-local 169.254.x.x
                        if (host.startsWith("169.254.")) continue
                        return host
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun handleClient(client: java.net.Socket, rewriteHost: String, rewritePort: Int) {
        client.use { socket ->
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(' ')
            val method = parts.getOrNull(0).orEmpty()
            // Chromecast may probe subtitle URLs with HEAD before GET.
            if (parts.size < 2 || (method != "GET" && method != "HEAD")) {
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
                println("[LocalStreamProxy] 404 unknown session/target sessionId=$sessionId targetId=$targetId knownSessions=${sessions.size}")
                writeStatus(output, 404, "Not Found")
                return
            }

            if (method == "HEAD") {
                // Headers only — useful for Cast subtitle/media probes.
                respondHead(output, targetUrl)
                return
            }

            proxyRequest(
                output,
                targetUrl,
                sessionId,
                session,
                requestHeaders["range"],
                rewriteHost = rewriteHost,
                rewritePort = rewritePort,
            )
        }
    }

    private fun respondHead(output: BufferedOutputStream, targetUrl: String) {
        val localPath = when {
            targetUrl.startsWith("file:", ignoreCase = true) -> {
                try {
                    URI(targetUrl).path
                } catch (_: Exception) {
                    targetUrl.removePrefix("file://").removePrefix("file:")
                }
            }
            targetUrl.startsWith("/") && !targetUrl.startsWith("//") -> targetUrl
            else -> null
        }
        if (localPath != null) {
            val file = java.io.File(localPath)
            if (file.isFile) {
                val contentType = when {
                    localPath.endsWith(".vtt", true) -> "text/vtt; charset=utf-8"
                    localPath.endsWith(".mp4", true) -> "video/mp4"
                    localPath.endsWith(".m3u8", true) -> "application/vnd.apple.mpegurl"
                    else -> "application/octet-stream"
                }
                writeHeaders(output, 200, "OK", contentType, file.length())
                output.flush()
                return
            }
        }
        // Remote targets: advertise a generic success so clients proceed to GET.
        val contentType = when {
            targetUrl.contains(".vtt", ignoreCase = true) -> "text/vtt; charset=utf-8"
            targetUrl.contains(".m3u8", ignoreCase = true) -> "application/vnd.apple.mpegurl"
            else -> "application/octet-stream"
        }
        writeHeaders(output, 200, "OK", contentType, -1)
        output.flush()
    }

    private fun proxyRequest(
        output: BufferedOutputStream,
        targetUrl: String,
        sessionId: String,
        session: Session,
        range: String?,
        rewriteHost: String = "127.0.0.1",
        rewritePort: Int = serverPort,
    ) {
        // Local files (offline downloads) — serve from disk for Chromecast LAN clients.
        if (serveLocalFileIfApplicable(output, targetUrl, range)) return

        // Slow progressive-MP4 CDNs (All anime / Wix / fast4speed) bottleneck on a single
        // connection. Fetch the requested range in parallel 1 MiB chunks instead.
        if (ProgressiveStreamAccel.shouldAccelerate(targetUrl)) {
            if (proxyAcceleratedRange(output, targetUrl, session, range)) return
        }

        val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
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
            // Disguised PNG+TS and mewstream/lookaround segments must be fetched whole:
            // those CDNs ignore Range (return 200 + full body), which corrupts demux when the
            // player expected a partial response. We strip/slice on the full payload below.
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
            println(
                "[LocalStreamProxy] fetch status=$status disguised=$isDisguised fullFetch=$needsFullFetch len=${connection.contentLengthLong} " +
                        "path=${targetUrl.substringBefore('?').takeLast(70)} resolved=${
                            resolvedUrl.substringBefore('?').takeLast(70)
                        }"
            )
            val source = if (status >= 400) connection.errorStream else connection.inputStream
            if (source == null) {
                writeStatus(output, status, connection.responseMessage ?: "OK")
                return
            }

            // Forward real error status from upstream (e.g. 403/502 HTML from flixcloud IP-mismatch)
            // instead of forcing 200 + attempting rewrite on error body.
            if (status >= 400) {
                val body = source.use {
                    readBytesCapped(it, com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_ERROR_BODY_BYTES)
                }
                writeHeaders(
                    output,
                    status,
                    connection.responseMessage ?: "Error",
                    contentType.ifBlank { "text/plain" },
                    body.size.toLong()
                )
                output.write(body)
                output.flush()
                return
            }

            // Anikage HLS masters are often `…/index.txt` + text/plain — detect by URL and #EXTM3U sniff.
            if (isPlaylist(targetUrl, contentType) || isLikelyHlsMasterUrl(targetUrl, resolvedUrl)) {
                val body = source.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                // Some providers (e.g. flix when IP token mismatch) return 200 + HTML error page for .m3u8 URL.
                // Detect and forward error instead of rewriting garbage (which can throw in URI.resolve).
                if (!body.trimStart().startsWith("#EXTM3U", ignoreCase = true)) {
                    val bytes = body.toByteArray(StandardCharsets.UTF_8)
                    writeHeaders(output, 502, "Bad Gateway", contentType.ifBlank { "text/plain" }, bytes.size.toLong())
                    output.write(bytes)
                    output.flush()
                    return
                }
                val rewritten = rewritePlaylist(
                    body,
                    resolvedUrl.ifBlank { targetUrl },
                    sessionId,
                    rewriteHost,
                    rewritePort,
                )
                val bytes = rewritten.toByteArray(StandardCharsets.UTF_8)
                writeHeaders(output, 200, "OK", "application/vnd.apple.mpegurl", bytes.size.toLong())
                output.write(bytes)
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
                    // Prefer streaming strip when Content-Length known (no full-buffer path).
                    // Only buffer when Range requires a full body — hard-capped to avoid OOM.
                    val raw = source.use {
                        readBytesCapped(
                            it,
                            com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES,
                        )
                    }
                    if (raw.isEmpty() && connection.contentLengthLong > com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES) {
                        writeStatus(output, 502, "Segment too large")
                        return
                    }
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
                // mewstream/lookaround: raw MPEG-TS behind fake extensions + broken Range.
                // Cap buffer — multi-MB segments on low-RAM devices OOM'd (512MB heap).
                val maxSeg = com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES
                val contentLen = connection.contentLengthLong
                if (contentLen > maxSeg) {
                    // Stream through without buffering (range may be imperfect on these CDNs).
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
        } catch (e: Exception) {
            println(
                "[LocalStreamProxy] upstream failed host=${targetUrl.substringAfter("://").substringBefore("/")} " +
                        "path=${
                            targetUrl.substringBefore('?').takeLast(80)
                        } error=${e.javaClass.simpleName}: ${e.message}"
            )
            try {
                writeStatus(output, 502, "Bad Gateway")
            } catch (_: Exception) {
            }
        } finally {
            connection.disconnect()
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
        val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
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
        val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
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

    /**
     * Serves a local path / file:// URI over the proxy so Chromecast can pull offline files.
     * @return true if the request was handled (or failed) as a local file.
     */
    private fun serveLocalFileIfApplicable(
        output: BufferedOutputStream,
        targetUrl: String,
        range: String?,
    ): Boolean {
        val path = when {
            targetUrl.startsWith("file:", ignoreCase = true) -> {
                try {
                    URI(targetUrl).path ?: return false
                } catch (_: Exception) {
                    targetUrl.removePrefix("file://").removePrefix("file:")
                }
            }
            targetUrl.startsWith("/") && !targetUrl.startsWith("//") &&
                    !targetUrl.startsWith("/proxy/") -> targetUrl
            else -> return false
        }
        val file = java.io.File(path)
        if (!file.isFile) {
            writeStatus(output, 404, "Not Found")
            return true
        }
        val total = file.length()
        val contentType = when {
            path.endsWith(".vtt", true) || path.endsWith(".webvtt", true) -> "text/vtt; charset=utf-8"
            path.endsWith(".srt", true) -> "text/vtt; charset=utf-8"
            path.endsWith(".mp4", true) || path.endsWith(".m4v", true) -> "video/mp4"
            path.endsWith(".mkv", true) -> "video/x-matroska"
            path.endsWith(".webm", true) -> "video/webm"
            path.endsWith(".m3u8", true) -> "application/vnd.apple.mpegurl"
            else -> "application/octet-stream"
        }
        try {
            val (start, endInclusive) = if (range.isNullOrBlank()) {
                0L to (total - 1).coerceAtLeast(0L)
            } else {
                parseHttpRangeLong(range, total) ?: (0L to (total - 1).coerceAtLeast(0L))
            }
            val length = (endInclusive - start + 1).coerceAtLeast(0L)
            val isPartial = !range.isNullOrBlank()
            val extras = buildList {
                add("Accept-Ranges" to "bytes")
                if (isPartial) {
                    add("Content-Range" to "bytes $start-$endInclusive/$total")
                }
            }
            writeHeaders(
                output,
                if (isPartial) 206 else 200,
                if (isPartial) "Partial Content" else "OK",
                contentType,
                length,
                extras,
            )
            file.inputStream().use { input ->
                if (start > 0) input.skip(start)
                var remaining = length
                val buf = ByteArray(16384)
                while (remaining > 0) {
                    val toRead = minOf(buf.size.toLong(), remaining).toInt()
                    val n = input.read(buf, 0, toRead)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    remaining -= n
                }
            }
            output.flush()
        } catch (e: Exception) {
            println("[LocalStreamProxy] local file serve failed path=$path: ${e.message}")
            try {
                writeStatus(output, 500, "Internal Server Error")
            } catch (_: Exception) {
            }
        }
        return true
    }

    private fun rewritePlaylist(
        body: String,
        baseUrl: String,
        sessionId: String,
        rewriteHost: String,
        rewritePort: Int,
    ): String {
        val rewritten = body.lineSequence().joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> line
                trimmed.startsWith("#") && trimmed.contains("URI=\"") ->
                    rewriteUriAttribute(line, baseUrl, sessionId, rewriteHost, rewritePort)
                trimmed.startsWith("#") -> line
                else -> {
                    val resolved = try {
                        URI(baseUrl).resolve(trimmed).toString()
                    } catch (_: Exception) {
                        trimmed
                    }
                    proxiedUrl(sessionId, resolved, rewriteHost, rewritePort, fromPlaylistLine = true)
                }
            }
        }
        // Completed Mewstream episodes can omit EXT-X-ENDLIST. Without it, mpv treats
        // the playlist as live and reloads the final segment indefinitely.
        return if (HlsPngTsStrip.isMewstreamHlsHost(baseUrl) &&
            !rewritten.lines().any { it.trim().equals("#EXT-X-ENDLIST", ignoreCase = true) }
        ) rewritten.trimEnd() + "\n#EXT-X-ENDLIST\n" else rewritten
    }

    private fun rewriteUriAttribute(
        line: String,
        baseUrl: String,
        sessionId: String,
        rewriteHost: String,
        rewritePort: Int,
    ): String {
        val marker = "URI=\""
        val start = line.indexOf(marker)
        if (start < 0) return line
        val uriStart = start + marker.length
        val uriEnd = line.indexOf('"', uriStart)
        if (uriEnd < 0) return line
        val original = line.substring(uriStart, uriEnd)
        val rewritten = try {
            proxiedUrl(
                sessionId,
                URI(baseUrl).resolve(original).toString(),
                rewriteHost,
                rewritePort,
                fromPlaylistLine = true,
            )
        } catch (_: Exception) {
            proxiedUrl(sessionId, original, rewriteHost, rewritePort, fromPlaylistLine = true)
        }
        return line.substring(0, uriStart) + rewritten + line.substring(uriEnd)
    }

    private fun proxiedUrl(
        sessionId: String,
        targetUrl: String,
        host: String = "127.0.0.1",
        port: Int = serverPort,
        fromPlaylistLine: Boolean = false,
    ): String {
        val targetId = UUID.randomUUID().toString()
        val upstream = HlsPngTsStrip.zenDisguisedSegmentToTs(targetUrl)
        targets["$sessionId:$targetId"] = upstream
        return "http://$host:$port/proxy/$sessionId/$targetId" +
            proxyPathSuffix(upstream, fromPlaylistLine = fromPlaylistLine)
    }

    /**
     * Path suffix hints demuxer to players. Never label Anikage/HLS masters as `/segment.ts`
     * (lavf/mpv then treat m3u8 as MPEG-TS and fail open). Segment lines from playlists still can.
     */
    private fun proxyPathSuffix(targetUrl: String, fromPlaylistLine: Boolean = false): String {
        val lowerUrl = targetUrl.substringBefore('?').lowercase()
        return when {
            lowerUrl.endsWith(".m3u8") ||
                lowerUrl.endsWith("index.txt") ||
                lowerUrl.endsWith("/index.txt") ||
                (HlsPngTsStrip.isAnikageHlsHost(targetUrl) && lowerUrl.endsWith(".txt")) ->
                "/playlist.m3u8"
            lowerUrl.endsWith(".vtt") || lowerUrl.endsWith(".webvtt") || lowerUrl.endsWith(".srt") ->
                "/subs.vtt"
            lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") || lowerUrl.endsWith(".webm") ->
                "/stream"
            lowerUrl.endsWith(".ts") || lowerUrl.endsWith(".m4s") || lowerUrl.endsWith(".cmfv") ->
                "/segment.ts"
            HlsPngTsStrip.isDisguisedTsCdnHost(targetUrl) ||
                HlsPngTsStrip.isLookaroundSegmentHost(targetUrl) ||
                HlsPngTsStrip.isObfuscatedTsSegmentUrl(targetUrl) -> "/segment.ts"
            fromPlaylistLine && (
                HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(targetUrl) ||
                    lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg")
                ) && !lowerUrl.endsWith(".txt") -> "/segment.ts"
            HlsPngTsStrip.isAnikageHlsHost(targetUrl) ||
                HlsPngTsStrip.isVibeplayerHlsHost(targetUrl) ||
                HlsPngTsStrip.isMewstreamHlsHost(targetUrl) ||
                HlsPngTsStrip.isNekostreamHlsHost(targetUrl) -> "/playlist.m3u8"
            !fromPlaylistLine && HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(targetUrl) ->
                "/playlist.m3u8"
            !fromPlaylistLine && !lowerUrl.substringAfterLast('/').contains('.') ->
                "/playlist.m3u8"
            else -> "/stream"
        }
    }

    private fun isPlaylist(url: String, contentType: String): Boolean {
        val lowerUrl = url.substringBefore('?').lowercase()
        val lowerType = contentType.lowercase()
        return lowerUrl.endsWith(".m3u8") ||
            lowerType.contains("mpegurl") ||
            lowerType.contains("application/vnd.apple") ||
            isLikelyHlsMasterUrl(url, null)
    }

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
        val lowerUrl = url.substringBefore('?').lowercase()
        return when {
            HlsPngTsStrip.isLikelyObfuscatedTsSegmentUrl(url) ||
                HlsPngTsStrip.isLookaroundSegmentHost(url) ||
                lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") -> "video/mp2t"
            HlsPngTsStrip.isDisguisedTsCdnHost(url) -> "video/mp2t"
            else -> contentType.ifBlank { "application/octet-stream" }
        }
    }

    /** Read at most [maxBytes]; stops early so multi‑MB segments cannot OOM low-RAM devices. */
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
