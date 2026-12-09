package com.r3ap3redit.anisurgex.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo

/**
 * Desktop actual of [VideoPlayerSurface].
 *
 * Renders video via JNA libmpv (SW renderer) directly into a Compose ImageBitmap.
 * - No X11/AWT window embedding — pure Compose, no layering hacks.
 * - Full Compose overlay support (controls, subtitles UI, etc.).
 * - Reuses Skia Bitmap across frames — no GC pressure.
 * - Render loop does NOT restart on resize; uses refs for dimensions.
 */
@Composable
actual fun VideoPlayerSurface(
    state:      VideoPlayerState,
    modifier:   Modifier,
    onFinished: (() -> Unit)?,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    var player       by remember { mutableStateOf<MpvPlayer?>(null) }
    var frameBitmap  by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    // Use refs so the render loop reads the latest values without restarting
    val widthRef  = remember { mutableStateOf(1280) }
    val heightRef = remember { mutableStateOf(720)  }

    // ── Player lifecycle ─────────────────────────────────────────────────────
    DisposableEffect(state.config) {
        val p = MpvPlayer(config = state.config, state = state, onFinished = { currentOnFinished?.invoke() })
        player = p
        onDispose { p.destroy() }
    }

    if (player?.isAvailable != true) {
        // Silent black box previously looked like "streaming is broken" when libmpv
        // was simply missing (common on Fedora without mpv-libs).
        val installHint = remember {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            when {
                "linux" in os ->
                    "Release builds ship libmpv under lib/mpv/ — reinstall the app if that folder is missing.\n\n" +
                        "Or install the system library and restart:\n" +
                        "  Fedora / RHEL:  sudo dnf install mpv-libs\n" +
                        "  Debian / Ubuntu: sudo apt install libmpv2  (or libmpv1)\n" +
                        "  Arch:           sudo pacman -S mpv"
                "mac" in os -> "Install mpv (e.g. brew install mpv), then restart Anisurge."
                "win" in os ->
                    "Add mpv-2.dll next to Mizuki.exe or in the app folder\n" +
                        "(download libmpv Windows builds — see native/README.txt), then restart."
                else -> "libmpv is required for desktop playback."
            }
        }
        Box(
            modifier = modifier.background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    text = "Video player unavailable",
                    color = Color.White,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Could not load libmpv — nothing can stream until this is fixed.",
                    color = Color(0xFFCCCCCC),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = installHint,
                    color = Color(0xFFAAAAAA),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )
            }
        }
        return
    }

    // ── Resolve URL (resource or absolute path) ──────────────────────────────
    val resolvedUrl = remember(state.config.url) {
        resolveDesktopPlaybackPath(state.config.url)
    }

    // ── Start playback ───────────────────────────────────────────────────────
    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl.isEmpty()) return@LaunchedEffect
        val p = player ?: return@LaunchedEffect
        withContext(Dispatchers.IO) { p.initAndPlay(resolvedUrl) }
    }

    LaunchedEffect(state.screenshotRequestCount) {
        if (state.screenshotRequestCount <= 0) return@LaunchedEffect
        val p = player ?: return@LaunchedEffect
        state.screenshotResult = withContext(Dispatchers.IO) {
            runCatching {
                p.captureScreenshot(
                    screenshotFileName(
                        animeTitle = state.config.screenshotAnimeTitle,
                        episodeNumber = state.config.screenshotEpisodeNumber,
                        playbackSeconds = state.position,
                    ),
                )
            }
                .getOrElse { "Screenshot failed: ${it.message ?: "unknown error"}" }
        }
    }

    // ── Global Media Keys (Earphones/Headphones) ─────────────────────────────
    val hasNextEpisode by rememberUpdatedState(state.hasNextEpisode)
    val hasPrevEpisode by rememberUpdatedState(state.hasPrevEpisode)
    DisposableEffect(player) {
        if (!state.config.muted) {
            val onPlayPause = { state.pauseRequested = !state.isPaused }
            val onStop = { state.pauseRequested = true }
            val onNext = {
                if (hasNextEpisode) state.mediaNextEpisodeCount++
            }
            val onPrev = {
                if (hasPrevEpisode) state.mediaPrevEpisodeCount++
            }

            com.r3ap3redit.anisurgex.platform.GlobalMediaKeys.register(
                onPlayPause = onPlayPause,
                onStop = onStop,
                onNext = onNext,
                onPrevious = onPrev
            )
            com.r3ap3redit.anisurgex.platform.MprisManager.register(
                onPlayPause = onPlayPause,
                onStop = onStop,
                onNext = onNext,
                onPrevious = onPrev
            )
        }
        onDispose {
            com.r3ap3redit.anisurgex.platform.GlobalMediaKeys.unregister()
            com.r3ap3redit.anisurgex.platform.MprisManager.unregister()
        }
    }

    // ── Render loop — only restarts when URL changes ─────────────────────────
    LaunchedEffect(resolvedUrl, player) {
        if (resolvedUrl.isEmpty()) return@LaunchedEffect
        val p = player ?: return@LaunchedEffect

        // Ensure absolute BGRA color type instead of OS-dependent N32 which guesses RGBA on Windows
        
        while (isActive) {
            val w = widthRef.value
            val h = heightRef.value

            if (w > 0 && h > 0) {
                val bytes = withContext(Dispatchers.IO) { p.renderFrame(w, h) }
                if (bytes != null) {
                    val skiaBitmap = org.jetbrains.skia.Bitmap()
                    val skiaImageInfo = org.jetbrains.skia.ImageInfo(
                        w, h,
                        org.jetbrains.skia.ColorType.BGRA_8888,
                        org.jetbrains.skia.ColorAlphaType.PREMUL
                    )
                    skiaBitmap.allocPixels(skiaImageInfo)
                    skiaBitmap.installPixels(bytes)
                    frameBitmap = skiaBitmap.asComposeImageBitmap()
                }
            }

            delay(16) // ~60 fps cap
        }
    }

    // ── UI ───────────────────────────────────────────────────────────────────
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    widthRef.value  = size.width
                    heightRef.value = size.height
                }
            }
    ) {
        frameBitmap?.let { bmp ->
            Image(
                bitmap            = bmp,
                contentDescription = "Video Frame",
                modifier          = Modifier.fillMaxSize()
            )
        }
        // ← Drop your Compose controls/overlay here, on top of the video
    }
}

/** Resolves stream URLs and local paths for libmpv (Windows `C:/…` and `file://` included). */
internal fun resolveDesktopPlaybackPath(url: String): String {
    when {
        url.startsWith("http://") || url.startsWith("https://") -> return url
        url.startsWith("file://") -> {
            return try {
                java.io.File(java.net.URI(url)).absolutePath
            } catch (e: Exception) {
                println("[VideoPlayerSurface] Invalid file URI: $url (${e.message})")
                ""
            }
        }
        url.startsWith("/") -> return url
        url.matches(Regex("^[A-Za-z]:[/\\\\].*")) -> {
            return url.replace('/', java.io.File.separatorChar)
        }
    }

    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(url)
    if (stream != null) {
        val ext = url.substringAfterLast('.', "mp4")
        val tmp = java.io.File.createTempFile("mpv_res_", ".$ext").also { it.deleteOnExit() }
        tmp.outputStream().use { out -> stream.copyTo(out) }
        return tmp.absolutePath
    }
    return ""
}
