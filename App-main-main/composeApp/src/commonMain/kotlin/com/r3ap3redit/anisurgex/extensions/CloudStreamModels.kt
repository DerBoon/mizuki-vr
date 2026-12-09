package com.r3ap3redit.anisurgex.extensions

/** CloudStream plugin output types shared between Android and Desktop implementations. */

data class CSMedia(
    val title: String,
    val url: String,
    val posterUrl: String?,
    val type: String?,
)

data class CSLoadResult(
    val title: String,
    val posterUrl: String?,
    val plot: String?,
    val episodes: List<CSEpisode>,
)

data class CSEpisode(
    val name: String,
    val url: String,
    val episode: Int?,
)

data class CSVideoLink(
    val url: String,
    val quality: String,
    val headers: Map<String, String>,
)
