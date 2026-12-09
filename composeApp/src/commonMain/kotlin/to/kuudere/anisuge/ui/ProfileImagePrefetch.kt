package com.r3ap3redit.anisurgex.ui

/**
 * Warm Coil (or platform image loader) for a static profile photo URL so Settings
 * re-entry paints from memory/disk instead of flashing a placeholder.
 */
expect fun prefetchProfileImage(url: String)
