package com.r3ap3redit.anisurgex.platform

import androidx.core.net.toUri
import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.ui.platform.LocalContext
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.media.MediaRouteSelector
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.images.WebImage
import com.r3ap3redit.anisurgex.player.StreamProxy
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.SubtitleUtils
import java.io.File

private const val TAG = "AnisugeCast"

private class AndroidCastController(private val appContext: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var pendingRequest: CastMediaRequest? = null

    var sessionState by mutableStateOf(CastSessionState())
        private set

    private var castContext: CastContext? = null
    private var remoteMediaClient: RemoteMediaClient? = null
    private var progressRunnable: Runnable? = null

    private val progressCallback = object : RemoteMediaClient.ProgressListener {
        override fun onProgressUpdated(progressMs: Long, durationMs: Long) {
            sessionState = sessionState.copy(
                positionSec = (progressMs / 1000.0).coerceAtLeast(0.0),
                durationSec = (durationMs / 1000.0).coerceAtLeast(0.0),
            )
        }
    }

    private val remoteCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            refreshFromRemote()
        }

        override fun onMetadataUpdated() {
            refreshFromRemote()
        }
    }

    private val sessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) {
            sessionState = sessionState.copy(error = null)
        }

        override fun onSessionStarted(session: CastSession, sessionId: String) {
            bindSession(session)
            val pending = pendingRequest
            if (pending != null) {
                pendingRequest = null
                loadOnSession(session, pending)
            }
        }

        override fun onSessionStartFailed(session: CastSession, error: Int) {
            sessionState = sessionState.copy(
                isConnected = false,
                isCasting = false,
                error = "Could not start Cast session (code $error)",
            )
        }

        override fun onSessionEnding(session: CastSession) {}

        override fun onSessionEnded(session: CastSession, error: Int) {
            unbindRemote()
            sessionState = CastSessionState(
                error = if (error != 0) "Cast ended (code $error)" else null,
            )
        }

        override fun onSessionResuming(session: CastSession, sessionId: String) {}

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            bindSession(session)
        }

        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            sessionState = sessionState.copy(
                error = "Could not resume Cast session (code $error)",
            )
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            sessionState = sessionState.copy(isConnected = true, isCasting = false)
        }
    }

    fun init() {
        try {
            castContext = CastContext.getSharedInstance(appContext)
            castContext?.sessionManager?.addSessionManagerListener(sessionListener, CastSession::class.java)
            castContext?.sessionManager?.currentCastSession?.let { bindSession(it) }
        } catch (e: Exception) {
            Log.e(TAG, "CastContext init failed", e)
            // Do not surface Dynamite/module errors to the player HUD — common on TV
            // emulators and devices without Play Services Cast modules.
            val msg = e.message.orEmpty()
            val silent = msg.contains("ModuleUnavailable", ignoreCase = true) ||
                msg.contains("DynamiteModule", ignoreCase = true) ||
                msg.contains("No acceptable module", ignoreCase = true)
            if (!silent) {
                sessionState = sessionState.copy(error = "Cast unavailable")
            }
        }
    }

    fun dispose() {
        stopProgressPolling()
        unbindRemote()
        try {
            castContext?.sessionManager?.removeSessionManagerListener(sessionListener, CastSession::class.java)
        } catch (_: Exception) {
        }
    }

    fun showDevicePicker(activity: Activity?) {
        val act = activity ?: return
        val ctx = castContext ?: run {
            sessionState = sessionState.copy(error = "Cast not ready")
            return
        }
        try {
            val selector = MediaRouteSelector.Builder()
                .addControlCategory(
                    CastMediaControlIntent.categoryForCast(ctx.castOptions.receiverApplicationId),
                )
                .build()
            // Wrap with AppCompat theme — project activity theme is not AppCompat.
            val themed = ContextThemeWrapper(act, androidx.appcompat.R.style.Theme_AppCompat_Dialog)
            MediaRouteChooserDialog(themed).apply {
                routeSelector = selector
                show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "showDevicePicker failed", e)
            sessionState = sessionState.copy(error = "Cast picker failed: ${e.message}")
        }
    }

    fun castMedia(request: CastMediaRequest, activity: Activity?) {
        sessionState = sessionState.copy(error = null)
        val session = castContext?.sessionManager?.currentCastSession
        if (session?.isConnected == true) {
            loadOnSession(session, request)
        } else {
            pendingRequest = request
            showDevicePicker(activity)
        }
    }

    fun play() {
        remoteMediaClient?.play()
    }

    fun pause() {
        remoteMediaClient?.pause()
    }

    fun seek(positionSec: Double) {
        val client = remoteMediaClient ?: return
        val opts = MediaSeekOptions.Builder()
            .setPosition((positionSec * 1000.0).toLong().coerceAtLeast(0L))
            .setResumeState(MediaSeekOptions.RESUME_STATE_UNCHANGED)
            .build()
        client.seek(opts)
    }

    fun stop() {
        try {
            remoteMediaClient?.stop()
        } catch (_: Exception) {
        }
        unbindRemote()
        sessionState = sessionState.copy(isCasting = false, isPlaying = false, isBuffering = false)
    }

    fun disconnect() {
        stop()
        try {
            castContext?.sessionManager?.endCurrentSession(true)
        } catch (_: Exception) {
        }
        sessionState = CastSessionState()
    }

    private fun bindSession(session: CastSession) {
        unbindRemote()
        sessionState = sessionState.copy(
            isConnected = true,
            deviceName = session.castDevice?.friendlyName,
            error = null,
        )
        val client = session.remoteMediaClient ?: return
        remoteMediaClient = client
        client.registerCallback(remoteCallback)
        client.addProgressListener(progressCallback, 500L)
        startProgressPolling()
        refreshFromRemote()
    }

    private fun unbindRemote() {
        stopProgressPolling()
        remoteMediaClient?.removeProgressListener(progressCallback)
        remoteMediaClient?.unregisterCallback(remoteCallback)
        remoteMediaClient = null
    }

    private fun startProgressPolling() {
        stopProgressPolling()
        val r = object : Runnable {
            override fun run() {
                refreshFromRemote()
                mainHandler.postDelayed(this, 1000L)
            }
        }
        progressRunnable = r
        mainHandler.post(r)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun refreshFromRemote() {
        val client = remoteMediaClient ?: return
        val status = client.mediaStatus
        val playerState = status?.playerState ?: MediaStatus.PLAYER_STATE_UNKNOWN
        val isPlaying = playerState == MediaStatus.PLAYER_STATE_PLAYING
        val isBuffering = playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                playerState == MediaStatus.PLAYER_STATE_LOADING
        val hasMedia = status?.mediaInfo != null || client.hasMediaSession()
        val pos = (client.approximateStreamPosition / 1000.0).coerceAtLeast(0.0)
        val durMs = client.streamDuration
        val dur = if (durMs < 0) sessionState.durationSec else (durMs / 1000.0).coerceAtLeast(0.0)
        // Natural end: keep the session in "casting" so the phone does not resume locally;
        // the watch screen advances to the next episode and re-casts.
        val finished = playerState == MediaStatus.PLAYER_STATE_IDLE &&
                status?.idleReason == MediaStatus.IDLE_REASON_FINISHED
        sessionState = sessionState.copy(
            isConnected = true,
            isCasting = hasMedia && (playerState != MediaStatus.PLAYER_STATE_IDLE || finished),
            isFinished = finished,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            positionSec = pos,
            durationSec = dur,
            deviceName = castContext?.sessionManager?.currentCastSession?.castDevice?.friendlyName
                ?: sessionState.deviceName,
        )
    }

    private fun loadOnSession(session: CastSession, request: CastMediaRequest) {
        val client = session.remoteMediaClient
        if (client == null) {
            sessionState = sessionState.copy(error = "Cast device has no media client")
            return
        }
        remoteMediaClient = client
        client.registerCallback(remoteCallback)
        client.addProgressListener(progressCallback, 500L)
        startProgressPolling()

        // Background: download/convert subs + build HLS master (main thread would jank).
        Thread({
            try {
                castLog(
                    "load start url=${request.url.take(120)} subs=${request.subtitles.size} " +
                            "headers=${request.headers?.keys}",
                )
                // Always prefer LAN proxy for cast so TV can pull video+subs from the phone.
                val videoUrl = resolveCastableUrl(
                    url = request.url,
                    headers = request.headers,
                    forceProxy = request.subtitles.isNotEmpty() ||
                            request.url.contains(".m3u8", ignoreCase = true),
                )
                if (videoUrl == null) {
                    mainHandler.post {
                        sessionState = sessionState.copy(
                            error = "No Wi‑Fi address for Cast proxy. Connect phone and TV to the same network.",
                        )
                    }
                    return@Thread
                }
                castLog("videoUrl=$videoUrl")

                val subShiftMs = (request.subtitleDelaySec * 1000).toInt()
                if (subShiftMs != 0) castLog("subtitle delay ${request.subtitleDelaySec}s")
                val preparedSubs = prepareCastSubtitles(request.subtitles, request.headers, subShiftMs)
                castLog("prepared ${preparedSubs.size}/${request.subtitles.size} subtitle track(s)")

                val isHls = guessContentType(videoUrl, request.url).contains("mpegURL", ignoreCase = true) ||
                        request.url.contains(".m3u8", ignoreCase = true) ||
                        videoUrl.contains(".m3u8", ignoreCase = true)

                // Inject softsubs into HLS (rewrite existing master — do NOT nest masters).
                val muxedUrl = if (isHls && preparedSubs.isNotEmpty()) {
                    muxHlsMasterWithSubtitles(
                        videoPlaylistUrl = videoUrl,
                        subs = preparedSubs,
                        durationSec = 4 * 3600.0,
                    )
                } else {
                    null
                }
                val primaryUrl = muxedUrl ?: videoUrl
                castLog("primaryUrl=$primaryUrl hlsMux=${muxedUrl != null}")

                val tracks = preparedSubs.map { it.mediaTrack }
                val activeIds = tracks.firstOrNull()?.let { longArrayOf(it.id) }
                val startMs = (request.startPositionSec * 1000.0).toLong().coerceAtLeast(0L)

                fun buildLoad(url: String, withTracks: Boolean): MediaLoadRequestData {
                    val contentType = if (url.contains(".m3u8") || isHls) {
                        "application/x-mpegURL"
                    } else {
                        guessContentType(url, request.url)
                    }
                    val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
                        putString(MediaMetadata.KEY_TITLE, request.title.ifBlank { "Anime" })
                        request.subtitle?.takeIf { it.isNotBlank() }?.let {
                            putString(MediaMetadata.KEY_SUBTITLE, it)
                        }
                        request.imageUrl?.takeIf { it.startsWith("http") }?.let {
                            addImage(WebImage((it).toUri()))
                        }
                    }
                    val infoBuilder = MediaInfo.Builder(url)
                        .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
                        .setContentType(contentType)
                        .setMetadata(metadata)
                    if (withTracks && tracks.isNotEmpty()) {
                        infoBuilder.setMediaTracks(tracks)
                    }
                    return MediaLoadRequestData.Builder()
                        .setMediaInfo(infoBuilder.build())
                        .setAutoplay(true)
                        .setCurrentTime(startMs)
                        .apply {
                            if (withTracks && activeIds != null) setActiveTrackIds(activeIds)
                        }
                        .build()
                }

                fun onLoadSuccess(deviceName: String?) {
                    castLog("load OK device=$deviceName activeIds=${activeIds?.toList()}")
                    sessionState = sessionState.copy(
                        isCasting = true,
                        isConnected = true,
                        error = null,
                        deviceName = deviceName,
                    )
                    applyTextTrackStyle(client)
                    if (activeIds != null) {
                        fun reEnable() {
                            try {
                                client.setActiveMediaTracks(activeIds)
                                applyTextTrackStyle(client)
                                castLog("setActiveMediaTracks ${activeIds.toList()}")
                            } catch (e: Exception) {
                                castLog("setActiveMediaTracks failed: ${e.message}")
                            }
                        }
                        mainHandler.postDelayed({ reEnable() }, 500L)
                        mainHandler.postDelayed({ reEnable() }, 1500L)
                        mainHandler.postDelayed({ reEnable() }, 4000L)
                    } else if (request.subtitles.isNotEmpty()) {
                        castLog("WARNING: had ${request.subtitles.size} source subs but 0 cast tracks")
                    }
                }

                mainHandler.post {
                    // 1) Prefer muxed HLS + MediaTracks
                    client.load(buildLoad(primaryUrl, withTracks = true)).setResultCallback { result ->
                        if (result.status.isSuccess) {
                            onLoadSuccess(session.castDevice?.friendlyName)
                            return@setResultCallback
                        }
                        castLog(
                            "load FAILED primary code=${result.status.statusCode} " +
                                    "msg=${result.status.statusMessage}",
                        )
                        // 2) Fallback: plain video URL + MediaTracks only (no custom master)
                        if (primaryUrl != videoUrl) {
                            castLog("retry plain video + MediaTracks")
                            client.load(buildLoad(videoUrl, withTracks = true)).setResultCallback { r2 ->
                                if (r2.status.isSuccess) {
                                    onLoadSuccess(session.castDevice?.friendlyName)
                                } else {
                                    castLog(
                                        "retry FAILED code=${r2.status.statusCode} " +
                                                "msg=${r2.status.statusMessage}",
                                    )
                                    // 3) Last resort: video only so cast still works
                                    client.load(buildLoad(videoUrl, withTracks = false))
                                        .setResultCallback { r3 ->
                                            if (r3.status.isSuccess) {
                                                castLog("load OK video-only (subs unavailable on this TV)")
                                                sessionState = sessionState.copy(
                                                    isCasting = true,
                                                    isConnected = true,
                                                    error = "Casting without subtitles (TV rejected sub tracks)",
                                                    deviceName = session.castDevice?.friendlyName,
                                                )
                                            } else {
                                                sessionState = sessionState.copy(
                                                    error = "Cast load failed: ${r3.status.statusCode}",
                                                )
                                            }
                                        }
                                }
                            }
                        } else {
                            // Primary was already plain video — try without tracks
                            castLog("retry video-only")
                            client.load(buildLoad(videoUrl, withTracks = false)).setResultCallback { r2 ->
                                if (r2.status.isSuccess) {
                                    castLog("load OK video-only")
                                    sessionState = sessionState.copy(
                                        isCasting = true,
                                        isConnected = true,
                                        error = if (preparedSubs.isNotEmpty()) {
                                            "Casting without subtitles (TV rejected sub tracks)"
                                        } else null,
                                        deviceName = session.castDevice?.friendlyName,
                                    )
                                } else {
                                    sessionState = sessionState.copy(
                                        error = "Cast load failed: ${r2.status.statusCode}",
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadOnSession failed", e)
                castLog("load exception: ${e.message}")
                mainHandler.post {
                    sessionState = sessionState.copy(error = "Cast failed: ${e.message}")
                }
            }
        }, "anisurge-cast-load").start()
    }

    private fun castLog(msg: String) {
        Log.i(TAG, msg)
        // System.out shows up reliably in logcat without tag filters.
        println("[AnisugeCast] $msg")
    }

    private fun applyTextTrackStyle(client: RemoteMediaClient) {
        try {
            val style = com.google.android.gms.cast.TextTrackStyle().apply {
                setFontGenericFamily(com.google.android.gms.cast.TextTrackStyle.FONT_FAMILY_SANS_SERIF)
                setFontScale(1.15f)
                // ARGB
                setForegroundColor(0xFFFFFFFF.toInt())
                setBackgroundColor(0x99000000.toInt())
                setEdgeType(com.google.android.gms.cast.TextTrackStyle.EDGE_TYPE_DROP_SHADOW)
                setEdgeColor(0xFF000000.toInt())
            }
            client.setTextTrackStyle(style)
        } catch (e: Exception) {
            castLog("setTextTrackStyle failed: ${e.message}")
        }
    }

    private data class PreparedCastSub(
        val trackId: Long,
        val label: String,
        val lang: String,
        val isDefault: Boolean,
        val vttLanUrl: String,
        val mediaTrack: MediaTrack,
    )

    private fun prepareCastSubtitles(
        subs: List<Triple<String, String, Boolean>>,
        headers: Map<String, String>?,
        shiftMs: Int = 0,
    ): List<PreparedCastSub> {
        if (subs.isEmpty()) {
            castLog("No subtitle tracks passed to cast")
            return emptyList()
        }
        val ordered = subs.sortedByDescending { it.third }
        var id = 1L
        val out = mutableListOf<PreparedCastSub>()
        for ((subUrl, label, isDefault) in ordered) {
            if (subUrl.isBlank()) continue
            try {
                castLog("prepare sub label=$label default=$isDefault url=${subUrl.take(100)}")
                val localVtt = SubtitleUtils.prepareCastWebVtt(subUrl, headers)
                if (localVtt == null) {
                    castLog("SKIP convert failed: $label")
                    continue
                }
                if (shiftMs != 0) shiftVttFile(localVtt, shiftMs)
                val vttLan = StreamProxy.castProxyUrl(localVtt, emptyMap())
                if (vttLan.isNullOrBlank() ||
                    vttLan.contains("127.0.0.1") ||
                    vttLan.contains("localhost")
                ) {
                    castLog("SKIP no LAN for vtt: $label ($vttLan)")
                    continue
                }
                val lang = guessLangCode(label)
                val track = MediaTrack.Builder(id, MediaTrack.TYPE_TEXT)
                    .setContentId(vttLan)
                    .setContentType("text/vtt")
                    .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                    .setName(label.ifBlank { "Subtitles" })
                    .setLanguage(lang)
                    .build()
                out.add(
                    PreparedCastSub(
                        trackId = id,
                        label = label.ifBlank { "Subtitles" },
                        lang = lang,
                        isDefault = isDefault || out.isEmpty(),
                        vttLanUrl = vttLan,
                        mediaTrack = track,
                    ),
                )
                castLog("OK sub id=$id lang=$lang vtt=$vttLan")
                id++
            } catch (e: Exception) {
                castLog("sub exception $label: ${e.message}")
            }
        }
        return out
    }

    /**
     * Builds a multivariant HLS master that advertises WebVTT softsubs.
     *
     * If [videoPlaylistUrl] is already a master (has EXT-X-STREAM-INF), we **inject**
     * SUBTITLES into each variant instead of nesting master→master (that breaks Cast).
     * If it is a media playlist, we wrap it as a single variant.
     */
    private val vttCueTime = Regex("(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[.,](\\d{3})")

    /** Subtitle delay (mpv sub-delay semantics): shift every cue of the prepared WebVTT file. */
    private fun shiftVttFile(path: String, ms: Int) {
        runCatching {
            val f = File(path)
            val shifted = f.readText().lineSequence().joinToString("\n") { line ->
                if (!line.contains("-->")) line
                else vttCueTime.replace(line) { m ->
                    val h = m.groupValues[1].toLongOrNull() ?: 0L
                    val t = ((h * 3600 + m.groupValues[2].toLong() * 60 + m.groupValues[3].toLong()) * 1000 +
                        m.groupValues[4].toLong() + ms).coerceAtLeast(0L)
                    "%02d:%02d:%02d.%03d".format(t / 3_600_000, t / 60_000 % 60, t / 1000 % 60, t % 1000)
                }
            }
            f.writeText(shifted)
        }.onFailure { castLog("vtt shift failed: ${it.message}") }
    }

    private fun muxHlsMasterWithSubtitles(
        videoPlaylistUrl: String,
        subs: List<PreparedCastSub>,
        durationSec: Double,
    ): String? {
        if (subs.isEmpty()) return null
        return try {
            val targetDur = durationSec.coerceIn(60.0, 12 * 3600.0).toInt().coerceAtLeast(60)
            val mediaLines = StringBuilder()
            for (sub in subs) {
                val subPlaylist = buildString {
                    appendLine("#EXTM3U")
                    appendLine("#EXT-X-VERSION:3")
                    appendLine("#EXT-X-TARGETDURATION:$targetDur")
                    appendLine("#EXT-X-MEDIA-SEQUENCE:0")
                    appendLine("#EXT-X-PLAYLIST-TYPE:VOD")
                    appendLine("#EXTINF:${targetDur}.0,")
                    appendLine(sub.vttLanUrl)
                    appendLine("#EXT-X-ENDLIST")
                }
                val subPlFile = File.createTempFile("anisuge_cast_subpl_", ".m3u8")
                subPlFile.deleteOnExit()
                subPlFile.writeText(subPlaylist)
                val subPlUrl = StreamProxy.castProxyUrl(subPlFile.absolutePath, emptyMap())
                    ?: continue
                val def = if (sub.isDefault) "YES" else "NO"
                val name = sub.label.replace("\"", "'")
                mediaLines.appendLine(
                    "#EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID=\"subs\",NAME=\"$name\"," +
                            "DEFAULT=$def,AUTOSELECT=YES,FORCED=NO,LANGUAGE=\"${sub.lang}\"," +
                            "URI=\"$subPlUrl\"",
                )
            }
            if (mediaLines.isEmpty()) return null

            // Fetch the proxied playlist so relative segment URLs are already rewritten for LAN.
            val playlistBody = fetchText(videoPlaylistUrl)
            val isMaster = playlistBody != null &&
                    playlistBody.lineSequence().any { it.trim().startsWith("#EXT-X-STREAM-INF") }

            val master = if (isMaster) {
                castLog("Injecting SUBTITLES into existing master (${playlistBody.length} bytes)")
                injectSubtitlesIntoMaster(playlistBody, mediaLines.toString())
            } else {
                castLog("Wrapping media playlist as single-variant master")
                buildString {
                    appendLine("#EXTM3U")
                    appendLine("#EXT-X-VERSION:3")
                    append(mediaLines)
                    appendLine(
                        "#EXT-X-STREAM-INF:BANDWIDTH=8000000,RESOLUTION=1920x1080," +
                                "CODECS=\"avc1.640028,mp4a.40.2\",SUBTITLES=\"subs\"",
                    )
                    appendLine(videoPlaylistUrl)
                }
            }

            val masterFile = File.createTempFile("anisuge_cast_master_", ".m3u8")
            masterFile.deleteOnExit()
            masterFile.writeText(master)
            val masterUrl = StreamProxy.castProxyUrl(masterFile.absolutePath, emptyMap())
            castLog("HLS master with ${subs.size} sub(s):\n${master.take(800)}")
            masterUrl
        } catch (e: Exception) {
            castLog("muxHlsMaster failed: ${e.message}")
            null
        }
    }

    /** Adds EXT-X-MEDIA sub lines and SUBTITLES="subs" on every STREAM-INF. */
    private fun injectSubtitlesIntoMaster(originalMaster: String, mediaLines: String): String {
        val out = StringBuilder()
        var injectedMedia = false
        val lines = originalMaster.lines()
        for (i in lines.indices) {
            val line = lines[i]
            val trimmed = line.trim()
            if (!injectedMedia && trimmed.isNotEmpty() && !trimmed.startsWith("#EXTM3U")) {
                // Insert our subtitle group after the header block starts.
                if (!out.contains("TYPE=SUBTITLES")) {
                    out.append(mediaLines)
                    if (!mediaLines.endsWith("\n")) out.appendLine()
                    injectedMedia = true
                }
            }
            if (trimmed.startsWith("#EXT-X-STREAM-INF")) {
                val withSubs = if (trimmed.contains("SUBTITLES=", ignoreCase = true)) {
                    // Replace existing SUBTITLES group id with ours.
                    trimmed.replace(
                        Regex("""SUBTITLES="[^"]*"""", RegexOption.IGNORE_CASE),
                        "SUBTITLES=\"subs\"",
                    )
                } else {
                    "$trimmed,SUBTITLES=\"subs\""
                }
                out.appendLine(withSubs)
            } else if (trimmed.startsWith("#EXT-X-MEDIA:TYPE=SUBTITLES", ignoreCase = true)) {
                // Drop original subtitle groups — we provide our own.
                continue
            } else {
                out.appendLine(line)
            }
        }
        if (!injectedMedia) {
            // Header-only edge case
            return buildString {
                appendLine("#EXTM3U")
                append(mediaLines)
                append(out)
            }
        }
        // Ensure file starts with EXTM3U
        val body = out.toString()
        return if (body.trimStart().startsWith("#EXTM3U")) body else "#EXTM3U\n$body"
    }

    private fun fetchText(url: String): String? {
        return try {
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "AnisurgeCast/1.0")
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            castLog("fetchText failed ${url.take(80)}: ${e.message}")
            null
        }
    }

    /**
     * Prefer a Chromecast-reachable URL:
     * - Local files always go through LAN proxy (phone serves the file).
     * - Streams with headers / vibeplayer PNG‑TS go through LAN proxy.
     * - Clean remote URLs without headers cast directly (TV pulls from CDN).
     */
    private fun resolveCastableUrl(
        url: String,
        headers: Map<String, String>?,
        forceProxy: Boolean = false,
    ): String? {
        val isLocal = url.startsWith("/") ||
                url.startsWith("file:", ignoreCase = true) ||
                (!url.startsWith("http://", ignoreCase = true) &&
                        !url.startsWith("https://", ignoreCase = true) && File(url).exists())

        val needsProxy = forceProxy ||
                isLocal ||
                !headers.isNullOrEmpty() ||
                HlsPngTsStrip.isVibeplayerHlsHost(url) ||
                HlsPngTsStrip.isDisguisedTsCdnHost(url) ||
                HlsPngTsStrip.isNekostreamHlsHost(url) ||
                url.contains("127.0.0.1") ||
                url.contains("localhost")

        if (!needsProxy) {
            return url
        }

        val lan = StreamProxy.castProxyUrl(url, headers)
        if (lan != null) return lan

        if (url.startsWith("https://", ignoreCase = true) && headers.isNullOrEmpty()) {
            return url
        }
        return null
    }

    private fun guessContentType(castUrl: String, originalUrl: String): String {
        val u = (originalUrl.ifBlank { castUrl }).substringBefore('?').lowercase()
        return when {
            u.endsWith(".m3u8") || castUrl.contains("playlist.m3u8") || castUrl.contains(".m3u8") ->
                "application/x-mpegURL"
            u.endsWith(".mp4") || u.endsWith(".m4v") -> "video/mp4"
            u.endsWith(".mkv") -> "video/x-matroska"
            u.endsWith(".webm") -> "video/webm"
            u.endsWith(".ts") -> "video/mp2t"
            else -> "application/x-mpegURL" // most anime CDNs are HLS
        }
    }

    private fun guessLangCode(label: String): String {
        val l = label.lowercase()
        return when {
            l.contains("eng") || l == "en" -> "en"
            l.contains("jpn") || l.contains("jap") || l == "ja" || l.contains("japanese") -> "ja"
            l.contains("spa") || l.contains("esp") || l == "es" || l.contains("spanish") -> "es"
            l.contains("por") || l == "pt" || l.contains("portuguese") -> "pt"
            l.contains("fre") || l.contains("fra") || l == "fr" || l.contains("french") -> "fr"
            l.contains("ger") || l.contains("deu") || l == "de" || l.contains("german") -> "de"
            l.contains("ita") || l == "it" || l.contains("italian") -> "it"
            l.contains("kor") || l == "ko" || l.contains("korean") -> "ko"
            l.contains("chi") || l.contains("zh") || l.contains("chinese") -> "zh"
            l.contains("ara") || l == "ar" || l.contains("arabic") -> "ar"
            l.contains("rus") || l == "ru" || l.contains("russian") -> "ru"
            l.contains("ind") || l == "id" || l.contains("indonesia") -> "id"
            l.contains("vie") || l == "vi" || l.contains("vietnam") -> "vi"
            l.contains("tha") || l == "th" || l.contains("thai") -> "th"
            else -> "en"
        }
    }
}

@Composable
actual fun rememberCastManager(): CastManager {
    if (isQuestBuild) {
        return remember {
            CastManager(
                isAvailable = false,
                showDevicePicker = {},
                castMedia = {},
                play = {},
                pause = {},
                seek = {},
                stop = {},
                disconnect = {},
                state = { CastSessionState() },
            )
        }
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val controller = remember { AndroidCastController(context.applicationContext) }

    DisposableEffect(controller) {
        controller.init()
        onDispose { controller.dispose() }
    }

    // Read session so callers recompose when cast state changes.
    val session = controller.sessionState

    return CastManager(
        isAvailable = true,
        showDevicePicker = { controller.showDevicePicker(activity) },
        castMedia = { req -> controller.castMedia(req, activity) },
        play = { controller.play() },
        pause = { controller.pause() },
        seek = { pos -> controller.seek(pos) },
        stop = { controller.stop() },
        disconnect = { controller.disconnect() },
        state = { session },
    )
}
