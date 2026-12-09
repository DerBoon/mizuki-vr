package com.r3ap3redit.anisurgex.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

/** Platform biometric / device credential unlock (fingerprint, face, etc.). */
expect object BiometricLock {
    fun isAvailable(): Boolean
    /**
     * Prompt the user. Returns true if authenticated.
     * Must be called from the main thread / with a live Activity on Android.
     */
    suspend fun authenticate(title: String, subtitle: String = ""): Boolean
}

/**
 * In-memory app lock gate. Does not clear the session — only blocks UI until unlock.
 *
 * - Locks once per process on cold start / first authenticated open ([ensureLockedForNewProcess]).
 * - Does **not** lock when switching apps (no ProcessLifecycle onStop).
 * - [beginTransientLeave] still skips accidental locks around gallery/biometrics if any path marks locked.
 */
object AppLockController {
    private val _needsUnlock = MutableStateFlow(false)
    val needsUnlock: StateFlow<Boolean> = _needsUnlock.asStateFlow()

    /** True after a successful biometric unlock in this process lifetime. */
    @Volatile
    private var unlockedThisProcess: Boolean = false

    @Volatile
    private var suppressDepth: Int = 0

    /** Wall-clock ms until which markLocked is ignored (covers race after ending suppress). */
    @Volatile
    private var suppressGraceUntilMs: Long = 0L

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    fun isSuppressingLock(): Boolean {
        if (suppressDepth > 0) return true
        return nowMs() < suppressGraceUntilMs
    }

    /**
     * Call before launching a system Activity that leaves the app briefly
     * (gallery picker, document UI, share sheet, etc.).
     */
    fun beginTransientLeave() {
        suppressDepth += 1
    }

    /** Pair with [beginTransientLeave] after the system UI returns (success or cancel). */
    fun endTransientLeave() {
        val next = (suppressDepth - 1).coerceAtLeast(0)
        suppressDepth = next
        if (next == 0) {
            // ProcessLifecycle onStop may fire slightly after the result callback starts.
            suppressGraceUntilMs = nowMs() + 2_500L
        }
    }

    fun markLocked() {
        if (isSuppressingLock()) return
        _needsUnlock.value = true
    }

    /**
     * When app lock is enabled and the user becomes authenticated, require unlock once
     * per process (cold start / first open) until they biometrically unlock.
     */
    fun ensureLockedForNewProcess() {
        if (!unlockedThisProcess) {
            _needsUnlock.value = true
        }
    }

    fun unlock() {
        unlockedThisProcess = true
        _needsUnlock.value = false
    }
}
