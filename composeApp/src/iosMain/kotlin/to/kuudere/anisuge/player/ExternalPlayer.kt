package com.r3ap3redit.anisurgex.player

actual object ExternalPlayer {
    actual fun supportedApps(): List<ExternalPlayerApp> = emptyList()
    actual fun open(request: ExternalPlayRequest): Boolean = false
    actual fun playbackEnded() {}
}
