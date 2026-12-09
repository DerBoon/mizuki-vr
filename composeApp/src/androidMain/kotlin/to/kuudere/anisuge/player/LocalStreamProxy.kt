package com.r3ap3redit.anisurgex.player

actual object StreamProxy {
    private val proxy = LocalStreamProxy()

    actual fun proxyUrl(url: String, headers: Map<String, String>?, onSegmentFetched: (() -> Unit)?): String {
        // Always route through the local proxy. flixcloud.cc (HOME / zen-1) is now CORS/Origin-based
        // (the owner removed IP-based gating), so the player must send Referer + Origin on every
        // segment request. mpv's direct path does not enforce those headers per-request reliably,
        // whereas the local proxy forwards the full header set on each upstream fetch.
        return proxy.proxyUrl(url, headers, onSegmentFetched)
    }

    actual fun release(url: String) {
        proxy.release(url)
    }

    /** elapsedRealtime of the last request served by the proxy (0 = none yet). */
    fun lastActivityElapsedMs(): Long = proxy.lastActivityElapsedMs

    fun markActivity() {
        proxy.lastActivityElapsedMs = android.os.SystemClock.elapsedRealtime()
    }

    /** Chromecast-reachable proxy URL (phone LAN IP). Null if no Wi‑Fi IPv4. */
    fun castProxyUrl(url: String, headers: Map<String, String>?): String? {
        return proxy.castProxyUrl(url, headers)
    }
}
