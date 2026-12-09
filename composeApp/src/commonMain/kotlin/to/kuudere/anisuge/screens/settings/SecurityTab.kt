package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.platform.QrCodeImage
import com.r3ap3redit.anisurgex.theme.AppColors

private val CardShape = RoundedCornerShape(20.dp)
private val ButtonShape = RoundedCornerShape(14.dp)
private val FieldShape = RoundedCornerShape(14.dp)
private val IconBadgeShape = RoundedCornerShape(8.dp)

@Composable
fun SecurityTab(
    appLockAvailable: Boolean,
    appLockEnabled: Boolean,
    onAppLockChange: (Boolean) -> Unit,
    totpEnabled: Boolean,
    isLoadingTotp: Boolean,
    isBusy: Boolean,
    setupSecret: String?,
    setupOtpauthUrl: String?,
    backupCodes: List<String>?,
    passwordField: String,
    codeField: String,
    onPasswordChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onStartSetup: () -> Unit,
    onConfirmSetup: () -> Unit,
    onCancelSetup: () -> Unit,
    onDisable: () -> Unit,
    onRegenerateBackupCodes: () -> Unit,
    onDismissBackupCodes: () -> Unit,
    errorMessage: String?,
    showPageHeader: Boolean = true,
) {

    var copiedHint by remember { mutableStateOf<String?>(null) }

    fun copy(text: String, hint: String) {
        com.r3ap3redit.anisurgex.platform.copyToClipboard(text)
        copiedHint = hint
    }

    // Parent Settings already scrolls — no nested verticalScroll.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Security",
                subtitle = "Device lock and two-factor authentication",
                icon = Icons.Rounded.Shield,
                iconColor = Color(0xFFEF4444),
            )
        }

        // ── Device lock ───────────────────────────────────────────────────
        SectionHeader(icon = Icons.Rounded.Fingerprint, title = "Device lock")
        SurfaceCard {
            if (!appLockAvailable) {
                EmptyHint(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Biometrics unavailable",
                    body = "This device doesn’t support fingerprint or face unlock for the app.",
                )
            } else {
                ToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = "App lock",
                    subtitle = if (appLockEnabled) {
                        "On — unlock once when you open the app (not when switching apps)"
                    } else {
                        "Off — no fingerprint or face check on open"
                    },
                    checked = appLockEnabled,
                    onCheckedChange = onAppLockChange,
                )
            }
        }

        // ── Two-factor ────────────────────────────────────────────────────
        SectionHeader(icon = Icons.Rounded.Shield, title = "Two-factor authentication")

        SurfaceCard {
            when {
                isLoadingTotp -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = AppColors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                backupCodes != null -> {
                    BackupCodesPanel(
                        codes = backupCodes,
                        onCopyAll = {
                            copy(backupCodes.joinToString("\n"), "Backup codes copied")
                        },
                        onDone = onDismissBackupCodes,
                    )
                }

                setupSecret != null -> {
                    TotpSetupPanel(
                        secret = setupSecret,
                        otpauthUrl = setupOtpauthUrl,
                        codeField = codeField,
                        isBusy = isBusy,
                        onCodeChange = onCodeChange,
                        onConfirm = onConfirmSetup,
                        onCancel = onCancelSetup,
                        onCopySecret = {
                            copy(setupSecret.replace(" ", ""), "Key copied")
                        },
                        onCopyOtpauth = {
                            val url = setupOtpauthUrl?.takeIf { it.isNotBlank() }
                                ?: buildOtpauthUrl(setupSecret)
                            copy(url, "Setup link copied")
                        },
                        copiedHint = copiedHint,
                    )
                }

                totpEnabled -> {
                    StatusBanner(
                        enabled = true,
                        title = "Authenticator enabled",
                        body = "New logins need a 6-digit code from your authenticator app.",
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Disable or rotate backup codes",
                        color = AppColors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Confirm with your password and a current code.",
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    SecurityField(
                        value = passwordField,
                        onValueChange = onPasswordChange,
                        label = "Password",
                        password = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    SecurityField(
                        value = codeField,
                        onValueChange = onCodeChange,
                        label = "Authenticator or backup code",
                        password = false,
                        keyboardType = KeyboardType.Text,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        label = "New backup codes",
                        onClick = onRegenerateBackupCodes,
                        enabled = !isBusy && codeField.isNotBlank(),
                        loading = isBusy,
                        icon = Icons.Rounded.Key,
                    )
                    Spacer(Modifier.height(8.dp))
                    DangerOutlinedButton(
                        label = "Disable 2FA",
                        onClick = onDisable,
                        enabled = !isBusy && passwordField.isNotBlank() && codeField.isNotBlank(),
                        loading = isBusy,
                    )
                }

                else -> {
                    StatusBanner(
                        enabled = false,
                        title = "Authenticator off",
                        body = "Use Google Authenticator, Aegis, or Authy for login codes.",
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Confirm your password to start setup",
                        color = AppColors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    SecurityField(
                        value = passwordField,
                        onValueChange = onPasswordChange,
                        label = "Password",
                        password = true,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        label = "Set up authenticator",
                        onClick = onStartSetup,
                        enabled = !isBusy && passwordField.isNotBlank(),
                        loading = isBusy,
                        icon = Icons.Rounded.Security,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                ErrorBanner(message = errorMessage)
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

// ── Setup ─────────────────────────────────────────────────────────────────────

@Composable
private fun TotpSetupPanel(
    secret: String,
    otpauthUrl: String?,
    codeField: String,
    isBusy: Boolean,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onCopySecret: () -> Unit,
    onCopyOtpauth: () -> Unit,
    copiedHint: String?,
) {
    val cleanSecret = remember(secret) { secret.replace(" ", "").uppercase() }
    val displaySecret = remember(cleanSecret) { formatSecretGrouped(cleanSecret) }
    val qrPayload = remember(cleanSecret, otpauthUrl) {
        otpauthUrl?.takeIf { it.isNotBlank() } ?: buildOtpauthUrl(cleanSecret)
    }

    StepLabel(number = 1, title = "Scan this QR code")
    Text(
        "In Google Authenticator: + → Scan a QR code",
        color = AppColors.textMuted,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 36.dp, bottom = 10.dp),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                .background(AppColors.text)
                .padding(12.dp),
        ) {
            QrCodeImage(
                content = qrPayload,
                modifier = Modifier.size(196.dp),
                contentDescription = "Authenticator setup QR code",
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    StepLabel(number = 2, title = "Or enter the key manually")
    Text(
        "Choose Time-based when the app asks for key type.",
        color = AppColors.textMuted,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 36.dp, bottom = 10.dp),
    )

    MetaGrid(
        items = listOf(
            "Account" to "Mizuki",
            "Key type" to "Time-based",
            "Details" to "SHA1 · 6 digits · 30s",
        ),
    )

    Spacer(Modifier.height(10.dp))
    Text(
        "Your key",
        color = AppColors.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        displaySecret,
        color = AppColors.text,
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.background)
            .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SecondaryButton(
            label = "Copy key",
            onClick = onCopySecret,
            icon = Icons.Rounded.ContentCopy,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            label = "Copy link",
            onClick = onCopyOtpauth,
            icon = Icons.Rounded.QrCode2,
            modifier = Modifier.weight(1f),
        )
    }
    if (!copiedHint.isNullOrBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
            copiedHint,
            color = AppColors.accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }

    Spacer(Modifier.height(18.dp))
    StepLabel(number = 3, title = "Confirm with a code")
    Text(
        "Enter the current 6-digit code from the app.",
        color = AppColors.textMuted,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 36.dp, bottom = 10.dp),
    )
    SecurityField(
        value = codeField,
        onValueChange = onCodeChange,
        label = "6-digit code",
        password = false,
        keyboardType = KeyboardType.Number,
    )
    Spacer(Modifier.height(14.dp))
    PrimaryButton(
        label = "Confirm & enable",
        onClick = onConfirm,
        enabled = !isBusy && codeField.isNotBlank(),
        loading = isBusy,
        icon = Icons.Rounded.CheckCircle,
    )
    Spacer(Modifier.height(8.dp))
    SecondaryButton(
        label = "Cancel setup",
        onClick = onCancel,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BackupCodesPanel(
    codes: List<String>,
    onCopyAll: () -> Unit,
    onDone: () -> Unit,
) {
    StatusBanner(
        enabled = true,
        title = "Save these backup codes",
        body = "Shown once. Each code works only one time if you lose your authenticator.",
    )
    Spacer(Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.background)
            .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        codes.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { code ->
                    Text(
                        code,
                        color = AppColors.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.surfaceVariant)
                            .padding(vertical = 10.dp),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    PrimaryButton(
        label = "Copy all codes",
        onClick = onCopyAll,
        icon = Icons.Rounded.ContentCopy,
    )
    Spacer(Modifier.height(8.dp))
    SecondaryButton(
        label = "I’ve saved them",
        onClick = onDone,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(AppColors.accent.copy(alpha = 0.16f))
                .border(0.5.dp, AppColors.accent.copy(alpha = 0.4f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = AppColors.accent, modifier = Modifier.size(15.dp))
        }
        Text(
            title,
            color = AppColors.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
    }
}

@Composable
private fun SurfaceCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(DockFrostCardBrush)
            .border(1.dp, DockFrostBorderBrush, CardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        content()
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(IconBadgeShape)
                .background(AppColors.accent.copy(alpha = 0.14f))
                .border(
                    0.8.dp,
                    AppColors.accent.copy(alpha = 0.28f),
                    IconBadgeShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = AppColors.accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = AppColors.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        SkeuoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = AppColors.accent,
        )
    }
}

@Composable
private fun StatusBanner(enabled: Boolean, title: String, body: String) {
    val tint = if (enabled) AppColors.accent else AppColors.textMuted
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (enabled) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(body, color = AppColors.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Text(
        message,
        color = AppColors.error,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.error.copy(alpha = 0.10f))
            .border(1.dp, AppColors.error.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(12.dp),
    )
}

@Composable
private fun EmptyHint(icon: ImageVector, title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = AppColors.textDim, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            color = AppColors.textMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun StepLabel(number: Int, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(AppColors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                color = AppColors.onAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(title, color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MetaGrid(items: List<Pair<String, String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.background)
            .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        items.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = AppColors.textMuted, fontSize = 13.sp)
                Text(value, color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            if (index < items.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(AppColors.border),
                )
            }
        }
    }
}

@Composable
private fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(48.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.accent,
            contentColor = AppColors.onAccent,
            disabledContainerColor = AppColors.accent.copy(alpha = 0.35f),
            disabledContentColor = AppColors.onAccent.copy(alpha = 0.55f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = AppColors.onAccent,
            )
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = AppColors.text,
            disabledContentColor = AppColors.textDim,
        ),
        border = BorderStroke(1.dp, AppColors.border),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.accent)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DangerOutlinedButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = AppColors.error,
            disabledContentColor = AppColors.error.copy(alpha = 0.4f),
        ),
        border = BorderStroke(
            1.dp,
            if (enabled) AppColors.error.copy(alpha = 0.55f) else AppColors.error.copy(alpha = 0.2f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = AppColors.error,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SecurityField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    password: Boolean,
    keyboardType: KeyboardType = if (password) com.r3ap3redit.anisurgex.platform.passwordKeyboardType else KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (password) com.r3ap3redit.anisurgex.platform.passwordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppColors.accent,
            unfocusedBorderColor = AppColors.border,
            focusedContainerColor = AppColors.background,
            unfocusedContainerColor = AppColors.background,
            focusedTextColor = AppColors.text,
            unfocusedTextColor = AppColors.text,
            focusedLabelColor = AppColors.accent,
            unfocusedLabelColor = AppColors.textMuted,
            cursorColor = AppColors.accent,
        ),
    )
}

private fun formatSecretGrouped(secret: String): String =
    secret.chunked(4).joinToString(" ")

private fun buildOtpauthUrl(secret: String): String {
    val clean = secret.replace(" ", "").uppercase()
    return "otpauth://totp/Anisurge?secret=$clean&issuer=Anisurge&algorithm=SHA1&digits=6&period=30"
}
