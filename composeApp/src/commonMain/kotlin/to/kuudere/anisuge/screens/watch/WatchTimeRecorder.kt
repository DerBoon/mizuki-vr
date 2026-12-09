package com.r3ap3redit.anisurgex.screens.watch

import com.r3ap3redit.anisurgex.data.models.ViewingEvent
import kotlin.math.abs
import kotlin.math.min

/** Immutable ownership of one native playback observation session. No mutable WatchVM lookup. */
data class WatchTimeIdentity(
    val ownerKey: String,
    val playbackGeneration: Int,
    val featureGeneration: Long,
    val playbackSessionId: String,
    val animeId: String,
    val episodeId: String,
    val title: String,
    val genres: List<String>,
)

data class WatchTimePermission(
    val enabled: Boolean,
    val featureGeneration: Long,
)

/** Position is a discontinuity/stall guard only. It is never the amount of time credited. */
data class NativePlaybackObservation(
    val knownPlaying: Boolean,
    val loaded: Boolean,
    val paused: Boolean = false,
    val pauseRequested: Boolean = false,
    val buffering: Boolean = false,
    val seeking: Boolean = false,
    val native: Boolean = true,
    val remoteCasting: Boolean = false,
    val hasError: Boolean = false,
    val positionSeconds: Double,
    val playbackSpeed: Double = 1.0,
) {
    val canCount: Boolean get() = native && loaded && knownPlaying && !paused && !pauseRequested &&
        !buffering && !seeking && !remoteCasting && !hasError && positionSeconds.isFinite() &&
        positionSeconds >= 0.0 && playbackSpeed.isFinite() && playbackSpeed > 0.0
}

/**
 * Pure monotonic wall-playback accumulator. Feed native state changes and a one-second ticker.
 * Conservative at transitions: both ends must be known-playing; long unobserved gaps, seeks,
 * and stalled clocks/positions earn nothing. No iframe, seek delta, or continue maxima input.
 *
 * Permission loss is terminal. Discarded data cannot return after a later enable/profile switch.
 * Pending ids survive retries until acknowledged. At most thirty <=60-second events are kept.
 */
class WatchTimeRecorder(
    val identity: WatchTimeIdentity,
    private val newEventId: () -> String,
) {
    private var previous: NativePlaybackObservation? = null
    private var lastMonotonicMillis: Long? = null
    private var lastPositionChangeMillis: Long? = null
    private var accumulatedSeconds = 0.0
    private var lastCountedAt: String? = null
    private var sequence = 0
    private var terminal = false
    private var finished = false
    private val pending = mutableListOf<ViewingEvent>()

    val isDiscarded: Boolean get() = terminal

    fun observe(
        observation: NativePlaybackObservation,
        monotonicMillis: Long,
        occurredAt: String,
        permission: WatchTimePermission,
    ) {
        if (!validate(permission) || finished) return
        val before = previous
        val lastTime = lastMonotonicMillis
        val elapsed = lastTime?.let { monotonicMillis - it }
        val positionDelta = before?.let { observation.positionSeconds - it.positionSeconds }
        val continuousClock = elapsed != null && elapsed in 0..MAX_OBSERVATION_GAP_MS
        val positionAdvanced = positionDelta != null && abs(positionDelta) > 0.001
        if (before == null || positionAdvanced || !continuousClock) lastPositionChangeMillis = monotonicMillis
        val positionFresh = lastPositionChangeMillis?.let { monotonicMillis - it in 0..MAX_STALLED_POSITION_MS } == true
        val plausibleStep = before != null && positionDelta != null && elapsed != null && positionDelta >= -0.25 &&
            positionDelta <= (elapsed / 1000.0 * maxOf(observation.playbackSpeed, before.playbackSpeed) + 2.0)
        if (continuousClock && elapsed > 0 && before?.canCount == true && observation.canCount && plausibleStep && positionFresh) {
            accumulatedSeconds += elapsed / 1000.0
            lastCountedAt = occurredAt
        } else if (accumulatedSeconds > 0.0) {
            emitAccumulated(lastCountedAt ?: occurredAt, final = true)
        }
        previous = observation
        lastMonotonicMillis = monotonicMillis
        if (accumulatedSeconds >= SUMMARY_SECONDS) emitAccumulated(occurredAt, final = false)
    }

    /** Flush observed time only; never invent a last interval while the surface is being disposed. */
    fun finish(occurredAt: String, permission: WatchTimePermission): List<ViewingEvent> {
        if (!validate(permission)) return emptyList()
        if (!finished) emitAccumulated(lastCountedAt ?: occurredAt, final = true)
        finished = true
        previous = null
        lastMonotonicMillis = null
        return pendingEvents(permission)
    }

    fun pendingEvents(permission: WatchTimePermission): List<ViewingEvent> {
        if (!validate(permission)) return emptyList()
        return pending.take(MAX_BATCH_SIZE)
    }

    fun acknowledge(eventIds: Set<String>) {
        pending.removeAll { it.eventId in eventIds }
    }

    fun discard() {
        terminal = true
        previous = null
        lastMonotonicMillis = null
        lastPositionChangeMillis = null
        accumulatedSeconds = 0.0
        pending.clear()
    }

    private fun validate(permission: WatchTimePermission): Boolean {
        if (terminal) return false
        if (!permission.enabled || permission.featureGeneration != identity.featureGeneration) {
            discard()
            return false
        }
        return true
    }

    private fun emitAccumulated(occurredAt: String, final: Boolean) {
        while (accumulatedSeconds >= SUMMARY_SECONDS || (final && accumulatedSeconds > 0.0)) {
            if (pending.size >= MAX_BATCH_SIZE) {
                // A stuck uploader must not leave an unbounded queue or later backfill unobserved time.
                discard()
                return
            }
            val seconds = min(accumulatedSeconds, MAX_EVENT_SECONDS)
            sequence += 1
            pending += ViewingEvent(
                eventId = newEventId(),
                playbackSessionId = identity.playbackSessionId,
                sequence = sequence,
                animeId = identity.animeId,
                episodeId = identity.episodeId,
                title = identity.title,
                genres = identity.genres.toList(),
                playedSeconds = seconds,
                occurredAt = occurredAt,
            )
            accumulatedSeconds = (accumulatedSeconds - seconds).coerceAtLeast(0.0)
        }
    }

    companion object {
        const val SUMMARY_SECONDS = 30.0
        const val MAX_EVENT_SECONDS = 60.0
        const val MAX_BATCH_SIZE = 30
        const val MAX_OBSERVATION_GAP_MS = 5_000L
        const val MAX_STALLED_POSITION_MS = 1_500L
    }
}
