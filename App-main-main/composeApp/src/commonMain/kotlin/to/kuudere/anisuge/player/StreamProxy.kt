package com.r3ap3redit.anisurgex.player

expect object StreamProxy {
    fun proxyUrl(url: String, headers: Map<String, String>?): String
    fun release(url: String)
}
