package com.r3ap3redit.anisurgex.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.r3ap3redit.anisurgex.MainActivity

/**
 * Keeps the process eligible for background work while MAL / AniList / library import sync runs.
 * Actual progress is posted via [com.r3ap3redit.anisurgex.platform.updateSyncProgressNotification].
 *
 * Android 15+ dataSync FGS timeout: implement [onTimeout] and call [stopSelf] immediately.
 */
class SyncService : Service() {

    private companion object {
        const val NOTIFICATION_ID = 1004
        const val CHANNEL_ID = "anisurge_sync"
        const val WAKE_LOCK_TIMEOUT_MS = 30L * 60L * 1000L // syncs should not need 6h
    }

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Anisurge::SyncWakeLock",
        ).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        run {
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Library sync",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Progress for MAL, AniList, and library import"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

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

        val placeholder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle("Sync in progress")
            .setContentText("This may take a while…")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    placeholder,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, placeholder)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            manager.notify(NOTIFICATION_ID, placeholder)
            stopSelfSafely()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelfSafely()
    }

    @Deprecated("Deprecated in Java")
    override fun onTimeout(startId: Int) {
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

    override fun onBind(intent: Intent?): IBinder? = null
}
