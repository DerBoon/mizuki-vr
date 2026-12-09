package com.r3ap3redit.anisurgex.platform

actual object BiometricLock {
    actual fun isAvailable(): Boolean = false
    actual suspend fun authenticate(title: String, subtitle: String): Boolean = false
}
