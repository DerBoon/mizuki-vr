package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.data.models.SkipData

internal fun SkipData?.isPositionInRange(positionSec: Double): Boolean {
    val skip = this ?: return false
    val start = skip.start ?: return false
    val end = skip.end ?: return false
    return positionSec >= start + 0.25 && positionSec < end - 0.25
}

/** Seek target (seconds) when [positionSec] is inside intro or outro, else null. Intro wins if both match. */
internal fun skipSeekTargetForPosition(
    intro: SkipData?,
    outro: SkipData?,
    positionSec: Double,
    durationSec: Double,
): Double? {
    // Duration may still be 0 while Aniskip ranges are known — still allow skip to end+0.5.
    if (intro.isPositionInRange(positionSec) || intro.isNearIntroStart(positionSec)) {
        val end = intro?.end ?: return null
        val target = end + 0.5
        return if (durationSec > 1.0) target.coerceAtMost(durationSec - 0.25) else target
    }
    if (outro.isPositionInRange(positionSec)) {
        val end = outro?.end ?: return null
        val target = end + 0.5
        return if (durationSec > 1.0) target.coerceAtMost(durationSec - 0.25) else target
    }
    return null
}

/** True near/in intro so Skip is available even before [isPositionInRange]'s +0.25 pad. */
internal fun SkipData?.isNearIntroStart(positionSec: Double): Boolean {
    val skip = this ?: return false
    val start = skip.start ?: return false
    val end = skip.end ?: return false
    // From a bit before start through almost the end (manual skip button).
    return positionSec >= (start - 0.5).coerceAtLeast(0.0) && positionSec < end - 0.15
}

internal fun clampSkipToDuration(skip: SkipData?, durationSec: Double): SkipData? {
    if (skip == null || durationSec <= 0) return skip
    val start = skip.start ?: return null
    val end = skip.end ?: return null
    if (end <= start) return null
    val clampedStart = start.coerceIn(0.0, durationSec)
    // Start sits at/after the end (bad aniskip data) — no valid skip range, so coerceIn below
    // would get min > max and throw. Drop it.
    if (clampedStart + 0.5 >= durationSec) return null
    val clampedEnd = end.coerceIn(clampedStart + 0.5, durationSec)
    if (clampedEnd <= clampedStart) return null
    return SkipData(start = clampedStart, end = clampedEnd)
}

/**
 * Auto-next must not run when mpv ends a failed/broken stream (common on Suzu token expiry).
 *
 * Anitaku HLS can buffer through to the very end of the file while the user is still watching
 * mid-episode — the buffer fills, position reaches near-duration, and mpv fires END_FILE or
 * the position observer crosses the threshold. All three guards below must pass:
 *   1. Current (or peak) position must be within a few seconds of the end.
 *   2. Peak position must also be within 90s of the end — the user actually played through those
 *      last minutes, not just buffered them (stream fills ahead of playback on Anitaku).
 *   3. Duration must be credible (>= 45s).
 */
internal fun effectivePlaybackDuration(durationSec: Double, peakDurationSec: Double): Double =
    maxOf(durationSec, peakDurationSec)

internal fun watchedEnoughForAutoNext(
    positionSec: Double,
    durationSec: Double,
    peakPositionSec: Double = positionSec,
): Boolean {
    if (durationSec < 45.0) return false
    val effectivePos = maxOf(positionSec, peakPositionSec)
    if (effectivePos < 20.0) return false
    // HLS often freezes a few seconds short of duration at EOF — 5s window is still "ended".
    val atEndNow = effectivePos >= durationSec - 5.0
    if (!atEndNow) return false
    // Peak must be within 90 seconds of the end — the user's playhead was actually near the end,
    // not just the buffer. On Anitaku, HLS pre-buffers the last ~2 min before playback reaches it.
    val peakNearEnd = peakPositionSec >= durationSec - 90.0
    if (!peakNearEnd) return false
    return true
}

/**
 * After a manual seek / Skip Intro, block auto-skip and server failover while HLS rebuffers.
 * Long forward seeks on slow networks often need 30–60s of rebuffer — 20s was far too short and caused
 * infinite "Anikage → Anitaku → …" failover loops.
 *
 * Auto-next uses a much shorter [USER_SEEK_AUTO_NEXT_BLOCK_MS] so auto-skip outro / late scrubs
 * near the end of an episode still allow advancing when the file finishes.
 */
internal const val USER_SEEK_AUTO_BLOCK_MS = 55_000L

/** Brief block after a seek so scrubbing to the last second does not instantly auto-next. */
internal const val USER_SEEK_AUTO_NEXT_BLOCK_MS = 4_000L

internal fun isWithinUserSeekAutoNextCooldown(lastUserSeekAtMs: Long, nowMs: Long): Boolean =
    lastUserSeekAtMs > 0L && nowMs - lastUserSeekAtMs < USER_SEEK_AUTO_NEXT_BLOCK_MS

/** Hard cap: never treat post-seek rebuffer as a dead server for longer than this. */
internal const val USER_SEEK_REBUFFER_MAX_MS = 90_000L

/**
 * How long of successful playback before mid-stream stalls are treated as network issues
 * (wait it out) rather than a dead server (auto-switch).
 */
internal const val HEALTHY_PLAYBACK_SECONDS = 12.0

/**
 * Minimum time to stay on a server before Auto mode is allowed to switch away.
 * Prevents thrashing through the whole list in under a second when scrapes fail fast.
 */
internal const val FAILOVER_MIN_DWELL_MS = 10_000L

internal fun isWithinUserSeekCooldown(lastUserSeekAtMs: Long, nowMs: Long): Boolean =
    lastUserSeekAtMs > 0L && nowMs - lastUserSeekAtMs < USER_SEEK_AUTO_BLOCK_MS

/**
 * True while we must not auto-failover after a user seek.
 * Extends the base cooldown for as long as the player is still buffering after the seek
 * (up to [USER_SEEK_REBUFFER_MAX_MS]), so low-bandwidth devices can finish rebuffering.
 */
internal fun isPostSeekFailoverBlocked(
    lastUserSeekAtMs: Long,
    nowMs: Long,
    isBuffering: Boolean,
    hasLoadedMedia: Boolean,
): Boolean {
    if (lastUserSeekAtMs <= 0L) return false
    val elapsed = nowMs - lastUserSeekAtMs
    if (elapsed < 0L) return false
    if (elapsed < USER_SEEK_AUTO_BLOCK_MS) return true
    // Still rebuffering after a seek → keep blocking failover until buffer recovers or max grace.
    if (hasLoadedMedia && isBuffering && elapsed < USER_SEEK_REBUFFER_MAX_MS) return true
    return false
}

/** Server already produced real frames — mid-episode rebuffer is not a dead mirror. */
internal fun hasHealthyPlaybackEvidence(
    positionSec: Double,
    peakPositionSec: Double,
    hasLoadedMedia: Boolean,
): Boolean {
    if (!hasLoadedMedia) return false
    val peak = maxOf(positionSec, peakPositionSec)
    return peak >= HEALTHY_PLAYBACK_SECONDS
}

internal fun WatchUiState.effectiveIntroSkip() = introSkip ?: streamingData?.intro

internal fun WatchUiState.effectiveOutroSkip() = outroSkip ?: streamingData?.outro

internal fun isLikelyPlaybackFailure(positionSec: Double, durationSec: Double): Boolean {
    if (durationSec <= 0.0) return true
    if (positionSec < 15.0 && durationSec < 120.0) return true
    if (durationSec >= 45.0 && positionSec < durationSec * 0.05) return true
    return false
}
