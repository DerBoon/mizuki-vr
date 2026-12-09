package com.r3ap3redit.anisurgex

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import coil3.ImageLoader
import coil3.memory.MemoryCache
import coil3.SingletonImageLoader
import coil3.request.allowRgb565
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.platform.androidAppContext
import com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager

class AnisurgeApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Initialize context for DataStore access before any Activity/Service runs
        androidAppContext = applicationContext
        DiscordRichPresenceManager.initialize(applicationContext)

        // App lock only on cold start (see AppLockController.ensureLockedForNewProcess).
        // Do not lock on app switch / ProcessLifecycle onStop — that broke pickers and annoyed users.

        // Initialize Coil with memory limits to prevent OOM on low-RAM devices (4GB budget phones).
        // Default Coil ~25% of heap + APNG caches + player buffers caused 512MB growth-limit OOMs.
        val activityManager = getSystemService(ActivityManager::class.java)
        val isLowRamDevice = activityManager?.isLowRamDevice ?: false
        val memoryClassMb = activityManager?.memoryClass ?: 256
        val memoryCachePercent = when {
            isLowRamDevice || memoryClassMb <= 192 -> 0.08
            memoryClassMb <= 256 -> 0.12
            else -> 0.16
        }
        val memoryCache = MemoryCache.Builder()
            .maxSizePercent(this, memoryCachePercent)
            .build()
        val coilImageLoader = ImageLoader.Builder(this)
            .memoryCache(memoryCache)
            .allowRgb565(true)
            .build()
        SingletonImageLoader.setUnsafe(coilImageLoader)

        // React to system memory pressure: drop APNG raw byte cache (decoded frames are per-composable and GC'd on dispose)
        val appCtx = this
        registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                // Clear earlier and more often — UI_HIDDEN alone is not enough on 512MB heaps.
                if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                ) {
                    AnimatedFrameBytesCache.onLowMemory()
                    SingletonImageLoader.get(appCtx).memoryCache?.clear()
                }
            }
            override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {}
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
        try {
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
                }
            } catch (_: Exception) {
                // Best effort — crash reports still work without auth
            }
        }
    }
}
