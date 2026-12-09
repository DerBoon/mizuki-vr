package com.r3ap3redit.anisurgex

import androidx.core.net.toUri
import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import com.r3ap3redit.anisurgex.notifications.NotificationChannels
import com.r3ap3redit.anisurgex.notifications.NotificationIntentParser
import com.r3ap3redit.anisurgex.notifications.NotificationTopicManager
import com.r3ap3redit.anisurgex.navigation.NotificationLaunch
import com.r3ap3redit.anisurgex.platform.androidAppContext
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager
// AppComponent used for FCM ensure-on-resume

/**
 * [FragmentActivity] (not AppCompatActivity) so BiometricPrompt works without requiring
 * Theme.AppCompat — the app uses Theme.Material.NoActionBar for Compose.
 */
class MainActivity : FragmentActivity() {
    private var notificationLaunch by mutableStateOf<NotificationLaunch?>(null)
    private var skipSplash by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            initNotificationTopics()
        } else {
            openAppNotificationSettings()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidAppContext = applicationContext
        FileKit.init(this)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        NotificationChannels.createAll(this)
        initNotificationTopics()
        val parsedLaunch = NotificationIntentParser.parse(intent)
        notificationLaunch = parsedLaunch
        skipSplash = NotificationIntentParser.shouldSkipSplash(intent, savedInstanceState)
        android.util.Log.d(
            "MainActivity",
            "onCreate data=${intent?.data} skipSplash=$skipSplash " +
                "anime=${parsedLaunch?.animeId} ep=${parsedLaunch?.episodeNumber} " +
                "type=${parsedLaunch?.type} messageId=${parsedLaunch?.messageId} " +
                "actionUrl=${parsedLaunch?.actionUrl}",
        )
        handleTrackingDeepLink(intent)
        DiscordRichPresenceManager.handleOAuthCallback(intent.data)

        setContent {
            App(
                skipSplash = skipSplash,
                notificationLaunch = notificationLaunch,
                onNotificationLaunchConsumed = { notificationLaunch = null },
                onAppExit = { finishAffinity() },
            )
        }

        window.decorView.post {
            showNotificationPromptIfNeeded()
        }
    }

    override fun onResume() {
        super.onResume()
        // Warm resume / return from background: re-check FCM registration if logged in.
        lifecycleScope.launch {
            ensureFcmRegisteredIfLoggedIn()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DiscordRichPresenceManager.handleOAuthCallback(intent.data)
        val parsed = NotificationIntentParser.parse(intent)
        android.util.Log.d(
            "MainActivity",
            "onNewIntent data=${intent.data} anime=${parsed?.animeId} ep=${parsed?.episodeNumber} " +
                "type=${parsed?.type} messageId=${parsed?.messageId} actionUrl=${parsed?.actionUrl}",
        )
        // App already running — don't re-play splash video; still apply deep link.
        skipSplash = true
        notificationLaunch = parsed
        handleTrackingDeepLink(intent)
    }

    private suspend fun ensureFcmRegisteredIfLoggedIn() {
        val session = AppComponent.sessionStore.get() ?: return
        if (session.anisurgeToken.isNullOrBlank()) return
        val settings = AppComponent.settingsStore
        AppComponent.notificationService.ensureRegisteredOnAppOpen(
            enabled = settings.notificationsEnabledFlow.first(),
            newEpisodes = settings.notificationsNewEpisodeFlow.first(),
            reminderMinutes = settings.notificationReminderMinutesFlow.first(),
            force = false,
        )
    }

    private fun handleTrackingDeepLink(intent: Intent) {
        val data = intent.data ?: return
        // App scheme is anisurgex:// after rebrand; accept legacy anisurge:// too.
        val scheme = data.scheme?.lowercase() ?: return
        if (scheme != "anisurgex" && scheme != "anisurge") return
        lifecycleScope.launch {
            when (data.host) {
                "mal" -> {
                    if (!com.r3ap3redit.anisurgex.data.services.TrackerLinkAttempt.consume("mal")) return@launch
                    val accessToken = data.getQueryParameter("access_token") ?: return@launch
                    val refreshToken = data.getQueryParameter("refresh_token") ?: ""
                    val expiresIn = data.getQueryParameter("expires_in")?.toLongOrNull() ?: 0L
                    AppComponent.settingsStore.saveMalTokens(accessToken, refreshToken, expiresIn)
                    try {
                        val username: String? = AppComponent.trackingService.fetchMalUsername()
                        if (username != null) AppComponent.settingsStore.saveMalUsername(username)
                    } catch (_: Exception) {}
                    AppComponent.integrationsSyncService.pushFromLocal()
                    AppComponent.trackingLinkedFlow.tryEmit(Unit)
                }
                "mal-linked" -> {
                    AppComponent.integrationsSyncService.restoreFromServer()
                    AppComponent.trackingLinkedFlow.tryEmit(Unit)
                }
                "anilist" -> {
                    if (!com.r3ap3redit.anisurgex.data.services.TrackerLinkAttempt.consume("anilist")) return@launch
                    val accessToken = data.getQueryParameter("access_token") ?: return@launch
                    val expiresIn = data.getQueryParameter("expires_in")?.toLongOrNull() ?: 0L
                    AppComponent.settingsStore.saveAnilistTokens(accessToken, expiresIn)
                    try {
                        val username: String? = AppComponent.trackingService.fetchAnilistUsername()
                        if (username != null) AppComponent.settingsStore.saveAnilistUsername(username)
                    } catch (_: Exception) {}
                    AppComponent.integrationsSyncService.pushFromLocal()
                    AppComponent.trackingLinkedFlow.tryEmit(Unit)
                }
                "anilist-linked" -> {
                    AppComponent.integrationsSyncService.restoreFromServer()
                    AppComponent.trackingLinkedFlow.tryEmit(Unit)
                }
                "lunar" -> {
                    if (!com.r3ap3redit.anisurgex.data.services.TrackerLinkAttempt.consume("lunar")) return@launch
                    val accessToken = data.getQueryParameter("access_token") ?: return@launch
                    val refreshToken = data.getQueryParameter("refresh_token") ?: ""
                    val expiresIn = data.getQueryParameter("expires_in")?.toLongOrNull() ?: 0L
                    AppComponent.settingsStore.saveLunarTokens(accessToken, refreshToken, expiresIn)
                    try {
                        val profile = AppComponent.trackingService.fetchLunarProfile(accessToken)
                        if (profile != null) {
                            AppComponent.settingsStore.saveLunarUsernameAndId(profile.username, profile.userId)
                        }
                    } catch (_: Exception) {}
                    AppComponent.integrationsSyncService.pushFromLocal()
                    AppComponent.trackingLinkedFlow.tryEmit(Unit)
                }
            }
        }
    }

    private fun initNotificationTopics() {
        lifecycleScope.launch {
            val enabled = AppComponent.settingsStore.notificationsEnabledFlow.first()
            if (enabled) {
                NotificationTopicManager.subscribeToDefaultTopics()
            }
        }
    }

    private fun showNotificationPromptIfNeeded() {
        if (isAndroidTvPlatform || hasNotificationPermission()) return

        AlertDialog.Builder(this)
            .setTitle("Turn on notifications")
            .setMessage("Allow Mizuki to notify you about new episodes, announcements, and download progress.")
            .setPositiveButton("Turn on") { _, _ ->
                requestOrOpenNotificationPermission()
            }
            .setNegativeButton("Not now", null)
            .show()
    }

    private fun hasNotificationPermission(): Boolean {
        val appNotificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
        val runtimePermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        return appNotificationsEnabled && runtimePermissionGranted
    }

    private fun requestOrOpenNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        val intent = run {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        }

        runCatching { startActivity(intent) }
    }
}
