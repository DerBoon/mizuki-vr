package com.r3ap3redit.anisurgex.screens.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-wide trigger for the Level-Up overlay animation.
 *
 * Any ViewModel or service can call [LevelUpTrigger.fire(level)] to show
 * the full-screen level-up celebration overlay, regardless of which screen
 * the user is currently on.
 *
 * Usage:
 *   // After detecting a level-up (e.g. from WatchXpResponse.didLevelUp)
 *   if (response.didLevelUp) {
 *       LevelUpTrigger.fire(response.level)
 *   }
 */
object LevelUpTrigger {
    private val _current = MutableStateFlow<Int?>(null)

    /** Observe from a Composable via `.collectAsState()`. */
    val current: StateFlow<Int?> = _current.asStateFlow()

    /** Show the level-up overlay for [level]. */
    fun fire(level: Int) {
        _current.value = level
    }

    /** Dismiss the overlay (called automatically after animation completes). */
    fun clear() {
        _current.value = null
    }
}
