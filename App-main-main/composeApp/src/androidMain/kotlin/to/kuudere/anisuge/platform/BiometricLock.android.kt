package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

actual object BiometricLock {
    actual fun isAvailable(): Boolean {
        val ctx = androidAppContext ?: return false
        val manager = BiometricManager.from(ctx)
        val authenticators =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    actual suspend fun authenticate(title: String, subtitle: String): Boolean {
        val activity = currentActivity() as? FragmentActivity ?: return false
        if (!isAvailable()) return false

        // Biometric / device-credential UI can pause the process; don't re-lock mid-prompt.
        AppLockController.beginTransientLeave()
        return try {
            suspendCancellableCoroutine { cont ->
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            if (cont.isActive) cont.resume(false)
                        }

                        override fun onAuthenticationFailed() {
                            // Keep waiting for another attempt or cancel
                        }
                    },
                )

                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle.takeIf { it.isNotBlank() })
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                    .build()

                cont.invokeOnCancellation {
                    runCatching { prompt.cancelAuthentication() }
                }
                try {
                    prompt.authenticate(info)
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(false)
                }
            }
        } finally {
            AppLockController.endTransientLeave()
        }
    }

    private fun currentActivity(): Activity? {
        return runCatching {
            val activityThreadClass = Class.forName("android.app.ActivityThread")
            val activityThread = activityThreadClass.getMethod("currentActivityThread").invoke(null)
            val activitiesField = activityThreadClass.getDeclaredField("mActivities")
            activitiesField.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            val activities = activitiesField.get(activityThread) as? Map<*, *> ?: return null
            for (record in activities.values) {
                if (record == null) continue
                val recordClass = record.javaClass
                val pausedField = recordClass.getDeclaredField("paused")
                pausedField.isAccessible = true
                if (pausedField.getBoolean(record)) continue
                val activityField = recordClass.getDeclaredField("activity")
                activityField.isAccessible = true
                return activityField.get(record) as? Activity
            }
            null
        }.getOrNull()
    }
}
