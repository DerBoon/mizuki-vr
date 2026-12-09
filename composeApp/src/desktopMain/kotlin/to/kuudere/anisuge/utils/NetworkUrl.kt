package com.r3ap3redit.anisurgex.utils

import java.net.URI
import java.net.URISyntaxException
import java.net.URL

/** Prefer URI on modern JDKs, retaining URL's tolerance for legacy scraper URLs. */
internal fun networkUrl(value: String): URL = try {
    URI(value).toURL()
} catch (_: URISyntaxException) {
    legacyNetworkUrl(value)
}

@Suppress("DEPRECATION") // Legacy CDN paths can contain spaces rejected by URI but accepted by URL.
private fun legacyNetworkUrl(value: String): URL = URL(value)
