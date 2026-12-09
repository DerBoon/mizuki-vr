package com.r3ap3redit.anisurgex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.platform.DesktopInputBridge
import com.r3ap3redit.anisurgex.platform.DesktopKeyNavigation
import com.r3ap3redit.anisurgex.platform.DesktopMemoryGuard
import com.r3ap3redit.anisurgex.platform.DesktopResidentMemory
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.r3ap3redit.anisurgex.platform.LocalWindowScope
import com.r3ap3redit.anisurgex.platform.LocalWindowState
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.painterResource
import com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager
import com.sun.jna.Native
import com.sun.jna.Library
import androidx.compose.ui.window.WindowPlacement

private interface CLib : Library {
    fun setlocale(category: Int, locale: String?): String?
}

/**
 * Set LC_NUMERIC=C through every available mechanism so mpv_create()
 * doesn't fail with "Non-C locale detected". Must be called at app startup,
 * before any native libraries are loaded.
 */
private fun forceLocaleC() {
    // JVM-level
    try { System.setProperty("user.language", "en") } catch (_: Exception) {}
    try { System.setProperty("user.country", "US") } catch (_: Exception) {}

    // Native setlocale through system libc
    try {
        val libName = if (System.getProperty("os.name").lowercase().contains("win")) "msvcrt" else "c"
        val clib = Native.load(libName, CLib::class.java) as CLib
        clib.setlocale(6, "C")  // LC_ALL
        clib.setlocale(1, "C")  // LC_NUMERIC
    } catch (_: Exception) {}
}

@OptIn(coil3.annotation.DelicateCoilApi::class)
fun main() = application {
    // CRITICAL: mpv requires LC_NUMERIC=C. Set it at the very start,
    // before any native libraries are loaded. If this isn't set before
    // LibMpv.load() or mpv_create(), mpv fails with "Non-C locale detected".
    forceLocaleC()

    System.setProperty("compose.interop.blending", "true")
    val desktopImageLoader = remember {
        try {
            val builder = coil3.ImageLoader.Builder(coil3.PlatformContext.INSTANCE)
                .memoryCache {
                    coil3.memory.MemoryCache.Builder()
                        .maxSizeBytes(64L * 1024 * 1024)
                        .build()
                }
            // Posters/banners were re-downloaded every launch — Android already has a
            // disk cache; give desktop the same (256 MB under the app cache dir).
            runCatching {
                builder.diskCache {
                    coil3.disk.DiskCache.Builder()
                        .directory((com.r3ap3redit.anisurgex.utils.getCacheDirectory() + "/image_cache").toPath())
                        .maxSizeBytes(256L * 1024 * 1024)
                        .build()
                }
            }
            builder
                .build()
                .also { coil3.SingletonImageLoader.setUnsafe(it) }
        } catch (_: Exception) {
            null
        }
    }
    LaunchedEffect(desktopImageLoader) {
        if (DesktopResidentMemory.supported) {
            DesktopMemoryGuard(
                trimImageCache = { desktopImageLoader?.memoryCache?.clear() },
                trimFrameCache = AnimatedFrameBytesCache::trimSoft,
            ).run()
        }
    }

    // Sentry first: its uncaught-exception handler must be installed before
    // CrashReporter, so hard crashes reach both (CrashReporter chains to previous).
    com.r3ap3redit.anisurgex.data.services.SentryReporter.init()

    CrashReporter.init(
        backendUrl = BuildConfig.CRASH_REPORTER_URL,
        appName = BuildConfig.CRASH_REPORTER_APP_NAME,
        apiKey = BuildConfig.CRASH_REPORTER_API_KEY.ifBlank { null }
    )
    fun exitWithCleanup() {
        DiscordRichPresenceManager.shutdown()
        exitApplication()
    }

    // Open as a comfortably sized, centred window (a full-screen layout looked oversized) with
    // NATIVE OS window decorations — the system titlebar provides − □ × outside the app, and all
    // in-app window chrome no-ops via [usesNativeWindowDecorations]. Users can still maximize.
    val windowState = rememberWindowState(
        placement = WindowPlacement.Floating,
        position = androidx.compose.ui.window.WindowPosition(androidx.compose.ui.Alignment.Center),
        size = androidx.compose.ui.unit.DpSize(1280.dp, 820.dp),
    )
    val keyNavigation = remember { DesktopKeyNavigation() }
    Window(
        onCloseRequest = ::exitWithCleanup,
        title = "Mizuki",
        state = windowState,
        undecorated = false,
        // Avoid a bright system chrome flash before Compose paints (Linux AWT).
        transparent = false,
        icon = painterResource(Res.drawable.logo),
        onKeyEvent = { event -> keyNavigation.handle(event, DesktopInputBridge::requestNavigation) },
    ) {
        // Paint the AWT content pane dark ASAP so the first frame isn't white.
        try {
            window.contentPane.background = java.awt.Color(0x0A, 0x0A, 0x0A)
            window.background = java.awt.Color(0x0A, 0x0A, 0x0A)
        } catch (_: Exception) {
        }
        DisposableEffect(window) {
            val detach = DesktopInputBridge.attach(window)
            val focusListener = object : java.awt.event.WindowAdapter() {
                override fun windowLostFocus(event: java.awt.event.WindowEvent) {
                    keyNavigation.reset()
                }
            }
            window.addWindowFocusListener(focusListener)
            onDispose {
                detach()
                keyNavigation.reset()
                window.removeWindowFocusListener(focusListener)
            }
        }
        CompositionLocalProvider(
            LocalWindowScope provides this,
            LocalWindowState provides windowState
        ) {
            // Scale UI density with window width. 1.2× at 1920px: noticeably roomier
            // than the original 1280 window without blowing up chat/buttons. Capped so
            // smaller windows still show real content.
            val baseDensity = LocalDensity.current
            val uiScale = (windowState.size.width / 1600.dp).coerceIn(1f, 1.2f)
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density * uiScale, baseDensity.fontScale),
            ) {
                App(onAppExit = ::exitWithCleanup)
            }
        }
    }
}
