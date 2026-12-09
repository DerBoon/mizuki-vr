package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable

@Serializable
data class HandoffDevice(
    val id: String,
    val deviceName: String,
    val platform: String,
    val current: Boolean,
    val available: Boolean,
    val lastSeenAt: String,
)

@Serializable
data class PlaybackHandoff(
    val id: String,
    val animeId: String,
    val episodeId: String,
    val currentTime: Double,
    val duration: Double,
    val title: String,
    val server: String? = null,
    val language: String? = null,
    val expiresAt: String,
)

/** Catalog identifiers and exact seconds only. Never include streams, files, or credentials. */
@Serializable
data class SendPlaybackHandoffRequest(
    val targetDeviceId: String,
    val requestId: String,
    val animeId: String,
    val episodeId: String,
    val currentTime: Double,
    val duration: Double,
    val title: String,
    val server: String? = null,
    val language: String? = null,
)

/** A fresh server response is the only source of enabled=true; callers must also check the live service gate. */
data class ViewingFeatureState(
    val viewingInsightsEnabled: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val generation: Long = 0L,
    val checkedAtEpochMillis: Long? = null,
    val viewingInsightsStartsAt: String? = null,
    val viewingInsightsEndsAt: String? = null,
    val viewingInsightsTerms: String = "",
    val viewingInsightsTermsVersion: String = "",
    val viewingInsightsRecapEnabled: Boolean = false,
)

@Serializable
data class ViewingEvent(
    val eventId: String,
    val playbackSessionId: String,
    val sequence: Int,
    val animeId: String,
    val episodeId: String,
    val title: String,
    val genres: List<String>,
    val playedSeconds: Double,
    val occurredAt: String,
)

@Serializable
data class ViewingInsights(
    val year: Int,
    val watchSeconds: Double,
    /** Distinct episodes and anime with measured viewing, not completion counts. */
    val episodes: Int,
    val anime: Int,
    val coverageStartedAt: String? = null,
    val months: List<ViewingInsightMonth>,
    val genres: List<ViewingInsightGenre>,
    val topAnime: List<ViewingInsightAnime>,
    val completedSeries: Int = 0,
)

@Serializable
data class ViewingInsightMonth(val month: Int, val watchSeconds: Double)

@Serializable
data class ViewingInsightGenre(val name: String, val watchSeconds: Double)

@Serializable
data class ViewingInsightAnime(val animeId: String, val title: String, val watchSeconds: Double)
