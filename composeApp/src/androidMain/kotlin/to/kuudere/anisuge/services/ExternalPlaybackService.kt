package com.r3ap3redit.anisurgex.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.r3ap3redit.anisurgex.MainActivity
import com.r3ap3redit.anisurgex.player.StreamProxy

/**
 * Keeps Mizuki alive while an external player / cast app pulls the stream through the
 * local proxy (127.0.0.1). Without it the cached-app freezer or the background CPU limit
 * kills the proxy a few minutes after Mizuki leaves the foreground and playback stalls.
 *
 * Foreground type mediaPlayback + partial wake lock + Wi-Fi lock (screen off).
 * Stops itself when the proxy has been idle for [IDLE_TIMEOUT_MS], or via the notification action.
 */
class ExternalPlaybackService : Service() {
    companion object {
        private const val TAG = "ExternalPlayback"
        private const val NOTIFICATION_ID = 1101
        private const val CHANNEL_ID = "anisurge_external_playback"
        private const val ACTION_STOP = "com.r3ap3redit.anisurgex.action.STOP_EXTERNAL_PLAYBACK"
        private const val EXTRA_TITLE = "title"
        private const val IDLE_TIMEOUT_MS = 15L * 60L * 1000L
        private const val CHECK_INTERVAL_MS = 30L * 1000L
        private const val MAX_HOLD_MS = 6L * 60L * 60L * 1000L

        /** Call while Mizuki is in the foreground (right after starting the external player). */
        fun start(context: Context, title: String) {
            val intent = Intent(context, ExternalPlaybackService::class.java).putExtra(EXTRA_TITLE, title)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { Log.w(TAG, "start failed: ${it.message}") }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, ExternalPlaybackService::class.java)) }
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var title: String = ""

    private val idleCheck = object : Runnable {
        override fun run() {
            val last = StreamProxy.lastActivityElapsedMs()
            val idle = SystemClock.elapsedRealtime() - last
            if (last > 0 && idle > IDLE_TIMEOUT_MS) {
                Log.i(TAG, "proxy idle for ${idle / 1000}s, stopping")
                stopSelf()
                return
            }
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        promote() // must happen quickly after startForegroundService()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Anisurge::ExternalPlayback").apply {
            setReferenceCounted(false)
            runCatching { acquire(MAX_HOLD_MS) }
        }
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        } else {
            WifiManager.WIFI_MODE_FULL_HIGH_PERF
        }
        wifiLock = wm.createWifiLock(mode, "Anisurge::ExternalPlayback").apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        intent?.getStringExtra(EXTRA_TITLE)?.let { title = it }
        promote()
        StreamProxy.markActivity() // fresh start counts as activity
        handler.removeCallbacks(idleCheck)
        handler.postDelayed(idleCheck, CHECK_INTERVAL_MS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(idleCheck)
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        super.onDestroy()
    }

    /** Android 15+: mediaPlayback FGS may be timed out in some states; just stop cleanly. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promote() {
        val open = PendingIntent.getActivity(
            this, NOTIFICATION_ID,
            Intent(this, MainActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, NOTIFICATION_ID + 1,
            Intent(this, ExternalPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "Playing in external player" })
            .setContentText("Mizuki keeps the stream running in the background")
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startForeground failed: ${e.message}")
            stopSelf()
        }
    }

    private fun createChannel() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "External player", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while an external player or cast app streams through Mizuki"
                setShowBadge(false)
            }
        )
    }
}
