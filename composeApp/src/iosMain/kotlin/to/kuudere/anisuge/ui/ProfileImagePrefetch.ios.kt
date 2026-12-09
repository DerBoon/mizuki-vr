package com.r3ap3redit.anisurgex.ui

/** iOS: Coil warms on first AsyncImage draw; no separate prefetch hook yet. */
actual fun prefetchProfileImage(url: String) {
    // no-op — memory/disk cache still fills on first paint
}
