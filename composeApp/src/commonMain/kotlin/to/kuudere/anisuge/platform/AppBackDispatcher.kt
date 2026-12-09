package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** UI-thread dispatcher; the most recently mounted enabled handler takes precedence. */
internal class AppBackDispatcher {
    private class Handler(val enabled: () -> Boolean, val onBack: () -> Unit)

    private val handlers = mutableListOf<Handler>()

    fun register(enabled: () -> Boolean, onBack: () -> Unit): () -> Unit {
        val handler = Handler(enabled, onBack)
        handlers.add(handler)
        return { handlers.remove(handler) }
    }

    fun dispatch(): Boolean {
        val handler = handlers.lastOrNull { it.enabled() } ?: return false
        handler.onBack()
        return true
    }
}

internal val LocalAppBackDispatcher = staticCompositionLocalOf<AppBackDispatcher?> { null }
