package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Renders a QR code for [content] (e.g. otpauth://… for authenticator apps).
 * Platforms without a QR encoder show a short fallback message.
 */
@Composable
expect fun QrCodeImage(
    content: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "QR code",
)
