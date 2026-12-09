package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable

/** Filter changes start a new grid; re-entering the same saved destination must not scroll it. */
@Composable
internal fun rememberBrowseGridState(queryKey: Any?): LazyGridState = key(queryKey) {
    rememberLazyGridState()
}

/** Consume a route request once; returning to this entry must not reapply its initial tab. */
@Composable
internal fun ApplyBrowseRouteRequest(request: List<String?>, onApply: () -> Unit) {
    var applied by rememberSaveable { mutableStateOf<List<String?>?>(null) }
    LaunchedEffect(request) {
        if (applied != request) {
            applied = request.toList()
            onApply()
        }
    }
}

/** Retain inactive tabs' scroll state, but never reuse it for a different viewing profile. */
@Composable
internal fun rememberBrowseTabStateHolder(profileKey: String?): SaveableStateHolder = key(profileKey) {
    rememberSaveableStateHolder()
}
