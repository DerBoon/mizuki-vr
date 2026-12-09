package com.r3ap3redit.anisurgex.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, InternalTestApi::class)
class DesktopModalBackTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun modalHandlerTakesPrecedenceAndRestoresAppHandlerOnRemoval() {
        val dispatcher = NavigationEventDispatcher()
        val input = androidx.navigationevent.DirectNavigationEventInput()
        val appInfo = AppNavigationInfo()
        var defaultCalls = 0
        var modalCalls = 0
        val defaultHandler = object : NavigationEventHandler<NavigationEventInfo>(appInfo, true, false) {
            override fun onBackCompleted() { defaultCalls++ }
        }
        val modalHandler = object : NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, true, false) {
            override fun onBackCompleted() { modalCalls++ }
        }
        dispatcher.addHandler(defaultHandler)
        dispatcher.addInput(input)
        dispatcher.addHandler(modalHandler)
        input.backCompleted()
        assertEquals(1, modalCalls)
        assertEquals(0, defaultCalls)
        modalHandler.remove()
        val history = dispatcher.history.value
        assertTrue(history.mergedHistory[history.currentIndex] === appInfo)
        input.backCompleted()
        assertEquals(1, defaultCalls)
        dispatcher.removeInput(input)
        defaultHandler.remove()
        dispatcher.dispose()
    }

    @Test
    fun escapeDismissesDialogBeforeNavigatingThePage() {
        val open = mutableStateOf(true)
        var pageBacks = 0
        compose.setContent {
            PlatformNavigationInput { pageBacks++ }
            Box(Modifier.size(300.dp).testTag("page"))
            if (open.value) {
                Dialog(onDismissRequest = { open.value = false }, properties = DialogProperties()) {
                    Box(Modifier.size(100.dp).testTag("dialog"))
                }
            }
        }
        // Window key fallback and mouse Back share this exact dispatcher input.
        compose.runOnIdle { DesktopInputBridge.requestNavigation(DesktopMouseNav.Back) }
        compose.waitForIdle()
        compose.runOnIdle {
            assertFalse(open.value)
            assertEquals(0, pageBacks)
        }
        compose.runOnIdle { DesktopInputBridge.requestNavigation(DesktopMouseNav.Back) }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, pageBacks) }
    }

    @Test
    fun mouseBackDismissesPopupAndForwardDoesNotNavigateBehindIt() {
        val open = mutableStateOf(true)
        val actions = mutableListOf<DesktopMouseNav>()
        compose.setContent {
            PlatformNavigationInput { actions.add(it) }
            Box(Modifier.size(300.dp).testTag("page"))
            if (open.value) {
                Popup(onDismissRequest = { open.value = false }, properties = PopupProperties(focusable = true)) {
                    Box(Modifier.size(100.dp).testTag("popup"))
                }
            }
        }
        compose.runOnIdle { DesktopInputBridge.requestNavigation(DesktopMouseNav.Forward) }
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(open.value)
            assertTrue(actions.isEmpty())
            DesktopInputBridge.requestNavigation(DesktopMouseNav.Back)
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertFalse(open.value)
            assertTrue(actions.isEmpty())
            DesktopInputBridge.requestNavigation(DesktopMouseNav.Back)
        }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(listOf(DesktopMouseNav.Back), actions) }
    }
}
