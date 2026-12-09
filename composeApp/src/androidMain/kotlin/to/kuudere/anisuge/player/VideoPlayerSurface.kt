package com.r3ap3redit.anisurgex.player

import androidx.core.net.toUri
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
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
import com.r3ap3redit.anisurgex.platform.androidAppContext
import java.io.File
import kotlin.coroutines.resume

private const val SUB_TAG = "AnisugeSubs"

/**
 * libmpv cannot open Android `content://` URIs (no ContentResolver). Prefer a readable
 * filesystem path from MediaStore; otherwise hand off a detached fd (`fdclose://`).
 */
private fun resolveContentUriForMpv(context: android.content.Context, url: String): String {
    val uri = (url).toUri()
    val resolver = context.contentResolver
    runCatching {
        val projection = arrayOf(
            android.provider.MediaStore.MediaColumns.DATA,
            android.provider.MediaStore.MediaColumns.DISPLAY_NAME,
            android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
        )
        resolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use
            val dataIdx = c.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA)
            if (dataIdx >= 0) {
                val data = c.getString(dataIdx)
                if (!data.isNullOrBlank() && File(data).canRead()) {
                    println("[VideoPlayerSurface] content URI → path $data")
                    return data
                }
            }
            val nameIdx = c.getColumnIndex(android.provider.MediaStore.MediaColumns.DISPLAY_NAME)
            val relIdx = c.getColumnIndex(android.provider.MediaStore.MediaColumns.RELATIVE_PATH)
            val name = if (nameIdx >= 0) c.getString(nameIdx) else null
            val rel = if (relIdx >= 0) c.getString(relIdx) else null
            if (!name.isNullOrBlank() && !rel.isNullOrBlank()) {
                val candidate = File(
                    android.os.Environment.getExternalStorageDirectory(),
                    "${rel.trimEnd('/')}/$name",
                )
                if (candidate.canRead()) {
                    println("[VideoPlayerSurface] content URI → reconstructed ${candidate.absolutePath}")
                    return candidate.absolutePath
                }
            }
        }
    }
    return runCatching {
        // Closing the wrapper after detach leaves the raw fd owned by mpv (fdclose://).
        val fd = resolver.openFileDescriptor(uri, "r")?.use { it.detachFd() } ?: return url
        println("[VideoPlayerSurface] content URI → fdclose://$fd")
        "fdclose://$fd"
    }.getOrElse { e ->
        println("[VideoPlayerSurface] content URI unresolved $url: ${e.message}")
        url
    }
}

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
    val safe = settings.sanitized()
    val props = safe.mpvProperties(defaultBufferMb = 64).toMutableMap()
    // IMPORTANT: do NOT use sub-ass-override=force by default.
    // force replaces Style Fontname with sub-font (Roboto) and breaks Arabic/Thai/CJK
    // tracks we rewrote to Noto Naskh Arabic / Noto Sans Thai / CJK.
    // SubtitleUtils always rewrites ASS to an installed face — keep those Styles.
    // "scale" still applies sub-scale / margins without stomping the face.
    if (safe.usesCustomSubtitleStyle()) {
        props["sub-ass-override"] = "force"
        val userFont = safe.subtitleFont
        props["sub-font"] = when {
            userFont.equals("sans-serif", ignoreCase = true) ||
                userFont.equals("serif", ignoreCase = true) ||
                userFont.isBlank() -> preferredAndroidSoftsubFont()
            else -> userFont
        }
    } else {
        props["sub-ass-override"] = "scale"
        props["sub-font"] = preferredAndroidSoftsubFont()
    }
    props.forEach { (property, value) ->
        runCatching { MPVLib.setPropertyString(property, value) }
            .onFailure { Log.w("AnisugePlayer", "mpv rejected $property=$value", it) }
    }
}

/**
 * Family of the real TTF SubtitleFontsBootstrap put on sub-fonts-dir (Roboto preferred).
 * Must match ASS Style Fontname after AssSoftsubSimplify.
 */
private fun preferredAndroidSoftsubFont(): String {
    val boot = com.r3ap3redit.anisurgex.utils.SubtitleFontsBootstrap.primaryFamily
    return boot.ifBlank { com.r3ap3redit.anisurgex.utils.AssFontNormalize.DEFAULT_FONT_FAMILY }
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

/**
 * Android 12 and older: an RGBA SurfaceView stays black after a successful
 * decode (Infinix X695 / Android 11). Opaque format is a one-time surface
 * flag, not extra decode work.
 */
private val opaqueSurfaceForSession = Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2

/**
 * `format=yuv420p` lets software-decoded anikoto TS paint. Leaving it on while
 * MediaCodec is active drops frames on some GPUs (audio keeps going, surface stays black).
 */
private fun applyMpvVideoFilter(hwdecMode: String) {
    if (opaqueSurfaceForSession) {
        applyMpvRuntimeString("vf", "")
        applyMpvRuntimeString("gpu-dumb-mode", "yes")
        return
    }
    if (hwdecMode.equals("no", ignoreCase = true)) {
        applyMpvRuntimeString("vf", "format=yuv420p")
    } else {
        applyMpvRuntimeString("vf", "")
    }
}

/** Apply decode mode that survives the shared MPVLib lifecycle across screens. */
private fun applyMpvHwdec(mode: String) {
    val m = mode.ifBlank { "auto" }
    applyMpvRuntimeString("hwdec", m)
    if (m.equals("no", ignoreCase = true)) {
        // Splash inits the shared core with MediaCodec. Force software on this open
        // or anikoto-m3 stays on a dead hw decoder (black, no video-params).
        runCatching { MPVLib.command(arrayOf("set", "hwdec", "no")) }
        runCatching { MPVLib.setPropertyString("hwdec-codecs", "") }
        runCatching { MPVLib.command(arrayOf("change-list", "hwdec-codecs", "clr")) }
    }
    applyMpvVideoFilter(m)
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

/**
 * Center crop of the SurfaceView. True when almost every sample is near-black.
 * Returns false if the surface is not ready or PixelCopy fails, so a good device
 * is never forced off MediaCodec by a failed sample.
 */
private fun snapshotMpvDiagnostics(state: VideoPlayerState) {
    fun prop(name: String): String =
        runCatching { MPVLib.getPropertyString(name) }.getOrNull()?.takeIf { it.isNotBlank() } ?: "-"
    fun propInt(name: String): Int =
        runCatching { MPVLib.getPropertyInt(name) }.getOrNull() ?: 0
    val path = runCatching { MPVLib.getPropertyString("path") }.getOrNull().orEmpty()
    val host = path.substringAfter("://", path).substringBefore('/').substringBefore('?').take(80)
    state.playbackDiagnostics = buildString {
        append("video: ${propInt("video-params/w")}x${propInt("video-params/h")}")
        append(" codec=${prop("video-codec")} pix=${prop("video-params/pixelformat")} vid=${prop("vid")}")
        appendLine()
        appendLine("audio: codec=${prop("audio-codec")} aid=${prop("aid")}")
        appendLine(
            "hwdec: requested=${state.config.hwdec} set=${prop("hwdec")} current=${prop("hwdec-current")}",
        )
        appendLine("vo: ${prop("vo")} configured=${prop("vo-configured")} vf=${prop("vf").take(80)}")
        appendLine("surface: ${if (opaqueSurfaceForSession) "opaque" else "rgba"}")
        if (host.isNotBlank()) appendLine("proxyHost: $host")
    }.trimEnd()
}

private suspend fun captureAndroidScreenshot(
    context: android.content.Context,
    surfaceView: SurfaceView,
    fileName: String,
): String {
    val tempFile = File(context.cacheDir, fileName)
    val width = surfaceView.width.takeIf { it > 0 } ?: error("Video surface is not ready")
    val height = surfaceView.height.takeIf { it > 0 } ?: error("Video surface is not ready")
    val bitmap = androidx.core.graphics.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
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
    return withContext(Dispatchers.IO) {
        tempFile.outputStream().use { output ->
            if (!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                bitmap.recycle()
                error("PNG encoding failed")
            }
        }
        bitmap.recycle()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // App-specific storage needs no legacy storage permission on Android 8–9.
            val directory = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
                ?: context.filesDir, "Screenshots").apply { mkdirs() }
            val destination = File(directory, fileName)
            try {
                tempFile.copyTo(destination, overwrite = true)
            } finally {
                tempFile.delete()
            }
            return@withContext "Saved to ${destination.absolutePath}"
        }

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
        "Saved to Downloads/Mizuki/Screenshots/$fileName"
    }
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
            url.startsWith("content://") -> resolveContentUriForMpv(context, url)
            url.startsWith("http://") || url.startsWith("https://") ||
                    url.startsWith("file://") ||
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
    val attachIdRef = remember { intArrayOf(0) }
    // Native OSC receives raw pointer coordinates; accessible controls live in Compose above this non-focusable surface.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    val wrappedView = remember(resolvedUrl) {
        // Wrap in a ViewGroup that refuses focus traversal so AndroidView removal
        // does not trigger rootViewRequestFocus into a Compose subtree with a pending
        // composition ("pending composition has not been applied").
        val inner = SurfaceView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
            // RGBA is required on some TV SoCs. Phones whose GLES draws black into
            // that format flip to opaque for the rest of the process.
            holder.setFormat(
                if (opaqueSurfaceForSession) PixelFormat.OPAQUE else PixelFormat.RGBA_8888,
            )
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    // Cancel any pending delayed detach (from surfaceDestroyed or onDispose)
                    // so it does not detach the surface we are about to attach.
                    pendingDetachRunnable?.let {
                        Handler(Looper.getMainLooper()).removeCallbacks(it)
                    }
                    pendingDetachRunnable = null

                    cancelPendingMpvStop()
                    mpvSurfaceAttachId += 1
                    attachIdRef[0] = mpvSurfaceAttachId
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
                    applyMpvRuntimeString("vid", "auto")

                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            // Check if the file is already loaded to avoid unnecessary reloads
                            val currentPath = try {
                                MPVLib.getPropertyString("path")
                            } catch (e: Exception) {
                                null
                            }

                            // Only skip loadfile when mpv is actually demuxing this path.
                            // lastMpvPlaybackUrl is a "we asked to open" flag — using it here
                            // raced LaunchedEffect and hydrated a file that never loaded (black).
                            val alreadyOpen = currentPath == resolvedUrl

                            if (!alreadyOpen) {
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
        // Flix/fansub ASS references Noto Serif + specialty fonts; libass falls back to
        // subfont.ttf for missing fonts/glyphs. Roboto-only = tofu boxes on CJK signs.
        // Always bootstrap system CJK/serif into sub-fonts and a CJK-capable subfont.ttf.
        val defaultFontsDir = com.r3ap3redit.anisurgex.utils.SubtitleFontsBootstrap.ensureWithApiDir(
            context,
            state.config.fontsDir,
        )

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
        applyMpvRuntimeString("cache", "yes")
        applyMpvRuntimeString("cache-secs", if (proxiedHls) "180" else "120")
        applyMpvRuntimeString("demuxer-readahead-secs", if (proxiedHls) "30" else "5")
        applyMpvRuntimeString("demuxer-max-bytes", if (proxiedHls) "96M" else "64M")
        applyMpvRuntimeString("demuxer-max-back-bytes", "48M")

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
        // Refill a useful cushion on underflow instead of resuming after a single packet.
        // Apply as runtime properties too: Android reuses the already initialized splash core.
        val warmStart = proxiedHls || state.config.prefetchStart
        applyMpvRuntimeString("cache-pause", if (warmStart) "yes" else "no")
        applyMpvRuntimeString("cache-pause-wait", if (proxiedHls) "3" else "1")
        applyMpvRuntimeString("cache-pause-initial", if (warmStart) "yes" else "no")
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
        // Online: "no" — we attach API softsubs via sub-add with real titles.
        // Offline: "fuzzy" so sibling subtitle_*.vtt/ass next to the video are picked up even if
        // DownloadManager sidecar discovery misses MediaStore paths.
        val offlinePlayback = state.config.url.startsWith("file://") ||
            state.config.url.startsWith("/") ||
            state.config.url.startsWith("content://")
        MPVLib.setOptionString("sub-auto", if (offlinePlayback) "fuzzy" else "no")
        MPVLib.setOptionString("embeddedfonts", if (state.config.embeddedFonts) "yes" else "no")
        // Always point libass at our bootstrapped dir (system Noto Serif/CJK ± API fonts).
        // Android mpv builds do not discover /system/fonts without this.
        // Options only stick before first init; properties work on the shared core after.
        MPVLib.setOptionString("sub-fonts-dir", defaultFontsDir)
        MPVLib.setOptionString("sub-font-provider", "none")
        MPVLib.setOptionString("sub-ass", "yes")
        // scale (not force): ASS Style Fontname from SubtitleUtils wins (Arabic→Noto Naskh,
        // Thai→Noto Sans Thai, else Roboto). force+Roboto was why Arabic still boxed.
        val softsubFont = preferredAndroidSoftsubFont()
        MPVLib.setOptionString("sub-ass-override", "scale")
        MPVLib.setOptionString("sub-font", softsubFont)
        MPVLib.setOptionString("sub-scale", (state.config.subtitleSize / 100.0).toString())

        // Only init once
        synchronized(MPVLibLock) {
            if (!isMPVInited) {
                MPVLib.init()
                isMPVInited = true
            }
        }
        // Re-apply as properties so a warm shared core (already inited) still gets CJK fonts.
        runCatching { MPVLib.setPropertyString("sub-fonts-dir", defaultFontsDir) }
        runCatching { MPVLib.setPropertyString("sub-font-provider", "none") }
        runCatching { MPVLib.setPropertyString("sub-ass", "yes") }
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
                        // Dedup: mpv can emit per-frame — cap UI position updates
                        // (~5 Hz) so the whole watch chrome doesn't recompose at
                        // frame rate. Seek bar stays smooth enough.
                        if (!isSeeking.value && kotlin.math.abs(v - state.position) >= 0.20) {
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
                                // Apply speed immediately (splash 2.5x etc.) — LaunchedEffect alone
                                // often runs after a large chunk of the short clip already played at 1x.
                                val desiredSpeed = state.playbackSpeed
                                if (desiredSpeed > 0.0 && desiredSpeed != 1.0) {
                                    runCatching { MPVLib.setPropertyDouble("speed", desiredSpeed) }
                                }
                            }

                            // Unmute + force audio on load / audio reconfig / restart.
                            // Track extraction also runs here (IO) — the per-track JNI
                            // property reads are too heavy for the UI thread.
                            coroutineScope.launch(Dispatchers.IO) {
                                if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                    try {
                                        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
                                        val aTracks = mutableListOf<Pair<Int, String>>()
                                        val sTracks = mutableListOf<Pair<Int, String>>()
                                        for (i in 0 until count) {
                                            val type = MPVLib.getPropertyString("track-list/$i/type")
                                            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
                                            val lang = MPVLib.getPropertyString("track-list/$i/lang")
                                            val title = MPVLib.getPropertyString("track-list/$i/title")
                                            if (type == "audio") {
                                                val label = when {
                                                    !title.isNullOrBlank() && !lang.isNullOrBlank() ->
                                                        "$lang - $title"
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
                                if (!state.config.muted && !state.isMuted) {
                                    resetSharedMpvAudioForContent()
                                }
                                applyMpvAudioOutput(state)
                                ensureMpvAudioTrackSelected(state)
                                ensureMpvVideoTrackSelected()
                                // Re-assert intended decode mode after FILE_LOADED (shared core).
                                if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                    applyMpvHwdec(state.config.hwdec)
                                    snapshotMpvDiagnostics(state)
                                }
                                // Late track discovery only — bounded retries, never cycle tracks.
                                // flix/zzen HLS opens the separate audio rendition late (extra
                                // masked-playlist fetch + key round-trip through the proxy), so
                                // audio tracks can appear several seconds after FILE_LOADED.
                                if (eid == MPVLib.MPV_EVENT_FILE_LOADED) {
                                    repeat(10) { attempt ->
                                        delay(1000L)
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
                                        // Phone logs (RMX5398): MediaCodec opens, video-params never
                                        // appear, AND audio-codec stays unavailable — old probe
                                        // required advancing audio, so recovery never ran.
                                        val anikotoLike = state.config.hwdec.equals("no", ignoreCase = true)
                                        val deadOpen = noVideoParams && !playbackAdvanced
                                        snapshotMpvDiagnostics(state)
                                        if ((playbackAdvanced && hasAudio &&
                                                (noVideoOutput || stickyHwdecMismatch)) ||
                                            (anikotoLike && (noVideoOutput || stickyHwdecMismatch || deadOpen))
                                        ) {
                                            retriedWithSoftwareDecode.value = true
                                            val duration = runCatching { MPVLib.getPropertyDouble("duration") }
                                                .getOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                            val rawResume = after.coerceAtLeast(state.position).coerceAtLeast(0.0)
                                            // PNG-misdetect / finished-episode continue reports pos≈duration.
                                            // Reloading there immediately END_FILEs. Prefer the intended start,
                                            // else 0.
                                            val resumeAt = if (duration > 5.0 && rawResume >= duration - 2.0) {
                                                val intended = state.config.startPosition
                                                if (intended > 1.0 && intended < duration - 5.0) intended else 0.0
                                            } else {
                                                rawResume
                                            }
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
                            // loadfile replace / episode reload fires END_FILE on the *previous*
                            // open. Only treat as dead-stream when we never got FILE_LOADED for
                            // this open AND playback never advanced (true failed start).
                            if (!state.hasLoadedMedia) {
                                if (pos > 0.5 || state.peakPlaybackPosition > 0.5) {
                                    println(
                                        "[VideoPlayerSurface] END_FILE before FILE_LOADED ignored " +
                                            "(already advanced pos=$pos peak=${state.peakPlaybackPosition})",
                                    )
                                    return@post
                                }
                                // Short grace: demux often ends/restarts once during HLS open.
                                state.isBuffering = true
                                println("[VideoPlayerSurface] END_FILE before FILE_LOADED (pos=$pos dur=$dur) — soft fail")
                                DebugCaptureManager.log("VideoPlayer", "END_FILE before FILE_LOADED pos=$pos dur=$dur", "warn")
                                // Defer hard error — WatchScreen watchdog still covers stuck opens.
                                // Immediate failover here caused "stream failed" flashes on reloads
                                // that then recovered on the same server.
                                return@post
                            }
                            state.position = pos
                            state.duration = dur
                            val stableDuration = maxOf(dur, state.peakPlaybackDuration)
                            val effectivePos = maxOf(pos, state.peakPlaybackPosition)
                            // Long episode / HLS: require near-end progress so mid-stream END_FILE
                            // (Anitaku prebuffer, seek, replace) does not fire auto-next.
                            val longNaturalEnd = stableDuration >= 45.0 && effectivePos >= 20.0 &&
                                effectivePos >= stableDuration - 5.0 &&
                                state.peakPlaybackPosition >= stableDuration - 90.0
                            // Short local assets (splash ~2.5s): long-stream heuristics never match
                            // (duration < 45), so onFinished never fired and UI hung on failsafe.
                            val shortNaturalEnd = stableDuration in 0.4..44.999 &&
                                effectivePos >= maxOf(0.15, stableDuration - 0.4) &&
                                (state.peakPlaybackPosition >= maxOf(0.1, stableDuration * 0.35) ||
                                    effectivePos >= stableDuration - 0.25)
                            val naturalEnd = longNaturalEnd || shortNaturalEnd
                            if (naturalEnd) {
                                state.error = null
                                // Snap reported position so auto-next sees a clear end.
                                if (pos < state.peakPlaybackPosition) state.position = state.peakPlaybackPosition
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
                        else -> Unit // Other mpv events do not change playback state here.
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
                    scheduleMpvStopIfSurfaceNotReattached(resolvedUrl, attachIdRef[0])
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            pendingDetachRunnable = detachGuardRunnable
            Handler(Looper.getMainLooper()).postDelayed(detachGuardRunnable, 50L)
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
        state.lastUserSeekAtMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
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

    // Reactively merge API-downloaded fonts into the bootstrap dir when they arrive mid-playback.
    LaunchedEffect(state.config.fontsDir) {
        val dir = withContext(Dispatchers.IO) {
            com.r3ap3redit.anisurgex.utils.SubtitleFontsBootstrap.ensureWithApiDir(
                context,
                state.config.fontsDir,
            )
        }
        withContext(Dispatchers.IO) {
            runCatching { MPVLib.setPropertyString("sub-fonts-dir", dir) }
            runCatching { MPVLib.setPropertyString("sub-font-provider", "none") }
            runCatching { MPVLib.setOptionString("sub-fonts-dir", dir) }
            if (state.config.fontsDir != null) {
                runCatching { MPVLib.setPropertyString("embeddedfonts", "no") }
            }
        }
        println("[VideoPlayerSurface] Updated sub-fonts-dir: $dir (api=${state.config.fontsDir})")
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
                    val title = state.subFileName?.takeIf { it.isNotBlank() } ?: "Subtitle"
                    // Drop an existing track with the same label first — the full
                    // re-add pass (allSubUrls) may have just attached it, and
                    // re-adding would stack a duplicate external track.
                    removeSubTracksByTitle(title)
                    // Prefer select after a full re-add so toggle-off/on always works.
                    if (subAddExternal(sub, "select", subHeaders, title = title)) {
                        MPVLib.setPropertyString("sub-visibility", "yes")
                        // "select" already made the track current — sid=auto would
                        // re-pick by slang and deselect the user's choice.
                        refreshMpvSubtitleTracks(state, preferredLabels = listOf(title))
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
            // Content-diff: the UI re-pushes the same list on selection changes
            // (handled by the single-sub path) — skip identical re-loads entirely
            // so subtitles are not re-downloaded on every pick.
            if (subs == state.lastAppliedSubUrls && state.hasLoadedMedia) {
                state.allSubUrls = null
                return@LaunchedEffect
            }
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
/** Bumps on every surface attach so a delayed stop from the previous view cannot kill the new HLS open. */
private var mpvSurfaceAttachId: Int = 0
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

private fun scheduleMpvStopIfSurfaceNotReattached(url: String, attachIdAtDetach: Int) {
    cancelPendingMpvStop()
    pendingMpvStop = Runnable {
        pendingMpvStop = null
        try {
            // A new surface already took over (server remount / orientation) — leave playback alone.
            if (attachIdAtDetach != mpvSurfaceAttachId) return@Runnable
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

/**
 * mpv sub-add: `sub-add <url> [<flags> [<title> [<lang>]]]`
 * Always pass [title] so the track list shows "English" etc., not `anisuge_sub_XXXX.ass`.
 */
private fun subAddExternal(
    url: String,
    flag: String,
    headers: Map<String, String>,
    title: String,
    lang: String = com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.guessLangCode(title),
): Boolean {
    val safeTitle = title.trim().ifBlank { "Subtitle" }
    val preferLocalText = url.contains(".vtt", ignoreCase = true) ||
            url.contains(".srt", ignoreCase = true) ||
            url.contains(".ass", ignoreCase = true) ||
            url.contains(".ssa", ignoreCase = true) ||
            url.startsWith("file://") ||
            url.startsWith("content://") ||
            (url.startsWith("/") && !url.startsWith("//"))
    fun cmd(path: String): Boolean = try {
        MPVLib.command(arrayOf("sub-add", path, flag, safeTitle, lang))
        true
    } catch (e: Exception) {
        Log.w(SUB_TAG, "sub-add failed title=$safeTitle: ${e.message}")
        false
    }
    if (url.startsWith("http://") || url.startsWith("https://")) {
        // Always download+rewrite text softsubs locally. Remote .ass keeps Impress BT /
        // Helvetica Rounded Style lines → empty boxes under sub-font-provider=none.
        if (preferLocalText) {
            val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers)
            if (localPath != null && cmd(localPath)) {
                Log.i(SUB_TAG, "sub-add cached text [$flag] title=$safeTitle $localPath")
                return true
            }
            Log.w(SUB_TAG, "prepareSubtitle failed for text sub title=$safeTitle — not adding raw remote ASS")
            return false
        }
        return try {
            if (cmd(url)) {
                Log.i(SUB_TAG, "sub-add remote [$flag] title=$safeTitle")
                true
            } else {
                val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers)
                    ?: return false
                val ok = cmd(localPath)
                if (ok) Log.i(SUB_TAG, "sub-add local [$flag] title=$safeTitle $localPath")
                ok
            }
        } catch (e: Exception) {
            Log.w(SUB_TAG, "remote sub-add failed, downloading: ${e.message}")
            val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers)
                ?: return false
            val ok = cmd(localPath)
            if (ok) Log.i(SUB_TAG, "sub-add local [$flag] title=$safeTitle $localPath")
            ok
        }
    }
    val localPath = com.r3ap3redit.anisurgex.utils.SubtitleUtils.prepareSubtitle(url, headers) ?: return false
    val ok = cmd(localPath)
    if (ok) Log.i(SUB_TAG, "sub-add file [$flag] title=$safeTitle $localPath")
    else Log.e(SUB_TAG, "sub-add file failed title=$safeTitle")
    return ok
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
            "referer=${headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value?.take(40)} " +
            "labels=${subs.joinToString { it.second }}",
    )
    // Drop stale external tracks so re-select / episode change does not stack blanks.
    // NOTE: bare `sub-remove` removes only the CURRENT track — without the explicit
    // id loop, every re-apply stacked another copy of every track (~16 tracks/pass).
    removeAllExternalSubTracks()
    var anyAdded = false
    var selected = false
    var selectedSid = -1
    val appliedLabels = mutableListOf<String>()
    subs.forEach { (url, label, isDefault) ->
        val flag = if (isDefault || !selected) "select" else "auto"
        if (subAddExternal(url, flag, headers, title = label)) {
            anyAdded = true
            appliedLabels.add(label)
            if (flag == "select") {
                selected = true
                // "select" makes the new track current — remember its id so the
                // final sid set below cannot undo the user's explicit choice.
                runCatching { selectedSid = MPVLib.getPropertyInt("sid") ?: -1 }
            }
        } else {
            Log.e(SUB_TAG, "failed: $label $url")
        }
    }
    if (anyAdded) {
        try {
            MPVLib.setPropertyString("sub-visibility", "yes")
            // sid=auto re-picks by language and can deselect the track we just
            // selected (e.g. external sub overridden by the server English one).
            if (selectedSid > 0) MPVLib.setPropertyString("sid", selectedSid.toString())
            else MPVLib.setPropertyString("sid", "auto")
        } catch (_: Exception) {
        }
    }
    refreshMpvSubtitleTracks(state, preferredLabels = appliedLabels)
}

/**
 * Removes every EXTERNAL subtitle track by id (bare `sub-remove` only drops the
 * current one). Embedded container tracks (offline MKV softsubs) are left alone.
 */
private fun removeAllExternalSubTracks() {
    try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        for (i in count - 1 downTo 0) {
            if (MPVLib.getPropertyString("track-list/$i/type") != "sub") continue
            // Never touch embedded container subs — only ones added via sub-add.
            if (MPVLib.getPropertyString("track-list/$i/external") != "yes") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
            runCatching { MPVLib.command(arrayOf("sub-remove", id.toString())) }
        }
    } catch (_: Exception) {
    }
}

/** Removes subtitle tracks whose mpv title matches [title] (idempotent re-select). */
private fun removeSubTracksByTitle(title: String) {
    val wanted = title.trim()
    if (wanted.isEmpty()) return
    try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        for (i in count - 1 downTo 0) {
            if (MPVLib.getPropertyString("track-list/$i/type") != "sub") continue
            val t = MPVLib.getPropertyString("track-list/$i/title") ?: continue
            if (t.trim() != wanted) continue
            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
            runCatching { MPVLib.command(arrayOf("sub-remove", id.toString())) }
        }
    } catch (_: Exception) {
    }
}

private fun refreshMpvSubtitleTracks(
    state: VideoPlayerState,
    preferredLabels: List<String> = emptyList(),
) {
    try {
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        val sTracks = mutableListOf<Pair<Int, String>>()
        var externalOrdinal = 0
        for (i in 0 until count) {
            val type = MPVLib.getPropertyString("track-list/$i/type") ?: continue
            if (type != "sub") continue
            val id = MPVLib.getPropertyInt("track-list/$i/id") ?: continue
            val lang = MPVLib.getPropertyString("track-list/$i/lang")
            val title = MPVLib.getPropertyString("track-list/$i/title")
            var label = com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.displayLabel(
                title = title,
                lang = lang,
                fallbackId = id,
            )
            // If mpv still exposed a temp filename, replace with the label we passed at sub-add time.
            if (com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.isGarbageTitle(title) ||
                com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.isGarbageTitle(label)
            ) {
                val fallback = preferredLabels.getOrNull(externalOrdinal)
                if (!fallback.isNullOrBlank()) label = fallback
            }
            externalOrdinal++
            sTracks.add(id to label)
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
