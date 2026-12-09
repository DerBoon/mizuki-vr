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
import kotlinx.coroutines.runBlocking
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.ProgressiveStreamAccel

internal class LocalStreamProxy {
    private companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        const val RELEASE_GRACE_SECONDS = 60L

        /** Internal targets for Cast clients: demuxed HLS audio merged into the video segments. */
        const val MUX_PLAYLIST = "anisurge-mux-pl:"
        const val MUX_SEGMENT = "anisurge-mux-seg:"
        const val MUX_SEP = "\u0001"
        const val MUX_AUDIO_SEP = "\u0002"
    }

    private class Session(
        val headers: Map<String, String>,
        private val onSegmentFetched: (() -> Unit)? = null,
    ) {
        private val fetchedSegments = ConcurrentHashMap.newKeySet<String>()

        fun segmentFetched(url: String) {
            if (fetchedSegments.add(url)) {
                try {
                    onSegmentFetched?.invoke()
                } catch (e: Exception) {
                    println("[LocalStreamProxy] segment progress callback failed: ${e.message}")
                }
            }
        }
    }

    private val sessions = ConcurrentHashMap<String, Session>()
    private val urls = ConcurrentHashMap<String, String>()
    private val targets = ConcurrentHashMap<String, String>()
    private val segmentBuffer = HlsSegmentBuffer()
    private val pendingReleases = ConcurrentHashMap<String, ScheduledFuture<*>>()

    /** elapsedRealtime of the last client request (0 = never); read by ExternalPlaybackService. */
    @Volatile
    var lastActivityElapsedMs: Long = 0L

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

    fun proxyUrl(url: String, headers: Map<String, String>?, onSegmentFetched: (() -> Unit)? = null): String {
        pendingReleases.remove(url)?.cancel(false)
        val sessionId = urls[url] ?: UUID.randomUUID().toString().also { urls[url] = it }
        // Some HLS providers (notably anikoto-m3/mewstream) do not require custom
        // headers, but their segments still need the local proxy to disable broken
        // Range handling and unwrap fake-extension MPEG-TS responses.
        sessions[sessionId] = Session(headers.orEmpty(), onSegmentFetched)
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
                segmentBuffer.release(sessionId)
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
        lastActivityElapsedMs = android.os.SystemClock.elapsedRealtime()
        client.use { socket ->
            val input = BufferedInputStream(socket.getInputStream())
            // LAN clients are Cast receivers: patch H.264 level / CODECS for older Chromecasts.
            val rawOut = if (rewriteHost != "127.0.0.1") CastCompatOutputStream(socket.getOutputStream()) else socket.getOutputStream()
            val output = BufferedOutputStream(rawOut)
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
        if (targetUrl.startsWith(MUX_PLAYLIST)) {
            serveMuxedPlaylist(output, targetUrl.removePrefix(MUX_PLAYLIST), sessionId, session, rewriteHost, rewritePort)
            return
        }
        if (targetUrl.startsWith(MUX_SEGMENT)) {
            serveMuxedSegment(output, targetUrl.removePrefix(MUX_SEGMENT), session)
            return
        }

        // Local files (offline downloads) — serve from disk for Chromecast LAN clients.
        if (serveLocalFileIfApplicable(output, targetUrl, range)) return

        // Slow progressive-MP4 CDNs (All anime / Wix / fast4speed) bottleneck on a single
        // connection. Fetch the requested range in parallel 1 MiB chunks instead.
        if (ProgressiveStreamAccel.shouldAccelerate(targetUrl)) {
            if (proxyAcceleratedRange(output, targetUrl, session, range)) return
        }

        if (serveBufferedSegment(output, targetUrl, sessionId, session, range)) return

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
                // flixcloud masks some playlists (audio sub-playlists always) as base64 XOR;
                // decode to plain m3u8 before the format check and rewriting.
                val decodedFlix = HlsPngTsStrip.flixMaskedPlaylistToPlain(body)
                if (decodedFlix != null) {
                    println("[LocalStreamProxy] flix masked playlist decoded bytes=${body.length} path=${targetUrl.substringBefore('?').takeLast(50)}")
                }
                val plain = decodedFlix ?: body
                // Some providers (e.g. flix when IP token mismatch) return 200 + HTML error page for .m3u8 URL.
                // Detect and forward error instead of rewriting garbage (which can throw in URI.resolve).
                if (!plain.trimStart().startsWith("#EXTM3U", ignoreCase = true)) {
                    val bytes = plain.toByteArray(StandardCharsets.UTF_8)
                    writeHeaders(output, 502, "Bad Gateway", contentType.ifBlank { "text/plain" }, bytes.size.toLong())
                    output.write(bytes)
                    output.flush()
                    return
                }
                val rewritten = rewritePlaylist(
                    plain,
                    if (HlsPngTsStrip.hasHlsSelection(targetUrl)) targetUrl else resolvedUrl.ifBlank { targetUrl },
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
        val upstream = (URL(url).openConnection() as HttpURLConnection).apply {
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
            session.segmentFetched(url)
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
        val selection = HlsPngTsStrip.selectHlsMasterVariant(body, baseUrl)
        val playlistBody = selection?.first ?: body
        val playlistBaseUrl = selection?.second ?: baseUrl.substringBefore('#')

        // Cast receivers (LAN clients) cannot play HLS with separate MPEG-TS audio renditions:
        // serve a master whose variants point at muxed (video + audio) playlists instead.
        if (rewriteHost != "127.0.0.1") {
            castMuxedMaster(playlistBody, playlistBaseUrl, sessionId, rewriteHost, rewritePort)?.let { return it }
        }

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
                    rewriteUriAttribute(line, playlistBaseUrl, sessionId, rewriteHost, rewritePort, declaresEncryption)
                trimmed.startsWith("#") -> line
                else -> {
                    val resolved = try {
                        URI(playlistBaseUrl).resolve(trimmed).toString()
                    } catch (_: Exception) {
                        trimmed
                    }
                    proxiedUrl(
                        sessionId,
                        resolved,
                        rewriteHost,
                        rewritePort,
                        fromPlaylistLine = true,
                        applyZenSegmentToTs = !declaresEncryption,
                    )
                }
            }
        }
        // Completed Mewstream episodes can omit EXT-X-ENDLIST. Without it, mpv treats
        // the playlist as live and reloads the final segment indefinitely.
        return if (HlsPngTsStrip.isMewstreamHlsHost(playlistBaseUrl) &&
            !rewritten.lines().any { it.trim().equals("#EXT-X-ENDLIST", ignoreCase = true) }
        ) rewritten.trimEnd() + "\n#EXT-X-ENDLIST\n" else rewritten
    }

    // ------------------------------------------------------------------ Cast: demuxed audio -> muxed TS

    private data class MuxSeg(val url: String, val start: Double, val duration: Double)

    private fun hlsAttr(line: String, key: String): String? =
        Regex("$key=\"([^\"]*)\"").find(line)?.groupValues?.get(1)

    /** TS media playlist we can mux: not encrypted, no fMP4 / byte ranges / packed audio. */
    private fun isMuxableTsPlaylist(text: String): Boolean {
        val lines = text.lines().map { it.trim() }
        if (lines.none { it.startsWith("#EXTINF:") }) return false
        if (lines.any { it.startsWith("#EXT-X-MAP") || it.startsWith("#EXT-X-BYTERANGE") }) return false
        if (lines.any { it.startsWith("#EXT-X-KEY") && !it.contains("METHOD=NONE") }) return false
        val firstSeg = lines.firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: return false
        val ext = firstSeg.substringBefore('?').substringAfterLast('.', "").lowercase()
        return ext !in setOf("aac", "m4s", "mp4", "m4a", "m4v", "mp3", "ac3", "ec3", "vtt")
    }

    private fun castMuxedMaster(
        body: String,
        baseUrl: String,
        sessionId: String,
        rewriteHost: String,
        rewritePort: Int,
    ): String? {
        val lines = body.lines()
        val audio = lines.filter {
            val t = it.trim()
            t.startsWith("#EXT-X-MEDIA", ignoreCase = true) && t.contains("TYPE=AUDIO") && t.contains("URI=\"")
        }
        if (audio.isEmpty() || lines.none { it.trim().startsWith("#EXT-X-STREAM-INF") }) return null
        val session = sessions[sessionId] ?: return null
        val chosen = audio.firstOrNull { it.contains("DEFAULT=YES") } ?: audio.first()
        val audioUrl = runCatching { URI(baseUrl).resolve(hlsAttr(chosen, "URI")!!).toString() }.getOrNull() ?: return null
        val firstVariant = lines.dropWhile { !it.trim().startsWith("#EXT-X-STREAM-INF") }
            .firstOrNull { it.isNotBlank() && !it.trim().startsWith("#") }?.trim() ?: return null
        val videoProbe = runCatching { URI(baseUrl).resolve(firstVariant).toString() }.getOrNull() ?: return null
        val audioText = fetchPlaylistText(session, audioUrl) ?: return null
        val videoText = fetchPlaylistText(session, videoProbe) ?: return null
        if (!isMuxableTsPlaylist(audioText) || !isMuxableTsPlaylist(videoText)) {
            println("[LocalStreamProxy] cast mux skipped (not plain TS)")
            return null
        }
        println("[LocalStreamProxy] cast mux: audio ${hlsAttr(chosen, "LANGUAGE") ?: hlsAttr(chosen, "NAME")}")
        return lines.filter { it !in audio && !it.trim().startsWith("#EXT-X-I-FRAME-STREAM-INF") }.joinToString("\n") { raw ->
            val t = raw.trim()
            when {
                t.isEmpty() -> raw
                t.startsWith("#EXT-X-STREAM-INF") -> t.replace(Regex(",?AUDIO=\"[^\"]*\""), "")
                t.startsWith("#") && t.contains("URI=\"") ->
                    rewriteUriAttribute(raw, baseUrl, sessionId, rewriteHost, rewritePort)
                t.startsWith("#") -> raw
                else -> {
                    val video = runCatching { URI(baseUrl).resolve(t).toString() }.getOrDefault(t)
                    registerTarget(sessionId, MUX_PLAYLIST + video + MUX_SEP + audioUrl, rewriteHost, rewritePort, "/playlist.m3u8")
                }
            }
        }
    }

    private fun muxSegments(text: String, base: String): List<MuxSeg> {
        val out = mutableListOf<MuxSeg>()
        var t = 0.0
        var d = 0.0
        text.lines().forEach { raw ->
            val l = raw.trim()
            when {
                l.startsWith("#EXTINF:") -> d = l.substringAfter(':').substringBefore(',').toDoubleOrNull() ?: 0.0
                l.isNotEmpty() && !l.startsWith("#") -> {
                    out += MuxSeg(runCatching { URI(base).resolve(l).toString() }.getOrDefault(l), t, d)
                    t += d
                }
            }
        }
        return out
    }

    /** Video media playlist where every segment carries its time-matching audio segment(s). */
    private fun serveMuxedPlaylist(
        output: BufferedOutputStream,
        payload: String,
        sessionId: String,
        session: Session,
        rewriteHost: String,
        rewritePort: Int,
    ) {
        val videoUrl = payload.substringBefore(MUX_SEP)
        val audioUrl = payload.substringAfter(MUX_SEP)
        val videoText = fetchPlaylistText(session, videoUrl)
        val audioText = fetchPlaylistText(session, audioUrl)
        if (videoText == null || audioText == null) {
            writeStatus(output, 502, "Bad Gateway")
            return
        }
        val audioSegs = muxSegments(audioText, audioUrl)
        var t = 0.0
        var d = 0.0
        val sb = StringBuilder()
        videoText.lines().forEach { raw ->
            val l = raw.trim()
            when {
                l.isEmpty() -> Unit
                l.startsWith("#EXTINF:") -> {
                    d = l.substringAfter(':').substringBefore(',').toDoubleOrNull() ?: 0.0
                    sb.append(l).append('\n')
                }
                l.startsWith("#") -> sb.append(l).append('\n')
                else -> {
                    val end = t + d
                    val match = audioSegs.filter { it.start < end - 0.05 && it.start + it.duration > t + 0.05 }
                        .ifEmpty { listOfNotNull(audioSegs.minByOrNull { kotlin.math.abs(it.start - t) }) }
                    val video = HlsPngTsStrip.zenDisguisedSegmentToTs(
                        runCatching { URI(videoUrl).resolve(l).toString() }.getOrDefault(l)
                    )
                    val target = MUX_SEGMENT + video + MUX_SEP + match.joinToString(MUX_AUDIO_SEP) { it.url }
                    sb.append(registerTarget(sessionId, target, rewriteHost, rewritePort, "/segment.ts")).append('\n')
                    t = end
                }
            }
        }
        val bytes = sb.toString().toByteArray(StandardCharsets.UTF_8)
        writeHeaders(output, 200, "OK", "application/vnd.apple.mpegurl", bytes.size.toLong())
        output.write(bytes)
        output.flush()
    }

    private fun serveMuxedSegment(output: BufferedOutputStream, payload: String, session: Session) {
        val videoUrl = payload.substringBefore(MUX_SEP)
        val audioUrls = payload.substringAfter(MUX_SEP).split(MUX_AUDIO_SEP).filter { it.isNotBlank() }
        val video = fetchSegmentBytes(session, videoUrl)?.let(::plainTs)
        if (video == null) {
            writeStatus(output, 502, "Bad Gateway")
            return
        }
        val audioParts = audioUrls.map { url -> fetchSegmentBytes(session, url)?.let(::plainTs) }
        if (audioParts.any { it == null }) {
            // A video-only segment would make the receiver drop the whole stream; let it retry.
            println("[LocalStreamProxy] mux: audio segment unavailable -> 503")
            writeHeaders(output, 503, "Service Unavailable", "text/plain", 0, listOf("Retry-After" to "1"))
            output.flush()
            return
        }
        val audio = audioParts.filterNotNull().fold(ByteArray(0)) { acc, b -> acc + b }
        val muxed = if (audio.isNotEmpty()) TsMux.mux(video, audio) else video
        session.segmentFetched(videoUrl)
        writeHeaders(output, 200, "OK", "video/mp2t", muxed.size.toLong())
        output.write(muxed)
        output.flush()
    }

    /** Drops any fake image/HTML prefix in front of the MPEG-TS payload. */
    private fun plainTs(b: ByteArray): ByteArray {
        if (b.size > 376 && b[0] == 0x47.toByte() && b[188] == 0x47.toByte()) return b
        val limit = minOf(b.size - 377, 65_536)
        for (o in 0 until maxOf(limit, 0)) {
            if (b[o] == 0x47.toByte() && b[o + 188] == 0x47.toByte() && b[o + 376] == 0x47.toByte()) {
                return b.copyOfRange(o, b.size)
            }
        }
        return b
    }

    /** GET with session headers; retries rate limits (429) / server errors with a short backoff. */
    private fun fetchSegmentBytes(session: Session, url: String): ByteArray? {
        val backoffMs = longArrayOf(0L, 700L, 1_500L)
        for ((attempt, wait) in backoffMs.withIndex()) {
            if (wait > 0) Thread.sleep(wait)
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                applySessionHeaders(session)
            }
            try {
                val code = c.responseCode
                if (code in 200..299) {
                    return c.inputStream.use {
                        readBytesCapped(it, com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_PROXY_SEGMENT_BYTES)
                    }.takeIf { it.isNotEmpty() }
                }
                println("[LocalStreamProxy] mux fetch status=$code try=${attempt + 1} ${url.substringBefore('?').takeLast(60)}")
                if (code != 429 && code < 500) return null
            } catch (e: Exception) {
                println("[LocalStreamProxy] mux fetch failed try=${attempt + 1} ${url.substringBefore('?').takeLast(60)}: ${e.message}")
            } finally {
                c.disconnect()
            }
        }
        return null
    }

    private fun fetchPlaylistText(session: Session, url: String): String? {
        val bytes = fetchSegmentBytes(session, url) ?: return null
        val body = String(bytes, StandardCharsets.UTF_8)
        val plain = HlsPngTsStrip.flixMaskedPlaylistToPlain(body) ?: body
        return plain.takeIf { it.trimStart().startsWith("#EXTM3U", ignoreCase = true) }
    }

    private fun registerTarget(sessionId: String, target: String, host: String, port: Int, suffix: String): String {
        val targetId = UUID.randomUUID().toString()
        targets["$sessionId:$targetId"] = target
        return "http://$host:$port/proxy/$sessionId/$targetId$suffix"
    }

    private fun rewriteUriAttribute(
        line: String,
        baseUrl: String,
        sessionId: String,
        rewriteHost: String,
        rewritePort: Int,
        applyZenSegmentToTs: Boolean = true,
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
                applyZenSegmentToTs = applyZenSegmentToTs,
            )
        } catch (_: Exception) {
            proxiedUrl(
                sessionId,
                original,
                rewriteHost,
                rewritePort,
                fromPlaylistLine = true,
                applyZenSegmentToTs = applyZenSegmentToTs,
            )
        }
        return line.substring(0, uriStart) + rewritten + line.substring(uriEnd)
    }

    private fun proxiedUrl(
        sessionId: String,
        targetUrl: String,
        host: String = "127.0.0.1",
        port: Int = serverPort,
        fromPlaylistLine: Boolean = false,
        applyZenSegmentToTs: Boolean = true,
    ): String {
        val targetId = UUID.randomUUID().toString()
        val upstream =
            if (applyZenSegmentToTs) HlsPngTsStrip.zenDisguisedSegmentToTs(targetUrl) else targetUrl
        targets["$sessionId:$targetId"] = upstream
        return "http://$host:$port/proxy/$sessionId/$targetId" +
            proxyPathSuffix(upstream, fromPlaylistLine = fromPlaylistLine)
    }

    /**
     * Path suffix hints demuxer to players. Never label Anikage/HLS masters as `/segment.ts`
     * (lavf/mpv then treat m3u8 as MPEG-TS and fail open). Segment lines from playlists still can.
     */
    private fun proxyPathSuffix(targetUrl: String, fromPlaylistLine: Boolean = false): String {
        val lowerUrl = targetUrl.substringBefore('#').substringBefore('?').lowercase()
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
                    lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                    lowerUrl.endsWith(".image")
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
        val lowerUrl = url.substringBefore('#').substringBefore('?').lowercase()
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
