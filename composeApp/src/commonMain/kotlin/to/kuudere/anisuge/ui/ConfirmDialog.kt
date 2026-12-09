package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalFocusManager
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.delay

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    dismissLabel: String = "Cancel",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDanger: Boolean = true,
    confirmIcon: ImageVector? = null,
) {
    val strings = LocalAppStrings.current
    val resolvedDismissLabel = if (dismissLabel == "Cancel") strings.cancel else dismissLabel
    var visible by remember { mutableStateOf(false) }
    val dismissFocus = remember { FocusRequester() }
    val confirmFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val isExitDialog = title.contains("Exit", ignoreCase = true) || confirmLabel.contains("Exit", ignoreCase = true)
    val resolvedIcon = confirmIcon ?: when {
        isExitDialog -> Icons.Default.PowerSettingsNew
        isDanger -> Icons.Default.Delete
        else -> null
    }

    fun dismissSafely() {
        focusManager.safeClearFocus(force = true)
        onDismiss()
    }

    fun confirmSafely() {
        focusManager.safeClearFocus(force = true)
        onConfirm()
    }

    LaunchedEffect(Unit) {
        visible = true
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        delay(90)
        confirmFocus.safeRequestFocus()
    }

    PlatformBackHandler(enabled = true, onBack = { dismissSafely() })

    Dialog(
        onDismissRequest = { dismissSafely() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    onClick = { dismissSafely() },
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(70)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    ),
                ),
                exit = fadeOut(tween(55)) + scaleOut(
                    targetScale = 0.82f,
                    animationSpec = tween(85, easing = FastOutSlowInEasing),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppColors.surface)
                        .border(1.dp, AppColors.border, RoundedCornerShape(24.dp))
                        .padding(22.dp)
                        .clickable(
                            onClick = {},
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        color = AppColors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = message,
                        color = AppColors.textMuted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(18.dp))

                    // Clean action button row with rounded glass pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Dismiss / Cancel Button
                        val cancelShape = RoundedCornerShape(14.dp)
                        var isCancelFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(cancelShape)
                                .background(if (isCancelFocused) AppColors.text.copy(alpha = 0.20f) else AppColors.text.copy(alpha = 0.08f), cancelShape)
                                .border(
                                    width = if (isCancelFocused) 1.5.dp else 1.dp,
                                    color = if (isCancelFocused) AppColors.accent else AppColors.text.copy(alpha = 0.12f),
                                    shape = cancelShape,
                                )
                                .onFocusChanged { isCancelFocused = it.isFocused }
                                .tvFocusableClick(
                                    shape = cancelShape,
                                    focusRequester = dismissFocus,
                                    focusProps = { right = confirmFocus },
                                    scaleOnFocus = 1.04f,
                                    onClick = { dismissSafely() },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.Close, null, tint = AppColors.textMuted, modifier = Modifier.size(16.dp))
                                Text(resolvedDismissLabel, color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        // Confirm / Exit Button
                        val confirmShape = RoundedCornerShape(14.dp)
                        var isConfirmFocused by remember { mutableStateOf(false) }
                        val btnBg = when {
                            isConfirmFocused -> if (isExitDialog || isDanger) AppColors.error else AppColors.accent
                            isExitDialog || isDanger -> AppColors.error.copy(alpha = 0.85f)
                            else -> AppColors.accent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(confirmShape)
                                .background(btnBg, confirmShape)
                                .border(
                                    width = if (isConfirmFocused) 2.dp else 0.dp,
                                    color = if (isConfirmFocused) AppColors.text else Color.Transparent,
                                    shape = confirmShape,
                                )
                                .onFocusChanged { isConfirmFocused = it.isFocused }
                                .tvFocusableClick(
                                    shape = confirmShape,
                                    focusRequester = confirmFocus,
                                    focusProps = { left = dismissFocus },
                                    scaleOnFocus = 1.04f,
                                    onClick = { confirmSafely() },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                resolvedIcon?.let {
                                    Icon(it, null, tint = if (isExitDialog || isDanger) AppColors.text else AppColors.onAccent, modifier = Modifier.size(17.dp))
                                }
                                Text(confirmLabel, color = if (isExitDialog || isDanger) AppColors.text else AppColors.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
