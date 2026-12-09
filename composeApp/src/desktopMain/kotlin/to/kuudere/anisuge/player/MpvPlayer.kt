package com.r3ap3redit.anisurgex.player

import com.r3ap3redit.anisurgex.utils.AssFontNormalize
import com.sun.jna.Library
import com.sun.jna.Pointer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private interface CSetenv : Library {
    fun setenv(name: String, value: String, overwrite: Int): Int
}

/**
 * Kotlin wrapper around LibMpv.
 *
 * Lifecycle:
 *   1. MpvPlayer(config) — loads libmpv only (no create/init yet).
 *   2. initAndPlay(wid, url) — creates handle, sets ALL options (incl. wid), initialises, loads file.
 *   3. destroy() — must be called in DisposableEffect.onDispose.
 */
internal class MpvPlayer(
    private val config: VideoPlayerConfig,
    private val state: VideoPlayerState,
    private val onFinished: (() -> Unit)? = null,
    private val lib: LibMpv? = LibMpv.load(),
) {
    @Volatile private var ctx: Pointer? = null
    private var currentUrl: String? = null
    private val initializationLock = Any()
    private val renderLock = Any()
    private val commandLock = Any()
    private val destroyRequested = java.util.concurrent.atomic.AtomicBoolean(false)

    @Volatile
    private var isSeeking = false
    private val playbackJob = SupervisorJob()
    private val scope = CoroutineScope(playbackJob + Dispatchers.IO)

    // Track the in-flight sub-add job so we can cancel it before starting another.
    // This prevents SIGSEGV when rapid episode changes fire concurrent sub-add commands on a dying handle.
    @Volatile
    private var subAddJob: kotlinx.coroutines.Job? = null

    // The temp file currently loaded into MPV — delete it only after the next one is ready.
    @Volatile
    private var activeTempFile: java.io.File? = null

    /**
     * Subs that arrived before FILE_LOADED (or while the previous episode was tearing down).
     * Must outlive a single event-loop iteration so next-episode tracks aren't dropped.
     */
    @Volatile
    private var pendingAllSubs: List<Triple<String, String, Boolean>>? = null
    /** Last successfully applied sub list — content-diff to skip identical re-loads. */
    private var lastAppliedSubUrls: List<Triple<String, String, Boolean>>? = null
    /** Non-default temp sub files from the current batch — deleted when unattached. */
    private val orphanTempFiles = java.util.Collections.synchronizedList(mutableListOf<java.io.File>())

    private fun deleteOrphanTempFiles() {
        val files = synchronized(orphanTempFiles) {
            val copy = orphanTempFiles.toList()
            orphanTempFiles.clear()
            copy
        }
        files.forEach { runCatching { it.delete() } }
    }

    val isAvailable: Boolean get() = lib != null

    private var renderCtx: com.sun.jna.ptr.PointerByReference? = null

    private fun ensureDesktopShaderFiles(preset: ShaderPreset): List<String> {
        if (preset.files.isEmpty()) return emptyList()
        val shaderDir = java.io.File(System.getProperty("user.home"), ".anisurge/mpv/Shaders").apply { mkdirs() }
        return preset.files.mapNotNull { name ->
            runCatching {
                val output = java.io.File(shaderDir, name)
                if (!output.exists() || output.length() == 0L) {
                    val input = javaClass.classLoader.getResourceAsStream("shaders/$name")
                        ?: error("Missing bundled shader $name")
                    input.use { source -> output.outputStream().use(source::copyTo) }
                }
                output.absolutePath
            }.onFailure { println("[MpvPlayer] shader install failed for $name: ${it.message}") }
                .getOrNull()
        }
    }

    private fun applyEnhancements(
        mpv: LibMpv,
        handle: Pointer,
        settings: PlayerEnhancementSettings,
    ) {
        val safe = settings.sanitized()
        println(
            "[MpvPlayer] applyEnhancements preset=${safe.colorPreset} " +
                "b=${safe.brightness} c=${safe.contrast} s=${safe.saturation} g=${safe.gamma} h=${safe.hue} " +
                "shader=${safe.shaderPreset}",
        )
        safe.mpvProperties().forEach { (property, value) ->
            val result = mpv.mpv_set_property_string(handle, property, value)
            if (result < 0) println("[MpvPlayer] rejected enhancement $property=$value ($result)")
        }
        // Desktop SW path: equalizer props are often ignored; force color via video filter.
        val colorVf = safe.colorVideoFilter()
        val vfResult = if (colorVf != null) {
            mpv.mpv_set_property_string(handle, "vf", colorVf)
        } else {
            // Clear previous eq/hue filters when reset to natural
            mpv.mpv_set_property_string(handle, "vf", "")
        }
        println("[MpvPlayer] vf=${colorVf ?: "(cleared)"} → $vfResult")

        val preset = ShaderPreset.fromId(safe.shaderPreset)
        val separator = if (System.getProperty("os.name").lowercase().contains("win")) ";" else ":"
        val paths = ensureDesktopShaderFiles(preset).joinToString(separator)
        val shaderResult = mpv.mpv_set_property_string(handle, "glsl-shaders", paths)
        if (shaderResult < 0) {
            println("[MpvPlayer] rejected glsl-shaders ($shaderResult) paths=$paths")
        }
    }

    private fun applyUtilities(
        mpv: LibMpv,
        handle: Pointer,
        settings: PlayerUtilitySettings,
    ) {
        settings.sanitized().mpvProperties(defaultBufferMb = 100).forEach { (property, value) ->
            val result = mpv.mpv_set_property_string(handle, property, value)
            if (result < 0) println("[MpvPlayer] rejected utility $property=$value ($result)")
        }
    }

    /**
     * Bundled libpipewire (pulled in by libmpv's ldd) lacks SPA plugins. Point PipeWire at the
     * system spa-0.2 tree so any leftover pipewire AO path can still open an audio device.
     */
    private fun ensureSpaPluginDir() {
        if (!System.getenv("SPA_PLUGIN_DIR").isNullOrBlank()) return
        val candidates = listOf(
            "/usr/lib64/spa-0.2",
            "/usr/lib/spa-0.2",
            "/usr/lib/x86_64-linux-gnu/spa-0.2",
        )
        val dir = candidates.firstOrNull { java.io.File(it, "support/libspa-support.so").isFile }
            ?: return
        try {
            // libc setenv so native PipeWire sees it before ao init (JVM getenv map stays as-is).
            val libc = com.sun.jna.Native.load("c", CSetenv::class.java) as CSetenv
            val rc = libc.setenv("SPA_PLUGIN_DIR", dir, 1)
            println("[MpvPlayer] SPA_PLUGIN_DIR=$dir (setenv=$rc)")
        } catch (e: Exception) {
            println("[MpvPlayer] could not set SPA_PLUGIN_DIR ($dir): ${e.message}")
        }
    }

    private fun logAudioState(mpv: LibMpv, handle: Pointer, where: String) {
        fun prop(name: String): String {
            val p = mpv.mpv_get_property_string(handle, name) ?: return "?"
            val v = p.getString(0) ?: "?"
            mpv.mpv_free(p)
            return v
        }
        println(
            "[MpvPlayer] audio@$where ao=${prop("current-ao")} aid=${prop("aid")} " +
                "mute=${prop("mute")} volume=${prop("volume")} " +
                "codec=${prop("audio-codec")} out=${prop("audio-params/format")}",
        )
    }

    /** Runtime mute/volume (properties — not pre-init options). Respects UI mute state. */
    private fun ensureDesktopAudioAfterLoad(mpv: LibMpv, handle: Pointer) {
        val wantMute = config.muted || state.isMuted
        var vol = state.volume.toInt().coerceIn(0, 130)
        // Content must not inherit volume=0 from a silent splash-style session.
        if (!wantMute && vol < 1) {
            vol = 100
            state.volume = 100.0
        }
        mpv.mpv_set_property_string(handle, "mute", if (wantMute) "yes" else "no")
        mpv.mpv_set_property_string(handle, "volume", vol.toString())
        if (!wantMute) {
            // Re-assert in case mute stuck as flag.
            mpv.mpv_set_property_string(handle, "mute", "no")
        }
    }

    /**
     * Collect tracks and force an audio track when aid is no/auto or missing.
     * Some multi-rendition HLS masters play video-only until aid is set explicitly.
     * @return forced or selected aid, or null if no audio tracks
     */
    private suspend fun ensureDesktopTracksAndAid(mpv: LibMpv, handle: Pointer): Int? {
        val countPtr = mpv.mpv_get_property_string(handle, "track-list/count") ?: return null
        val count = countPtr.getString(0).toIntOrNull() ?: 0
        mpv.mpv_free(countPtr)
        val aTracks = mutableListOf<Pair<Int, String>>()
        val sTracks = mutableListOf<Pair<Int, String>>()
        for (i in 0 until count) {
            val typePtr = mpv.mpv_get_property_string(handle, "track-list/$i/type")
            if (typePtr != null) {
                val type = typePtr.getString(0)
                mpv.mpv_free(typePtr)

                val idPtr = mpv.mpv_get_property_string(handle, "track-list/$i/id")
                val id = idPtr?.getString(0)?.toIntOrNull() ?: -1
                if (idPtr != null) mpv.mpv_free(idPtr)
                if (id == -1) continue

                val langPtr = mpv.mpv_get_property_string(handle, "track-list/$i/lang")
                val lang = langPtr?.getString(0)
                if (langPtr != null) mpv.mpv_free(langPtr)

                val titlePtr = mpv.mpv_get_property_string(handle, "track-list/$i/title")
                val title = titlePtr?.getString(0)
                if (titlePtr != null) mpv.mpv_free(titlePtr)

                if (type == "audio") {
                    val label = when {
                        !title.isNullOrBlank() && !lang.isNullOrBlank() -> "$lang - $title"
                        !title.isNullOrBlank() -> title
                        !lang.isNullOrBlank() -> lang
                        else -> "Audio $id"
                    }
                    aTracks.add(id to label)
                } else if (type == "sub") {
                    sTracks.add(
                        id to com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.displayLabel(
                            title = title,
                            lang = lang,
                            fallbackId = id,
                        ),
                    )
                }
            }
        }
        withContext(Dispatchers.Main) {
            state.audioTracks = aTracks
            state.subtitleTracks = sTracks
        }
        if (aTracks.isEmpty()) {
            println("[MpvPlayer] WARNING: no audio tracks in stream")
            return null
        }
        if (config.muted) return aTracks.firstOrNull()?.first

        val preferred = state.selectedAudioTrack
            ?.takeIf { id -> aTracks.any { it.first == id } }
            ?: aTracks.first().first
        val aidPtr = mpv.mpv_get_property_string(handle, "aid")
        val aidNow = aidPtr?.getString(0)
        if (aidPtr != null) mpv.mpv_free(aidPtr)
        val needForce = aidNow.isNullOrBlank() ||
            aidNow.equals("no", ignoreCase = true) ||
            aidNow.equals("false", ignoreCase = true) ||
            aidNow.equals("auto", ignoreCase = true) ||
            aidNow.toIntOrNull() != preferred
        if (needForce) {
            mpv.mpv_set_property_string(handle, "aid", preferred.toString())
            println("[MpvPlayer] forced aid=$preferred (was $aidNow)")
            withContext(Dispatchers.Main) {
                if (state.selectedAudioTrack == null) state.selectedAudioTrack = preferred
            }
        }
        return preferred
    }

    /**
     * Create the mpv handle, set ALL options BEFORE initialising,
     * then start playback. This is the correct libmpv lifecycle.
     */
    fun initAndPlay(url: String) = synchronized(initializationLock) {
        if (destroyRequested.get() || ctx != null) return@synchronized
        initializeAndPlay(url)
    }

    private fun initializeAndPlay(url: String) {
        println("[MpvPlayer] initAndPlay: url=$url")
        val mpv = lib ?: run {
            println("[MpvPlayer] ERROR: lib is null (libmpv not loaded)")
            return
        }
        // New media: drop any previous pending-sub bookkeeping from a prior episode.
        fileLoaded = false
        pendingAllSubs = null
        lastAppliedSubUrls = null
        subAddJob?.cancel()
        subAddJob = null
        activeTempFile?.delete()
        activeTempFile = null
        deleteOrphanTempFiles()
        blackFrameStreak = 0
        forcedSoftwareDecode = false
        hasRenderedFirstFrame = false
        val handle = synchronized(lifecycleLock) {
            val created = mpv.mpv_create() ?: run {
                println("[MpvPlayer] ERROR: mpv_create() returned null")
                return
            }
            ctx = created
            println("[MpvPlayer] mpv_create() OK")
            created
        }

        // ── Pre-init options ─────────────────────────────────────────────────
        var r: Int
        r = mpv.mpv_set_option_string(handle, "vo", "libmpv")
        println("[MpvPlayer] set vo=libmpv → $r")
        // Desktop presents frames via the libmpv *software* render API ("sw" below).
        // Pure GPU hwdec (auto/vaapi/nvdec) leaves frames on the GPU → black video while
        // audio still plays. Use copy-back when the user wants hwdec, else software decode.
        // (Same class of bug Android already handles with a hwdec=no retry.)
        val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")
        val effectiveHwdec = when (val requested = config.hwdec.ifBlank { "auto" }) {
            "no", "none", "off" -> "no"
            "auto", "yes", "auto-safe" -> if (isLinux) "no" else "auto-copy"
            else -> if (requested.endsWith("-copy") || requested.contains("copy")) requested else "$requested-copy"
        }
        r = mpv.mpv_set_option_string(handle, "hwdec", effectiveHwdec)
        println("[MpvPlayer] set hwdec=$effectiveHwdec (requested=${config.hwdec}) → $r")
        // If the -copy variant is unsupported, fall back to pure software decode.
        if (r < 0 && effectiveHwdec != "no") {
            r = mpv.mpv_set_option_string(handle, "hwdec", "no")
            println("[MpvPlayer] hwdec fallback to no → $r")
        }
        r = mpv.mpv_set_option_string(handle, "mute", if (config.muted) "yes" else "no")
        println("[MpvPlayer] set mute → $r")
        // Always start at full volume (UI state is 0–130; mpv default is 100).
        r = mpv.mpv_set_option_string(handle, "volume", state.volume.toInt().coerceIn(0, 130).toString())
        println("[MpvPlayer] set volume=${state.volume.toInt()} → $r")
        r = mpv.mpv_set_option_string(handle, "loop-file", if (config.loop) "inf" else "no")
        println("[MpvPlayer] set loop-file → $r")

        // Linux: bundled libpipewire (via LD_LIBRARY_PATH for libmpv) is incomplete — no SPA
        // plugins → "pw.loop can't make support.system handle" and silent video.
        // Prefer Pulse (PipeWire-pulse socket) then ALSA; never rely on broken ao=pipewire first.
        if (isLinux && !config.muted) {
            // Hint SPA plugins for any code path that still loads pipewire.
            ensureSpaPluginDir()
            r = mpv.mpv_set_option_string(handle, "ao", "pulse,alsa,jack,pipewire,null")
            println("[MpvPlayer] set ao=pulse,alsa,jack,pipewire,null → $r")
            // Select first audio track automatically if present.
            mpv.mpv_set_option_string(handle, "aid", "auto")
        }

        // Reduce terminal noise — suppress ffmpeg PPS/SPS spam; keep ao/audio warnings visible.
        mpv.mpv_set_option_string(handle, "terminal", "yes")
        // ffmpeg=error (not fatal): fatal hid the actionable network detail — e.g. flix 403s
        // only surfaced as a bare "avformat_open_input() failed". HTTP errors log at error
        // level; the PPS/SPS spam this line exists to suppress is warn/info, so it stays quiet.
        mpv.mpv_set_option_string(handle, "msg-level", "all=error,ao=v,audio=v,ffmpeg=error,osc=warn")

        // Subtitle options
        mpv.mpv_set_option_string(handle, "sub-auto", "fuzzy")
        mpv.mpv_set_option_string(handle, "embeddedfonts", if (config.embeddedFonts) "yes" else "no")
        if (config.fontsDir != null) {
            mpv.mpv_set_option_string(handle, "sub-fonts-dir", config.fontsDir)
        }
        // auto: system fonts. ASS is rewritten with a script-aware face in SubtitleUtils.
        // scale (not force): keep Style Fontname so Arabic→Noto Naskh etc. still apply.
        mpv.mpv_set_option_string(handle, "sub-font-provider", "auto")
        mpv.mpv_set_option_string(handle, "sub-ass", "yes")
        mpv.mpv_set_option_string(handle, "sub-ass-override", "scale")
        mpv.mpv_set_option_string(handle, "sub-font", AssFontNormalize.DEFAULT_FONT_FAMILY)
        mpv.mpv_set_option_string(handle, "sub-scale", (config.subtitleSize / 100.0).toString())

        // UI: We disabled mpv's built-in OSC because we now render the
        // Compose PlayerControls UI overlay directly
        mpv.mpv_set_option_string(handle, "osc", "no")
        mpv.mpv_set_option_string(handle, "osd-level", "0")
        mpv.mpv_set_option_string(handle, "osd-bar", "no")
        mpv.mpv_set_option_string(handle, "input-cursor", "no")
        mpv.mpv_set_option_string(handle, "input-default-bindings", if (config.showControls) "yes" else "no")
        mpv.mpv_set_option_string(handle, "input-vo-keyboard", if (config.showControls) "yes" else "no")

        // Always keep last frame visible to prevent white flash during navigation
        mpv.mpv_set_option_string(handle, "keep-open", "yes")

        // Match Android: proxied HLS keeps several segments ahead of playback.
        val proxiedHls = url.contains("127.0.0.1") || url.contains("/proxy/")
        mpv.mpv_set_option_string(handle, "cache", "yes")
        mpv.mpv_set_option_string(handle, "cache-secs", if (proxiedHls) "180" else "60")
        mpv.mpv_set_option_string(handle, "demuxer-readahead-secs", if (proxiedHls) "30" else "5")
        mpv.mpv_set_option_string(handle, "demuxer-max-bytes", if (proxiedHls) "96M" else "50M")
        mpv.mpv_set_option_string(handle, "demuxer-max-back-bytes", "25M")

        // Network optimizations for HTTP/HLS streaming
        mpv.mpv_set_option_string(handle, "network-timeout", "10")       // 10s network timeout
        mpv.mpv_set_option_string(handle, "http-persistent", "yes")
        mpv.mpv_set_option_string(handle, "http-keepalive", "yes")
        mpv.mpv_set_option_string(handle, "hls-bitrate", "max")          // Skip quality probing
        mpv.mpv_set_option_string(handle, "hr-seek", "yes")              // Exact frame seeking without keyframe jumps
        mpv.mpv_set_option_string(handle, "stream-buffer-size", "256k")  // HLS chunks are small
        mpv.mpv_set_option_string(handle, "prefetch-playlist", "yes")

        // demuxer-lavf-format is intentionally NEVER SET — even for HLS.
        // Setting it globally forces ALL files MPV opens in this session (including .ass subtitle
        // temp files via sub-add) to be demuxed as HLS → avformat_open_input() fails on text files.
        // libavformat auto-detects HLS fine from the .m3u8 URL — no hint needed.
        //
        // demuxer-lavf-o is safe to set globally: for local files (subtitles), probesize and
        // analyzeduration are no-ops on text files, tcp_nodelay and reconnect only apply to HTTP.
        val isRemoteStream = url.startsWith("http://") || url.startsWith("https://")
        // .m3u8 sources seek by switching HLS segments (never a byte-range seek into the current
        // connection); progressive/direct files (mp4 etc.) DO rely on Range for user seeking, so
        // seekable=0 must be scoped to HLS only or scrubbing breaks on those.
        // Anikage serves masters as `…/index.txt` (still #EXTM3U) — treat as HLS even without .m3u8.
        val isHls = url.contains(".m3u8", ignoreCase = true) ||
            url.contains("index.txt", ignoreCase = true) ||
            url.contains("anikage", ignoreCase = true) ||
            url.contains("/playlist.m3u8", ignoreCase = true)
        if (isRemoteStream) {
            // rw_timeout/timeout bound a *stalled* read (some disguised-CDN HLS backends keep
            // the TCP connection open but stop sending bytes instead of erroring out, which mpv's
            // own network-timeout never catches since that only covers mpv's stream layer, not
            // libavformat's HLS demuxer I/O). reconnect_* makes ffmpeg retry instead of hanging.
            // seekable=0 (HLS only) forces a full clean re-fetch on reconnect instead of a
            // Range-based partial resume, since several disguised-CDN hosts don't honor Range
            // correctly (a bad partial resume corrupts the TS stream with duplicate/misaligned bytes).
            // extension_picky=0: allow HLS demux when URL ends in .txt (Anikage index.txt masters).
            val seekableOpt = if (isHls) "seekable=0," else ""
            val extOpt = if (isHls) "extension_picky=0," else ""
            mpv.mpv_set_option_string(
                handle, "demuxer-lavf-o",
                "probesize=32768,analyzeduration=0,tcp_nodelay=1,$seekableOpt$extOpt" +
                        "reconnect=1,reconnect_streamed=1,reconnect_on_network_error=1," +
                        "reconnect_delay_max=1,rw_timeout=6000000,timeout=6000000"
            )
        }
        val warmStart = proxiedHls || state.config.prefetchStart
        mpv.mpv_set_option_string(handle, "cache-pause", if (warmStart) "yes" else "no")
        mpv.mpv_set_option_string(handle, "cache-pause-wait", if (proxiedHls) "3" else "1")
        mpv.mpv_set_option_string(handle, "cache-pause-initial", if (warmStart) "yes" else "no")
        mpv.mpv_set_option_string(handle, "vd-lavc-fast", "yes") // Fast decoding bits
        mpv.mpv_set_option_string(handle, "vd-lavc-skipframedrop", "nonref")

        // Disable ytdl probing for raw m3u8 URLs to save a process fork/network call
        mpv.mpv_set_option_string(handle, "ytdl", "no")

        // Fix for Cloudflare/Anti-bot
        val headers = config.headers ?: emptyMap()
        val ua = headers["User-Agent"] ?: headers["user-agent"]
            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
        mpv.mpv_set_option_string(handle, "user-agent", ua)

        val referer = headers["Referer"] ?: headers["referer"]
        if (referer != null) {
            mpv.mpv_set_option_string(handle, "referrer", referer)
        }

        // http-header-fields is a comma-separated mpv LIST option — never CRLF-join it.
        // mpv re-splits the string at every ",", so a value like the UA's "(KHTML, like Gecko)"
        // gets cut mid-value into a folded continuation line; Cloudflare rejects such requests
        // with 403 even when the Referer is correct. UA and Referer already travel via their
        // dedicated options above (ffmpeg propagates both to HLS child requests), so only the
        // remaining comma-free headers (e.g. Origin) go through the list option.
        val extraHeaders = headers.filter { (k, v) ->
            if (k.equals("User-Agent", ignoreCase = true) || k.equals("Referer", ignoreCase = true)) {
                return@filter false
            }
            val safe = listOf(",", "\r", "\n").none { it in k || it in v }
            if (!safe) println("[MpvPlayer] skipping header unsafe for http-header-fields: $k")
            safe
        }
        if (extraHeaders.isNotEmpty()) {
            val hr = mpv.mpv_set_option_string(
                handle, "http-header-fields",
                extraHeaders.entries.joinToString(",") { (k, v) -> "$k: $v" },
            )
            println("[MpvPlayer] set http-header-fields ${extraHeaders.keys} → $hr")
        }
        println("[MpvPlayer] http opts: referrer=${referer ?: "(none)"} uaSet=${headers.keys.any { it.equals("User-Agent", true) }} extra=${extraHeaders.keys}")

        mpv.mpv_set_option_string(handle, "ytdl-raw-options", "extractor-args=generic:impersonate")

        // Use safe decoding threads
        mpv.mpv_set_option_string(handle, "vd-lavc-threads", "0")

        val initResult = mpv.mpv_initialize(handle)
        println("[MpvPlayer] mpv_initialize() → $initResult")
        if (initResult != 0) {
            println("[MpvPlayer] ERROR: mpv_initialize() failed")
            synchronized(commandLock) {
                ctx = null
                synchronized(lifecycleLock) { mpv.mpv_terminate_destroy(handle) }
            }
            return
        }

        val rCtx = synchronized(renderLock) {
            val params = mpv_render_param().toArray(2)
            com.sun.jna.Memory(3).use { format ->
                format.setString(0, "sw")
                params[0].type = 1
                params[0].data = format
                params[1].type = 0
                params[1].data = null
                val ctxRef = com.sun.jna.ptr.PointerByReference()
                mpv.mpv_render_context_create(ctxRef, handle, params[0]).also { result ->
                    if (result >= 0 && ctxRef.value != null) renderCtx = ctxRef
                }
            }
        }
        println("[MpvPlayer] render_context_create -> $rCtx")
        if (rCtx < 0 || synchronized(renderLock) { renderCtx == null }) {
            synchronized(commandLock) {
                ctx = null
                synchronized(lifecycleLock) { mpv.mpv_terminate_destroy(handle) }
            }
            scope.launch(Dispatchers.Main) { state.error = "Video renderer could not be initialized" }
            return
        }
        if (destroyRequested.get()) return

        if (config.startPosition > 0.0) {
            mpv.mpv_set_property_string(handle, "start", config.startPosition.toString())
        }

        // Apply auto-play parameter
        mpv.mpv_set_property_string(handle, "pause", if (config.autoPlay) "no" else "yes")

        // Initial speed
        if (config.speed != 1.0) {
            mpv.mpv_set_property_string(handle, "speed", config.speed.toString())
        }
        applyEnhancements(mpv, handle, state.enhancements)
        applyUtilities(mpv, handle, state.utilities)

        startEventLoop()

        // Load file
        currentUrl = url
        // UI: show spinner until FILE_LOADED (buffering was only polled while isPlaying)
        scope.launch(Dispatchers.Main) {
            state.hasLoadedMedia = false
            state.isBuffering = true
            state.error = null
            state.position = 0.0
            state.duration = 0.0
        }
        r = mpv.mpv_command(handle, arrayOf("loadfile", url, null))
        println("[MpvPlayer] loadfile '$url' → $r")
        if (r < 0) {
            scope.launch(Dispatchers.Main) {
                state.isBuffering = false
                state.error = "Stream failed to start — trying another server"
            }
        }
    }

    private inline fun <T> withActiveHandle(block: (LibMpv, Pointer) -> T): T? = synchronized(commandLock) {
        if (destroyRequested.get()) return@synchronized null
        val handle = ctx ?: return@synchronized null
        val mpv = lib ?: return@synchronized null
        block(mpv, handle)
    }

    fun pause() {
        withActiveHandle { mpv, handle -> mpv.mpv_set_property_string(handle, "pause", "yes") }
    }

    fun resume() {
        withActiveHandle { mpv, handle -> mpv.mpv_set_property_string(handle, "pause", "no") }
    }

    fun seekTo(seconds: Double) {
        val active = withActiveHandle { mpv, handle ->
            isSeeking = true
            val safeTarget = seconds.coerceAtLeast(0.1)
            println("[MpvPlayer] seekTo($seconds → $safeTarget) — isSeeking=true, current position=${state.position}")
            scope.launch(Dispatchers.Main) { state.position = safeTarget }
            val result = mpv.mpv_command(handle, arrayOf("seek", safeTarget.toString(), "absolute", null))
            Triple(mpv, handle, result)
        } ?: return
        val (mpv, handle, result) = active
        println("[MpvPlayer] seek command result=$result")
        // Wait for mpv's position to stabilize (two consecutive reads within 1s of each other)
        scope.launch {
            var lastPos = -1.0
            var waited = 0
            while (waited < 3000) {
                kotlinx.coroutines.delay(100)
                waited += 100
                val posPtr = mpv.mpv_get_property_string(handle, "time-pos")
                val pos = posPtr?.let { it.getString(0).toDoubleOrNull() } ?: continue
                mpv.mpv_free(posPtr)
                if (lastPos >= 0 && kotlin.math.abs(pos - lastPos) < 1.0) {
                    // Position stabilized — update UI to where mpv actually landed
                    withContext(Dispatchers.Main) { state.position = pos }
                    break
                }
                lastPos = pos
            }
            isSeeking = false
            println("[MpvPlayer] isSeeking=false after ${waited}ms, position now=${state.position}")
        }
    }

    fun setSubFile(url: String, title: String? = null) {
        // Cancel any in-flight sub-add before starting a new one.
        // This prevents concurrent sub-add calls on the same (or a dying) MPV handle.
        subAddJob?.cancel()
        subAddJob = scope.launch(Dispatchers.IO) {
            val handle = ctx ?: return@launch  // handle may have been destroyed by now
            val newFile = try {
                com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitleFile(
                    url,
                    config.headers,
                )
            } catch (e: Exception) {
                println("[MpvPlayer] setSubFile: prepareSubtitle failed: ${e.message}")
                return@launch
            } ?: return@launch

            if (destroyRequested.get() || ctx != handle) {
                newFile.delete()
                return@launch
            }

            val safeTitle = title?.trim()?.takeIf { it.isNotBlank() }
                ?: state.subFileName?.trim()?.takeIf { it.isNotBlank() }
                ?: "Subtitle"
            val lang = com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.guessLangCode(safeTitle)
            // Drop an existing track with the same label first — the full re-add
            // pass (applyExternalSubtitles) may have just attached it, and
            // re-adding would stack a duplicate external track.
            runCatching {
                withActiveHandle { activeMpv, activeHandle ->
                    if (activeHandle != handle) return@withActiveHandle
                    fun prop(name: String): String? {
                        val p = activeMpv.mpv_get_property_string(handle, name) ?: return null
                        val v = p.getString(0)
                        activeMpv.mpv_free(p)
                        return v
                    }
                    val count = prop("track-list/count")?.trim()?.toIntOrNull() ?: 0
                    for (i in count - 1 downTo 0) {
                        if (prop("track-list/$i/type") != "sub") continue
                        val t = prop("track-list/$i/title")?.trim()
                        if (t == null || t != safeTitle) continue
                        val id = prop("track-list/$i/id")?.toIntOrNull() ?: continue
                        activeMpv.mpv_command(handle, arrayOf("sub-remove", id.toString(), null))
                    }
                }
            }
            // sub-add <url> [<flags> [<title> [<lang>]]] — title must be set or mpv shows anisuge_sub_*.ass
            println("[MpvPlayer] sub-add -> title=$safeTitle ${newFile.absolutePath}")
            val applied = withActiveHandle { mpv, activeHandle ->
                if (activeHandle != handle) return@withActiveHandle false
                val result = mpv.mpv_command(
                    handle,
                    arrayOf("sub-add", newFile.absolutePath, "select", safeTitle, lang),
                )
                println("[MpvPlayer] sub-add result: $result")
                if (result >= 0) {
                    mpv.mpv_set_property_string(handle, "sub-visibility", "yes")
                    // "select" already made the track current — sid=auto would
                    // re-pick by slang and deselect the user's choice.
                }
                result >= 0
            } == true
            if (!applied) {
                newFile.delete()
                return@launch
            }
            val old = activeTempFile
            activeTempFile = newFile
            old?.delete()
        }
    }

    // ── Internal event loop ─────────────────────────────────────────────────

    private fun startEventLoop() {
        val handle = ctx ?: return
        val mpv = lib ?: return

        // Dedicated position polling loop with relaxed delay and debounced UI dispatch
        scope.launch {
            var lastPos = -1.0
            var lastBuffered = -1.0
            var lastBufState = false
            var lastPauseState = false

            while (isActive && ctx != null) {
                val bufPtr = mpv.mpv_get_property_string(handle, "paused-for-cache")
                val seekPtr = mpv.mpv_get_property_string(handle, "seeking")
                val idlePtr = mpv.mpv_get_property_string(handle, "core-idle")
                var isBuf = !fileLoaded
                if (bufPtr != null) {
                    isBuf = isBuf || bufPtr.getString(0) == "yes"
                    mpv.mpv_free(bufPtr)
                }
                if (seekPtr != null) {
                    isBuf = isBuf || seekPtr.getString(0) == "yes"
                    mpv.mpv_free(seekPtr)
                }
                if (idlePtr != null) {
                    if (!fileLoaded && idlePtr.getString(0) == "yes") isBuf = true
                    mpv.mpv_free(idlePtr)
                }
                if (isBuf != lastBufState) {
                    lastBufState = isBuf
                    withContext(Dispatchers.Main) { state.isBuffering = isBuf }
                }

                val cacheTimePtr = mpv.mpv_get_property_string(handle, "demuxer-cache-time")
                val cacheDurPtr = mpv.mpv_get_property_string(handle, "demuxer-cache-duration")
                val cacheTime = cacheTimePtr?.getString(0)?.toDoubleOrNull()
                val cacheDur = cacheDurPtr?.getString(0)?.toDoubleOrNull()
                if (cacheTimePtr != null) mpv.mpv_free(cacheTimePtr)
                if (cacheDurPtr != null) mpv.mpv_free(cacheDurPtr)
                if (cacheTime != null || cacheDur != null) {
                    val pos = state.position
                    val bufferedPos = when {
                        cacheTime != null && cacheTime > 0 -> pos + cacheTime
                        cacheDur != null && cacheDur > 0 -> pos + cacheDur
                        else -> pos
                    }
                    if (kotlin.math.abs(bufferedPos - lastBuffered) > 0.5) {
                        lastBuffered = bufferedPos
                        withContext(Dispatchers.Main) { state.bufferedPosition = bufferedPos }
                    }
                }

                if (state.isPlaying) {
                    val posPtr = mpv.mpv_get_property_string(handle, "time-pos")
                    if (posPtr != null) {
                        val pos = posPtr.getString(0).toDoubleOrNull() ?: 0.0
                        mpv.mpv_free(posPtr)
                        if (!isSeeking) {
                            if (kotlin.math.abs(pos - lastPos) > 0.08) {
                                lastPos = pos
                                withContext(Dispatchers.Main) { state.position = pos }
                            }
                        }
                    }

                    val pausePtr = mpv.mpv_get_property_string(handle, "pause")
                    if (pausePtr != null) {
                        val isPaused = pausePtr.getString(0) == "yes"
                        mpv.mpv_free(pausePtr)
                        if (isPaused != lastPauseState) {
                            lastPauseState = isPaused
                            withContext(Dispatchers.Main) {
                                state.isPaused = isPaused
                            }
                        }
                    }
                }
                kotlinx.coroutines.delay(100)
            }
        }

        scope.launch {
            var lastSentPause = false
            var pendingSub: String? = null
            var lastSentAudioTrack: Int? = null
            var lastSentSubTrack: Int? = null
            var lastSentVolume: Double? = null
            var lastSentBrightness: Double? = null
            var lastSentEnhancements: PlayerEnhancementSettings? = null
            var lastSentUtilities: PlayerUtilitySettings? = null
            var lastSentMute: Boolean? = null
            var lastSentAspectRatio: String? = null
            var lastSentSpeed: Double? = null
            var lastSentSubtitleSize: Int? = null
            while (isActive && ctx != null) {
                val event = mpv.mpv_wait_event(handle, 0.05)
                run { // libmpv always returns an event, including MPV_EVENT_NONE on timeout.
                    when (event.mpvEventId()) {
                        LibMpv.MPV_EVENT_END_FILE -> {
                            // Why did the file end? reason 4 = ERROR carries an mpv error code
                            // (e.g. "loading failed" on HTTP 403) — log it so server failures
                            // are diagnosable from the run log instead of a bare END_FILE.
                            val endInfo = try { event.mpvEndFileInfo() } catch (_: Throwable) { null }
                            val endDetail = endInfo?.let {
                                "reason=${it.reason}" + if (it.reason == LibMpv.MPV_END_FILE_REASON_ERROR) {
                                    " error=${it.error} (${try { mpv.mpv_error_string(it.error) } catch (_: Throwable) { "?" }})"
                                } else ""
                            } ?: "reason=?"
                            // Mirror Android: failed open / zero-duration start must set state.error
                            // so WatchScreen auto-failovers to the next server (not next episode).
                            withContext(Dispatchers.Main) {
                                state.isPlaying = false
                                val pos = state.position
                                val dur = state.duration
                                when {
                                    !state.hasLoadedMedia || !fileLoaded -> {
                                        // Reload / loadfile replace often fires END_FILE before the
                                        // new open's FILE_LOADED — do not hard-fail (same as Android).
                                        if (pos > 0.5 || state.peakPlaybackPosition > 0.5) {
                                            println(
                                                "[MpvPlayer] END_FILE before FILE_LOADED ignored $endDetail " +
                                                    "(pos=$pos peak=${state.peakPlaybackPosition})",
                                            )
                                        } else {
                                            state.isBuffering = true
                                            println(
                                                "[MpvPlayer] END_FILE before FILE_LOADED soft $endDetail " +
                                                    "(pos=$pos dur=$dur url=$currentUrl)",
                                            )
                                        }
                                    }
                                    dur >= 45.0 &&
                                        maxOf(pos, state.peakPlaybackPosition) >= 20.0 &&
                                        maxOf(pos, state.peakPlaybackPosition) >= dur - 5.0 &&
                                        state.peakPlaybackPosition >= (dur - 90.0).coerceAtLeast(30.0) -> {
                                        // Natural end of episode — user actually watched near the end
                                        state.error = null
                                        if (pos < state.peakPlaybackPosition) state.position = state.peakPlaybackPosition
                                        if (!config.loop) onFinished?.invoke()
                                    }
                                    dur <= 0.0 && pos <= 0.5 -> {
                                        state.isBuffering = false
                                        state.error = "Stream failed to start — trying another server"
                                        println(
                                            "[MpvPlayer] END_FILE failed start before metadata $endDetail " +
                                                "(pos=$pos dur=$dur)",
                                        )
                                        com.r3ap3redit.anisurgex.data.services.SentryReporter.captureMessage(
                                            "player failed to start (no metadata)",
                                            context = mapOf("detail" to endDetail, "url" to currentUrl.orEmpty()),
                                        )
                                    }
                                    dur >= 90.0 && pos < 1.0 && state.peakPlaybackPosition < 1.0 -> {
                                        state.isBuffering = false
                                        state.error = "Stream failed to start — trying another server"
                                        println(
                                            "[MpvPlayer] END_FILE failed start $endDetail " +
                                                "(pos=$pos dur=$dur)",
                                        )
                                        com.r3ap3redit.anisurgex.data.services.SentryReporter.captureMessage(
                                            "player failed to start (long duration, no playback)",
                                            context = mapOf("detail" to endDetail, "url" to currentUrl.orEmpty()),
                                        )
                                    }
                                    else -> {
                                        // Transient mid-play end (network blip) — let watchdog handle stalls
                                        println("[MpvPlayer] END_FILE transient $endDetail (pos=$pos dur=$dur)")
                                    }
                                }
                            }
                        }

                        LibMpv.MPV_EVENT_FILE_LOADED -> {
                            isSeeking = false
                            fileLoaded = true
                            // Equalizer/vf can be ignored before a file is open — re-apply now.
                            lastSentEnhancements = null
                            lastSentUtilities = null
                            // Re-assert audio after open (some AOs init late / stay muted on fail-open;
                            // some HLS masters leave aid=no until forced).
                            ensureDesktopAudioAfterLoad(mpv, handle)
                            lastSentMute = config.muted || state.isMuted
                            lastSentVolume = state.volume
                            logAudioState(mpv, handle, "FILE_LOADED")
                            withContext(Dispatchers.Main) {
                                state.error = null
                                state.isPlaying = true
                                state.isBuffering = false
                                state.hasLoadedMedia = true
                                val durPtr = mpv.mpv_get_property_string(handle, "duration")
                                if (durPtr != null) {
                                    val duration = durPtr.getString(0).toDoubleOrNull() ?: 0.0
                                    state.duration = duration
                                    if (duration > state.peakPlaybackDuration) {
                                        state.peakPlaybackDuration = duration
                                    }
                                    mpv.mpv_free(durPtr)
                                }
                            }

                            // Extract Tracks + force aid immediately; the late-HLS audio
                            // retries run OUTSIDE this event loop — their delays used to
                            // suspend the only mpv_wait_event consumer for up to ~4.2 s,
                            // stalling seek/pause/TICK/END_FILE behind them.
                            try {
                                ensureDesktopTracksAndAid(mpv, handle)?.let { lastSentAudioTrack = it }
                            } catch (e: Exception) {
                                println("[MpvPlayer] Error extracting tracks: ${e.message}")
                            }
                            launch(Dispatchers.IO) {
                                try {
                                    // Adaptive playlists often expose audio after the first segments.
                                    for (attempt in 1..3) {
                                        delay(700L * attempt)
                                        if (!isActive || destroyRequested.get() || ctx != handle) return@launch
                                        ensureDesktopAudioAfterLoad(mpv, handle)
                                        lastSentMute = config.muted || state.isMuted
                                        lastSentVolume = state.volume
                                        ensureDesktopTracksAndAid(mpv, handle)?.let { lastSentAudioTrack = it }
                                        logAudioState(mpv, handle, "audio_retry#$attempt")
                                        val codecPtr = mpv.mpv_get_property_string(handle, "audio-codec")
                                        val codec = codecPtr?.getString(0)
                                        if (codecPtr != null) mpv.mpv_free(codecPtr)
                                        if (!codec.isNullOrBlank()) break
                                    }
                                } catch (e: Exception) {
                                    println("[MpvPlayer] audio retry error: ${e.message}")
                                }
                            }

                            // Prefer pending (subs that arrived mid-load) then current state.
                            val subsToLoad = pendingAllSubs ?: state.allSubUrls
                            pendingAllSubs = null
                            if (!subsToLoad.isNullOrEmpty()) {
                                println("[MpvPlayer] FILE_LOADED: loading ${subsToLoad.size} subtitle(s)")
                                applyExternalSubtitles(mpv, handle, subsToLoad)
                                withContext(Dispatchers.Main) { state.allSubUrls = null }
                            } else {
                                println("[MpvPlayer] FILE_LOADED: no external subs yet (will attach if they arrive later)")
                            }

                            val singleSub = pendingSub
                            if (singleSub != null) {
                                if (singleSub == "NONE") {
                                    mpv.mpv_set_option_string(handle, "sid", "no")
                                } else {
                                    launch(Dispatchers.IO) { setSubFile(singleSub) }
                                }
                                pendingSub = null
                            }
                        }

                        LibMpv.MPV_EVENT_TICK -> {
                            if (!isSeeking) {
                                val posPtr = mpv.mpv_get_property_string(handle, "time-pos")
                                if (posPtr != null) {
                                    val pos = posPtr.getString(0).toDoubleOrNull() ?: 0.0
                                    mpv.mpv_free(posPtr)
                                    val oldPos = state.position
                                    if (kotlin.math.abs(pos - oldPos) > 3.0) {
                                        println(
                                            "[MpvPlayer] TICK jump: %.2f → %.2f (delta=%.2f)".format(
                                                oldPos,
                                                pos,
                                                pos - oldPos
                                            )
                                        )
                                    }
                                    // Dedup small deltas — the watch chrome recomposes on
                                    // every position write; 0.08 s ≈ 12 Hz is plenty smooth.
                                    if (kotlin.math.abs(pos - oldPos) >= 0.08) {
                                        withContext(Dispatchers.Main) { state.position = pos }
                                    }
                                }
                            }
                        }

                        LibMpv.MPV_EVENT_SHUTDOWN -> break
                    }
                }

                // React to UI-driven pause toggle
                val wantPause = state.pauseRequested
                if (wantPause != lastSentPause) {
                    if (wantPause) pause() else resume()
                    withContext(Dispatchers.Main) { state.isPaused = wantPause } // Instant UI snap
                    lastSentPause = wantPause
                }

                // Handle seek
                state.seekTarget?.let { target ->
                    withContext(Dispatchers.Main) {
                        state.lastUserSeekAtMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    }
                    seekTo(target)
                    withContext(Dispatchers.Main) { state.seekTarget = null }
                }

                // Handle runtime sub switch (single track, e.g. user picks from UI)
                state.subFileUrl?.let { sub ->
                    if (state.isPlaying) {
                        println("[MpvPlayer] Runtime sub change -> $sub")
                        if (sub == "NONE") {
                            subAddJob?.cancel()
                            mpv.mpv_set_option_string(handle, "sid", "no")
                        } else {
                            // setSubFile already cancels the previous job internally
                            setSubFile(sub)
                        }
                        withContext(Dispatchers.Main) { state.subFileUrl = null }
                    } else {
                        pendingSub = sub
                        withContext(Dispatchers.Main) { state.subFileUrl = null }
                    }
                }

                if (state.cycleAudio) {
                    lib.mpv_command(handle, arrayOf("cycle", "audio", null))
                    withContext(Dispatchers.Main) { state.cycleAudio = false }
                    lastSentAudioTrack = null
                    val activeAid = mpv.mpv_get_property_string(handle, "aid")?.let { ptr ->
                        val str = ptr.getString(0)
                        mpv.mpv_free(ptr)
                        str.toIntOrNull()
                    }
                    if (activeAid != null) {
                        withContext(Dispatchers.Main) { state.selectedAudioTrack = activeAid }
                    }
                }

                state.selectedAudioTrack?.let { aid ->
                    if (aid != lastSentAudioTrack) {
                        mpv.mpv_set_property_string(handle, "aid", aid.toString())
                        println("[MpvPlayer] switched audio track to aid=$aid")
                        lastSentAudioTrack = aid
                    }
                }

                state.selectedSubtitleTrack?.let { sid ->
                    if (sid != lastSentSubTrack) {
                        mpv.mpv_set_property_string(handle, "sid", sid.toString())
                        lastSentSubTrack = sid
                    }
                }

                if (state.volume != lastSentVolume) {
                    mpv.mpv_set_property_string(handle, "volume", state.volume.toInt().toString())
                    lastSentVolume = state.volume
                }

                if (state.isMuted != lastSentMute) {
                    // Runtime mute must use property API (option_string is pre-init only).
                    mpv.mpv_set_property_string(handle, "mute", if (state.isMuted) "yes" else "no")
                    lastSentMute = state.isMuted
                }

                if (state.aspectRatio != lastSentAspectRatio) {
                    when (state.aspectRatio) {
                        "Fit" -> {
                            mpv.mpv_set_option_string(handle, "video-aspect-override", "-1")
                            mpv.mpv_set_option_string(handle, "panscan", "0")
                            mpv.mpv_set_option_string(handle, "keepaspect", "yes")
                        }

                        "Stretch" -> {
                            mpv.mpv_set_option_string(handle, "video-aspect-override", "-1")
                            mpv.mpv_set_option_string(handle, "panscan", "0")
                            mpv.mpv_set_option_string(handle, "keepaspect", "no")
                        }

                        "Zoom" -> {
                            mpv.mpv_set_option_string(handle, "video-aspect-override", "-1")
                            mpv.mpv_set_option_string(handle, "panscan", "1.0")
                            mpv.mpv_set_option_string(handle, "keepaspect", "yes")
                        }
                    }
                    lastSentAspectRatio = state.aspectRatio
                }

                if (state.playbackSpeed != lastSentSpeed) {
                    mpv.mpv_set_property_string(handle, "speed", state.playbackSpeed.toString())
                    lastSentSpeed = state.playbackSpeed
                }

                if (state.subtitleSize != lastSentSubtitleSize) {
                    mpv.mpv_set_property_string(handle, "sub-scale", (state.subtitleSize / 100.0).toString())
                    lastSentSubtitleSize = state.subtitleSize
                }

                // Color/visual enhancements (always use full enhancement state — never overwrite
                // with gesture brightness, which fights grayscale / visual sliders).
                if (state.enhancements != lastSentEnhancements) {
                    applyEnhancements(mpv, handle, state.enhancements)
                    lastSentEnhancements = state.enhancements
                    // Keep gesture brightness channel aligned with active enhancement brightness
                    lastSentBrightness = state.enhancements.brightness.toDouble()
                }

                if (state.utilities != lastSentUtilities) {
                    applyUtilities(mpv, handle, state.utilities)
                    lastSentUtilities = state.utilities
                }

                // External subs from WatchScreen — stash until FILE_LOADED, or attach if already loaded.
                // (Previously we could clear allSubUrls before FILE_LOADED and lose next-episode tracks.)
                state.allSubUrls?.let { subs ->
                    if (subs.isEmpty()) {
                        withContext(Dispatchers.Main) { state.allSubUrls = null }
                        return@let
                    }
                    // Content-diff: the UI re-pushes the same list on selection changes
                    // (handled by the single-sub path) — skip identical re-loads so
                    // subtitles are not re-downloaded on every pick.
                    if (subs == lastAppliedSubUrls && fileLoaded) {
                        withContext(Dispatchers.Main) { state.allSubUrls = null }
                        return@let
                    }
                    if (fileLoaded) {
                        println("[MpvPlayer] Runtime (post-load): attaching ${subs.size} subtitle(s)")
                        applyExternalSubtitles(mpv, handle, subs)
                        withContext(Dispatchers.Main) { state.allSubUrls = null }
                    } else {
                        println("[MpvPlayer] Stashing ${subs.size} subtitle(s) until FILE_LOADED")
                        pendingAllSubs = subs
                        withContext(Dispatchers.Main) { state.allSubUrls = null }
                    }
                }
            }
        }
    }

    fun destroy() {
        if (!destroyRequested.compareAndSet(false, true)) return
        subAddJob?.cancel()
        subAddJob = null
        scope.cancel()
        cleanupScope.launch {
            val handle = synchronized(initializationLock) {
                synchronized(renderLock) {
                    val rc = renderCtx
                    renderCtx = null
                    runCatching {
                        if (rc != null) lib?.mpv_render_context_free(rc.value)
                    }.onFailure { e -> println("[MpvPlayer] render_context_free: ${e.message}") }
                    renderBuffer?.close()
                    renderBuffer = null
                    hasRenderedFirstFrame = false
                }
                synchronized(commandLock) {
                    val previous = ctx
                    ctx = null
                    previous
                }
            }
            // Stop audio immediately even if a cancelled subtitle download is still unwinding.
            if (handle != null) runCatching { lib?.mpv_command(handle, arrayOf("stop", null)) }
            // Cancellation alone does not stop a JNI call already using the handle.
            playbackJob.join()
            if (handle != null) {
                synchronized(lifecycleLock) {
                    runCatching { lib?.mpv_terminate_destroy(handle) }
                        .onFailure { e -> println("[MpvPlayer] terminate_destroy: ${e.message}") }
                }
            }
            activeTempFile?.delete()
            activeTempFile = null
            deleteOrphanTempFiles()
        }
    }

    companion object {
        /** Shared lock for all libmpv handle create/destroy (not re-entrant per instance). */
        private val lifecycleLock = Any()
        private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    fun captureScreenshot(fileName: String): String = synchronized(commandLock) {
        check(!destroyRequested.get()) { "Player is closing" }
        val handle = ctx ?: error("Player is not ready")
        val mpv = lib ?: error("libmpv is unavailable")
        val outputDir = java.io.File(
            System.getProperty("user.home"),
            "Downloads/Mizuki/Screenshots",
        ).apply { mkdirs() }
        val output = java.io.File(outputDir, fileName)
        val result = mpv.mpv_command(
            handle,
            arrayOf("screenshot-to-file", output.absolutePath, "subtitles", null),
        )
        if (result < 0 || !output.exists()) error("Screenshot capture failed ($result)")
        "Saved to ${output.absolutePath}"
    }

    /** Tracks consecutive empty/black SW frames so we can force software decode once. */
    @Volatile
    private var blackFrameStreak = 0

    @Volatile
    private var forcedSoftwareDecode = false

    /** True after FILE_LOADED for the current media; used to decide when external subs can attach. */
    @Volatile
    private var fileLoaded = false

    private fun applyExternalSubtitles(
        mpv: LibMpv,
        handle: Pointer,
        subs: List<Triple<String, String, Boolean>>,
    ) {
        if (subs.isEmpty()) return
        println("[MpvPlayer] applyExternalSubtitles: ${subs.size} track(s) headers=${config.headers?.keys}")
        subAddJob?.cancel()
        activeTempFile?.delete()
        activeTempFile = null
        // Drop previously attached EXTERNAL subs so next-episode tracks don't stack/fail.
        // NOTE: bare `sub-remove` removes only the CURRENT track — remove by id instead,
        // otherwise every re-apply stacks another copy of every track. Embedded
        // container subs (offline MKV softsubs) are never touched.
        runCatching {
            withActiveHandle { activeMpv, activeHandle ->
                if (activeHandle != handle) return@withActiveHandle
                fun prop(name: String): String? {
                    val p = activeMpv.mpv_get_property_string(handle, name) ?: return null
                    val v = p.getString(0)
                    activeMpv.mpv_free(p)
                    return v
                }
                val count = prop("track-list/count")?.trim()?.toIntOrNull() ?: 0
                for (i in count - 1 downTo 0) {
                    if (prop("track-list/$i/type") != "sub") continue
                    if (prop("track-list/$i/external") != "yes") continue
                    val id = prop("track-list/$i/id")?.toIntOrNull() ?: continue
                    activeMpv.mpv_command(handle, arrayOf("sub-remove", id.toString(), null))
                }
            }
        }
        // Previous batch's non-default temp files are unattached now — safe to delete.
        deleteOrphanTempFiles()
        subAddJob = scope.launch(Dispatchers.IO) {
            var selectedAny = false
            val appliedLabels = mutableListOf<String>()
            subs.forEach { (url, name, isDefault) ->
                if (ctx != handle) return@forEach
                val newFile = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitleFile(
                    url,
                    config.headers,
                )
                if (ctx != handle) {
                    newFile?.delete()
                    return@forEach
                }
                if (newFile != null) {
                    val flag = if (isDefault) "select" else "auto"
                    val safeTitle = name.trim().ifBlank { "Subtitle" }
                    val lang = com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.guessLangCode(safeTitle)
                    val r = if (ctx == handle) {
                        // sub-add <url> [<flags> [<title> [<lang>]]]
                        lib?.mpv_command(
                            handle,
                            arrayOf("sub-add", newFile.absolutePath, flag, safeTitle, lang),
                        )
                    } else null
                    println("[MpvPlayer] sub-add [$flag] title=$safeTitle → $r ${newFile.absolutePath}")
                    appliedLabels.add(safeTitle)
                    if (isDefault || !selectedAny) {
                        selectedAny = true
                        val old = activeTempFile
                        activeTempFile = newFile
                        old?.delete()
                    } else {
                        // mpv holds the path while attached — delete when unattached
                        // (next apply or destroy).
                        orphanTempFiles.add(newFile)
                    }
                } else {
                    println("[MpvPlayer] prepareSubtitle failed for ${url.take(80)} ($name)")
                }
            }
            if (selectedAny) {
                lastAppliedSubUrls = subs
            }
            if (selectedAny && ctx == handle) {
                mpv.mpv_set_property_string(handle, "sub-visibility", "yes")
                // Keep the explicit selection: sid=auto re-picks by language and can
                // deselect the track we just chose (external sub overridden by a
                // server track). Re-assert the sid the "select" flag set.
                val sidPtr = mpv.mpv_get_property_string(handle, "sid")
                val currentSid = sidPtr?.getString(0)
                if (sidPtr != null) mpv.mpv_free(sidPtr)
                if (!currentSid.isNullOrBlank() && currentSid != "auto" && currentSid != "no") {
                    mpv.mpv_set_property_string(handle, "sid", currentSid)
                }
                // Re-read track list with human labels (title from sub-add).
                try {
                    ensureDesktopTracksAndAid(mpv, handle)
                    // Overlay preferred labels if any garbage titles remain.
                    val fixed = state.subtitleTracks.mapIndexed { index, (id, label) ->
                        val preferred = appliedLabels.getOrNull(index)
                        if (preferred != null &&
                            com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.isGarbageTitle(label)
                        ) {
                            id to preferred
                        } else {
                            id to label
                        }
                    }
                    withContext(Dispatchers.Main) {
                        state.subtitleTracks = fixed
                        if (state.selectedSubtitleTrack == null && fixed.isNotEmpty()) {
                            state.selectedSubtitleTrack = fixed.first().first
                        }
                    }
                } catch (e: Exception) {
                    println("[MpvPlayer] post sub-add track refresh: ${e.message}")
                }
            }
        }
    }

    private var renderBuffer: MpvSoftwareRenderBuffer? = null
    private var hasRenderedFirstFrame = false

    fun renderFrame(width: Int, height: Int, consume: (ByteArray) -> Unit): Boolean = synchronized(renderLock) {
        if (destroyRequested.get()) return@synchronized false
        val rc = renderCtx?.value ?: return@synchronized false
        val mpv = lib ?: return@synchronized false
        val handle = ctx
        if (width <= 0 || height <= 0) return@synchronized false

        if (renderBuffer?.width != width || renderBuffer?.height != height) {
            renderBuffer?.close()
            renderBuffer = null
            hasRenderedFirstFrame = false
            renderBuffer = MpvSoftwareRenderBuffer(width, height)
        }
        val buffer = renderBuffer ?: return@synchronized false
        val flags = mpv.mpv_render_context_update(rc)
        if ((flags and 1L) == 0L && hasRenderedFirstFrame && !isSeeking) return@synchronized false

        val result = mpv.mpv_render_context_render(rc, buffer.params[0])
        if (result < 0) {
            println("[MpvPlayer] render failed: $result")
            return@synchronized false
        }
        hasRenderedFirstFrame = true
        val bytes = buffer.readPixels()

        if (handle != null && !forcedSoftwareDecode && state.isPlaying && !state.isPaused) {
            if (isMostlyBlackFrame(bytes)) {
                blackFrameStreak++
                if (blackFrameStreak >= 45) {
                    forcedSoftwareDecode = true
                    blackFrameStreak = 0
                    val resumeAt = state.position.coerceAtLeast(0.0)
                    val url = currentUrl
                    if (url != null) {
                        // Ordinary mpv commands must not block the render thread or hold its lock.
                        scope.launch {
                            synchronized(commandLock) {
                                if (!destroyRequested.get() && ctx == handle) {
                                    println("[MpvPlayer] black frames with audio — forcing hwdec=no and reloading")
                                    mpv.mpv_set_property_string(handle, "hwdec", "no")
                                    mpv.mpv_set_property_string(handle, "start", resumeAt.toString())
                                    mpv.mpv_command(handle, arrayOf("loadfile", url, "replace", null))
                                }
                            }
                        }
                    }
                }
            } else {
                blackFrameStreak = 0
            }
        }

        // The consumer copies the borrowed pixels before the next render or teardown can reuse them.
        consume(bytes)
        true
    }

    /**
     * Cheap sample: check a sparse grid of pixels for non-near-black BGRA values.
     * Avoids scanning every pixel every frame.
     */
    private fun isMostlyBlackFrame(bgra: ByteArray): Boolean {
        if (bgra.size < 16) return true
        val step = (bgra.size / 4 / 64).coerceAtLeast(1) * 4 // ~64 samples
        var nonBlack = 0
        var i = 0
        while (i + 3 < bgra.size) {
            val b = bgra[i].toInt() and 0xFF
            val g = bgra[i + 1].toInt() and 0xFF
            val r = bgra[i + 2].toInt() and 0xFF
            // Ignore alpha; treat near-black as black (compression noise).
            if (b > 12 || g > 12 || r > 12) {
                nonBlack++
                if (nonBlack >= 3) return false
            }
            i += step
        }
        return true
    }
}
