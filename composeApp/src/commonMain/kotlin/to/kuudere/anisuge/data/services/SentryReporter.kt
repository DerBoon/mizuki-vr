package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.BuildConfig
import com.r3ap3redit.anisurgex.platform.AppVersion
import io.sentry.kotlin.multiplatform.Attachment
import io.sentry.kotlin.multiplatform.Sentry
import io.sentry.kotlin.multiplatform.SentryLevel
import io.sentry.kotlin.multiplatform.protocol.Breadcrumb
import io.sentry.kotlin.multiplatform.protocol.User

/**
 * Thin wrapper around the Sentry KMP SDK. All calls are safe no-ops when the SDK is
 * disabled (blank DSN), so call sites never need their own guards.
 */
object SentryReporter {

    /** True once init succeeded with a non-blank DSN. */
    @Volatile
    var enabled: Boolean = false
        private set

    fun init() {
        val dsn = BuildConfig.SENTRY_DSN
        if (dsn.isBlank()) return
        runCatching {
            Sentry.init { options ->
                options.dsn = dsn
                options.environment = BuildConfig.SENTRY_ENVIRONMENT
                options.release = "anisurge-app@$AppVersion"
                // App-visible failures (black screens, swallowed stream errors) are the
                // reason this exists — attach stack traces to plain messages too.
                options.attachThreads = true
                options.attachStackTrace = true
                // Breadcrumbs give the "what did the user do before the black screen" context.
                options.maxBreadcrumbs = 100
                // Auto session tracking gives crash-free rates per release.
                options.enableAutoSessionTracking = true
            }
            enabled = true
        }
    }

    fun captureException(throwable: Throwable, context: Map<String, String> = emptyMap()) {
        if (!enabled) return
        runCatching {
            Sentry.captureException(throwable) { scope ->
                context.forEach { (key, value) -> scope.setExtra(key, value) }
            }
        }
    }

    fun captureMessage(message: String, level: SentryLevel = SentryLevel.ERROR, context: Map<String, String> = emptyMap()) {
        if (!enabled) return
        runCatching {
            Sentry.captureMessage(message) { scope ->
                scope.level = level
                context.forEach { (key, value) -> scope.setExtra(key, value) }
            }
        }
    }

    fun breadcrumb(category: String, message: String, data: Map<String, String> = emptyMap()) {
        if (!enabled) return
        runCatching {
            Sentry.addBreadcrumb(
                Breadcrumb(
                    category = category,
                    message = message,
                    level = SentryLevel.INFO,
                ).apply { data.forEach { (key, value) -> setData(key, value) } }
            )
        }
    }

    /** Attach the logged-in user (Anisurge id only — no email/name) so errors group per account. */
    fun setUser(userId: String?) {
        if (!enabled) return
        runCatching {
            if (userId.isNullOrBlank()) {
                Sentry.setUser(null)
            } else {
                Sentry.setUser(User().apply { id = userId })
            }
        }
    }

    fun attachFile(name: String, bytes: ByteArray) {
        if (!enabled) return
        runCatching {
            Sentry.configureScope { scope -> scope.addAttachment(Attachment(bytes, name)) }
        }
    }
}
