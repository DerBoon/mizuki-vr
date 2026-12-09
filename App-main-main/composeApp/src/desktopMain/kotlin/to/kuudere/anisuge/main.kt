package com.r3ap3redit.anisurgex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.r3ap3redit.anisurgex.platform.LocalWindowScope
import com.r3ap3redit.anisurgex.platform.LocalWindowState
import com.r3ap3redit.anisurgex.platform.forceInitialFloatingWindow
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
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

fun main() = application {
    // CRITICAL: mpv requires LC_NUMERIC=C. Set it at the very start,
    // before any native libraries are loaded. If this isn't set before
    // LibMpv.load() or mpv_create(), mpv fails with "Non-C locale detected".
    forceLocaleC()

    System.setProperty("compose.interop.blending", "true")
    CrashReporter.init(
        backendUrl = BuildConfig.CRASH_REPORTER_URL,
        appName = BuildConfig.CRASH_REPORTER_APP_NAME,
        apiKey = BuildConfig.CRASH_REPORTER_API_KEY.ifBlank { null }
    )
    fun exitWithCleanup() {
        DiscordRichPresenceManager.shutdown()
        exitApplication()
    }

    // Always start floating 1280×800 centered — never use the first-frame size if
    // Windows/jpackage opened the window already work-area sized (looks "maximized"
    // and breaks minimize / restore).
    val windowState = rememberWindowState(
        placement = WindowPlacement.Floating,
        position = WindowPosition.Aligned(Alignment.Center),
        size = DpSize(1280.dp, 800.dp),
    )
    Window(
        onCloseRequest = ::exitWithCleanup,
        title = "Mizuki",
        state = windowState,
        undecorated = true,
        // Avoid a bright system chrome flash before Compose paints (Linux AWT).
        transparent = false,
        icon = painterResource(Res.drawable.logo)
    ) {
        // Paint the AWT content pane dark ASAP so the first frame isn't white.
        try {
            window.contentPane.background = java.awt.Color(0x0A, 0x0A, 0x0A)
            window.background = java.awt.Color(0x0A, 0x0A, 0x0A)
        } catch (_: Exception) {
        }
        LaunchedEffect(Unit) {
            try {
                forceInitialFloatingWindow(window, windowState, preferredWidth = 1280, preferredHeight = 800)
            } catch (_: Exception) {
            }
        }
        CompositionLocalProvider(
            LocalWindowScope provides this,
            LocalWindowState provides windowState
        ) {
            App(onAppExit = ::exitWithCleanup)
        }
    }
}
