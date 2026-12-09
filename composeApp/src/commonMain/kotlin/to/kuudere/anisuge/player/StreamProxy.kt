package com.r3ap3redit.anisurgex.player

expect object StreamProxy {
    fun proxyUrl(
        url: String,
        headers: Map<String, String>?,
        onSegmentFetched: (() -> Unit)? = null,
    ): String
    fun release(url: String)
}
