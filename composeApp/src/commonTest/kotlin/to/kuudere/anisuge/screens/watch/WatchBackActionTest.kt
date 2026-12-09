package com.r3ap3redit.anisurgex.screens.watch

import kotlin.test.Test
import kotlin.test.assertEquals

class WatchBackActionTest {
    @Test
    fun settingsOverlayTakesPriorityOverSidePanelAndFullscreen() {
        assertEquals(
            WatchBackAction.CloseSettings,
            watchBackAction(settingsOpen = true, sidePanelOpen = true, fullscreen = true),
        )
    }

    @Test
    fun sidePanelClosesBeforeLeavingWatchOrFullscreen() {
        assertEquals(
            WatchBackAction.CloseSidePanel,
            watchBackAction(settingsOpen = false, sidePanelOpen = true, fullscreen = false),
        )
        assertEquals(
            WatchBackAction.CloseSidePanel,
            watchBackAction(settingsOpen = false, sidePanelOpen = true, fullscreen = true),
        )
    }

    @Test
    fun fullscreenClosesBeforeWatchNavigation() {
        assertEquals(
            WatchBackAction.ExitFullscreen,
            watchBackAction(settingsOpen = false, sidePanelOpen = false, fullscreen = true),
        )
    }

    @Test
    fun leavesWatchOnlyWhenNoPanelOrFullscreenIsActive() {
        assertEquals(
            WatchBackAction.LeaveWatch,
            watchBackAction(settingsOpen = false, sidePanelOpen = false, fullscreen = false),
        )
    }
}
