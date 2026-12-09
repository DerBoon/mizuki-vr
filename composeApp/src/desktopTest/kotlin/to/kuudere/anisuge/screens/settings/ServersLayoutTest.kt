package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.StreamingServerStatusItem
import com.r3ap3redit.anisurgex.theme.AnisugTheme
import com.r3ap3redit.anisurgex.theme.AppColors
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, InternalTestApi::class)
class ServersLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun statusBadgesStayHorizontalOnCompactAndExpandedScreens() {
        val width = mutableStateOf(360)
        val fontScale = mutableStateOf(1.3f)
        val state = SettingsUiState(
            availableServers = listOf(ServerInfo("home", "home"), ServerInfo("HD-1", "HD-1")),
            serverPriority = listOf("home", "HD-1"),
            serverHealth = mapOf("home" to StreamingServerStatusItem("home", "up", 25000),
                "hd-1" to StreamingServerStatusItem("HD-1", "down", failStreak = 3)),
        )
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale.value)) {
                AnisugTheme {
                    Box(Modifier.width(width.value.dp).height(700.dp).background(AppColors.background).verticalScroll(rememberScrollState())) {
                        ServersSettingsTab(state, {}, {}, {}, { _, _ -> }, { _, _ -> }, isMobile = width.value < 520)
                    }
                }
            }
        }
        fun checkBadges() {
            for (text in listOf("25000ms", "Offline")) {
                val node = compose.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode()
                assertTrue(node.boundsInRoot.width > node.boundsInRoot.height, "$text must stay on a horizontal line")
            }
        }
        checkBadges()
        compose.runOnIdle { width.value = 800; fontScale.value = 1f }
        compose.waitForIdle()
        checkBadges()
    }
}
