package com.r3ap3redit.anisurgex.platform
import com.r3ap3redit.anisurgex.BuildConfig
import okio.Sink
import okio.Source
import okio.sink
import okio.source
import okio.buffer
import java.io.File
import java.util.UUID
import java.awt.Cursor
import java.awt.EventQueue
import java.awt.Toolkit
import java.awt.image.BufferedImage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState

/** Desktop-only: provides the WindowState so composables can drive window placement. */
val LocalWindowState = staticCompositionLocalOf<WindowState> {
    error("LocalWindowState not provided — did you forget to provide it in main.kt?")
}

actual val isDesktopPlatform: Boolean = true
actual val isAndroidPlatform: Boolean = false
actual val isAndroidTvPlatform: Boolean = false
actual val isQuestBuild: Boolean = false

/** OS titlebar draws − □ × — all in-app window chrome must no-op. */
actual val usesNativeWindowDecorations: Boolean = true
actual val desktopMouseNavEvents: kotlinx.coroutines.flow.Flow<DesktopMouseNav> = DesktopInputBridge.events
private val desktopOsName: String = System.getProperty("os.name").lowercase()
private val desktopArchName: String = System.getProperty("os.arch").lowercase()

actual val PlatformName: String = when {
    "windows" in desktopOsName -> "Windows"
    "linux" in desktopOsName   -> "Linux"
    "mac" in desktopOsName     -> "macOS"
    else                        -> "Desktop"
}
actual val UpdatePlatform: String = when {
    "windows" in desktopOsName -> "windows"
    "linux" in desktopOsName   -> "linux"
    "mac" in desktopOsName     -> "macos"
    else                        -> "desktop"
}
actual val UpdateVariant: String = "desktop"
actual val UpdateFileKey: String = when {
    "windows" in desktopOsName && ("64" in desktopArchName || "amd64" in desktopArchName) -> "x64-installer"
    "linux" in desktopOsName && ("64" in desktopArchName || "amd64" in desktopArchName) -> "x64-appimage"
    "mac" in desktopOsName && ("aarch64" in desktopArchName || "arm64" in desktopArchName) -> "arm64-dmg"
    "mac" in desktopOsName -> "x64-dmg"
    else -> "default"
}

actual val AppVersion: String by lazy {
    // Priority 1: System property set by jpackage launcher (Windows/Linux/macOS)
    System.getProperty("jpackage.app-version") 
        // Priority 2: Linux AppImage metadata
        ?: System.getenv("APPIMAGE_VERSION")
        // Fallback: Internal build metadata (IDE/Dev)
        ?: BuildConfig.APP_VERSION
}

actual val AppBuildNumber: Int by lazy {
    // If we have a jpackage version, it might be in format 1.0.0+1
    val fullVersion = System.getProperty("jpackage.app-version") ?: ""
    if ("+" in fullVersion) {
        fullVersion.substringAfterLast("+").toIntOrNull() ?: BuildConfig.APP_BUILD_NUMBER
    } else {
        BuildConfig.APP_BUILD_NUMBER
    }
}

@Composable
actual fun LockScreenOrientation(landscape: Boolean) {
    // Desktop manages its own window fullscreen elsewhere
}

@Composable
actual fun LockScreenOrientation(mode: ScreenOrientationMode) {
    // Desktop manages its own window fullscreen elsewhere
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val dispatcher = LocalAppBackDispatcher.current ?: return
    val currentEnabled by androidx.compose.runtime.rememberUpdatedState(enabled)
    val currentOnBack by androidx.compose.runtime.rememberUpdatedState(onBack)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(dispatcher, lifecycleOwner) {
        val unregister = dispatcher.register(
            enabled = {
                currentEnabled && lifecycleOwner.lifecycle.currentState
                    .isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            },
            onBack = { currentOnBack() },
        )
        onDispose { unregister() }
    }
}

@Composable
actual fun SyncFullscreen(isFullscreen: Boolean) {
    val windowState = LocalWindowState.current
    var previousPlacement by remember { mutableStateOf<WindowPlacement?>(null) }
    var enteredFullscreenViaPlayer by remember { mutableStateOf(false) }

    LaunchedEffect(isFullscreen) {
        if (isFullscreen) {
            if (windowState.placement != WindowPlacement.Fullscreen) {
                previousPlacement = windowState.placement
                enteredFullscreenViaPlayer = true
                windowState.placement = WindowPlacement.Fullscreen
            }
            return@LaunchedEffect
        }

        if (enteredFullscreenViaPlayer && windowState.placement == WindowPlacement.Fullscreen) {
            windowState.placement = previousPlacement ?: WindowPlacement.Floating
        }
        enteredFullscreenViaPlayer = false
        previousPlacement = null
    }
}

@Composable
actual fun SyncCursorHidden(hidden: Boolean) {
    val window = LocalWindowScope.current.window
    val defaultCursor = remember { Cursor.getDefaultCursor() }
    // Transparent cursor kept only for rare callers that still pass hidden=true;
    // player UI always passes false so the pointer stays usable over menus.
    val transparentCursor = remember {
        val img = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)
        Toolkit.getDefaultToolkit().createCustomCursor(img, java.awt.Point(0, 0), "transparent")
    }

    fun applyCursorRecursively(container: java.awt.Container, cursor: Cursor) {
        try {
            container.cursor = cursor
            if (container is javax.swing.RootPaneContainer) {
                container.rootPane?.cursor = cursor
                container.contentPane?.cursor = cursor
                container.glassPane?.cursor = cursor
            }
            for (child in container.components) {
                child.cursor = cursor
                if (child is java.awt.Container) applyCursorRecursively(child, cursor)
            }
        } catch (_: Exception) {
        }
    }

    fun apply(cursor: Cursor) {
        EventQueue.invokeLater {
            try {
                window.cursor = cursor
                applyCursorRecursively(window, cursor)
                EventQueue.invokeLater {
                    window.cursor = cursor
                    applyCursorRecursively(window, cursor)
                }
            } catch (_: Exception) {
            }
        }
    }

    // Always restore default on enter/leave so a stuck transparent cursor from an
    // older session/build cannot survive into settings sheets.
    DisposableEffect(hidden, window) {
        apply(if (hidden) transparentCursor else defaultCursor)
        onDispose {
            apply(defaultCursor)
        }
    }

    LaunchedEffect(hidden, window) {
        // Force-visible path: keep re-asserting default so Skia/AWT cannot leave a
        // blank pointer after chrome auto-hide or overlay open.
        if (!hidden) {
            apply(defaultCursor)
            kotlinx.coroutines.delay(50)
            apply(defaultCursor)
            kotlinx.coroutines.delay(200)
            apply(defaultCursor)
            return@LaunchedEffect
        }
        apply(transparentCursor)
    }
}

internal actual fun internalOpenUrl(url: String) {
    val os = System.getProperty("os.name").lowercase()
    try {
        if (java.awt.Desktop.isDesktopSupported()) {
            java.awt.Desktop.getDesktop().browse(java.net.URI(url))
        } else if ("linux" in os) {
            Runtime.getRuntime().exec(arrayOf("xdg-open", url))
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}




actual fun isFolderWritable(path: String): Boolean {
    if (path.isBlank()) return true
    val file = java.io.File(path)
    return try {
        if (!file.exists()) {
            file.parentFile?.canWrite() ?: true
        } else {
            file.isDirectory && file.canWrite()
        }
    } catch (e: Exception) {
        false
    }
}

private var desktopTrayIcon: java.awt.TrayIcon? = null
private var desktopTrayInitialized = false

private fun ensureDesktopTray(): java.awt.TrayIcon? {
    if (desktopTrayInitialized) return desktopTrayIcon
    desktopTrayInitialized = true
    return try {
        if (!java.awt.GraphicsEnvironment.isHeadless() && java.awt.SystemTray.isSupported()) {
            val tray = java.awt.SystemTray.getSystemTray()
            val img = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB).apply {
                val g = createGraphics()
                g.color = java.awt.Color(91, 92, 240)
                g.fillOval(0, 0, 16, 16)
                g.dispose()
            }
            val icon = java.awt.TrayIcon(img, "Mizuki").apply {
                isImageAutoSize = true
            }
            tray.add(icon)
            desktopTrayIcon = icon
            icon
        } else {
            null
        }
    } catch (e: Exception) {
        println("[DesktopNotif] Tray initialization error: ${e.message}")
        null
    }
}

actual fun postLocalChatNotification(
    title: String,
    body: String,
    messageId: String?,
    type: String,
) {
    println("[ChatNotif] $type $title — $body (msg=$messageId)")
    val safeTitle = title.trim().ifBlank { "Community Chat" }
    val safeBody = body.trim().ifBlank { "New message" }

    val trayIcon = ensureDesktopTray()
    if (trayIcon != null) {
        try {
            trayIcon.displayMessage(safeTitle, safeBody, java.awt.TrayIcon.MessageType.INFO)
            return
        } catch (e: Exception) {
            println("[DesktopNotif] Tray display error: ${e.message}")
        }
    }

    val os = System.getProperty("os.name").orEmpty().lowercase()
    try {
        when {
            "linux" in os -> {
                ProcessBuilder("notify-send", safeTitle, safeBody, "-a", "Mizuki").start()
            }
            "mac" in os -> {
                val script = "display notification \"${safeBody.replace("\"", "\\\"")}\" with title \"${safeTitle.replace("\"", "\\\"")}\""
                ProcessBuilder("osascript", "-e", script).start()
            }
        }
    } catch (e: Exception) {
        println("[DesktopNotif] OS notify fallback error: ${e.message}")
    }
}

actual fun updateDownloadNotification(activeTasksCount: Int, totalProgress: Float, isInitial: Boolean) {
    // Desktop notifications could be added here if needed, but for now no-op
}

actual fun clearDownloadNotification() {
    // No-op for desktop
}

actual fun updateSyncProgressNotification(
    title: String,
    statusText: String,
    progressCurrent: Int,
    progressMax: Int,
) {
}

actual fun clearSyncProgressNotification() {
}

actual fun persistFolderPermission(path: String) {
    // No-op for desktop
}

actual object KmpFileSystem {
    actual fun exists(path: String): Boolean = File(path).exists()
    actual fun createDirectories(path: String, mustCreate: Boolean) {
        val f = File(path)
        if (!f.exists()) f.mkdirs()
    }
    actual fun source(path: String): okio.Source = File(path).source()
    actual fun sink(path: String, append: Boolean): Sink = File(path).sink(append)
    actual fun delete(path: String, mustExist: Boolean) {
        File(path).delete()
    }
    actual fun write(path: String, data: ByteArray) {
        File(path).writeBytes(data)
    }

    actual fun listDir(path: String): List<String> {
        return File(path).listFiles()?.map { it.name } ?: emptyList()
    }
}

actual fun startNotificationListenerService() {
    // No-op on desktop
}

actual fun stopNotificationListenerService() {
    // No-op on desktop
}

actual suspend fun getPushNotificationToken(): String? = null

actual fun deviceSessionMeta(): DeviceSessionMeta {
    val osName = System.getProperty("os.name") ?: "Desktop"
    val osVersion = System.getProperty("os.version") ?: ""
    val os = if (osVersion.isBlank()) osName else "$osName $osVersion"
    val host = runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrNull()
        ?.takeIf { it.isNotBlank() && it != "localhost" }
    val name = host?.let { "Desktop ($it)" } ?: "Desktop"
    return DeviceSessionMeta(deviceName = name.take(120), os = os.take(80))
}

actual fun randomInstallUuid(): String = UUID.randomUUID().toString()

actual fun analyticsPingOs(): String? =
    "${System.getProperty("os.name")} ${System.getProperty("os.arch")}".trim().take(128)


