package com.r3ap3redit.anisurgex.platform

import androidx.core.net.toUri
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.theme.AppColors
import java.util.EnumMap
import kotlinx.coroutines.launch

private val TvAccent = Color(0xFF38BDF8)
private val SuccessGreen = Color(0xFF22C55E)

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
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var linkedDevice by remember { mutableStateOf<String?>(null) }
    var isPairing by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }

    fun approveCode(code: String) {
        coroutineScope.launch {
            isPairing = true
            errorMessage = null
            successMessage = null
            linkedDevice = null
            val result = approveTvCloudCode(code)
            isPairing = false
            if (result.success) {
                successMessage = result.message
                linkedDevice = result.deviceName
                manualCode = ""
            } else {
                errorMessage = result.message
            }
        }
    }

    fun onScanPayload(raw: String) {
        showScanner = false
        val code = extractTvUserCode(raw)
        if (code.isNullOrBlank()) {
            errorMessage = "That QR isn’t an Anisurge TV login code"
            return
        }
        approveCode(code)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            errorMessage = null
            showScanner = true
        } else {
            errorMessage = "Camera permission needed to scan the TV QR"
        }
    }

    fun openScanner() {
        errorMessage = null
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            showScanner = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showScanner) {
        SquareQrScannerDialog(
            onResult = ::onScanPayload,
            onDismiss = { showScanner = false },
        )
    }

    AnimatedContent(
        targetState = when {
            isPairing -> "loading"
            successMessage != null -> "success"
            else -> "idle"
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "tv_link_state",
        modifier = modifier.fillMaxWidth(),
    ) { state ->
        when (state) {
            "loading" -> LinkLoadingCard()
            "success" -> LinkSuccessCard(
                deviceName = linkedDevice ?: "TV",
                message = successMessage.orEmpty(),
                onAgain = {
                    successMessage = null
                    linkedDevice = null
                    errorMessage = null
                    manualCode = ""
                },
            )
            else -> LinkIdleCard(
                interactive = interactive,
                manualCode = manualCode,
                onManualCodeChange = { raw ->
                    manualCode = formatTvCodeInput(raw)
                    errorMessage = null
                },
                errorMessage = errorMessage,
                onScan = ::openScanner,
                onLink = { approveCode(manualCode) },
            )
        }
    }
}

/**
 * Centered square camera frame (not full-screen CaptureActivity).
 * Uses [BarcodeView] + explicit resume() — DecoratedBarcodeView often stays black in Dialogs.
 */
@Composable
private fun SquareQrScannerDialog(
    onResult: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val barcodeViewHolder = remember { arrayOfNulls<BarcodeView>(1) }
    val handled = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    Dialog(
        onDismissRequest = {
            barcodeViewHolder[0]?.pause()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Scan TV QR",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                        Text(
                            "Hold phone steady - fill the square",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                        )
                    }
                    IconButton(
                        onClick = {
                            barcodeViewHolder[0]?.pause()
                            onDismiss()
                        },
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Square scanner viewport — camera fills it
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.dp, TvAccent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                        .background(Color(0xFF111827)),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            BarcodeView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                decoderFactory = DefaultDecoderFactory(
                                    listOf(BarcodeFormat.QR_CODE),
                                )
                                // Prefer back camera; continuous decode for small TV QR.
                                cameraSettings.isAutoTorchEnabled = false
                                cameraSettings.requestedCameraId = -1 // default / back
                                decodeContinuous(object : BarcodeCallback {
                                    override fun barcodeResult(result: BarcodeResult?) {
                                        val text = result?.text?.takeIf { it.isNotBlank() }
                                            ?: return
                                        if (!handled.compareAndSet(false, true)) return
                                        pause()
                                        onResult(text)
                                    }

                                    override fun possibleResultPoints(
                                        resultPoints: MutableList<com.google.zxing.ResultPoint>?,
                                    ) = Unit
                                })
                                barcodeViewHolder[0] = this
                                // Resume after surface is attached — critical for non-black preview.
                                post {
                                    try {
                                        resume()
                                    } catch (e: Exception) {
                                        android.util.Log.e("TvQrScan", "resume failed", e)
                                    }
                                }
                            }
                        },
                        onRelease = { view ->
                            runCatching { view.pause() }
                            if (barcodeViewHolder[0] === view) {
                                barcodeViewHolder[0] = null
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Corner brackets only (no full black mask that can hide a slow preview)
                    SquareScanOverlay(
                        modifier = Modifier.fillMaxSize(),
                        accent = TvAccent,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    "Point at the code on your TV screen",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        barcodeViewHolder[0]?.pause()
                        onDismiss()
                    },
                ) {
                    Text(
                        "Cancel",
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val view = barcodeViewHolder[0] ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { view.resume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { view.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { barcodeViewHolder[0]?.pause() }
        }
    }
}

@Composable
private fun SquareScanOverlay(
    modifier: Modifier = Modifier,
    accent: Color,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val inset = minOf(w, h) * 0.08f
        val frame = Rect(inset, inset, w - inset, h - inset)
        val stroke = 4.dp.toPx()
        val arm = minOf(w, h) * 0.14f

        // Light edge dim only (4 rects) so camera stays visible in the center
        val dim = Color.Black.copy(alpha = 0.28f)
        drawRect(dim, Offset.Zero, Size(w, frame.top))
        drawRect(dim, Offset(0f, frame.bottom), Size(w, h - frame.bottom))
        drawRect(dim, Offset(0f, frame.top), Size(frame.left, frame.height))
        drawRect(dim, Offset(frame.right, frame.top), Size(w - frame.right, frame.height))

        fun cornerPath(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            drawLine(accent, Offset(x1, y1), Offset(x2, y2), stroke, StrokeCap.Round)
            drawLine(accent, Offset(x2, y2), Offset(x3, y3), stroke, StrokeCap.Round)
        }
        val l = frame.left
        val t = frame.top
        val r = frame.right
        val b = frame.bottom
        cornerPath(l, t + arm, l, t, l + arm, t)
        cornerPath(r - arm, t, r, t, r, t + arm)
        cornerPath(l, b - arm, l, b, l + arm, b)
        cornerPath(r - arm, b, r, b, r, b - arm)

        drawRoundRect(
            color = accent.copy(alpha = 0.4f),
            topLeft = Offset(frame.left, frame.top),
            size = Size(frame.width, frame.height),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

@Composable
private fun LinkIdleCard(
    interactive: Boolean,
    manualCode: String,
    onManualCodeChange: (String) -> Unit,
    errorMessage: String?,
    onScan: () -> Unit,
    onLink: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!interactive) {
            Text(
                "Sign in on this phone to link a TV",
                color = AppColors.textMuted,
                fontSize = 13.sp,
            )
            return
        }

        Button(
            onClick = onScan,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TvAccent,
                contentColor = Color(0xFF0B1220),
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Icon(
                Icons.Default.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "Scan TV QR code",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AppColors.border),
            )
            Text(
                "  or enter code  ",
                color = AppColors.textDim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AppColors.border),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "TV code",
                color = AppColors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            BasicTextField(
                value = manualCode,
                onValueChange = onManualCodeChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = AppColors.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(TvAccent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                ),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(shape)
                            .background(AppColors.surfaceVariant)
                            .border(
                                width = 1.dp,
                                color = if (errorMessage != null) {
                                    AppColors.error.copy(alpha = 0.7f)
                                } else {
                                    AppColors.border
                                },
                                shape = shape,
                            )
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (manualCode.isEmpty()) {
                            Text(
                                "ABCD-EFGH",
                                color = AppColors.textDim.copy(alpha = 0.55f),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp,
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "8 characters shown on the TV screen",
                color = AppColors.textDim,
                fontSize = 11.sp,
            )
        }

        Button(
            onClick = onLink,
            enabled = manualCode.replace("-", "").length >= 8,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.surfaceVariant,
                contentColor = AppColors.text,
                disabledContainerColor = AppColors.surfaceVariant.copy(alpha = 0.5f),
                disabledContentColor = AppColors.textDim,
            ),
        ) {
            Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Link with code", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        errorMessage?.let { err ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.error.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = AppColors.error,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    err,
                    color = AppColors.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LinkLoadingCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        TvAccent.copy(alpha = 0.12f),
                        AppColors.surfaceVariant,
                    ),
                ),
            )
            .border(1.dp, TvAccent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(
            color = TvAccent,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp),
        )
        Text(
            "Linking your TV…",
            color = AppColors.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
        )
        Text(
            "Keep this screen open for a moment",
            color = AppColors.textMuted,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun LinkSuccessCard(
    deviceName: String,
    message: String,
    onAgain: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        SuccessGreen.copy(alpha = 0.14f),
                        AppColors.surfaceVariant,
                    ),
                ),
            )
            .border(1.dp, SuccessGreen.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(SuccessGreen.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            "TV linked",
            color = AppColors.text,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Text(
            deviceName,
            color = TvAccent,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            message.ifBlank { "Your TV will finish signing in shortly." },
            color = AppColors.textMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onAgain) {
            Text(
                "Link another TV",
                color = TvAccent,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** ABCD-EFGH while typing (max 8 alnum). */
private fun formatTvCodeInput(raw: String): String {
    val compact = raw.uppercase().filter { it.isLetterOrDigit() }.take(8)
    return if (compact.length > 4) {
        "${compact.take(4)}-${compact.drop(4)}"
    } else {
        compact
    }
}

private data class PairingResult(
    val success: Boolean,
    val message: String,
    val deviceName: String? = null,
)

private fun createQrBitmap(payload: String, size: Int): Bitmap {
    val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
        put(EncodeHintType.MARGIN, 1)
        put(EncodeHintType.CHARACTER_SET, "UTF-8")
    }
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] =
                if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    return androidx.core.graphics.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
        it.setPixels(pixels, 0, size, 0, 0, size, size)
    }
}

/** Extract user code from deep link or bare code string. */
private fun extractTvUserCode(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val uri = runCatching { (trimmed).toUri() }.getOrNull()
    if (uri != null && (uri.scheme == "anisurge" || uri.scheme == "anisurgex") &&
        uri.host == "tv-login"
    ) {
        val code = uri.getQueryParameter("code")
        if (!code.isNullOrBlank()) return formatTvCodeInput(code)
        if (!uri.getQueryParameter("host").isNullOrBlank()) {
            return null
        }
    }
    val compact = trimmed.uppercase().replace(Regex("[^A-Z0-9]"), "")
    if (compact.length == 8) {
        return "${compact.take(4)}-${compact.drop(4)}"
    }
    return null
}

private suspend fun approveTvCloudCode(raw: String): PairingResult {
    val code = extractTvUserCode(raw) ?: return PairingResult(
        false,
        "Invalid code. Use the QR or 8-character code on your TV.",
    )
    return try {
        val result = AppComponent.authService.approveTvCloudPair(code)
        val name = result.deviceName.ifBlank { "TV" }
        PairingResult(
            success = true,
            message = "It will finish signing in on the TV shortly.",
            deviceName = name,
        )
    } catch (e: Exception) {
        PairingResult(false, e.message ?: "Could not link TV")
    }
}
