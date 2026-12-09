package com.r3ap3redit.anisurgex.screens.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.platform.PlatformName
import com.r3ap3redit.anisurgex.player.ExternalPlayer
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun rememberExternalPlayerLauncher(
    viewModel: WatchViewModel,
    currentPosition: () -> Double? = { null },
): () -> Unit {
    var showHint by remember { mutableStateOf(false) }
    val skipHint by AppComponent.settingsStore.skipExternalPlayerHintFlow.collectAsState(initial = false)
    val lastAppId by AppComponent.settingsStore.lastExternalPlayerIdFlow.collectAsState(initial = "")
    val scope = rememberCoroutineScope()
    fun play(appId: String?, dontShowAgain: Boolean) {
        if (dontShowAgain) {
            scope.launch { AppComponent.settingsStore.setSkipExternalPlayerHint(true) }
        }
        scope.launch { AppComponent.settingsStore.setLastExternalPlayerId(appId) }
        showHint = false
        viewModel.playInExternalPlayer(appId, currentPositionSec = currentPosition())
    }
    if (showHint) {
        ExternalPlayerHintDialog(
            lastAppId = lastAppId,
            onDismiss = { showHint = false },
            onPlay = { appId, dontShowAgain -> play(appId, dontShowAgain) },
        )
    }
    return {
        if (skipHint) viewModel.playInExternalPlayer(
            lastAppId.takeIf { it.isNotBlank() },
            currentPositionSec = currentPosition(),
        )
        else showHint = true
    }
}

@Composable
private fun ExternalPlayerHintDialog(
    lastAppId: String,
    onDismiss: () -> Unit,
    onPlay: (appId: String?, dontShowAgain: Boolean) -> Unit,
) {
    var dontShowAgain by remember { mutableStateOf(false) }
    val apps = remember {
        listOf(com.r3ap3redit.anisurgex.player.ExternalPlayerApp("System chooser", "", true)) +
            ExternalPlayer.supportedApps()
    }
    val installed = remember(apps) { apps.filter { it.installed } }
    val anyInstalled = installed.isNotEmpty()
    val platform = PlatformName
    var selectedId by remember(apps, lastAppId) {
        mutableStateOf(
            installed.firstOrNull { it.id.equals(lastAppId, ignoreCase = true) }?.id
                ?: installed.firstOrNull()?.id,
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF161616))
                .border(1.dp, AppColors.text.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "External player",
                    color = AppColors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = AppColors.text.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDismiss),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (anyInstalled) "Tap an installed app, then Play"
                else "Supported on $platform",
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            if (!anyInstalled) {
                Text(
                    "No apps installed",
                    color = Color(0xFFFF8A80),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (apps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    apps.forEach { app ->
                        val selected = app.installed && app.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        selected -> AppColors.text.copy(alpha = 0.16f)
                                        app.installed -> AppColors.text.copy(alpha = 0.08f)
                                        else -> AppColors.text.copy(alpha = 0.03f)
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (selected) AppColors.text else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .then(
                                    if (app.installed) Modifier.clickable { selectedId = app.id }
                                    else Modifier,
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                app.name,
                                color = if (app.installed) AppColors.text else AppColors.text.copy(alpha = 0.38f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                when {
                                    !app.installed -> "Not installed"
                                    selected -> "Selected"
                                    app.id.isBlank() -> "Choose app"
                                    else -> "Installed · tap"
                                },
                                color = if (app.installed) AppColors.accent else AppColors.text.copy(alpha = 0.45f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { dontShowAgain = !dontShowAgain }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val boxShape = RoundedCornerShape(6.dp)
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(boxShape)
                        .background(if (dontShowAgain) AppColors.text else Color.Transparent)
                        .border(
                            1.dp,
                            if (dontShowAgain) AppColors.text else AppColors.text.copy(alpha = 0.35f),
                            boxShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (dontShowAgain) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "Don't show again",
                    color = AppColors.text.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel", color = AppColors.text.copy(alpha = 0.75f))
                }
                Button(
                    onClick = {
                        if (anyInstalled) onPlay(selectedId, dontShowAgain) else onDismiss()
                    },
                    enabled = anyInstalled,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.text,
                        disabledContainerColor = AppColors.text.copy(alpha = 0.18f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        if (anyInstalled) "Play" else "Close",
                        color = if (anyInstalled) Color.Black else AppColors.text.copy(alpha = 0.55f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
