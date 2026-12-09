package com.r3ap3redit.anisurgex.platform

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.launch

@Composable
actual fun TvPairingQrCode(
    payload: String,
    modifier: Modifier,
) {
    val image = remember(payload) {
        runCatching { createQrImageBitmap(payload, 512) }.getOrNull()
    }
    if (image != null) {
        androidx.compose.foundation.Image(
            bitmap = image,
            contentDescription = "TV login QR code",
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = modifier,
        )
    } else {
        androidx.compose.material3.Text(
            text = "Generating QR code…",
            color = Color.Black.copy(alpha = 0.6f),
            fontSize = 12.sp,
        )
    }
}

@Composable
actual fun TvQrPairingAction(
    modifier: Modifier,
    enabled: Boolean,
) {
    if (!enabled || !ENABLE_TV_QR_PAIRING_FROM_PHONE) {
        Text(
            "Sign in to link a TV",
            color = AppColors.text.copy(alpha = 0.6f),
            fontSize = 13.sp,
            modifier = modifier,
        )
        return
    }

    val scope = rememberCoroutineScope()
    var manualCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isPairing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isPairing) {
            CircularProgressIndicator(color = AppColors.accent, strokeWidth = 3.dp)
            Spacer(Modifier.height(8.dp))
            Text("Linking TV…", color = AppColors.text.copy(alpha = 0.7f), fontSize = 14.sp)
        } else if (success) {
            Text(
                "✓ ${message ?: "TV linked"}",
                color = Color(0xFF4CAF50),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
        } else {
            Text(
                "Enter the code shown on your TV",
                color = AppColors.text.copy(alpha = 0.6f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = manualCode,
                onValueChange = {
                    manualCode = it.uppercase().filter { ch ->
                        ch.isLetterOrDigit() || ch == '-'
                    }.take(9)
                },
                singleLine = true,
                label = { Text("Code (e.g. ABCD-EFGH)") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        isPairing = true
                        message = null
                        success = false
                        try {
                            val code = normalizeTvCode(manualCode)
                                ?: throw Exception("Enter the 8-character code from your TV")
                            val result = AppComponent.authService.approveTvCloudPair(code)
                            success = true
                            message =
                                "Linked ${result.deviceName.ifBlank { "TV" }} — finish on the TV"
                        } catch (e: Exception) {
                            message = e.message ?: "Could not link TV"
                        } finally {
                            isPairing = false
                        }
                    }
                },
                enabled = manualCode.replace("-", "").length >= 8,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Link TV", fontWeight = FontWeight.SemiBold)
            }
            message?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    color = if (success) Color(0xFF4CAF50) else AppColors.error,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

private fun normalizeTvCode(raw: String): String? {
    val compact = raw.uppercase().replace(Regex("[^A-Z0-9]"), "")
    if (compact.length != 8) return null
    return "${compact.take(4)}-${compact.drop(4)}"
}
