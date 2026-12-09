package com.r3ap3redit.anisurgex.platform
import androidx.compose.runtime.Composable
import okio.Sink
import okio.Source

expect val isDesktopPlatform: Boolean
expect val isAndroidPlatform: Boolean
expect val isAndroidTvPlatform: Boolean

/**
 * True for the Meta Quest build (`quest` product flavor). Used to hide features that
 * make no sense on a headset: Cast, brightness gesture, external players.
 */
expect val isQuestBuild: Boolean

/**
 * Keyboard type for password fields. On Quest the system keyboard does not deliver input to
 * password-type fields inside the embedded panel, so a plain text keyboard is used there
 * (the field is still masked via PasswordVisualTransformation).
 */
/**
 * Masks password input. On Quest a plain bullet mask is used instead of
 * PasswordVisualTransformation: the latter marks the field as a password field for the
 * system (secure input / autofill), and the Quest keyboard then doesn't type into the
 * embedded panel.
 */
fun passwordVisualTransformation(): androidx.compose.ui.text.input.VisualTransformation =
    if (isQuestBuild) BulletMaskTransformation
    else androidx.compose.ui.text.input.PasswordVisualTransformation()

private object BulletMaskTransformation : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText =
        androidx.compose.ui.text.input.TransformedText(
            androidx.compose.ui.text.AnnotatedString("\u2022".repeat(text.text.length)),
            androidx.compose.ui.text.input.OffsetMapping.Identity,
        )
}

val passwordKeyboardType: androidx.compose.ui.text.input.KeyboardType
    get() = if (isQuestBuild) androidx.compose.ui.text.input.KeyboardType.Text
    else androidx.compose.ui.text.input.KeyboardType.Password

/**
 * True when the OS window manager draws the titlebar (minimize / maximize / close).
 * In-app window chrome (DesktopTitleBar, WindowManagementButtons, drag areas) no-ops
 * so the native − □ × are not duplicated inside the app.
 */
expect val usesNativeWindowDecorations: Boolean

/** Navigation intents from desktop-only input: 8-button mice (back/forward thumbs). */
enum class DesktopMouseNav { Back, Forward }

/** Collected by the app root; empty on non-desktop platforms. */
expect val desktopMouseNavEvents: kotlinx.coroutines.flow.Flow<DesktopMouseNav>
expect val PlatformName: String
expect val AppVersion: String
expect val AppBuildNumber: Int
expect val UpdatePlatform: String
expect val UpdateVariant: String
expect val UpdateFileKey: String

/** Random UUID string persisted once per install for anonymous usage metrics. */
expect fun randomInstallUuid(): String

/** Short OS descriptor for optional analytics ping body (max 128 chars on server). */
expect fun analyticsPingOs(): String?

enum class ScreenOrientationMode {
    Portrait,
    Landscape,
    User,
}

/** Requests orientation on Android, ignored/different on desktop */
@Composable
expect fun LockScreenOrientation(landscape: Boolean)

@Composable
expect fun LockScreenOrientation(mode: ScreenOrientationMode)

/** Intercepts Android hardware Back or desktop keyboard/mouse Back. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Syncs app fullscreen state with window-level fullscreen on desktop */
@Composable
expect fun SyncFullscreen(isFullscreen: Boolean)

/** Desktop-only: hides/shows OS cursor (no-op on Android). */
@Composable
expect fun SyncCursorHidden(hidden: Boolean)

/** Opens a URL in the platform's default browser */
fun openUrl(url: String) {
    internalOpenUrl(url)
}


/** Returns true if the app has permission to write and create files in the given directory. */
expect fun isFolderWritable(path: String): Boolean

/** Persists terminal-level (scoped) directory permissions on Android, no-op elsewhere. */
expect fun persistFolderPermission(path: String)

/** Updates a system notification with the current download progress (Android only, no-op elsewhere) */
expect fun updateDownloadNotification(
    activeTasksCount: Int,
    totalProgress: Float,
    isInitial: Boolean = false
)

/** Clears the download notification when all tasks are finished or cancelled */
expect fun clearDownloadNotification()

/**
 * Local system notification for community chat (reply / mention) while the chat screen
 * is not open. No-op on desktop/iOS until platform trays are wired.
 */
expect fun postLocalChatNotification(
    title: String,
    body: String,
    messageId: String? = null,
    type: String = "CHAT_MENTION",
)

/**
 * Ongoing system notification while list sync runs (Android).
 * [progressMax] 0 = indeterminate progress; else shows a determinate bar.
 * [statusText] is shown as the main body (current title, counts, server messages).
 */
expect fun updateSyncProgressNotification(
    title: String,
    statusText: String,
    progressCurrent: Int,
    progressMax: Int,
)

/** Dismisses the sync notification and stops the sync foreground session (Android). */
expect fun clearSyncProgressNotification()

/** Bridge for file operations that handles URIs on Android and standard paths elsewhere. */
expect object KmpFileSystem {
    fun exists(path: String): Boolean
    fun createDirectories(path: String, mustCreate: Boolean = false)
    fun sink(path: String, append: Boolean = false): Sink
    fun source(path: String): okio.Source
    fun delete(path: String, mustExist: Boolean = false)
    fun write(path: String, data: ByteArray)
    fun listDir(path: String): List<String>
}

/** Converts a raw technical path into a human-friendly display string. */
fun formatDisplayPath(path: String): String {
    if (path.isBlank()) return "Default Downloads"
    
    var display = path
    
    // URI-aware display for Android SAF
    if (display.startsWith("content://")) {
        val decoded = display.replace("%3A", ":").replace("%2F", "/")
        val segments = decoded.split(":")
        display = if (segments.size > 1) {
            val lastPath = segments.last()
            if (display.contains("com.android.externalstorage.documents")) {
                val root = segments[segments.size - 2].substringAfterLast("/")
                if (root == "primary") "Internal Storage > $lastPath"
                else "SD Card ($root) > $lastPath"
            } else lastPath
        } else {
            decoded.substringAfterLast("/")
        }
    } else {
        // Android common paths
        if (display.startsWith("/storage/emulated/0")) {
            display = display.replace("/storage/emulated/0/Download", "Downloads")
            display = display.replace("/storage/emulated/0", "Internal Storage")
        }
        // SD card paths
        val sdCardPattern = Regex("^/storage/([A-F0-9]{4}-[A-F0-9]{4})")
        sdCardPattern.find(display)?.let { match ->
            display = display.replace(match.value, "SD Card")
        }
    }
    
    return display.trim('/').replace("/", " > ")
}

internal expect fun internalOpenUrl(url: String)

/** Subscribes to FCM notification topics (Android only, no-op on desktop). */
expect fun startNotificationListenerService()

/** Unsubscribes from FCM notification topics (Android only, no-op on desktop). */
expect fun stopNotificationListenerService()

/** Current FCM token on Android phone; null on unsupported platforms. */
expect suspend fun getPushNotificationToken(): String?

/** Human-readable device label + OS for BFF login sessions (no GPS). */
data class DeviceSessionMeta(
    val deviceName: String,
    val os: String,
)

expect fun deviceSessionMeta(): DeviceSessionMeta


