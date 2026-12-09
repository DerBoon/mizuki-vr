package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.services.SettingsStore
import com.r3ap3redit.anisurgex.player.ExternalPlayer
import com.r3ap3redit.anisurgex.player.ExternalPlayerApp
import com.r3ap3redit.anisurgex.player.ExternalPlayerSettings
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ExternalPlayerPreferences(
    modifier: Modifier = Modifier,
    settingsStore: SettingsStore = AppComponent.settingsStore,
    loadApps: () -> List<ExternalPlayerApp> = { ExternalPlayer.supportedApps() },
) {
    val settings by settingsStore.externalPlayerSettingsFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf(emptyList<ExternalPlayerApp>()) }
    var refreshKey by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        refreshing = true
        scanError = null
        try {
            apps = withContext(Dispatchers.Default) { loadApps() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            apps = emptyList()
            scanError = "Could not check installed players. Refresh to try again."
        } finally {
            refreshing = false
        }
    }

    fun save(value: ExternalPlayerSettings) {
        if (saving) return
        saving = true
        saveError = null
        scope.launch {
            try {
                settingsStore.setExternalPlayerSettings(value)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                saveError = "Could not save external player preferences. Please try again."
            } finally {
                saving = false
            }
        }
    }

    val current = settings ?: ExternalPlayerSettings()
    val installedApps = apps.filter { it.installed }
    val selectedApp = installedApps.firstOrNull { it.id == current.appId }
    val canEdit = settings != null && !saving && !refreshing

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Saved immediately on this device only. The manual player picker uses the same selection.",
            color = AppColors.textMuted,
            fontSize = 13.sp,
        )
        TextButton(
            onClick = {
                refreshing = true
                refreshKey++
            },
            enabled = !refreshing && !saving,
            colors = ButtonDefaults.textButtonColors(contentColor = AppColors.accent),
        ) {
            Text(if (refreshing) "Checking installed players…" else "Refresh installed players")
        }
        Column(Modifier.selectableGroup()) {
            ExternalPlayerChoice(
                title = "System chooser / none",
                selected = current.appId.isEmpty(),
                enabled = canEdit,
                onClick = { save(ExternalPlayerSettings()) },
            )
            installedApps.forEach { app ->
                ExternalPlayerChoice(
                    title = app.name,
                    selected = app.id == current.appId,
                    enabled = canEdit,
                    onClick = { save(current.copy(appId = app.id)) },
                )
            }
        }
        if (!refreshing && installedApps.isEmpty() && scanError == null) {
            Text("No supported external players are installed.", color = AppColors.textMuted, fontSize = 13.sp)
        }
        SettingsRowDivider()
        SettingsToggleRow(
            title = "Use external player by default",
            checked = current.useByDefault,
            enabled = canEdit && (selectedApp != null || current.useByDefault),
            onCheckedChange = { save(current.copy(useByDefault = it)) },
        )
        Text(
            text = when {
                refreshing -> "Checking whether the selected player is available."
                scanError != null -> "If the selected player is unavailable, playback falls back to the built-in player."
                current.appId.isNotEmpty() && selectedApp == null -> {
                    val name = apps.firstOrNull { it.id == current.appId }?.name ?: current.appId
                    "$name is not installed or supported on this device. Playback falls back to the built-in player. Choose an installed player or refresh after installing it."
                }
                selectedApp == null -> "No default external app is selected. Playback uses the built-in player; opening externally manually uses the system chooser."
                !current.useByDefault -> "Automatic external playback is off. Playback uses the built-in player; your selected app is remembered for the manual picker."
                else -> "Playback uses ${selectedApp.name} by default. If it becomes unavailable, playback falls back to the built-in player."
            },
            color = AppColors.textMuted,
            fontSize = 13.sp,
        )
        scanError?.let { Text(it, color = AppColors.text, fontSize = 13.sp) }
        saveError?.let { Text(it, color = AppColors.text, fontSize = 13.sp) }
    }
}

@Composable
private fun ExternalPlayerChoice(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(
                selectedColor = AppColors.accent,
                unselectedColor = AppColors.textMuted,
            ),
        )
        Text(title, color = if (enabled) AppColors.text else AppColors.textMuted, fontSize = 15.sp)
    }
}
