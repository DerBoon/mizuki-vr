package com.r3ap3redit.anisurgex.screens.watch

import kotlinx.coroutines.withTimeoutOrNull
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap

/** The selected language belongs to the request, not to the identity of a mutable stream object. */
internal data class PreparedWatchStream(
    val language: String,
    val section: BatchScrapeStreamData,
    val qualities: List<Pair<String, String>>,
)

internal suspend fun prepareWatchStreamSection(
    sub: BatchScrapeStreamData?,
    dub: BatchScrapeStreamData?,
    requestedDub: Boolean,
    fetchHlsVariants: suspend (String, Map<String, String>?) -> List<Pair<String, String>>,
): PreparedWatchStream? {
    val language = if (requestedDub) "dub" else "sub"
    val section = (if (requestedDub) dub else sub)?.takeIf { it.streams.any { stream -> stream.url.isNotBlank() } } ?: return null
    val qualities = section.streams.mapNotNull { stream ->
        stream.url.takeIf { it.isNotBlank() }?.let { (stream.quality ?: "Auto") to it }
    }
    val masterUrl = qualities.singleOrNull()?.second
    if (masterUrl == null || !masterUrl.substringBefore('?').substringBefore('#').endsWith(".m3u8", true)) {
        return PreparedWatchStream(language, section, qualities)
    }
    val master = section.streams.first { it.url == masterUrl }
    // Quality discovery is optional: never hold playback behind an unresponsive manifest probe.
    val variants = withTimeoutOrNull(4_000L) {
        fetchHlsVariants(masterUrl, master.headers?.asHttpHeaderMap())
    }.orEmpty().filterNot { it.first.equals("Auto", true) }
    if (variants.isEmpty()) return PreparedWatchStream(language, section, qualities)
    // copy keeps section-level captions, fonts and skip ranges as well as stream headers.
    val expanded = section.copy(streams = listOf(master.copy(quality = "Auto")) + variants.map { (label, url) ->
        master.copy(url = url, quality = label)
    })
    return PreparedWatchStream(language, expanded, listOf("Auto" to masterUrl) + variants)
}

/** Decoder track labels are often absent; they must not override the selected server language. */
internal fun watchProgressLanguage(selectedLanguage: String?, reportedLanguage: String?, defaultDub: Boolean): String {
    return selectedLanguage?.lowercase()?.takeIf { it == "dub" || it == "sub" }
        ?: reportedLanguage?.lowercase()?.takeIf { it == "dub" || it == "sub" }
        ?: if (defaultDub) "dub" else "sub"
}
