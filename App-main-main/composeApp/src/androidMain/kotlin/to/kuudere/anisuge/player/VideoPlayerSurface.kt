package com.r3ap3redit.anisurgex.player

import android.graphics.PixelFormat
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.r3ap3redit.anisurgex.data.services.DebugCaptureManager
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import dev.jdtech.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import android.util.Log
import java.io.File
import kotlin.coroutines.resume

private const val SUB_TAG = "AnisugeSubs"

private fun ensureAndroidShaderFiles(context: android.content.Context, preset: ShaderPreset): List<String> {
    if (preset.files.isEmpty()) return emptyList()
    val shaderDir = File(context.filesDir, "mpv/Shaders").apply { mkdirs() }
    return preset.files.mapNotNull { name ->
        runCatching {
            val output = File(shaderDir, name)
            if (!output.exists() || output.length() == 0L) {
                context.assets.open("shaders/$name").use { input ->
                    output.outputStream().use(input::copyTo)
                }
            }
            output.absolutePath
        }.onFailure {
            Log.e("AnisugeShaders", "Failed to install $name", it)
        }.getOrNull()
    }
}

private fun applyAndroidEnhancements(context: android.content.Context, settings: PlayerEnhancementSettings) {
    val safe = settings.sanitized()
    val props = safe.mpvProperties()
    println("[AnisugePlayer] applyEnhancements: mode=${safe.interpolationMode} quality=${safe.interpolationQuality} props=$props")
    Log.w(
        "AnisugePlayer",
        "applyEnhancements: mode=${safe.interpolationMode} quality=${safe.interpolationQuality} props=$props"
    )
    props.forEach { (property, value) ->
        runCatching { MPVLib.setPropertyString(property, value) }
            .onFailure { Log.w("AnisugeShaders", "mpv rejected $property=$value", it) }
    }
    val preset = ShaderPreset.fromId(safe.shaderPreset)
    val paths = ensureAndroidShaderFiles(context, preset)
    runCatching { MPVLib.setPropertyString("glsl-shaders", paths.joinToString(":")) }
        .onFailure { Log.e("AnisugeShaders", "Failed to apply ${preset.label}", it) }
}

private fun applyAndroidUtilities(settings: PlayerUtilitySettings) {
    settings.sanitized().mpvProperties(defaultBufferMb = 64).forEach { (property, value) ->
        runCatching { MPVLib.setPropertyString(property, value) }
            .onFailure { Log.w("AnisugePlayer", "mpv rejected $property=$value", it) }
    }
}

/**
 * Force runtime mute/volume on the **shared** MPVLib core.
 *
 * Never rely on [MPVLib.setOptionString] after [MPVLib.init] — options are pre-init only.
 * Use command + boolean/string properties so splash/background cannot leave content silent.
 */
private fun applyMpvAudioOutput(state: VideoPlayerState) {
    val wantMute = state.isMuted || state.config.muted
    val vol = state.volume.coerceIn(0.0, 130.0).let { v ->
        // Content players must never sit at 0 after a volume=0 splash on the same core.
        if (!wantMute && v < 1.0) 100.0 else v
    }
    if (!wantMute && state.volume < 1.0) {
        // Keep Compose UI in sync so chrome doesn't show "muted" volume.
        state.volume = vol
    }
    // Command path is the most reliable on jdtech libmpv after init.
    runCatching { MPVLib.command(arrayOf("set", "mute", if (wantMute) "yes" else "no")) }
    runCatching { MPVLib.command(arrayOf("set", "volume", vol.toInt().toString())) }
    runCatching { MPVLib.setPropertyBoolean("mute", wantMute) }
    runCatching { MPVLib.setPropertyString("mute", if (wantMute) "yes" else "no") }
    runCatching { MPVLib.setPropertyDouble("volume", vol) }
    runCatching { MPVLib.setPropertyString("volume", vol.toInt().toString()) }
    // If still muted after unmute request, hammer again (shared-core sticky mute).
    if (!wantMute) {
        val stillMuted = runCatching { MPVLib.getPropertyBoolean("mute") }.getOrNull() == true ||
            runCatching { MPVLib.getPropertyString("mute") }.getOrNull()
                .equals("yes", ignoreCase = true)
        if (stillMuted) {
            runCatching { MPVLib.command(arrayOf("set", "mute", "no")) }
            runCatching { MPVLib.setPropertyBoolean("mute", false) }
            Log.w("AnisugePlayer", "sticky mute cleared on retry")
        }
        Log.i(
            "AnisugePlayer",
            "audioOut mute=${runCatching { MPVLib.getPropertyBoolean("mute") }.getOrNull()}/" +
                "${runCatching { MPVLib.getPropertyString("mute") }.getOrNull()} " +
                "vol=${runCatching { MPVLib.getPropertyDouble("volume") }.getOrNull()} " +
                "aid=${runCatching { MPVLib.getPropertyString("aid") }.getOrNull()} " +
                "ao=${runCatching { MPVLib.getPropertyString("current-ao") }.getOrNull()} " +
                "codec=${runCatching { MPVLib.getPropertyString("audio-codec") }.getOrNull()}",
        )
    }
}

/** Reset shared core so the next watch session cannot inherit silent splash state. */
private fun resetSharedMpvAudioForContent() {
    runCatching { MPVLib.command(arrayOf("set", "mute", "no")) }
    runCatching { MPVLib.setPropertyBoolean("mute", false) }
    runCatching { MPVLib.setPropertyString("mute", "no") }
    runCatching { MPVLib.command(arrayOf("set", "volume", "100")) }
    runCatching { MPVLib.setPropertyDouble("volume", 100.0) }
    runCatching { MPVLib.command(arrayOf("set", "aid", "auto")) }
}

/**
 * Options only stick before [MPVLib.init]. After init (shared splash/watch core) we must use
 * properties/commands — same class of bug as sticky mute. Prefer property + `set` command.
 */
private fun applyMpvRuntimeString(name: String, value: String) {
    runCatching { MPVLib.setOptionString(name, value) }
    runCatching { MPVLib.setPropertyString(name, value) }
    runCatching { MPVLib.command(arrayOf("set", name, value)) }
}

/** Apply decode mode that survives the shared MPVLib lifecycle across screens. */
private fun applyMpvHwdec(mode: String) {
    val m = mode.ifBlank { "auto" }
    applyMpvRuntimeString("hwdec", m)
    // Copy-back is more reliable on flaky TV MediaCodec paths than pure surface zero-copy.
    if (m == "auto" || m == "yes") {
        // Prefer auto; if the device later fails open we fall back to software via recovery.
    }
    Log.i(
        "AnisugePlayer",
        "hwdec set=$m current=${runCatching { MPVLib.getPropertyString("hwdec") }.getOrNull()} " +
            "active=${runCatching { MPVLib.getPropertyString("hwdec-current") }.getOrNull()}",
    )
}

/** Ensure a video track is selected (HLS can open aid-only if vid stays "no"). */
private fun ensureMpvVideoTrackSelected(): Int? {
    return try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        var firstVid: Int? = null
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: continue
            if (type != "video") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id")
                ?: MPVLib.getPropertyString("track-list/$i/id")?.toIntOrNull()
                ?: continue
            firstVid = firstVid ?: id
        }
        val vidNow = MPVLib.getPropertyString("vid")
        val needForce = vidNow.isNullOrBlank() ||
            vidNow.equals("no", ignoreCase = true) ||
            vidNow.equals("false", ignoreCase = true)
        if (needForce) {
            val pick = firstVid?.toString() ?: "auto"
            applyMpvRuntimeString("vid", pick)
            Log.w("AnisugePlayer", "ensureVideo: vid was $vidNow → $pick (tracks video=${firstVid != null})")
        }
        firstVid
    } catch (e: Exception) {
        Log.w("AnisugePlayer", "ensureVideo failed: ${e.message}")
        null
    }
}

/**
 * Reload the current file after fixing decode/output. Used when audio advances over a blank
 * picture (classic MediaCodec + Surface / sticky hwdec on Android TV).
 */
private fun reloadMpvForVideoRecovery(url: String, resumeAt: Double, forceSoftware: Boolean) {
    if (forceSoftware) {
        applyMpvHwdec("no")
    }
    // Drop heavy GPU paths that black-out weak TV GLES stacks.
    runCatching { MPVLib.setPropertyString("glsl-shaders", "") }
    applyMpvRuntimeString("vf", "format=yuv420p")
    applyMpvRuntimeString("vid", "auto")
    applyMpvRuntimeString("vo", "gpu")
    applyMpvRuntimeString("start", resumeAt.coerceAtLeast(0.0).toString())
    MPVLib.command(arrayOf("stop"))
    MPVLib.command(arrayOf("loadfile", url))
    Log.w(
        "AnisugePlayer",
        "video recovery reload forceSw=$forceSoftware resume=$resumeAt " +
            "hwdec=${runCatching { MPVLib.getPropertyString("hwdec") }.getOrNull()}",
    )
}

/**
 * Some HLS masters expose audio as a separate rendition; mpv can open with aid=no / no track.
 * Prefer the user's selected track, else the first available audio track.
 * Returns the aid that was selected (or null if none).
 */
private fun ensureMpvAudioTrackSelected(state: VideoPlayerState): Int? {
    return try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        val aTracks = mutableListOf<Pair<Int, String>>()
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: continue
            if (type != "audio") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id")
                ?: MPVLib.getPropertyString("track-list/$i/id")?.toIntOrNull()
                ?: continue
            val lang = MPVLib.getPropertyString("track-list/$i/lang") ?: "Audio $id"
            val title = MPVLib.getPropertyString("track-list/$i/title")
            val label = if (title != null) "$lang - $title" else lang
            aTracks.add(id to label)
        }
        state.audioTracks = aTracks
        if (aTracks.isEmpty()) {
            Log.w("AnisugePlayer", "ensureAudio: no audio tracks yet (track-list/count=$count)")
            return null
        }
        if (state.config.muted) return aTracks.firstOrNull()?.first

        val preferred = state.selectedAudioTrack?.takeIf { id -> aTracks.any { it.first == id } }
            ?: aTracks.first().first
        val aidNow = MPVLib.getPropertyString("aid")
        
        // Only force aid when explicitly disabled ("no"/"false") or when user picked a different track.
        // Do NOT trigger on temporary blank audio-codec during buffering — that resets the decoder mid-buffer!
        val needForce = aidNow.isNullOrBlank() ||
            aidNow.equals("no", ignoreCase = true) ||
            aidNow.equals("false", ignoreCase = true) ||
            (state.selectedAudioTrack != null &&
                aidNow.toIntOrNull() != null &&
                aidNow.toIntOrNull() != preferred)
        if (state.selectedAudioTrack == null) {
            state.selectedAudioTrack = preferred
        }
        if (needForce) {
            runCatching { MPVLib.setPropertyString("aid", preferred.toString()) }
            runCatching { MPVLib.setPropertyInt("aid", preferred) }
            runCatching { MPVLib.command(arrayOf("set", "aid", preferred.toString())) }
            Log.i("AnisurgePlayer", "ensureAudio: aid=$preferred (was $aidNow) tracks=$aTracks")
        }
        preferred
    } catch (e: Exception) {
        Log.w("AnisugePlayer", "ensureAudio failed: ${e.message}")
        null
    }
}

private suspend fun captureAndroidScreenshot(
    context: android.content.Context,
    surfaceView: SurfaceView,
    fileName: String,
): String {
    val tempFile = File(context.cacheDir, fileName)
    val width = surfaceView.width.takeIf { it > 0 } ?: error("Video surface is not ready")
    val height = surfaceView.height.takeIf { it > 0 } ?: error("Video surface is not ready")
    val bitmap = android.graphics.Bitmap.createBitmap(
        width,
        height,
        android.graphics.Bitmap.Config.ARGB_8888,
    )
    kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        android.view.PixelCopy.request(
            surfaceView,
            bitmap,
            { result ->
                if (result == android.view.PixelCopy.SUCCESS) {
                    continuation.resume(Unit)
                } else {
                    bitmap.recycle()
                    continuation.resumeWith(
                        Result.failure(IllegalStateException("PixelCopy failed ($result)")),
                    )
                }
            },
            Handler(Looper.getMainLooper()),
        )
    }
    tempFile.outputStream().use { output ->
        if (!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
            bitmap.recycle()
            error("PNG encoding failed")
        }
    }
    bitmap.recycle()

    val resolver = context.contentResolver
    val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
        put(
            android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
            "${android.os.Environment.DIRECTORY_DOWNLOADS}/Mizuki/Screenshots",
        )
        put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri = resolver.insert(
        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
        values,
    ) ?: error("Could not create screenshot")
    try {
        resolver.openOutputStream(uri)?.use { output ->
            tempFile.inputStream().use { it.copyTo(output) }
        } ?: error("Could not write screenshot")
        values.clear()
        values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    } finally {
        tempFile.delete()
    }
    return "Saved to Downloads/Mizuki/Screenshots/$fileName"
}

@Composable
@UnstableApi
actual fun VideoPlayerSurface(
    state: VideoPlayerState,
    modifier: Modifier,
    onFinished: (() -> Unit)?
) {
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    val coroutineScope = rememberCoroutineScope()

    val resolvedUrl = remember(state.config.url) {
        val url = state.config.url
        when {
            url.startsWith("http://") || url.startsWith("https://") ||
                    url.startsWith("file://") || url.startsWith("content://") ||
                    url.startsWith("/") -> url

            else -> {
                // Copy composeResources to temp file.
                // Cache key must include asset size so APK updates (e.g. new splash.mp4)
                // are not stuck on a stale same-path cache entry.
                try {
                    val ext = url.substringAfterLast('.', "mp4")
                    val pathHash = url.hashCode()
                    val openFd = try {
                        context.assets.openFd(url)
                    } catch (_: Exception) {
                        null
                    }
                    if (openFd != null) {
                        openFd.use { fd ->
                            val tmp = File(context.cacheDir, "cmp_res_${pathHash}_${fd.length}.$ext")
                            if (!tmp.exists() || tmp.length() != fd.length) {
                                fd.createInputStream().use { input ->
                                    tmp.outputStream().use { output -> input.copyTo(output) }
                                }
                            }
                            tmp.absolutePath
                        }
                    } else {
                        context.assets.open(url).use { input ->
                            val bytes = input.readBytes()
                            val tmp = File(context.cacheDir, "cmp_res_${pathHash}_${bytes.size}.$ext")
                            if (!tmp.exists() || tmp.length() != bytes.size.toLong()) {
                                tmp.writeBytes(bytes)
                            }
                            tmp.absolutePath
                        }
                    }
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    if (resolvedUrl == null) {
        LaunchedEffect(Unit) { currentOnFinished?.invoke() }
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val isSeeking = remember { mutableStateOf(false) }
    val wrappedView = remember(resolvedUrl) {
        // Wrap in a ViewGroup that refuses focus traversal so AndroidView removal
        // does not trigger rootViewRequestFocus into a Compose subtree with a pending
        // composition ("pending composition has not been applied").
        val inner = SurfaceView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
            // RGBA surface is required on some TV SoCs; default format can leave frames undrawn.
            holder.setFormat(PixelFormat.RGBA_8888)
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    // Cancel any pending delayed detach (from surfaceDestroyed or onDispose)
                    // so it does not detach the surface we are about to attach.
                    pendingDetachRunnable?.let {
                        Handler(Looper.getMainLooper()).removeCallbacks(it)
                    }
                    pendingDetachRunnable = null

                    MPVLib.attachSurface(holder.surface)
                    applyMpvRuntimeString("force-window", "yes")
                    // Restore Video Output immediately — must be synchronous so mpv
                    // has the surface pointer before any internal reconfig fires.
                    // Previously this was inside a Dispatchers.IO coroutine, which
                    // created a race on orientation handoff (the surface was attached
                    // but vo=gpu hadn't been applied yet, causing "Missing surface pointer").
                    MPVLib.setPropertyString("vo", "gpu")
                    // Apply hwdec at attach time (runtime property) so Anikoto's software
                    // decode actually wins after splash already inited the shared core.
                    applyMpvHwdec(state.config.hwdec)
                    applyMpvRuntimeString("vf", "format=yuv420p")
                    applyMpvRuntimeString("vid", "auto")

                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            // Check if the file is already loaded to avoid unnecessary reloads
                            val currentPath = try {
                                MPVLib.getPropertyString("path")
                            } catch (e: Exception) {
                                null
                            }

                            val sameLoadedOrOpeningUrl = currentPath == resolvedUrl || lastMpvPlaybackUrl == resolvedUrl

                            if (!sameLoadedOrOpeningUrl) {
                                // New file — only use the API-provided start position.
                                // Never use state.position here: it belongs to the PREVIOUS
                                // file and would seek the new episode to the wrong timestamp.
                                val startPos = state.config.startPosition
                                if (startPos > 0.0) {
                                    applyMpvRuntimeString("start", startPos.toString())
                                } else {
                                    applyMpvRuntimeString("start", "0")
                                }
                                lastMpvPlaybackUrl = resolvedUrl
                                // Clear sticky mute from splash / prior item before open.
                                applyMpvAudioOutput(state)
                                applyMpvHwdec(state.config.hwdec)
                                MPVLib.command(arrayOf<String>("loadfile", resolvedUrl))
                                // FILE_LOADED will re-apply; also nudge immediately for reused instances.
                                applyMpvAudioOutput(state)
                            } else {
                                // Already loaded correct file, just force a redraw.
                                // The fullscreen/inline handoff creates a fresh Compose
                                // VideoPlayerState, but mpv does not emit FILE_LOADED again
                                // for an already-loaded URL. Hydrate the new state from mpv
                                // so controls do not sit on the loading spinner forever.
                                hydrateFromLoadedMpv(state, isSeeking.value)
                                applyMpvAudioOutput(state)
                                ensureMpvAudioTrackSelected(state)
                                ensureMpvVideoTrackSelected()
                                if (!state.isPaused) {
                                    MPVLib.setPropertyString("pause", "no")
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                    if (width > 0 && height > 0) {
                        MPVLib.setPropertyString("android-surface-size", "${width}x${height}")
                    }
                    // While paused, mpv caches the last rendered frame at the previous surface
                    // dimensions — a bare video-redraw shows it stretched/cropped after a size
                    // change (e.g. fullscreen → inline). Force a fresh render by issuing a
                    // no-op exact seek to the current position.
                    // Only do this when the size actually changed (surfaceChanged can fire
                    // multiple times for the same dimensions during a configuration change).
                    val sizeKey = "$width-$height"
                    if (lastSurfaceSizeKey == sizeKey) return
                    lastSurfaceSizeKey = sizeKey
                    coroutineScope.launch(Dispatchers.IO) {
                        if (state.isPaused) {
                            val pos = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull()
                            if (pos != null && pos > 0.0) {
                                MPVLib.command(arrayOf("seek", pos.toString(), "absolute+exact"))
                            }
                        }
                    }
                }

                override fun surfaceDestroyed(holder: SurfaceHolder) {
                    MPVLib.setPropertyString("vo", "null")
                    // Defer to avoid races. See the longer explanation in the DisposableEffect onDispose.
                    // Uses the same 50 ms delay + reattachment recovery model.
                    val r = Runnable { MPVLib.detachSurface() }
                    pendingDetachRunnable = r
                    Handler(Looper.getMainLooper()).postDelayed(r, 50L)
                }
            })

            setOnTouchListener { _, event ->
                val x = event.x.toInt().toString()
                val y = event.y.toInt().toString()
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> MPVLib.command(arrayOf("mouse", x, y, "0", "down"))
                    android.view.MotionEvent.ACTION_MOVE -> MPVLib.command(arrayOf("mouse", x, y))
                    android.view.MotionEvent.ACTION_UP -> MPVLib.command(arrayOf("mouse", x, y, "0", "up"))
                }
                true
            }
        }
        // Block focus so AndroidView dispose cannot crash Compose with
        // "pending composition has not been applied" (focus recovery on removeView).
        com.r3ap3redit.anisurgex.ui.wrapNonFocusableForCompose(context, inner)
    }
    val surfaceView = (wrappedView.getChildAt(0) as? SurfaceView)
        ?: error("SurfaceView missing under non-focusable host")

    LaunchedEffect(state.isPlaying, state.isPaused, state.isBuffering) {
        // Keep the screen awake only while playing or buffering and not paused.
        // This ensures the screen doesn't timeout during watching/loading but allows
        // it to timeout if the user pauses and walks away.
        surfaceView.keepScreenOn = (state.isPlaying || state.isBuffering) && !state.isPaused
    }

    val retriedWithSoftwareDecode = remember(resolvedUrl) { mutableStateOf(false) }

    DisposableEffect(resolvedUrl) {
        cancelPendingMpvStop()

        val configDir = context.filesDir.absolutePath
        val subfontFile = File(configDir, "subfont.ttf")
        if (!subfontFile.exists()) {
            try {
                val systemFont = File("/system/fonts/Roboto-Regular.ttf")
                if (systemFont.exists()) {
                    systemFont.copyTo(subfontFile)
                } else {
                    val fallbackFont = File("/system/fonts/DroidSans.ttf")
                    if (fallbackFont.exists()) fallbackFont.copyTo(subfontFile)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        synchronized(MPVLibLock) {
            if (!isMPVInitialized) {
                MPVLib.create(context)
                MPVLib.setOptionString("config", "yes")
                MPVLib.setOptionString("config-dir", configDir)
                isMPVInitialized = true
            }
        }

        // mpv core already initialized — vo is managed via setPropertyString in
        // surfaceCreated's onAttach, which ensures the GPU surface is valid.
        // Only set the default vo option before mpv_init (first-time setup).
        if (!isMPVInited) {
            MPVLib.setOptionString("vo", "gpu")
        }

        // Keep Android decoder setup close to Aniyomi/mpv-android defaults.
        // Forcing mediacodec-copy can produce audio-only black video on some
        // MediaTek/Helio devices; mpv's auto path plus a software retry is safer.
        // CRITICAL: after shared-core init, setOptionString("hwdec") is a no-op — always
        // apply via property/command so Anikoto's hwdec=no and TV recovery actually stick.
        MPVLib.setOptionString("profile", "fast")
        applyMpvHwdec(state.config.hwdec)
        applyMpvRuntimeString("vf", "format=yuv420p")
        applyMpvRuntimeString("vd-lavc-film-grain", "cpu")

        // Fallback to software if hardware fails (crucial for problematic devices)
        applyMpvRuntimeString("vd-lavc-software-fallback", "yes")

        val showOsc = if (state.config.showControls) "yes" else "no"
        MPVLib.setOptionString("osc", showOsc)
        MPVLib.setOptionString("osd-bar", showOsc)
        MPVLib.setOptionString("osd-level", if (state.config.showControls) "1" else "0")
        MPVLib.setOptionString("keep-open", "yes")
        MPVLib.setOptionString("hr-seek", "no")
        MPVLib.setOptionString("input-default-bindings", showOsc)
        MPVLib.setOptionString("input-vo-keyboard", showOsc)

        // Cache: start reasonably quick, keep more ahead for mewstream/PNG-TS proxy streams
        // (small readahead caused micro-stalls every few seconds on anikoto-m3).
        val proxiedHls = resolvedUrl.contains("127.0.0.1") || resolvedUrl.contains("/proxy/")
        MPVLib.setOptionString("cache", "yes")
        MPVLib.setOptionString("cache-secs", if (proxiedHls) "180" else "120")
        MPVLib.setOptionString("demuxer-readahead-secs", if (proxiedHls) "12" else "5")
        MPVLib.setOptionString("demuxer-max-bytes", if (proxiedHls) "96M" else "64M")
        MPVLib.setOptionString("demuxer-max-back-bytes", "48M")

        // Allow mpv to drop frames at the output level when the GPU/decoder cannot keep
        // up, preventing video freezing while audio continues. "vo" drops rendered frames
        // (decoder still decodes every frame) so A-V sync stays intact.
        MPVLib.setOptionString("framedrop", "vo")
        MPVLib.setOptionString("video-latency-hacks", "no")   // Don't sacrifice sync for latency
        // video-sync and interpolation are controlled at runtime via PlayerEnhancementSettings
        // Default to audio-sync; interpolation overrides to display-resample when enabled

        // Network optimizations for HTTP/HLS streaming
        MPVLib.setOptionString("network-timeout", "10")       // Fail fast → retry faster
        MPVLib.setOptionString("http-persistent", "yes")
        MPVLib.setOptionString("http-keepalive", "yes")
        MPVLib.setOptionString("hls-bitrate", "max")          // Skip quality probing
        MPVLib.setOptionString("stream-buffer-size", "256k")  // HLS chunks are small
        MPVLib.setOptionString("prefetch-playlist", "yes")
        MPVLib.setOptionString("ytdl", "no")

        // Fast-start: tell FFmpeg to stop over-analyzing the stream
        // Only apply to remote streams — demuxer-lavf-format is intentionally NOT set
        // (it would force HLS mode on subtitle files loaded via sub-add → breaks them)
        val isRemoteStream = resolvedUrl.startsWith("http://") || resolvedUrl.startsWith("https://")
        // .m3u8 sources seek by switching HLS segments (never a byte-range seek into the current
        // connection), so it's safe to disable Range-based partial-resume for them specifically.
        // Progressive/direct files (mp4 etc.) DO rely on Range for user seeking, so seekable=0
        // must not apply there or scrubbing breaks.
        val isHls = resolvedUrl.contains(".m3u8", ignoreCase = true)
        if (isRemoteStream) {
            // rw_timeout/timeout bound a *stalled* read (CDN keeps the TCP connection open but
            // stops sending bytes — no socket error, so mpv's own network-timeout never fires
            // since that only covers mpv's stream layer, not libavformat's HLS demuxer I/O).
            // Some disguised-CDN HLS backends (aniko-sc/anikoto-m3 segment hosts) do exactly this
            // instead of returning an error, which looked like "still playing" but frozen forever.
            // reconnect_* makes ffmpeg re-open the connection and retry after the timeout instead
            // of giving up permanently.
            // seekable=0 (HLS only) forces ffmpeg to treat reconnects as a full clean re-fetch from
            // byte 0 instead of resuming via an HTTP Range request at the already-read offset —
            // several of these disguised-CDN hosts don't honor Range correctly, and a bad partial
            // resume silently concatenates duplicate/misaligned bytes into the TS stream
            // (blocky/corrupted video while audio mostly keeps playing, since audio resyncs on its
            // own frame headers).
            val seekableOpt = if (isHls) "seekable=0," else ""
            MPVLib.setOptionString(
                "demuxer-lavf-o",
                "probesize=1048576,analyzeduration=1000000,tcp_nodelay=1,$seekableOpt" +
                        "reconnect=1,reconnect_streamed=1,reconnect_on_network_error=1," +
                        "reconnect_delay_max=1,rw_timeout=6000000,timeout=6000000"
            )
        }
        MPVLib.setOptionString("cache-pause", "no")           // Never stall on micro-gaps
        MPVLib.setOptionString("vd-lavc-fast", "yes")         // Skip unnecessary decode precision


        // Fix for Cloudflare/Anti-bot
        val headers = state.config.headers ?: emptyMap()
        val ua = headers["User-Agent"] ?: headers["user-agent"]
        ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        MPVLib.setOptionString("user-agent", ua)

        val referer = headers["Referer"] ?: headers["referer"]
        if (referer != null) {
            MPVLib.setOptionString("referrer", referer)
        }

        // Apply other headers
        val headerStrings = headers.filterKeys { k -> !listOf("user-agent", "referer").contains(k.lowercase()) }
            .map { "${it.key}: ${it.value}" }
            .joinToString(",")
        if (headerStrings.isNotEmpty()) {
            MPVLib.setOptionString("http-header-fields", headerStrings)
        }

        MPVLib.setOptionString("ytdl-raw-options", "extractor-args=generic:impersonate")

        // Use safe decoding threads (auto usually handles this best with hwdec)
        MPVLib.setOptionString("vd-lavc-threads", "0")

        // Pre-init options (only effective before first MPVLib.init).
        // Never init the shared core muted — sticky mute is hard to clear on some devices.
        // Splash uses volume=0 with muted=false instead.
        if (!isMPVInited) {
            MPVLib.setOptionString("mute", "no")
            MPVLib.setOptionString(
                "volume",
                state.volume.toInt().coerceIn(0, 130).coerceAtLeast(if (state.config.muted) 0 else 100).toString(),
            )
            MPVLib.setOptionString("aid", "auto")
            // Prefer Android AudioTrack AO (stable vs opensles on some TV images).
            MPVLib.setOptionString("ao", "audiotrack,opensles,")
        } else if (!state.config.muted && !state.isMuted) {
            // Content reusing the shared core — hard-reset audio before this file opens.
            resetSharedMpvAudioForContent()
            applyMpvAudioOutput(state)
        }
        if (state.config.loop) {
            MPVLib.setOptionString("loop-file", "yes")
        }
        if (state.config.speed != 1.0) {
            MPVLib.setOptionString("speed", state.config.speed.toString())
        }

        // Subtitle options
        // Use "no" for sub-auto when external subs are provided by the API (matching desktop behaviour).
        // "fuzzy" would cause mpv to also pick up embedded container subs which we don't want
        // when we are explicitly loading API-supplied subtitles via sub-add.
        MPVLib.setOptionString("sub-auto", "no")
        MPVLib.setOptionString("embeddedfonts", if (state.config.embeddedFonts) "yes" else "no")
        state.config.fontsDir?.let {
            MPVLib.setOptionString("sub-fonts-dir", it)
        }
        MPVLib.setOptionString("sub-ass", "yes")
        MPVLib.setOptionString("sub-ass-override", "scale")
        MPVLib.setOptionString("sub-scale", (state.config.subtitleSize / 100.0).toString())

        // Only init once
        synchronized(MPVLibLock) {
            if (!isMPVInited) {
                MPVLib.init()
                isMPVInited = true
            }
        }
        applyAndroidEnhancements(context, state.enhancements)
        applyAndroidUtilities(state.utilities)

        var isPausedForCache = false
        val mainHandler = Handler(Looper.getMainLooper())
        val observer = object : MPVLib.EventObserver {
            override fun eventProperty(property: String) {}
            override fun eventProperty(property: String, value: Long) {}
            override fun eventProperty(property: String, value: String) {}

            override fun eventProperty(property: String, value: Boolean) {
                val v = value
                mainHandler.post {
                    when (property) {
                        "paused-for-cache" -> {
                            isPausedForCache = v
                            state.isBuffering = isPausedForCache || isSeeking.value
                        }

                        "seeking" -> {
                            isSeeking.value = v
                            state.isBuffering = isPausedForCache || isSeeking.value
                        }

                        "pause" -> {
                            state.isPaused = v
                        }
                    }
                }
            }

            override fun eventProperty(property: String, value: Double) {
                val v = value
                mainHandler.post {
                    if (property == "time-pos") {
                        if (!isSeeking.value) {
                            state.position = v
                        }
                    } else if (property == "duration") {
                        state.duration = v
                        if (v > state.peakPlaybackDuration) {
                            state.peakPlaybackDuration = v
                        }
                    }
                }
            }

            override fun event(eventId: Int) {
                val eid = eventId
                mainHandler.post {
                    when (eid) {
                        MPVLib.MPV_EVENT_FILE_LOADED,
                        MPVLib.MPV_EVENT_PLAYBACK_RESTART,
                        MPVLib.MPV_EVENT_AUDIO_RECONFIG,
                        -> {
                            if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                state.hasLoadedMedia = true
                                state.isPlaying = true
                                state.error = null

                                try {
                                    val count = MPVLib.getPropertyInt("track-list/count") ?: 0
                                    val aTracks = mutableListOf<Pair<Int, String>>()
                                    val sTracks = mutableListOf<Pair<Int, String>>()
                                    for (i in 0 until count) {
                                        val type = MPVLib.getPropertyString("track-list/$i/type")
                                        val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
                                        val lang = MPVLib.getPropertyString("track-list/$i/lang")
                                            ?: (if (type == "audio") "Audio $id" else "Subtitle $id")
                                        val title = MPVLib.getPropertyString("track-list/$i/title")
                                        val label = if (title != null) "$lang - $title" else lang

                                        if (type == "audio") aTracks.add(id to label)
                                        else if (type == "sub") sTracks.add(id to label)
                                    }
                                    DebugCaptureManager.log(
                                        "VideoPlayer",
                                        "FILE_LOADED tracks=$count audio=${aTracks.size} sub=${sTracks.size}",
                                        "info",
                                    )
                                    state.audioTracks = aTracks
                                    val isOffline = state.config.url.startsWith("file://") ||
                                        state.config.url.startsWith("/")
                                    if (isOffline) {
                                        state.subtitleTracks = sTracks
                                        if (state.selectedSubtitleTrack == null && sTracks.isNotEmpty()) {
                                            state.selectedSubtitleTrack = sTracks.first().first
                                        }
                                    }
                                } catch (e: Exception) {
                                    println("[VideoPlayerSurface] Error extracting tracks: ${e.message}")
                                }
                            }

                            // Unmute + force audio on load / audio reconfig / restart.
                            coroutineScope.launch(Dispatchers.IO) {
                                if (!state.config.muted && !state.isMuted) {
                                    resetSharedMpvAudioForContent()
                                }
                                applyMpvAudioOutput(state)
                                ensureMpvAudioTrackSelected(state)
                                ensureMpvVideoTrackSelected()
                                // Re-assert intended decode mode after FILE_LOADED (shared core).
                                if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                    applyMpvHwdec(state.config.hwdec)
                                }
                                // Late track discovery only — 2 light retries, never cycle tracks.
                                if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                    repeat(2) { attempt ->
                                        delay(900L * (attempt + 1))
                                        if (!isActive) return@launch
                                        applyMpvAudioOutput(state)
                                        val aid = ensureMpvAudioTrackSelected(state)
                                        ensureMpvVideoTrackSelected()
                                        val muteFlag = runCatching { MPVLib.getPropertyBoolean("mute") }.getOrNull()
                                        val codec = runCatching { MPVLib.getPropertyString("audio-codec") }.getOrNull()
                                        DebugCaptureManager.log(
                                            "VideoPlayer",
                                            "audio retry#$attempt aid=$aid mute=$muteFlag codec=$codec",
                                            "info",
                                        )
                                        if (aid != null && muteFlag != true && !codec.isNullOrBlank()) {
                                            return@launch
                                        }
                                    }
                                }
                            }

                            if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                // Always re-apply softsubs after open. Early allSubUrls pushes often
                                // run before demux is ready (anikoto-m3 lostproject VTT + long buffer).
                                val pendingSubs = state.allSubUrls
                                val lastSubs = state.lastAppliedSubUrls
                                val subsToLoad = when {
                                    !pendingSubs.isNullOrEmpty() -> pendingSubs
                                    !lastSubs.isNullOrEmpty() -> lastSubs
                                    else -> null
                                }
                                if (!subsToLoad.isNullOrEmpty()) {
                                    state.lastAppliedSubUrls = subsToLoad
                                    val subHeaders = state.config.headers ?: emptyMap()
                                    coroutineScope.launch(Dispatchers.IO) {
                                        delay(200)
                                        if (!isActive) return@launch
                                        addExternalSubtitles(state, subsToLoad, subHeaders)
                                    }
                                }
                                state.allSubUrls = null

                                // Black picture + advancing audio is common on real TVs with
                                // Anikoto/mewstream (MediaCodec surface attach fails, or sticky
                                // hwdec=auto from splash ignores intended software decode).
                                if (!retriedWithSoftwareDecode.value) {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val probeDelayMs = if (isAndroidTvPlatform) 2200L else 3200L
                                        delay(probeDelayMs)
                                        if (!isActive || retriedWithSoftwareDecode.value) return@launch
                                        val currentPath = runCatching { MPVLib.getPropertyString("path") }.getOrNull()
                                        if (currentPath != resolvedUrl) return@launch
                                        ensureMpvVideoTrackSelected()
                                        val before = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull() ?: 0.0
                                        delay(if (isAndroidTvPlatform) 1000L else 1200L)
                                        if (!isActive || retriedWithSoftwareDecode.value) return@launch
                                        val after = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull() ?: before
                                        val videoHeight = runCatching { MPVLib.getPropertyInt("video-params/h") }.getOrNull() ?: 0
                                        val videoWidth = runCatching { MPVLib.getPropertyInt("video-params/w") }.getOrNull() ?: 0
                                        val videoAspect = runCatching { MPVLib.getPropertyDouble("video-params/aspect") }.getOrNull() ?: 0.0
                                        val voConfigured = runCatching { MPVLib.getPropertyString("vo-configured") }.getOrNull()
                                        val videoCodec = runCatching { MPVLib.getPropertyString("video-codec") }.getOrNull()
                                        val audioCodec = runCatching { MPVLib.getPropertyString("audio-codec") }.getOrNull()
                                        val vid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                                        val hwdecCurrent = runCatching { MPVLib.getPropertyString("hwdec-current") }.getOrNull()
                                        val playbackAdvanced = after > before + 0.4
                                        val hasAudio = !audioCodec.isNullOrBlank()
                                        val vidDisabled = vid.isNullOrBlank() ||
                                            vid.equals("no", ignoreCase = true) ||
                                            vid.equals("false", ignoreCase = true)
                                        val noVideoParams = videoHeight <= 0 && videoWidth <= 0 && videoAspect <= 0.0
                                        val noVideoCodec = videoCodec.isNullOrBlank()
                                        val voMissing = voConfigured != null &&
                                            !voConfigured.equals("yes", ignoreCase = true)
                                        // Audio keeps moving while video never attached — blank TV picture.
                                        val noVideoOutput = noVideoParams || noVideoCodec || vidDisabled ||
                                            (voMissing && videoHeight <= 0)
                                        val stillOnHwdec = !hwdecCurrent.isNullOrBlank() &&
                                            !hwdecCurrent.equals("no", ignoreCase = true) &&
                                            !hwdecCurrent.equals("false", ignoreCase = true)
                                        // Also recover when intended software decode but sticky hwdec stayed on.
                                        val stickyHwdecMismatch =
                                            state.config.hwdec.equals("no", ignoreCase = true) && stillOnHwdec
                                        if (playbackAdvanced && hasAudio &&
                                            (noVideoOutput || stickyHwdecMismatch)
                                        ) {
                                            retriedWithSoftwareDecode.value = true
                                            val resumeAt = after.coerceAtLeast(state.position).coerceAtLeast(0.0)
                                            println(
                                                "[VideoPlayerSurface] Blank video while audio advances " +
                                                    "(h=$videoHeight codec=$videoCodec vid=$vid vo=$voConfigured " +
                                                    "hwdec-cur=$hwdecCurrent sticky=$stickyHwdecMismatch) " +
                                                    "→ software recovery",
                                            )
                                            DebugCaptureManager.log(
                                                "VideoPlayer",
                                                "blank_video_recovery pos=$resumeAt hwdec=$hwdecCurrent vid=$vid",
                                                "warn",
                                            )
                                            reloadMpvForVideoRecovery(
                                                url = resolvedUrl,
                                                resumeAt = resumeAt,
                                                forceSoftware = true,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        MPVLib.MPV_EVENT_END_FILE -> {
                            state.isPlaying = false
                            val pos = runCatching { MPVLib.getPropertyDouble("time-pos") }
                                .getOrNull()?.coerceAtLeast(0.0) ?: state.position
                            val dur = runCatching { MPVLib.getPropertyDouble("duration") }
                                .getOrNull()?.coerceAtLeast(0.0) ?: state.duration
                            if (!state.hasLoadedMedia) {
                                state.error = "Stream failed to start — trying another server"
                                state.isBuffering = false
                                println("[VideoPlayerSurface] END_FILE before FILE_LOADED (pos=$pos dur=$dur)")
                                DebugCaptureManager.log("VideoPlayer", "END_FILE before FILE_LOADED pos=$pos dur=$dur", "error")
                                DebugCaptureManager.event("player_end_file_before_loaded", "pos=$pos dur=$dur")
                                return@post
                            }
                            state.position = pos
                            state.duration = dur
                            val stableDuration = maxOf(dur, state.peakPlaybackDuration)
                            // Natural EOF: position must be within 2.0s of the end, AND the user's peak
                            // playback position must have been within 90s of the end (guards against Anitaku
                            // HLS pre-buffering through EOF while playback is still mid-episode).
                            val naturalEnd = stableDuration >= 45.0 && pos >= 20.0 &&
                                pos >= stableDuration - 2.0 &&
                                state.peakPlaybackPosition >= stableDuration - 90.0
                            if (naturalEnd) {
                                state.error = null
                                if (!state.config.loop) currentOnFinished?.invoke()
                            } else if (state.isBuffering || isSeeking.value) {
                                println("[VideoPlayerSurface] END_FILE during buffer/seek ignored (pos=$pos dur=$dur)")
                            } else if (dur <= 0.0 && pos <= 0.5) {
                                state.error = "Stream failed to start — trying another server"
                                println("[VideoPlayerSurface] END_FILE failed start before metadata (pos=$pos dur=$dur)")
                                DebugCaptureManager.log("VideoPlayer", "END_FILE failed start before metadata pos=$pos dur=$dur", "error")
                                DebugCaptureManager.event("player_end_file_no_metadata", "pos=$pos dur=$dur")
                            } else if (dur >= 90.0 && pos < 1.0 && state.peakPlaybackPosition < 1.0) {
                                state.error = "Stream failed to start — try another server in Settings"
                                println("[VideoPlayerSurface] END_FILE failed start (pos=$pos dur=$dur)")
                                DebugCaptureManager.log("VideoPlayer", "END_FILE failed start pos=$pos dur=$dur", "warn")
                                DebugCaptureManager.event("player_end_file_failed_start", "pos=$pos dur=$dur")
                            } else {
                                state.error = null
                                println("[VideoPlayerSurface] END_FILE transient (pos=$pos dur=$dur)")
                            }
                        }
                    }
                }
            }
        }

        MPVLib.addObserver(observer)
        MPVLib.observeProperty("time-pos", MPVLib.MPV_FORMAT_DOUBLE)
        MPVLib.observeProperty("duration", MPVLib.MPV_FORMAT_DOUBLE)
        MPVLib.observeProperty("paused-for-cache", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("seeking", MPVLib.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("pause", MPVLib.MPV_FORMAT_FLAG)

        onDispose {
            MPVLib.removeObserver(observer)
            // Defer native surface teardown to the next frame (or soon after) the current
            // Compose apply pass. This prevents "pending composition has not been applied"
            // errors when Compose removes the AndroidView/SurfaceView during navigation,
            // fullscreen toggle or orientation change.
            //
            // The SurfaceView is wrapped in a ViewGroup that overrides
            // onRequestFocusInDescendants to return false, so that
            // ViewGroup.removeViewInLayout does not trigger rootViewRequestFocus
            // into a Compose subtree that may still have a pending composition.
            //
            // Remaining concern: Handler.post()/postDelayed has no hard timeout — if the
            // main looper task never executes (e.g. activity fully destroyed before it runs),
            // the native surface might stay attached a bit longer than ideal. However:
            // - surfaceCreated() on re-use will re-attach the surface and recover.
            // - scheduleMpvStopIfSurfaceNotReattached() already has its own 1500 ms delayed
            //   path that checks the current path and forces stop if still the same URL.
            // - The posted lambda does not hold a strong reference to the SurfaceView itself,
            //   only the URL string, so no view leak is introduced by the deferred task.
            // Using a short bounded delay gives the composition a chance to settle while
            // still guaranteeing the work will be attempted soon.
            var detachGuardRunnable: Runnable? = null
            detachGuardRunnable = Runnable {
                try {
                    // Compose tears down this SurfaceView during Android fullscreen/orientation
                    // handoff, then immediately attaches a new one for the same loaded URL.
                    // Stopping mpv here races that handoff and can leave fullscreen stuck on
                    // the loading UI. URL/episode/server changes are still handled by the
                    // next surfaceCreated() loadfile call when current path differs.
                    // Guard: if surfaceCreated has already reattached a new surface, skip
                    // the detach (it would tear down the active video output).
                    if (pendingDetachRunnable === detachGuardRunnable) {
                        MPVLib.detachSurface()
                    }
                    scheduleMpvStopIfSurfaceNotReattached(resolvedUrl)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            pendingDetachRunnable = detachGuardRunnable
            Handler(Looper.getMainLooper()).postDelayed(detachGuardRunnable!!, 50L)
            // We NO LONGER call MPVLib.destroy() here.
            // Destroying the MPVLib singleton while its native threads (e.g. decoder, event loop)
            // are active causes the app to natively crash with SIGABRT (pthread_mutex_lock on destroyed mutex).
        }
    }

    // ── MediaSession for earphone/headphone media button support ──
    val mediaSessionManager = remember(resolvedUrl) { MediaSessionManager(context) }
    DisposableEffect(resolvedUrl) {
        mediaSessionManager.start(
            state = state,
            onPlayPauseToggle = { shouldPause ->
                state.pauseRequested = shouldPause
            }
        )
        onDispose {
            mediaSessionManager.release()
        }
    }

    LaunchedEffect(state.pauseRequested, state.isRemoteCasting) {
        if (state.isRemoteCasting) {
            // Cast owns playback — keep local mpv paused so audio does not double-play.
            withContext(Dispatchers.IO) {
                runCatching { MPVLib.setPropertyBoolean("pause", true) }
                runCatching { MPVLib.command(arrayOf("set", "pause", "yes")) }
            }
            return@LaunchedEffect
        }
        state.isPaused = state.pauseRequested
        withContext(Dispatchers.IO) {
            runCatching { MPVLib.setPropertyBoolean("pause", state.pauseRequested) }
            runCatching { MPVLib.command(arrayOf("set", "pause", if (state.pauseRequested) "yes" else "no")) }
        }
        // Tell the MediaSession about the new state immediately, so Android knows
        // the player is paused and the earphone "play" button fires instantly next time.
        mediaSessionManager.notifyStateChanged()
    }

    LaunchedEffect(state.isMuted, state.volume, state.hasLoadedMedia) {
        withContext(Dispatchers.IO) {
            applyMpvAudioOutput(state)
            if (state.hasLoadedMedia && !state.isMuted && !state.config.muted) {
                ensureMpvAudioTrackSelected(state)
            }
        }
    }

    // One soft re-assert after open (sticky mute). Avoid per-second aid thrash — it lags A/V.
    LaunchedEffect(resolvedUrl, state.hasLoadedMedia) {
        if (!state.hasLoadedMedia || state.config.muted) return@LaunchedEffect
        delay(1200)
        if (!isActive) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            if (!state.isMuted && !state.config.muted) {
                applyMpvAudioOutput(state)
                ensureMpvAudioTrackSelected(state)
            }
        }
    }

    LaunchedEffect(state.aspectRatio) {
        withContext(Dispatchers.IO) {
            when (state.aspectRatio) {
                "Fit" -> {
                    MPVLib.setOptionString("video-aspect-override", "-1")
                    MPVLib.setOptionString("panscan", "0")
                    MPVLib.setOptionString("keepaspect", "yes")
                }

                "Stretch" -> {
                    MPVLib.setOptionString("video-aspect-override", "-1")
                    MPVLib.setOptionString("panscan", "0")
                    MPVLib.setOptionString("keepaspect", "no")
                }

                "Zoom" -> {
                    MPVLib.setOptionString("video-aspect-override", "-1")
                    MPVLib.setOptionString("panscan", "1.0")
                    MPVLib.setOptionString("keepaspect", "yes")
                }
            }
        }
    }

    LaunchedEffect(state.seekTarget) {
        val target = state.seekTarget ?: return@LaunchedEffect
        // While casting, WatchScreen forwards seeks to Cast; do not scrub local mpv.
        if (state.isRemoteCasting) return@LaunchedEffect
        state.lastUserSeekAtMs = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
        state.seekTarget = null
        isSeeking.value = true
        val safeTarget = target.coerceAtLeast(0.1)
        state.position = safeTarget

        withContext(Dispatchers.IO) {
            MPVLib.command(arrayOf("seek", safeTarget.toString(), "absolute"))
        }

        var lastPos = -1.0
        var waited = 0
        while (waited < 3000) {
            delay(100)
            waited += 100
            val pos = withContext(Dispatchers.IO) {
                try {
                    MPVLib.getPropertyDouble("time-pos")
                } catch (_: Exception) {
                    null
                }
            } ?: continue
            if (lastPos >= 0 && kotlin.math.abs(pos - lastPos) < 1.0) {
                state.position = pos
                break
            }
            lastPos = pos
        }
        isSeeking.value = false
    }

    // Poll buffered position for progress bar indicator (YouTube-style buffer display)
    LaunchedEffect(state.isPlaying) {
        while (state.isPlaying) {
            val cacheTime = withContext(Dispatchers.IO) {
                try {
                    MPVLib.getPropertyDouble("demuxer-cache-time")
                } catch (_: Exception) {
                    null
                }
            }
            // demuxer-cache-time is relative to current position (how much ahead is buffered)
            if (cacheTime != null && cacheTime > 0) {
                state.bufferedPosition = state.position + cacheTime
            } else {
                state.bufferedPosition = state.position
            }
            delay(500)
        }
    }

    // Reset seek target when URL changes to prevent seeking to previous video's position
    LaunchedEffect(state.config.url) {
        state.seekTarget = null
    }

    // Reactively update sub-fonts-dir when the API fonts dir becomes available (may arrive
    // after the player is already initialised since font download happens in the ViewModel).
    LaunchedEffect(state.config.fontsDir) {
        state.config.fontsDir?.let { dir ->
            withContext(Dispatchers.IO) {
                MPVLib.setOptionString("sub-fonts-dir", dir)
                // Also disable embedded fonts now that we have API fonts
                MPVLib.setOptionString("embeddedfonts", "no")
            }
            println("[VideoPlayerSurface] Updated sub-fonts-dir: $dir")
        }
    }

    // Runtime sub change (toggle Off → English, etc.)
    LaunchedEffect(state.subFileUrl) {
        state.subFileUrl?.let { sub ->
            if (sub == "NONE") {
                withContext(Dispatchers.IO) {
                    MPVLib.setPropertyInt("sid", 0)
                    MPVLib.setPropertyString("sub-visibility", "no")
                }
            } else {
                withContext(Dispatchers.IO) {
                    val subHeaders = state.config.headers ?: emptyMap()
                    // Prefer select after a full re-add so toggle-off/on always works.
                    if (subAddExternal(sub, "select", subHeaders)) {
                        MPVLib.setPropertyString("sub-visibility", "yes")
                        // sid=auto after select flag is more reliable than assuming track id 1.
                        runCatching { MPVLib.setPropertyString("sid", "auto") }
                        refreshMpvSubtitleTracks(state)
                    } else {
                        Log.e(SUB_TAG, "runtime sub select failed: ${sub.take(80)}")
                    }
                }
            }
            state.subFileUrl = null
        }
    }
    // Runtime all-subs load — load API-provided subtitles regardless of isPlaying state.
    // These subs come from the API (not the MKV container), so we must add them explicitly.
    // Cache on [lastAppliedSubUrls] so FILE_LOADED can re-apply after long buffer / late open.
    LaunchedEffect(state.allSubUrls) {
        state.allSubUrls?.let { subs ->
            state.lastAppliedSubUrls = subs
            val subHeaders = state.config.headers ?: emptyMap()
            withContext(Dispatchers.IO) {
                // Only attach early if media is already open; otherwise FILE_LOADED handles it.
                if (state.hasLoadedMedia) {
                    addExternalSubtitles(state, subs, subHeaders)
                } else {
                    Log.i(SUB_TAG, "defer ${subs.size} sub(s) until FILE_LOADED")
                }
            }
            state.allSubUrls = null
        }
    }
    // Cycle audio tracks
    LaunchedEffect(state.cycleAudio) {
        if (state.cycleAudio) {
            withContext(Dispatchers.IO) {
                MPVLib.command(arrayOf<String>("cycle", "audio"))
            }
            state.cycleAudio = false
        }
    }

    LaunchedEffect(state.selectedAudioTrack) {
        state.selectedAudioTrack?.let { aid ->
            withContext(Dispatchers.IO) {
                MPVLib.setPropertyInt("aid", aid)
            }
        }
    }

    LaunchedEffect(state.selectedSubtitleTrack) {
        state.selectedSubtitleTrack?.let { sid ->
            // mpv sid=0 means subtitles off — never apply list index 0 as sid.
            if (sid > 0) {
                withContext(Dispatchers.IO) {
                    MPVLib.setPropertyInt("sid", sid)
                }
            }
        }
    }

    LaunchedEffect(state.playbackSpeed) {
        withContext(Dispatchers.IO) {
            MPVLib.setPropertyDouble("speed", state.playbackSpeed)
        }
    }

    LaunchedEffect(state.subtitleSize) {
        withContext(Dispatchers.IO) {
            MPVLib.setPropertyString("sub-scale", (state.subtitleSize / 100.0).toString())
        }
    }

    LaunchedEffect(state.enhancements) {
        withContext(Dispatchers.IO) {
            applyAndroidEnhancements(context, state.enhancements)
        }
    }

    LaunchedEffect(state.utilities) {
        withContext(Dispatchers.IO) {
            applyAndroidUtilities(state.utilities)
        }
    }

    LaunchedEffect(state.screenshotRequestCount) {
        if (state.screenshotRequestCount <= 0) return@LaunchedEffect
        state.screenshotResult = withContext(Dispatchers.IO) {
            runCatching {
                withContext(Dispatchers.Main) {
                    captureAndroidScreenshot(
                        context = context,
                        surfaceView = surfaceView,
                        fileName = screenshotFileName(
                            animeTitle = state.config.screenshotAnimeTitle,
                            episodeNumber = state.config.screenshotEpisodeNumber,
                            playbackSeconds = state.position,
                        ),
                    )
                }
            }
                .getOrElse { "Screenshot failed: ${it.message ?: "unknown error"}" }
        }
    }

    key(resolvedUrl) {
        AndroidView(
            factory = {
                wrappedView.apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = modifier.background(Color.Black),
            onRelease = { host ->
                // Drop focus before hierarchy removal (extra guard beyond non-focusable host).
                com.r3ap3redit.anisurgex.ui.clearFocusQuietly(view = host)
            },
        )
    }
}

// Ensure MPV natively creates only once for app stability
private var isMPVInitialized = false
private var isMPVInited = false
private var lastMpvPlaybackUrl: String? = null
private val mpvStopHandler = Handler(Looper.getMainLooper())
private var pendingMpvStop: Runnable? = null
/** Tracked so surfaceCreated can cancel any pending delayed detach before attaching a new surface. */
private var pendingDetachRunnable: Runnable? = null
/** Tracks last surface size to skip redundant surfaceChanged seeks. */
private var lastSurfaceSizeKey: String? = null

private fun cancelPendingMpvStop() {
    pendingMpvStop?.let(mpvStopHandler::removeCallbacks)
    pendingMpvStop = null
}

private fun scheduleMpvStopIfSurfaceNotReattached(url: String) {
    cancelPendingMpvStop()
    pendingMpvStop = Runnable {
        pendingMpvStop = null
        try {
            val currentPath = runCatching { MPVLib.getPropertyString("path") }.getOrNull()
            if (currentPath == url) {
                MPVLib.command(arrayOf<String>("stop"))
                MPVLib.setPropertyString("force-window", "no")
                if (lastMpvPlaybackUrl == url) {
                    lastMpvPlaybackUrl = null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }.also { mpvStopHandler.postDelayed(it, 1500L) }
}

private fun hydrateFromLoadedMpv(state: VideoPlayerState, seeking: Boolean) {
    val pos = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull()
    val dur = runCatching { MPVLib.getPropertyDouble("duration") }.getOrNull()
    val paused = runCatching { MPVLib.getPropertyString("pause") }.getOrNull()
        ?.equals("yes", ignoreCase = true) == true
    val pausedForCache = runCatching { MPVLib.getPropertyString("paused-for-cache") }.getOrNull()
        ?.equals("yes", ignoreCase = true) == true

    state.isPlaying = true
    state.isPaused = paused
    state.isBuffering = pausedForCache || seeking
    state.error = null

    if (pos != null && pos >= 0.0 && !seeking) {
        state.position = pos
        if (pos > state.peakPlaybackPosition) {
            state.peakPlaybackPosition = pos
        }
    }
    if (dur != null && dur > 0.0) {
        state.duration = dur
        if (dur > state.peakPlaybackDuration) {
            state.peakPlaybackDuration = dur
        }
    }

    refreshMpvAudioTracks(state)
    refreshMpvSubtitleTracks(state)
}

private fun refreshMpvAudioTracks(state: VideoPlayerState) {
    try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        val aTracks = mutableListOf<Pair<Int, String>>()
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: continue
            if (type != "audio") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
            val lang = MPVLib.getPropertyString("track-list/$i/lang") ?: "Audio $id"
            val title = MPVLib.getPropertyString("track-list/$i/title")
            val label = if (title != null) "$lang - $title" else lang
            aTracks.add(id to label)
        }
        state.audioTracks = aTracks
    } catch (e: Exception) {
        println("[VideoPlayerSurface] refreshMpvAudioTracks: ${e.message}")
    }
}

private fun subAddExternal(url: String, flag: String, headers: Map<String, String>): Boolean {
    val preferLocalText = url.contains(".vtt", ignoreCase = true) ||
            url.contains(".srt", ignoreCase = true) ||
            url.contains(".ass", ignoreCase = true)
    if (url.startsWith("http://") || url.startsWith("https://")) {
        if (preferLocalText) {
            val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers)
            if (localPath != null) {
                try {
                    MPVLib.command(arrayOf("sub-add", localPath, flag))
                    Log.i(SUB_TAG, "sub-add cached text [$flag] $localPath")
                    return true
                } catch (e: Exception) {
                    Log.w(SUB_TAG, "cached sub-add failed: ${e.message}")
                }
            }
        }
        return try {
            MPVLib.command(arrayOf("sub-add", url, flag))
            Log.i(SUB_TAG, "sub-add remote [$flag] $url")
            true
        } catch (e: Exception) {
            Log.w(SUB_TAG, "remote sub-add failed, downloading: ${e.message}")
            val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers)
                ?: return false
            MPVLib.command(arrayOf("sub-add", localPath, flag))
            Log.i(SUB_TAG, "sub-add local [$flag] $localPath")
            true
        }
    }
    val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers) ?: return false
    return try {
        MPVLib.command(arrayOf("sub-add", localPath, flag))
        Log.i(SUB_TAG, "sub-add file [$flag] $localPath")
        true
    } catch (e: Exception) {
        Log.e(SUB_TAG, "sub-add file failed: ${e.message}")
        false
    }
}

private fun addExternalSubtitles(
    state: VideoPlayerState,
    subs: List<Triple<String, String, Boolean>>,
    headers: Map<String, String>,
) {
    if (subs.isEmpty()) return
    Log.i(
        SUB_TAG,
        "Loading ${subs.size} embed/API subtitle(s) headers=${headers.keys} " +
            "referer=${headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value?.take(40)}",
    )
    // Drop stale external tracks so re-select / episode change does not stack blanks.
    runCatching { MPVLib.command(arrayOf("sub-remove")) }
    var anyAdded = false
    var selected = false
    subs.forEach { (url, label, isDefault) ->
        val flag = if (isDefault || !selected) "select" else "auto"
        if (subAddExternal(url, flag, headers)) {
            anyAdded = true
            if (flag == "select") selected = true
        } else {
            Log.e(SUB_TAG, "failed: $label $url")
        }
    }
    if (anyAdded) {
        try {
            MPVLib.setPropertyString("sub-visibility", "yes")
            MPVLib.setPropertyString("sid", "auto")
        } catch (_: Exception) {
        }
    }
    refreshMpvSubtitleTracks(state)
}

private fun refreshMpvSubtitleTracks(state: VideoPlayerState) {
    try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        val sTracks = mutableListOf<Pair<Int, String>>()
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: continue
            if (type != "sub") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
            val lang = MPVLib.getPropertyString("track-list/$i/lang")
                ?: MPVLib.getPropertyString("track-list/$i/title")
                ?: "Subtitle $id"
            sTracks.add(id to lang)
        }
        state.subtitleTracks = sTracks
        if (sTracks.isNotEmpty()) {
            val currentSid = MPVLib.getPropertyInt("sid") ?: 0
            state.selectedSubtitleTrack = when {
                currentSid > 0 && sTracks.any { it.first == currentSid } -> currentSid
                else -> sTracks.first().first
            }
        }
    } catch (e: Exception) {
        println("[VideoPlayerSurface] refreshMpvSubtitleTracks: ${e.message}")
    }
}

private val MPVLibLock = Any()
