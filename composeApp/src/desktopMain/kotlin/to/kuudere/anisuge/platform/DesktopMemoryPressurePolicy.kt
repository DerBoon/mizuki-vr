package com.r3ap3redit.anisurgex.platform

internal class DesktopMemoryPressurePolicy(
    private val highBytes: Long = 1024L * 1024 * 1024,
    private val recoveryBytes: Long = 768L * 1024 * 1024,
    private val sustainedMillis: Long = 30_000,
    private val cooldownMillis: Long = 120_000,
) {
    init {
        require(recoveryBytes > 0 && highBytes > recoveryBytes)
        require(sustainedMillis > 0 && cooldownMillis >= sustainedMillis)
    }

    internal data class Decision(
        val deferPreloads: Boolean,
        val trimCaches: Boolean = false,
        val pressureChanged: Boolean = false,
    )

    private var active = false
    private var highSince: Long? = null
    private var lowSince: Long? = null
    private var lastTrimAt: Long? = null

    fun sample(residentBytes: Long?, nowMillis: Long): Decision {
        if (residentBytes == null || residentBytes <= 0) {
            highSince = null
            lowSince = null
            return Decision(active)
        }

        val highLongEnough = if (residentBytes > highBytes) {
            val start = highSince ?: nowMillis.also { highSince = it }
            nowMillis - start >= sustainedMillis
        } else {
            highSince = null
            false
        }
        var changed = false
        if (!active && highLongEnough) {
            active = true
            changed = true
        }

        if (active) {
            if (residentBytes < recoveryBytes) {
                val start = lowSince ?: nowMillis.also { lowSince = it }
                if (nowMillis - start >= sustainedMillis) {
                    active = false
                    lowSince = null
                    return Decision(deferPreloads = false, pressureChanged = true)
                }
            } else {
                lowSince = null
            }
            val previousTrim = lastTrimAt
            if (highLongEnough && (previousTrim == null || nowMillis - previousTrim >= cooldownMillis)) {
                lastTrimAt = nowMillis
                return Decision(deferPreloads = true, trimCaches = true, pressureChanged = changed)
            }
        }
        return Decision(deferPreloads = active, pressureChanged = changed)
    }
}
