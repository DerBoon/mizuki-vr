package com.r3ap3redit.anisurgex

import androidx.core.content.edit
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Global crash handler that installs a [Thread.UncaughtExceptionHandler].
 *
 * On unhandled exceptions it:
 * 1. Builds a JSON crash report
 * 2. Saves it to disk (shared app files dir — readable from the `:crash` process)
 * 3. Launches [CrashActivity] with a **file path** (and a truncated stack for convenience)
 * 4. Brief delay so ActivityManager can deliver the Intent, then kills the main process
 *
 * Important: Intent extras alone are unreliable under process death / Binder limits.
 * CrashActivity always prefers the on-disk latest report when extras are missing.
 */
object CrashReporter {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .writeTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    /** Well-known file name read by [CrashActivity] in the `:crash` process. */
    const val LATEST_CRASH_FILE = "latest.json"
    /** Cap Intent stack extra to avoid Binder TransactionTooLargeException. */
    private const val MAX_INTENT_STACK_CHARS = 24_000
    /** Give AMS a moment to queue CrashActivity before we kill the crashing process. */
    private const val KILL_DELAY_MS = 250L

    @Volatile private var installed = false
    private var backendUrl: String = ""
    private var appName: String = ""
    private var apiKey: String? = null
    private var crashDir: File? = null
    private var appContext: Context? = null

    fun init(
        context: Context,
        backendUrl: String,
        appName: String,
        apiKey: String? = null
    ) {
        this.appContext = context.applicationContext
        this.backendUrl = backendUrl.trimEnd('/')
        this.appName = appName
        this.apiKey = apiKey
        this.crashDir = File(this.appContext!!.filesDir, "crash-reporter").apply { mkdirs() }

        retryPendingCrashes()

        if (installed) return
        installed = true
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val ctx = this.appContext ?: return@setDefaultUncaughtExceptionHandler

                val fullStack = runCatching { throwable.stackTraceToString() }
                    .getOrDefault(throwable.toString().ifBlank { "Unknown throwable (empty stack)" })
                val report = buildCrashReport(ctx, fullStack)

                // Always persist first — CrashActivity reads this if Intent extras are lost.
                saveCrash(report)
                writeLatestCrash(report)

                persistTokenForCrashProcess(ctx)

                val intent = Intent().apply {
                    component = ComponentName(ctx, CrashActivity::class.java)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS

                    // Prefer small extras; full payload is on disk.
                    putExtra(CrashActivity.EXTRA_HAS_DISK_REPORT, true)
                    putExtra(
                        CrashActivity.EXTRA_STACK_TRACE,
                        fullStack.take(MAX_INTENT_STACK_CHARS),
                    )
                    putExtra(CrashActivity.EXTRA_DEVICE_MODEL, Build.MODEL ?: "unknown")
                    putExtra(CrashActivity.EXTRA_OS_VERSION, Build.VERSION.RELEASE ?: "unknown")
                    putExtra(CrashActivity.EXTRA_APP_VERSION, getAppVersion(ctx))
                    putExtra(CrashActivity.EXTRA_TIMESTAMP, isoNow())
                }
                ctx.startActivity(intent)
            } catch (_: Exception) {
                // If even launching crash activity fails, still try to die cleanly below.
            }

            // Do not kill instantly — on slow devices (emulators, low-RAM) AMS may not
            // have copied the Intent yet, which produced "No stack trace available".
            try {
                Thread.sleep(KILL_DELAY_MS)
            } catch (_: InterruptedException) {
                // ignore
            }
            // Preserve platform/crash SDK handling after persisting our own report.
            previousHandler?.uncaughtException(thread, throwable)
            Process.killProcess(Process.myPid())
            System.exit(2)
        }
    }

    /**
     * Token persistence is handled by [AnisurgeApplication] which observes the
     * sessionFlow and writes to crash_reporter_prefs continuously.
     */
    @Suppress("UNUSED_PARAMETER")
    private fun persistTokenForCrashProcess(context: Context) {
        // no-op — see AnisurgeApplication
    }

    fun retryPendingCrashes() {
        val dir = crashDir ?: return
        Thread {
            dir.listFiles { file -> file.extension == "json" && file.name != LATEST_CRASH_FILE }
                ?.sortedBy { it.lastModified() }
                ?.forEach { file ->
                    val body = runCatching { file.readText() }.getOrNull() ?: return@forEach
                    postCrashAsync(body) { posted -> if (posted) file.delete() }
                }
        }.start()
    }

    fun updateAuthToken(context: Context, token: String?) {
        try {
            val crashPrefs = context.getSharedPreferences("crash_reporter_prefs", Context.MODE_PRIVATE)
            if (token.isNullOrBlank()) {
                crashPrefs.edit { remove("anisurge_token") }
            } else {
                crashPrefs.edit { putString("anisurge_token", token) }
            }
        } catch (_: Exception) {
            // Best effort
        }
    }

    /** Shared app files dir path used by CrashActivity (`:crash` process). */
    fun crashReporterDir(context: Context): File =
        File(context.filesDir, "crash-reporter").apply { mkdirs() }

    private fun writeLatestCrash(report: String) {
        val dir = crashDir ?: return
        runCatching {
            // Atomic-ish: write temp then rename so readers never see a half-written file.
            val target = File(dir, LATEST_CRASH_FILE)
            val tmp = File(dir, "$LATEST_CRASH_FILE.tmp")
            tmp.writeText(report)
            if (!tmp.renameTo(target)) {
                target.writeText(report)
                tmp.delete()
            }
        }
    }

    private fun buildCrashReport(context: Context, stackTrace: String): String {
        return JSONObject()
            .put("appName", appName)
            .put("stackTrace", stackTrace)
            .put("deviceModel", Build.MODEL ?: "unknown")
            .put("androidVersion", Build.VERSION.RELEASE ?: "unknown")
            .put("osVersion", Build.VERSION.RELEASE ?: "unknown")
            .put("appVersion", getAppVersion(context))
            .put("timestamp", isoNow())
            .toString()
    }

    private fun saveCrash(body: String): File? {
        val dir = crashDir ?: return null
        return runCatching {
            File(dir, "${System.currentTimeMillis()}-${UUID.randomUUID()}.json").apply {
                writeText(body)
            }
        }.getOrNull()
    }

    private fun postCrashAsync(body: String, onComplete: (Boolean) -> Unit) {
        val request = try {
            crashRequest(body)
        } catch (_: Exception) {
            onComplete(false)
            return
        }
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = onComplete(false)

            override fun onResponse(call: Call, response: Response) {
                response.use { onComplete(it.isSuccessful) }
            }
        })
    }

    private fun crashRequest(body: String): Request {
        val url = if (backendUrl.isNotBlank()) {
            if (backendUrl.endsWith("/crash")) {
                backendUrl
            } else if (backendUrl.endsWith("/v1")) {
                "$backendUrl/crash-report"
            } else {
                "$backendUrl/v1/crash-report"
            }
        } else {
            "https://go-mi.n92dev.us.kg/v1/crash-report"
        }

        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonMediaType))

        appContext?.let { ctx ->
            val token = readAnisurgeToken(ctx)
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
        }

        apiKey?.takeIf { it.isNotBlank() }?.let { builder.header("x-api-key", it) }
        return builder.build()
    }

    private fun readAnisurgeToken(context: Context): String? {
        return try {
            val prefs = context.getSharedPreferences("crash_reporter_prefs", Context.MODE_PRIVATE)
            prefs.getString("anisurge_token", null)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun getAppVersion(context: Context): String {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toString()
            }
            "${info.versionName ?: "unknown"} ($code)"
        }.getOrDefault("unknown")
    }

    private fun isoNow(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
