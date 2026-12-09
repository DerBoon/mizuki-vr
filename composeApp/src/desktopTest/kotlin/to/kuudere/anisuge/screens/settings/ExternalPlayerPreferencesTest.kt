package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.r3ap3redit.anisurgex.data.services.SettingsStore
import com.r3ap3redit.anisurgex.player.ExternalPlayerApp
import com.r3ap3redit.anisurgex.player.ExternalPlayerSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.junit.After
import org.junit.Rule
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, InternalTestApi::class)
class ExternalPlayerPreferencesTest {
    @get:Rule val compose = createComposeRule()
    private val directory = Files.createTempDirectory("external-player-settings").toFile()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dataStore = PreferenceDataStoreFactory.createWithPath(scope = scope) {
        directory.resolve("settings.preferences_pb").path.toPath()
    }
    private val store = SettingsStore(dataStore)
    private val toggle = "Use external player by default"

    @After
    fun cleanup() {
        scope.cancel()
        directory.deleteRecursively()
    }

    @Test
    fun selectionAndDefaultPersistAcrossLeavingAndReopeningPreferences() {
        val visible = mutableStateOf(true)
        val width = mutableStateOf(600)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(width.value.dp).verticalScroll(rememberScrollState())) {
                    if (visible.value) ExternalPlayerPreferences(settingsStore = store, loadApps = {
                        listOf(ExternalPlayerApp("VLC", "vlc", true))
                    })
                }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Refresh installed players").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(toggle).performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("VLC").performScrollTo().performClick()
        waitForSettings(ExternalPlayerSettings("vlc", false))
        compose.onNodeWithText(toggle).performScrollTo().assertIsEnabled().performClick()
        waitForSettings(ExternalPlayerSettings("vlc", true))
        assertEquals("vlc", runBlocking { store.lastExternalPlayerIdFlow.first() })
        compose.runOnIdle { visible.value = false }
        compose.waitForIdle()
        compose.runOnIdle { width.value = 360; visible.value = true }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Refresh installed players").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(toggle).performScrollTo().assertIsEnabled().performClick()
        waitForSettings(ExternalPlayerSettings("vlc", false))
        compose.onNodeWithText("System chooser / none").performScrollTo().performClick()
        waitForSettings(ExternalPlayerSettings())
        compose.onNodeWithText(toggle).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun unavailableDefaultCanBeDisabledWithoutInstallingAnotherApp() {
        runBlocking { store.setExternalPlayerSettings(ExternalPlayerSettings("missing", true)) }
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                    ExternalPlayerPreferences(settingsStore = store, loadApps = { emptyList() })
                }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("No supported external players are installed.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(toggle).performScrollTo().assertIsEnabled().performClick()
        waitForSettings(ExternalPlayerSettings("missing", false))
    }

    private fun waitForSettings(expected: ExternalPlayerSettings) {
        compose.waitUntil(5_000) { runBlocking { store.externalPlayerSettingsFlow.first() } == expected }
        compose.waitForIdle()
    }
}
