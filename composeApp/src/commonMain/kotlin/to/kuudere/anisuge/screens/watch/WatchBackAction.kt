package com.r3ap3redit.anisurgex.screens.watch

internal enum class WatchBackAction {
    CloseSettings,
    CloseSidePanel,
    ExitFullscreen,
    LeaveWatch,
}

internal fun watchBackAction(
    settingsOpen: Boolean,
    sidePanelOpen: Boolean,
    fullscreen: Boolean,
): WatchBackAction = when {
    settingsOpen -> WatchBackAction.CloseSettings
    sidePanelOpen -> WatchBackAction.CloseSidePanel
    fullscreen -> WatchBackAction.ExitFullscreen
    else -> WatchBackAction.LeaveWatch
}
