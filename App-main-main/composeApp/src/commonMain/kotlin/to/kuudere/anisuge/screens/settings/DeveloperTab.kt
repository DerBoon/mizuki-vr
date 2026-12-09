package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.AppBuildNumber
import com.r3ap3redit.anisurgex.platform.PlatformName

private val TEXT: Color get() = AppColors.text
private val MUTED: Color get() = AppColors.textMuted
private val BORDER: Color get() = AppColors.border

@Composable
fun DeveloperTab(
    debugCaptureEnabled: Boolean,
    debugLogCount: Int,
    debugEventCount: Int,
    onCaptureToggle: (Boolean) -> Unit,
    feedbackWhatDidYouDo: String,
    feedbackWhatWasExpected: String,
    feedbackWhatActuallyHappened: String,
    showFeedbackDialog: Boolean,
    isSubmitting: Boolean,
    onWhatDidYouDoChange: (String) -> Unit,
    onWhatWasExpectedChange: (String) -> Unit,
    onWhatActuallyHappenedChange: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    onSubmitFeedback: () -> Unit,
    showPageHeader: Boolean = true,
) {
    if (showFeedbackDialog) {
        DebugFeedbackDialog(
            whatDidYouDo = feedbackWhatDidYouDo,
            whatWasExpected = feedbackWhatWasExpected,
            whatActuallyHappened = feedbackWhatActuallyHappened,
            isSubmitting = isSubmitting,
            onWhatDidYouDoChange = onWhatDidYouDoChange,
            onWhatWasExpectedChange = onWhatWasExpectedChange,
            onWhatActuallyHappenedChange = onWhatActuallyHappenedChange,
            onDismiss = onDismissFeedback,
            onSubmit = onSubmitFeedback,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Developer",
                subtitle = "Capture logs and submit debug sessions",
                icon = Icons.Default.BugReport,
                iconColor = Color(0xFF94A3B8),
            )
        }

        // Capture toggle card
        SettingsCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (debugCaptureEnabled) "Capturing…" else "Capture Session",
                        color = TEXT,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = debugCaptureEnabled,
                        onCheckedChange = onCaptureToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.onAccent,
                            checkedTrackColor = AppColors.accent,
                            uncheckedThumbColor = MUTED,
                            uncheckedTrackColor = BORDER,
                        ),
                    )
                }

                if (debugCaptureEnabled) {
                    Text(
                        text = "Session is active — logs and events are being captured in memory.",
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp,
                    )
                } else if (debugLogCount > 0 || debugEventCount > 0) {
                    Text(
                        text = "Last session captured $debugLogCount log(s) and $debugEventCount event(s). Enable capture to start a new session.",
                        color = MUTED,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        // Session info card (when idle with previous data)
        if (!debugCaptureEnabled && (debugLogCount > 0 || debugEventCount > 0)) {
            SettingsCard(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Session Summary", color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Logs captured: $debugLogCount", color = MUTED, fontSize = 12.sp)
                    Text("Events captured: $debugEventCount", color = MUTED, fontSize = 12.sp)
                }
            }
        }

        // Device info card
        SettingsCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Device Info", color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                InfoRow("App Version", "$AppVersion+$AppBuildNumber")
                InfoRow("Platform", PlatformName)
            }
        }

        Text(
            text = "Debugging Tips",
            color = TEXT,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "1. Enable Capture Session\n2. Reproduce the issue (e.g., black screen)\n3. Disable Capture Session\n4. Fill in the feedback form\n5. Tap Send to Developer",
            color = MUTED,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun DebugFeedbackDialog(
    whatDidYouDo: String,
    whatWasExpected: String,
    whatActuallyHappened: String,
    isSubmitting: Boolean,
    onWhatDidYouDoChange: (String) -> Unit,
    onWhatWasExpectedChange: (String) -> Unit,
    onWhatActuallyHappenedChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = AppColors.surface,
        titleContentColor = AppColors.text,
        textContentColor = AppColors.text,
        title = { Text("Submit Debug Session", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Please describe what happened so we can fix the issue:",
                    color = MUTED,
                    fontSize = 13.sp,
                )

                OutlinedTextField(
                    value = whatDidYouDo,
                    onValueChange = onWhatDidYouDoChange,
                    label = { Text("What did you do?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSubmitting,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.accent,
                        unfocusedBorderColor = BORDER,
                        focusedLabelColor = AppColors.accent,
                        unfocusedLabelColor = MUTED,
                        cursorColor = AppColors.accent,
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                    ),
                )

                OutlinedTextField(
                    value = whatWasExpected,
                    onValueChange = onWhatWasExpectedChange,
                    label = { Text("What was expected?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSubmitting,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.accent,
                        unfocusedBorderColor = BORDER,
                        focusedLabelColor = AppColors.accent,
                        unfocusedLabelColor = MUTED,
                        cursorColor = AppColors.accent,
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                    ),
                )

                OutlinedTextField(
                    value = whatActuallyHappened,
                    onValueChange = onWhatActuallyHappenedChange,
                    label = { Text("What actually happened?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSubmitting,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.accent,
                        unfocusedBorderColor = BORDER,
                        focusedLabelColor = AppColors.accent,
                        unfocusedLabelColor = MUTED,
                        cursorColor = AppColors.accent,
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                    ),
                )

                if (isSubmitting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(24.dp).height(24.dp),
                            color = AppColors.accent,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Submitting…", color = MUTED, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !isSubmitting && whatDidYouDo.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                    disabledContainerColor = Color(0xFF333333),
                    disabledContentColor = Color(0xFF666666),
                ),
            ) {
                Text("Send to Developer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
            ) {
                Text("Discard", color = MUTED)
            }
        },
    )
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.surface)
            .border(0.5.dp, BORDER, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = MUTED, fontSize = 12.sp)
        Text(text = value, color = TEXT, fontSize = 12.sp)
    }
}
