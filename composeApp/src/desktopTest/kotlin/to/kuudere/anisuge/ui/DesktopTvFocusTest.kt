package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.DesktopComposeTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.r3ap3redit.anisurgex.screens.home.AnisugTab
import com.r3ap3redit.anisurgex.screens.home.FloatingDock
import com.r3ap3redit.anisurgex.screens.home.FloatingDockItem
import com.r3ap3redit.anisurgex.screens.home.LiquidGlassBottomBar
import dev.chrisbanes.haze.HazeState
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, androidx.compose.ui.test.InternalTestApi::class)
class DesktopTvFocusTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun activationKeysFireOncePerPressIncludingRepeatedDownsAndUps() {
        var clicks = 0
        val requester = FocusRequester()
        compose.setContent {
            TestControl("control", focusRequester = requester, onClick = { clicks++ })
        }
        compose.runOnIdle { requester.requestFocus() }
        compose.onNodeWithTag("control").assertIsFocused()

        var expected = 0
        for (key in activationKeys) {
            press(key)
            expected++
            compose.runOnIdle { assertEquals(expected, clicks, "$key normal press") }

            sendRawKey(key, KeyEventType.KeyDown, count = 5)
            compose.runOnIdle { assertEquals(expected, clicks, "$key held down") }
            sendRawKey(key, KeyEventType.KeyUp, count = 3)
            expected++
            compose.runOnIdle { assertEquals(expected, clicks, "$key repeated down/up") }

            press(key)
            expected++
            compose.runOnIdle { assertEquals(expected, clicks, "$key fresh press after release") }
        }
    }

    @Test
    fun disablingDuringAPressCancelsActivationAndRemovesTheFocusStop() {
        var enabled by mutableStateOf(true)
        var clicks = 0
        compose.setContent {
            Row(Modifier.directionalNavigation()) {
                TestControl("before")
                TestControl("control", enabled = enabled, onClick = { clicks++ })
                TestControl("after")
            }
        }
        compose.onNodeWithTag("control").requestFocus()
        sendRawKey(Key.Enter, KeyEventType.KeyDown)
        compose.runOnIdle { enabled = false }
        sendRawKey(Key.Enter, KeyEventType.KeyUp)
        compose.onNodeWithTag("control").assertIsNotEnabled()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
        compose.runOnIdle { assertEquals(0, clicks) }

        compose.onNodeWithTag("before").requestFocus()
        press(Key.Tab)
        compose.onNodeWithTag("after").assertIsFocused()
        for (key in activationKeys) {
            sendRawKey(key, KeyEventType.KeyDown, count = 3)
            sendRawKey(key, KeyEventType.KeyUp, count = 2)
        }
        compose.onNodeWithTag("control").performClick()
        compose.runOnIdle { assertEquals(0, clicks) }

        compose.runOnIdle { enabled = true }
        compose.onNodeWithTag("control").requestFocus()
        press(Key.Enter)
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun helperHasExactlyOneTabStopPerControl() {
        val tags = listOf("first", "second", "third")
        compose.setContent {
            Row(Modifier.directionalNavigation()) {
                tags.forEach { TestControl(it) }
            }
        }
        compose.onNodeWithTag(tags.first()).requestFocus()
        for (tag in tags.drop(1)) {
            press(Key.Tab)
            compose.onNodeWithTag(tag).assertIsFocused()
        }
        for (tag in tags.dropLast(1).asReversed()) {
            shiftTab()
            compose.onNodeWithTag(tag).assertIsFocused()
        }
    }

    @Test
    fun explicitFocusPropertiesAndForcedDpadJumpsPrecedeRootTraversal() {
        val first = FocusRequester()
        val middle = FocusRequester()
        val last = FocusRequester()
        var forcedJumps = 0
        compose.setContent {
            Row(Modifier.directionalNavigation()) {
                Box(
                    Modifier.size(48.dp).testTag("first").tvFocusableClick(
                        focusRequester = first,
                        focusProps = { right = last },
                        onDpad = { key ->
                            if (key == Key.DirectionLeft) {
                                forcedJumps++
                                middle.tryRequestFocus()
                            } else {
                                false
                            }
                        },
                        onClick = {},
                    )
                )
                TestControl("middle", focusRequester = middle)
                TestControl("last", focusRequester = last)
            }
        }
        compose.runOnIdle { first.requestFocus() }
        press(Key.DirectionRight)
        compose.onNodeWithTag("last").assertIsFocused()
        compose.runOnIdle { assertEquals(0, forcedJumps) }

        compose.runOnIdle { first.requestFocus() }
        press(Key.DirectionLeft)
        compose.onNodeWithTag("middle").assertIsFocused()
        compose.runOnIdle { assertEquals(1, forcedJumps) }
    }

    @Test
    fun floatingDockHasOneTabStopPerItemIncludingAcrossDividers() {
        val labels = listOf("Home", "Search", "Settings")
        compose.setContent {
            DockFixture { FloatingDock(items = dockItems(labels, selected = "Search")) }
        }
        assertTabSemantics(labels, selected = "Search")
        assertSingleTabStopPerItem(labels)
    }

    @Test
    fun floatingDockKeepsFocusedKeyAndUpdatesArrowChainAfterReordering() {
        var labels by mutableStateOf(listOf("Home", "Search", "Settings"))
        var selected by mutableStateOf("Home")
        compose.setContent {
            DockFixture {
                FloatingDock(items = dockItems(labels, selected) { selected = it })
            }
        }
        compose.onNodeWithContentDescription("Home").requestFocus()
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Search").assertIsFocused().assertIsNotSelected()

        compose.runOnIdle {
            labels = listOf("Search", "Settings", "Home")
            selected = "Settings"
        }
        compose.onNodeWithContentDescription("Search").assertIsFocused()
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Settings").assertIsFocused()
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Home").assertIsFocused()
        press(Key.DirectionLeft)
        compose.onNodeWithContentDescription("Settings").assertIsFocused()
        press(Key.DirectionLeft)
        compose.onNodeWithContentDescription("Search").assertIsFocused()
        press(Key.Enter)
        compose.onNodeWithContentDescription("Search").assertIsSelected()
        compose.onNodeWithContentDescription("Settings").assertIsNotSelected()
        press(Key.DirectionDown)
        compose.onNodeWithTag("after").assertIsFocused()
    }

    @Test
    fun liquidCanvasTabsExposeLabelsSelectionAndOneFocusStopEach() {
        val labels = listOf("Home", "Schedule", "Search", "Watchlist", "Settings")
        var selected by mutableStateOf(AnisugTab.Bookmarks)
        compose.setContent {
            DockFixture {
                LiquidGlassBottomBar(
                    selectedTab = selected,
                    onTabSelect = { selected = it },
                    hazeState = remember { HazeState() },
                )
            }
        }
        assertTabSemantics(labels, selected = "Watchlist")
        assertSingleTabStopPerItem(labels)

        compose.onNodeWithContentDescription(labels.first()).requestFocus()
        for (label in labels.drop(1)) {
            press(Key.DirectionRight)
            compose.onNodeWithContentDescription(label).assertIsFocused()
        }
        for (label in labels.dropLast(1).asReversed()) {
            press(Key.DirectionLeft)
            compose.onNodeWithContentDescription(label).assertIsFocused()
        }
        compose.onNodeWithContentDescription("Watchlist").assertIsSelected()
        press(Key.NumPadEnter)
        compose.onNodeWithContentDescription("Home").assertIsSelected().assertIsFocused()
        compose.onNodeWithContentDescription("Watchlist").assertIsNotSelected()
    }

    @Test
    fun dockUpdatesDoNotStealTextFieldFocusOrCaretArrows() {
        var text by mutableStateOf(TextFieldValue("anime", TextRange(2)))
        var selected by mutableStateOf(AnisugTab.Home)
        val requester = FocusRequester()
        compose.setContent {
            Column(Modifier.directionalNavigation()) {
                Row {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier.width(140.dp).testTag("editor").focusRequester(requester),
                    )
                    FloatingDock(
                        items = dockItems(
                            labels = listOf("Home", "Search"),
                            selected = selected.name,
                        ),
                    )
                }
                LiquidGlassBottomBar(
                    selectedTab = selected,
                    onTabSelect = { selected = it },
                    hazeState = remember { HazeState() },
                )
            }
        }
        compose.runOnIdle { requester.requestFocus() }
        press(Key.DirectionRight)
        compose.onNodeWithTag("editor").assertIsFocused()
        compose.runOnIdle { assertEquals(TextRange(3), text.selection) }

        compose.runOnIdle { selected = AnisugTab.Search }
        compose.onNodeWithTag("editor").assertIsFocused()
        press(Key.DirectionLeft)
        compose.onNodeWithTag("editor").assertIsFocused()
        compose.runOnIdle { assertEquals(TextRange(2), text.selection) }
    }

    private fun assertTabSemantics(labels: List<String>, selected: String) {
        val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        compose.onAllNodes(tabRole).assertCountEquals(labels.size)
        for (label in labels) {
            val node = compose.onNodeWithContentDescription(label)
                .assert(tabRole)
                .assertContentDescriptionEquals(label)
                .assertHasClickAction()
            if (label == selected) node.assertIsSelected() else node.assertIsNotSelected()
        }
    }

    private fun assertSingleTabStopPerItem(labels: List<String>) {
        compose.onNodeWithTag("before").requestFocus()
        for (label in labels) {
            press(Key.Tab)
            compose.onNodeWithContentDescription(label).assertIsFocused()
        }
        press(Key.Tab)
        compose.onNodeWithTag("after").assertIsFocused()
        for (label in labels.asReversed()) {
            shiftTab()
            compose.onNodeWithContentDescription(label).assertIsFocused()
        }
        shiftTab()
        compose.onNodeWithTag("before").assertIsFocused()
    }

    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
    }

    private fun shiftTab() {
        compose.onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
    }

    // KeyInjectionScope rejects duplicate downs/ups; native repeats need the scene input path.
    @OptIn(InternalComposeUiApi::class)
    private fun sendRawKey(key: Key, type: KeyEventType, count: Int = 1) {
        compose.runOnIdle {
            repeat(count) { (compose as DesktopComposeTestRule).scene.sendKeyEvent(KeyEvent(key = key, type = type)) }
        }
    }

    @Composable
    private fun TestControl(
        tag: String,
        enabled: Boolean = true,
        focusRequester: FocusRequester? = null,
        onClick: () -> Unit = {},
    ) {
        Box(
            Modifier.size(48.dp).testTag(tag).tvFocusableClick(
                enabled = enabled,
                focusRequester = focusRequester,
                onClick = onClick,
            )
        )
    }

    @Composable
    private fun DockFixture(content: @Composable () -> Unit) {
        Column(Modifier.directionalNavigation()) {
            TestControl("before")
            content()
            TestControl("after")
        }
    }

    private fun dockItems(
        labels: List<String>,
        selected: String,
        onSelect: (String) -> Unit = {},
    ): List<FloatingDockItem> = labels.map { label ->
        FloatingDockItem(
            key = label,
            label = label,
            selected = label == selected,
            isDividerBefore = label == "Settings",
            onClick = { onSelect(label) },
        )
    }

    private companion object {
        val activationKeys = listOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.Spacebar)
    }
}
