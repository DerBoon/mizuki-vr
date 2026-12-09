package com.r3ap3redit.anisurgex

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.SingletonImageLoader
import coil3.request.allowRgb565
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.platform.androidAppContext
import com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager

class AnisurgeApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(coil3.annotation.DelicateCoilApi::class)
    override fun onCreate() {
        super.onCreate()
        // Initialize context for DataStore access before any Activity/Service runs
        androidAppContext = applicationContext
        // Sentry first: its uncaught-exception handler must be installed before
        // CrashReporter, so hard crashes reach both (CrashReporter chains to previous).
        com.r3ap3redit.anisurgex.data.services.SentryReporter.init()
        registerActivityLifecycleCallbacks(com.r3ap3redit.anisurgex.platform.AndroidActivityTracker)
        DiscordRichPresenceManager.initialize(applicationContext)
        // Restore RPC before Settings is opened; navigation never owns this session.
        applicationScope.launch {
            AppComponent.settingsStore.discordRichPresenceFlow.collect { enabled ->
                DiscordRichPresenceManager.configure(enabled)
            }
        }

        // App lock only on cold start (see AppLockController.ensureLockedForNewProcess).
        // Do not lock on app switch / ProcessLifecycle onStop — that broke pickers and annoyed users.

        // Initialize Coil with memory limits to prevent OOM on low-RAM devices (4GB budget phones).
        // Default Coil ~25% of heap + APNG caches + player buffers caused 512MB growth-limit OOMs.
        // Disk cache keeps PFPs warm across Settings remounts without re-hitting the network.
        val activityManager = getSystemService(ActivityManager::class.java)
        val isLowRamDevice = activityManager?.isLowRamDevice ?: false
        val memoryClassMb = activityManager?.memoryClass ?: 256
        val memoryCachePercent = when {
            isLowRamDevice || memoryClassMb <= 192 -> 0.10
            memoryClassMb <= 256 -> 0.14
            else -> 0.18
        }
        val diskCacheBytes = when {
            isLowRamDevice || memoryClassMb <= 192 -> 48L * 1024 * 1024
            else -> 96L * 1024 * 1024
        }
        val memoryCache = MemoryCache.Builder()
            .maxSizePercent(this, memoryCachePercent)
            .build()
        val diskCache = DiskCache.Builder()
            .directory(cacheDir.resolve("coil_image_cache").toOkioPath())
            .maxSizeBytes(diskCacheBytes)
            .build()
        val coilImageLoader = ImageLoader.Builder(this)
            .memoryCache(memoryCache)
            .diskCache(diskCache)
            .allowRgb565(true)
            .build()
        SingletonImageLoader.setUnsafe(coilImageLoader)

        // Memory pressure: do NOT wipe on UI_HIDDEN (tab away / brief background) — that made
        // Settings PFP + frames re-download every re-entry. Only hard-clear under real pressure.
        val appCtx = this
        registerComponentCallbacks(object : ComponentCallbacks2 {
            @Suppress("DEPRECATION") // Older Android releases still deliver these memory-pressure levels.
            override fun onTrimMemory(level: Int) {
                when {
                    level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE ||
                        level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                        AnimatedFrameBytesCache.onLowMemory()
                        SingletonImageLoader.get(appCtx).memoryCache?.clear()
                    }
                    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                        level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
                        // Soft: drop unpinned chat frames; keep equipped ring + Coil PFPs.
                        AnimatedFrameBytesCache.trimSoft()
                    }
                    // UI_HIDDEN / BACKGROUND: leave caches hot for instant Settings re-entry.
                }
            }
            override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {}
            @Deprecated("Legacy callback retained for Android versions before API 34")
            override fun onLowMemory() {
                AnimatedFrameBytesCache.onLowMemory()
                SingletonImageLoader.get(appCtx).memoryCache?.clear()
            }
        })

        CrashReporter.init(
            context = this,
            backendUrl = BuildConfig.CRASH_REPORTER_URL,
            appName = BuildConfig.CRASH_REPORTER_APP_NAME,
            apiKey = BuildConfig.CRASH_REPORTER_API_KEY.ifBlank { null }
        )

        // Warm Google Cast context early so the device picker is ready on the watch screen.
        // Failures are non-fatal (e.g. missing Play Services on some devices).
        // Quest build: Cast is disabled, so skip the Play Services lookup entirely.
        if (!com.r3ap3redit.anisurgex.platform.isQuestBuild) try {
            com.google.android.gms.cast.framework.CastContext.getSharedInstance(this)
        } catch (e: Exception) {
            android.util.Log.w("AnisurgeCast", "CastContext init skipped: ${e.message}")
        }

        // Keep the crash reporter's auth token in sync with the session store.
        // This allows the CrashActivity (running in :crash process) to send
        // authenticated crash reports even though it can't access DataStore.
        applicationScope.launch {
            try {
                AppComponent.sessionStore.sessionFlow.collect { session ->
                    CrashReporter.updateAuthToken(
                        this@AnisurgeApplication,
                        session?.anisurgeToken,
                    )
                    com.r3ap3redit.anisurgex.data.services.SentryReporter.setUser(session?.anisurgeUserId)
                }
            } catch (_: Exception) {
                // Best effort — crash reports still work without auth
            }
        }
    }
}
