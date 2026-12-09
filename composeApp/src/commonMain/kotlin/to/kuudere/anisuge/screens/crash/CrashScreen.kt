package com.r3ap3redit.anisurgex.screens.crash

import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.platform.copyToClipboard
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.tvFocusableClick

@Serializable
data class CrashReportData(
    val appName: String = "",
    @SerialName("stackTrace") val stackTrace: String = "",
    @SerialName("deviceModel") val deviceModel: String = "",
    @SerialName("androidVersion") val osVersion: String = "",
    @SerialName("appVersion") val appVersion: String = "",
    val timestamp: String = "",
) {
    val formattedDetails: String
        get() = buildString {
            appendLine("=== Crash Report ===")
            appendLine("App: $appName v$appVersion")
            appendLine("Device: $deviceModel")
            appendLine("OS: $osVersion")
            appendLine("Time: $timestamp")
            appendLine()
            appendLine("--- Stack Trace ---")
            append(stackTrace)
        }
}

fun parseCrashReportJson(json: String): CrashReportData? {
    return runCatching {
        Json.decodeFromString<CrashReportData>(json)
    }.getOrNull()
}

@Composable
fun CrashScreen(
    crashData: CrashReportData,
    onRestart: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    var sentState by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()

    val copyFocus = remember { FocusRequester() }
    val sendFocus = remember { FocusRequester() }
    val restartFocus = remember { FocusRequester() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.backgroundGradient)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            // Minimalist Error Icon Badge
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF453A).copy(alpha = 0.15f))
                    .border(1.dp, Color(0xFFFF453A).copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.BugReport,
                    contentDescription = null,
                    tint = Color(0xFFFF453A),
                    modifier = Modifier.size(32.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Anisurge ran into a problem",
                color = AppColors.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "The app encountered an unexpected error. Details have been captured to help resolve the issue.",
                color = AppColors.text.copy(alpha = 0.65f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )

            Spacer(Modifier.height(18.dp))

            // Stack trace glass card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.text.copy(alpha = 0.05f))
                    .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = crashData.formattedDetails,
                    color = AppColors.text.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp,
                )
            }

            Spacer(Modifier.height(18.dp))

            // Action Buttons with TV remote support
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Copy button
                val copyShape = RoundedCornerShape(12.dp)
                var isCopyFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(copyShape)
                        .background(if (isCopyFocused) AppColors.text.copy(alpha = 0.22f) else AppColors.text.copy(alpha = 0.08f), copyShape)
                        .border(
                            width = if (isCopyFocused) 1.5.dp else 1.dp,
                            color = if (isCopyFocused) AppColors.accent else AppColors.text.copy(alpha = 0.12f),
                            shape = copyShape,
                        )
                        .onFocusChanged { isCopyFocused = it.isFocused }
                        .tvFocusableClick(
                            shape = copyShape,
                            focusRequester = copyFocus,
                            focusProps = {
                                right = sendFocus
                                down = restartFocus
                            },
                            scaleOnFocus = 1.04f,
                            onClick = {
                                copyToClipboard(crashData.formattedDetails)
                                copied = true
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.ContentCopy, null, tint = AppColors.text, modifier = Modifier.size(18.dp))
                        Text(if (copied) "Copied ✓" else "Copy Log", color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                // Send button
                val sendShape = RoundedCornerShape(12.dp)
                var isSendFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(sendShape)
                        .background(if (isSendFocused) AppColors.text.copy(alpha = 0.22f) else AppColors.text.copy(alpha = 0.08f), sendShape)
                        .border(
                            width = if (isSendFocused) 1.5.dp else 1.dp,
                            color = if (isSendFocused) AppColors.accent else AppColors.text.copy(alpha = 0.12f),
                            shape = sendShape,
                        )
                        .onFocusChanged { isSendFocused = it.isFocused }
                        .tvFocusableClick(
                            shape = sendShape,
                            focusRequester = sendFocus,
                            focusProps = {
                                left = copyFocus
                                right = restartFocus
                                down = restartFocus
                            },
                            scaleOnFocus = 1.04f,
                            onClick = {
                                sentState = null
                                scope.launch {
                                    val result = AppComponent.bffCrashReportService.sendReport(
                                        stackTrace = crashData.stackTrace,
                                        deviceModel = crashData.deviceModel,
                                        osVersion = crashData.osVersion,
                                        appVersion = crashData.appVersion,
                                    )
                                    sentState = result.isSuccess
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = AppColors.text, modifier = Modifier.size(18.dp))
                        Text(
                            text = when (sentState) {
                                null -> "Send Report"
                                true -> "Sent ✓"
                                false -> "Retry Send"
                            },
                            color = AppColors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }

                // Restart button (Primary CTA)
                val restartShape = RoundedCornerShape(12.dp)
                var isRestartFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .clip(restartShape)
                        .background(if (isRestartFocused) AppColors.accent else AppColors.text, restartShape)
                        .border(
                            width = if (isRestartFocused) 2.dp else 0.dp,
                            color = if (isRestartFocused) AppColors.accent else Color.Transparent,
                            shape = restartShape,
                        )
                        .onFocusChanged { isRestartFocused = it.isFocused }
                        .tvFocusableClick(
                            shape = restartShape,
                            focusRequester = restartFocus,
                            focusProps = {
                                left = sendFocus
                                up = copyFocus
                            },
                            scaleOnFocus = 1.04f,
                            onClick = onRestart,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Refresh, null, tint = if (isRestartFocused) AppColors.text else Color.Black, modifier = Modifier.size(20.dp))
                        Text("Restart App", color = if (isRestartFocused) AppColors.text else Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
