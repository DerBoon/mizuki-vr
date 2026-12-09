package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.CaptureActivity
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.theme.AppColors
import java.util.EnumMap
import kotlinx.coroutines.launch

private const val QR_SCAN_ACTION = "com.google.zxing.client.android.SCAN"
private const val QR_SCAN_FORMATS_EXTRA = "SCAN_FORMATS"
private const val QR_SCAN_PROMPT_EXTRA = "PROMPT_MESSAGE"
private const val QR_SCAN_BEEP_EXTRA = "BEEP_ENABLED"
private const val QR_SCAN_ORIENTATION_LOCKED_EXTRA = "SCAN_ORIENTATION_LOCKED"
private const val QR_SCAN_RESULT_EXTRA = "SCAN_RESULT"

@Composable
actual fun TvPairingQrCode(
    payload: String,
    modifier: Modifier,
) {
    val bitmap = remember(payload) {
        runCatching { createQrBitmap(payload, size = 512) }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "TV login QR code",
            modifier = modifier,
        )
    }
}

@Composable
actual fun TvQrPairingAction(
    modifier: Modifier,
    enabled: Boolean,
) {
    val interactive = enabled && ENABLE_TV_QR_PAIRING_FROM_PHONE
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var isPairing by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }

    fun approveCode(code: String) {
        coroutineScope.launch {
            isPairing = true
            message = null
            success = false
            val result = approveTvCloudCode(code)
            isPairing = false
            success = result.success
            message = result.message
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val contents = result.data?.getStringExtra(QR_SCAN_RESULT_EXTRA)
        if (result.resultCode != Activity.RESULT_OK || contents.isNullOrBlank()) {
            message = "No QR scanned"
            return@rememberLauncherForActivityResult
        }
        val code = extractTvUserCode(contents)
        if (code.isNullOrBlank()) {
            message = "Not an Anisurge TV QR"
            return@rememberLauncherForActivityResult
        }
        approveCode(code)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            isPairing -> {
                CircularProgressIndicator(
                    color = AppColors.accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Linking TV…",
                    color = AppColors.text.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                )
            }
            success -> {
                Text(
                    "✓ ${message ?: "TV linked"}",
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        success = false
                        message = null
                        manualCode = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.accent,
                        contentColor = AppColors.onAccent,
                    ),
                ) {
                    Text("Link another TV", fontWeight = FontWeight.SemiBold)
                }
            }
            else -> {
                if (interactive) {
                    Button(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                message = "Scanner unavailable"
                            } else {
                                val intent = Intent(activity, CaptureActivity::class.java).apply {
                                    action = QR_SCAN_ACTION
                                    putExtra(QR_SCAN_FORMATS_EXTRA, "QR_CODE")
                                    putExtra(QR_SCAN_PROMPT_EXTRA, "Scan Anisurge TV QR")
                                    putExtra(QR_SCAN_BEEP_EXTRA, false)
                                    putExtra(QR_SCAN_ORIENTATION_LOCKED_EXTRA, false)
                                }
                                launcher.launch(intent)
                            }
                        },
                        enabled = interactive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.accent,
                            contentColor = AppColors.onAccent,
                        ),
                    ) {
                        Text("Scan TV QR", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Or type the code from your TV",
                        color = AppColors.text.copy(alpha = 0.55f),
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
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.accent,
                            cursorColor = AppColors.accent,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { approveCode(manualCode) },
                        enabled = manualCode.replace("-", "").length >= 8,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.surface,
                            contentColor = AppColors.text,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Link TV", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        "Sign in to link a TV",
                        color = AppColors.text.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                    )
                }
                message?.let {
                    Text(
                        text = it,
                        color = if (success) Color(0xFF4CAF50) else AppColors.error,
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

private data class PairingResult(val success: Boolean, val message: String)

private fun createQrBitmap(payload: String, size: Int): Bitmap {
    val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
        put(EncodeHintType.MARGIN, 1)
        put(EncodeHintType.CHARACTER_SET, "UTF-8")
    }
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
        it.setPixels(pixels, 0, size, 0, 0, size, size)
    }
}

/** Extract user code from deep link or bare code string. */
private fun extractTvUserCode(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    // anisurge://tv-login?code=ABCD-EFGH  (or anisurgex scheme)
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
    if (uri != null && (uri.scheme == "anisurge" || uri.scheme == "anisurgex") &&
        uri.host == "tv-login"
    ) {
        val code = uri.getQueryParameter("code")
        if (!code.isNullOrBlank()) return code
        // Legacy LAN QR still has host/port/nonce — reject with clear message upstream
        if (!uri.getQueryParameter("host").isNullOrBlank()) {
            return null
        }
    }
    // Bare code ABCD-EFGH or ABCDEFGH
    val compact = trimmed.uppercase().replace(Regex("[^A-Z0-9]"), "")
    if (compact.length == 8) {
        return "${compact.take(4)}-${compact.drop(4)}"
    }
    return null
}

private suspend fun approveTvCloudCode(raw: String): PairingResult {
    val code = extractTvUserCode(raw) ?: return PairingResult(
        false,
        "Invalid code. Use the code or QR shown on your TV (online login).",
    )
    return try {
        val result = AppComponent.authService.approveTvCloudPair(code)
        PairingResult(
            true,
            "Linked ${result.deviceName.ifBlank { "TV" }} — it will finish signing in shortly",
        )
    } catch (e: Exception) {
        PairingResult(false, e.message ?: "Could not link TV")
    }
}
