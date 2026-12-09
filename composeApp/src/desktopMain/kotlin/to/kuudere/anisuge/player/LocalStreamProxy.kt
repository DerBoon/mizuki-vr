package com.r3ap3redit.anisurgex.player

actual object StreamProxy {
    private val proxy = LocalStreamProxy()

    actual fun proxyUrl(url: String, headers: Map<String, String>?, onSegmentFetched: (() -> Unit)?): String =
        proxy.proxyUrl(url, headers)

    actual fun release(url: String) {
        proxy.release(url)
    }
}
