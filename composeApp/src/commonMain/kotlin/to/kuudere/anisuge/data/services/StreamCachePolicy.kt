package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse

/** A cached SUB result is never evidence that a DUB request has been resolved. */
internal fun BatchScrapeResponse.hasUsableStreams(requestedLanguage: String?, nowMs: Long): Boolean {
    val sections = when (requestedLanguage?.lowercase()) {
        "dub" -> listOf(dub)
        "sub" -> listOf(sub)
        else -> listOf(sub, dub)
    }
    return sections.any { section -> section?.streams?.any { stream ->
        stream.url.isNotBlank() && (stream.expiresAt == null || stream.expiresAt > nowMs + 15_000L)
    } == true }
}

/** Preserve both languages when the native resolver and batch API each supply a different slot. */
internal fun mergeStreamResponses(primary: BatchScrapeResponse?, fallback: BatchScrapeResponse?, nowMs: Long): BatchScrapeResponse? {
    if (primary == null) return fallback
    if (fallback == null) return primary
    return primary.copy(
        sub = if (primary.hasUsableStreams("sub", nowMs)) primary.sub else fallback.sub ?: primary.sub,
        dub = if (primary.hasUsableStreams("dub", nowMs)) primary.dub else fallback.dub ?: primary.dub,
    )
}
