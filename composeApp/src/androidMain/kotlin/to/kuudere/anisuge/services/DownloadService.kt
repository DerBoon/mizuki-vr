package com.r3ap3redit.anisurgex.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.r3ap3redit.anisurgex.MainActivity
import com.r3ap3redit.anisurgex.utils.DownloadManager

/**
 * Foreground service (type [ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC]) that keeps
 * download progress visible while the app is backgrounded.
 *
 * Android requires [startForeground] within a few seconds of
 * [Context.startForegroundService]. We promote in [onCreate] immediately so slow
 * [onStartCommand] work (or process load) cannot trip
 * [android.app.RemoteServiceException.ForegroundServiceDidNotStartInTimeException].
 *
 * Android 15+ also enforces a dataSync FGS time quota; [onTimeout] must [stopSelf] quickly.
 */
class DownloadService : Service() {
    internal companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "anisurge_downloads"
        const val TIMEOUT_NOTIF_ID = 1002
        const val WAKE_LOCK_TIMEOUT_MS = 6L * 60L * 60L * 1000L

        /** How long to stop asking for a foreground service after the system refused one. */
        const val PROMOTE_BACKOFF_MS = 15L * 60L * 1000L

        /**
         * True while the service is alive and therefore already promoted. Callers use this to
         * avoid re-arming a fresh startForegroundService() contract on every progress tick,
         * which is what produced ForegroundServiceDidNotStartInTimeException.
         */
        @Volatile var running = false

        /** Wall-clock cutoff below which startForegroundService() must not be called. */
        @Volatile var blockedUntilMs = 0L
    }

    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile private var promoted = false

    /** Set when the FGS contract cannot be honoured; cleared once the system allows it again. */
    private var promoteBlockedUntilMs = 0L

    override fun onCreate() {
        super.onCreate()
        running = true
        // MUST be first: system timer starts at startForegroundService(), not onStartCommand.
        createChannelIfNeeded()
        promoteToForeground(count = 0, progress = 0f, indeterminate = true)

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock =
            powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Anisurge::DownloadWakeLock").apply {
                setReferenceCounted(false)
                runCatching { acquire(WAKE_LOCK_TIMEOUT_MS) }
            }
    }

    override fun onDestroy() {
        promoted = false
        running = false
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Always re-promote (updates notification; also covers restart without onCreate edge cases).
        val count = intent?.getIntExtra("count", 1) ?: 1
        val prog = intent?.getFloatExtra("progress", 0f) ?: 0f
        promoteToForeground(count = count, progress = prog, indeterminate = prog <= 0f)

        wakeLock?.let { lock ->
            if (!lock.isHeld) {
                runCatching { lock.acquire(WAKE_LOCK_TIMEOUT_MS) }
            }
        }
        return START_NOT_STICKY
    }

    /**
     * Promote / refresh FGS notification. Safe to call repeatedly.
     * Never returns without having attempted startForeground when [promoted] is still false.
     */
    private fun promoteToForeground(count: Int, progress: Float, indeterminate: Boolean) {
        createChannelIfNeeded()
        val progressInt = (progress * 100).toInt().coerceIn(0, 100)
        val contentTitle = when {
            count <= 0 -> "Preparing download…"
            count == 1 -> "Downloading Anime"
            else -> "Downloading $count items"
        }
        val contentText = when {
            count <= 0 -> "Starting…"
            indeterminate || progressInt <= 0 -> "Preparing…"
            else -> "$progressInt% total progress"
        }
        val notification = buildOngoingNotification(contentTitle, contentText, progressInt, indeterminate || progressInt <= 0)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            promoted = true
        } catch (typeEx: Exception) {
            // Type-specific start can fail (quota / restriction). Fall back to plain FGS once
            // so we still satisfy startForegroundService contract, then stop if needed.
            typeEx.printStackTrace()
            try {
                startForeground(NOTIFICATION_ID, notification)
                promoted = true
            } catch (e: Exception) {
                e.printStackTrace()
                // Promotion is impossible right now (quota / restriction). Block further
                // startForegroundService() calls so the system deadline cannot expire on us.
                blockedUntilMs = System.currentTimeMillis() + PROMOTE_BACKOFF_MS
                // Last resort: post normal notification and exit — only after we tried startForeground.
                runCatching {
                    (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                        .notify(NOTIFICATION_ID, notification)
                }
                stopSelfSafely()
            }
        }
    }

    private fun buildOngoingNotification(
        title: String,
        text: String,
        progressInt: Int,
        indeterminate: Boolean,
    ): Notification {
        val launch = Intent(this, MainActivity::class.java).apply {
            setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = android.app.PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            launch,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                run {
                    android.app.PendingIntent.FLAG_IMMUTABLE
                },
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(100, progressInt, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Android 15+ (API 35): dataSync FGS hit its time limit. Must stop within a few seconds.
     */
    override fun onTimeout(startId: Int, fgsType: Int) {
        handleFgsTimeout()
    }

    @Deprecated("Deprecated in Java")
    override fun onTimeout(startId: Int) {
        handleFgsTimeout()
    }

    private fun handleFgsTimeout() {
        runCatching {
            DownloadManager.pauseAllActiveDownloads(
                statusMessage = "Paused — system limit, tap Resume",
            )
        }
        // The dataSync quota is exhausted; restarting the FGS would crash on the deadline.
        blockedUntilMs = System.currentTimeMillis() + PROMOTE_BACKOFF_MS
        postTimeoutNotification()
        stopSelfSafely()
    }

    private fun stopSelfSafely() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        releaseWakeLock()
        stopSelf()
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            runCatching {
                if (it.isHeld) it.release()
            }
        }
        wakeLock = null
    }

    private fun postTimeoutNotification() {
        createChannelIfNeeded()
        val launch = Intent(this, MainActivity::class.java).apply {
            setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = android.app.PendingIntent.getActivity(
            this,
            TIMEOUT_NOTIF_ID,
            launch,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                run {
                    android.app.PendingIntent.FLAG_IMMUTABLE
                },
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle("Downloads paused")
            .setContentText("Android stopped background downloads after the time limit. Open the app and tap Resume.")
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(TIMEOUT_NOTIF_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannelIfNeeded() {
        run {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Active Downloads",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Shows progress of active anime downloads"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
