package com.r3ap3redit.anisurgex.platform.discord

sealed interface ReconnectAction {
    data class Resume(val sessionId: String, val sequence: Int) : ReconnectAction
    data object Identify : ReconnectAction
    data object RefreshToken : ReconnectAction
    data object Stop : ReconnectAction
}

fun reconnectAction(code: Int, sessionId: String?, sequence: Int?): ReconnectAction = when (code) {
    4004 -> ReconnectAction.RefreshToken
    4014 -> ReconnectAction.Stop
    4000 -> if (sessionId != null && sequence != null && sequence > 0) {
        ReconnectAction.Resume(sessionId, sequence)
    } else {
        ReconnectAction.Identify
    }
    4007, 4009 -> ReconnectAction.Identify
    else -> ReconnectAction.Identify
}
