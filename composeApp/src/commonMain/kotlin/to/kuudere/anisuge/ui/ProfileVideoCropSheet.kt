package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r3ap3redit.anisurgex.platform.*
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.*
import kotlin.math.*

private enum class VideoEditStage { Edit, Preparing, Review, Uploading }

@Composable
fun ProfileVideoCropSheet(
    sourcePick: ChatImagePick,
    onUpload: suspend (ChatImagePick) -> Result<Unit>,
    onUploaded: () -> Unit,
    onCancel: () -> Unit,
    confirmLabel: String = "Set as profile picture",
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var source by remember(sourcePick) { mutableStateOf<ProfileVideoSource?>(null) }
    var stage by remember(sourcePick) { mutableStateOf(VideoEditStage.Edit) }
    var error by remember(sourcePick) { mutableStateOf<String?>(null) }
    var crop by remember(sourcePick) { mutableStateOf(ProfileVideoCrop(0.0, 0.0)) }
    var start by remember(sourcePick) { mutableStateOf(0.0) }
    var end by remember(sourcePick) { mutableStateOf(0.0) }
    var position by remember(sourcePick) { mutableStateOf(0.0) }
    var seek by remember(sourcePick) { mutableStateOf<Double?>(null) }
    var playing by remember(sourcePick) { mutableStateOf(false) }
    var prepared by remember(sourcePick) { mutableStateOf<PreparedProfileVideo?>(null) }
    var operation by remember { mutableStateOf<Job?>(null) }
    val latestUpload by rememberUpdatedState(onUpload)

    DisposableEffect(Unit) {
        ProfileVideoEditorPlayback.active.value = true
        onDispose { ProfileVideoEditorPlayback.active.value = false }
    }
    LaunchedEffect(sourcePick) {
        var opened: ProfileVideoSource? = null
        try {
            opened = ProfileVideoSource.open(sourcePick)
            crop = ProfileVideoCrop.centered(opened.metadata)
            end = min(PROFILE_VIDEO_MAX_SECONDS.toDouble(), opened.metadata.durationSeconds)
            source = opened
            awaitCancellation()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message ?: "Could not open video. Choose another file." }
        finally { opened?.close() }
    }

    val busy = stage == VideoEditStage.Preparing || stage == VideoEditStage.Uploading
    val close = {
        if (stage != VideoEditStage.Uploading) {
            operation?.cancel()
            onCancel()
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Surface(Modifier.heightIn(max = 960.dp).fillMaxHeight().widthIn(max = 780.dp).fillMaxWidth(),
                color = AppColors.background, contentColor = AppColors.text) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (prepared != null && stage != VideoEditStage.Edit) "Review your profile video" else "Edit profile video",
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(if (prepared != null && stage != VideoEditStage.Edit) "Preview the exact file before uploading" else "Choose up to 10 seconds and frame your square crop",
                                style = MaterialTheme.typography.bodySmall, color = AppColors.text.copy(alpha = 0.72f))
                        }
                        TextButton(onClick = close, enabled = stage != VideoEditStage.Uploading) { Text("Cancel") }
                    }
                    HorizontalDivider(color = AppColors.text.copy(alpha = 0.12f))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        val current = source
                        if (current == null) {
                            if (error == null) {
                                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                                Text("Reading video…")
                            }
                        } else {
                            val meta = current.metadata
                            Text("Original · ${formatProfileVideoBytes(sourcePick.bytes.size.toLong())} · ${videoSeconds(meta.durationSeconds)} s · ${meta.width} × ${meta.height}",
                                style = MaterialTheme.typography.bodySmall, color = AppColors.text.copy(alpha = 0.75f))
                            if (stage == VideoEditStage.Edit) {
                                BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).background(Color.Black, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center) {
                                    val aspect = meta.width.toFloat() / meta.height
                                    val width = minOf(maxWidth, maxHeight * aspect)
                                    val height = width / aspect
                                    Box(Modifier.size(width, height)) {
                                        ProfileVideoEditorPlayer(current.previewUrl, start, end, seek, playing,
                                            onPosition = { position = it }, onError = { error = it; playing = false }, modifier = Modifier.fillMaxSize())
                                        VideoSquareCropOverlay(meta, crop, { crop = it; prepared = null }, Modifier.fillMaxSize())
                                    }
                                }
                                Text("Drag the square to move it. Drag a corner to resize. The circle shows your avatar crop.",
                                    style = MaterialTheme.typography.bodySmall, color = AppColors.text.copy(alpha = 0.75f))
                                // Explicit crop controls also work with keyboard and accessibility services.
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Crop size", Modifier.width(85.dp), style = MaterialTheme.typography.labelLarge)
                                    Slider(crop.side.toFloat(), onValueChange = { crop = crop.copy(side = it.toDouble()).bounded(meta) },
                                        valueRange = 0.1f..1f, modifier = Modifier.weight(1f).semantics { contentDescription = "Crop size" })
                                    TextButton(onClick = { crop = ProfileVideoCrop.centered(meta) }) { Text("Reset") }
                                }
                                CropAxisSlider("Horizontal", crop.left, 1.0 - min(meta.width, meta.height) * crop.side / meta.width) {
                                    crop = crop.copy(left = it).bounded(meta)
                                }
                                CropAxisSlider("Vertical", crop.top, 1.0 - min(meta.width, meta.height) * crop.side / meta.height) {
                                    crop = crop.copy(top = it).bounded(meta)
                                }
                                HorizontalDivider(color = AppColors.text.copy(alpha = 0.12f))
                                Text("Trim clip · ${videoSeconds(end - start)} seconds", fontWeight = FontWeight.SemiBold)
                                VideoTrimRange(start, end, meta.durationSeconds) { newStart, newEnd ->
                                    start = newStart; end = newEnd; seek = newStart; position = newStart; prepared = null
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    VideoTimeField("Start (seconds)", start, Modifier.weight(1f)) { value ->
                                        val minimum = min(0.5, meta.durationSeconds)
                                        start = value.coerceIn(0.0, meta.durationSeconds - minimum)
                                        end = end.coerceIn(start + minimum, min(meta.durationSeconds, start + 10))
                                        seek = start; prepared = null
                                    }
                                    VideoTimeField("End (seconds)", end, Modifier.weight(1f)) { value ->
                                        val minimum = min(0.5, meta.durationSeconds)
                                        end = value.coerceIn(start + minimum, min(meta.durationSeconds, start + 10))
                                        seek = start; prepared = null
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { focusManager.clearFocus(); playing = !playing }) {
                                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (playing) "Pause preview" else "Play selected clip")
                                    }
                                    Slider(position.toFloat().coerceIn(start.toFloat(), end.toFloat()),
                                        onValueChange = { seek = it.toDouble(); position = it.toDouble() },
                                        valueRange = start.toFloat()..end.toFloat(), modifier = Modifier.weight(1f).semantics { contentDescription = "Preview position" })
                                    Text("${videoSeconds(position)} s", style = MaterialTheme.typography.labelMedium)
                                }
                            } else if (prepared != null) {
                                val output = prepared!!
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    ProfileVideoEditorPlayer(output.previewUrl, 0.0, output.metadata.durationSeconds, null,
                                        playing = stage == VideoEditStage.Review, onPosition = {}, onError = { error = it },
                                        modifier = Modifier.size(240.dp).clip(CircleShape).background(Color.Black))
                                }
                                val saved = (1.0 - output.pick.bytes.size.toDouble() / sourcePick.bytes.size) * 100
                                Text("${formatProfileVideoBytes(output.pick.sizeBytes)} · ${videoSeconds(output.metadata.durationSeconds)} seconds · ${output.metadata.width} × ${output.metadata.height}",
                                    fontWeight = FontWeight.SemiBold)
                                Text(if (saved >= 0) "${saved.roundToInt()}% smaller than the original · WebM · No audio" else "WebM · No audio · Cropped and ready",
                                    style = MaterialTheme.typography.bodySmall, color = AppColors.text.copy(alpha = 0.75f))
                                Text("Only this reviewed clip will be uploaded.", style = MaterialTheme.typography.bodySmall)
                            }
                            if (busy) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                                    Text(if (stage == VideoEditStage.Preparing) "Compressing your selected clip…" else "Uploading profile video…")
                                }
                            }
                        }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    }
                    HorizontalDivider(color = AppColors.text.copy(alpha = 0.12f))
                    Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (stage == VideoEditStage.Review) {
                            OutlinedButton(onClick = { stage = VideoEditStage.Edit; prepared = null; error = null; playing = false },
                                modifier = Modifier.weight(1f)) { Text("Edit again") }
                        }
                        Button(modifier = Modifier.weight(1f), enabled = source != null && !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                            onClick = {
                                focusManager.clearFocus()
                                error = null
                                playing = false
                                operation = scope.launch {
                                    if (stage == VideoEditStage.Review) {
                                        val output = prepared ?: return@launch
                                        stage = VideoEditStage.Uploading
                                        try {
                                            latestUpload(output.pick).fold(
                                                onSuccess = { onUploaded() },
                                                onFailure = { error = it.message ?: "Upload failed. Try again."; stage = VideoEditStage.Review },
                                            )
                                        } catch (e: CancellationException) { throw e }
                                        catch (e: Exception) { error = e.message ?: "Upload failed. Try again."; stage = VideoEditStage.Review }
                                    } else {
                                        stage = VideoEditStage.Preparing
                                        try {
                                            prepared = source!!.prepare(ProfileVideoSelection(start, end, crop))
                                            stage = VideoEditStage.Review
                                        } catch (e: CancellationException) { throw e }
                                        catch (e: Exception) { error = e.message ?: "Could not compress the clip. Try a shorter selection."; stage = VideoEditStage.Edit }
                                    }
                                }
                            }) {
                            Text(when(stage) {
                                VideoEditStage.Edit -> "Prepare preview"
                                VideoEditStage.Preparing -> "Preparing…"
                                VideoEditStage.Review -> confirmLabel
                                VideoEditStage.Uploading -> "Uploading…"
                            })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoTrimRange(start: Double, end: Double, duration: Double, onChange: (Double, Double) -> Unit) {
    RangeSlider(value = start.toFloat()..end.toFloat(), valueRange = 0f..duration.toFloat(),
        modifier = Modifier.semantics { contentDescription = "Clip start and end" }, onValueChange = { range ->
        val minimum = min(0.5, duration)
        if (abs(range.start - start) > 0.0001) {
            val next = range.start.toDouble().coerceIn(0.0, end - minimum)
            onChange(next, min(end, next + 10))
        } else {
            val next = range.endInclusive.toDouble().coerceIn(start + minimum, duration)
            onChange(max(start, next - 10), next)
        }
    })
}

@Composable
private fun VideoTimeField(label: String, seconds: Double, modifier: Modifier, onApply: (Double) -> Unit) {
    var draft by remember(seconds) { mutableStateOf(videoSeconds(seconds)) }
    var focused by remember { mutableStateOf(false) }
    fun apply() {
        val value = draft.toDoubleOrNull()?.takeIf { it.isFinite() }
        if (value != null) onApply(value) else draft = videoSeconds(seconds)
    }
    OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text(label) }, singleLine = true,
        isError = focused && draft.toDoubleOrNull()?.isFinite() != true,
        modifier = modifier.onFocusChanged { if (focused && !it.isFocused) apply(); focused = it.isFocused },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { apply() }))
}

@Composable
private fun CropAxisSlider(label: String, value: Double, maximum: Double, onChange: (Double) -> Unit) {
    if (maximum > 0.001) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(85.dp), style = MaterialTheme.typography.labelLarge)
        Slider(value.toFloat().coerceIn(0f, maximum.toFloat()), onValueChange = { onChange(it.toDouble()) },
            valueRange = 0f..maximum.toFloat(), modifier = Modifier.weight(1f).semantics { contentDescription = "$label crop position" })
    }
}

@Composable
private fun VideoSquareCropOverlay(meta: ProfileVideoMetadata, crop: ProfileVideoCrop,
    onChange: (ProfileVideoCrop) -> Unit, modifier: Modifier) {
    var viewport by remember { mutableStateOf(Size.Zero) }
    val latestCrop by rememberUpdatedState(crop)
    val latestChange by rememberUpdatedState(onChange)
    fun rectangle(value: ProfileVideoCrop): Rect {
        val pixels = min(meta.width, meta.height) * value.side
        return Rect((value.left * viewport.width).toFloat(), (value.top * viewport.height).toFloat(),
            ((value.left + pixels / meta.width) * viewport.width).toFloat(),
            ((value.top + pixels / meta.height) * viewport.height).toFloat())
    }
    Canvas(modifier.onSizeChanged { viewport = Size(it.width.toFloat(), it.height.toFloat()) }
        .pointerInput(meta, viewport) {
            var initial = crop
            var origin = Offset.Zero
            var movement = Offset.Zero
            var corner = -1
            detectDragGestures(onDragStart = { point ->
                initial = latestCrop; origin = point; movement = Offset.Zero
                val rect = rectangle(initial)
                val corners = listOf(rect.topLeft, rect.topRight, rect.bottomLeft, rect.bottomRight)
                corner = corners.indexOfFirst { (it - point).getDistance() < 28.dp.toPx() }
            }, onDrag = { change, delta ->
                change.consume()
                movement += delta
                val rect = rectangle(initial)
                if (corner < 0) {
                    latestChange(initial.copy(left = initial.left + movement.x / viewport.width,
                        top = initial.top + movement.y / viewport.height).bounded(meta))
                } else {
                    val anchor = when(corner) { 0 -> rect.bottomRight; 1 -> rect.bottomLeft; 2 -> rect.topRight; else -> rect.topLeft }
                    val pointer = origin + movement
                    val xSign = if (corner == 0 || corner == 2) -1 else 1
                    val ySign = if (corner == 0 || corner == 1) -1 else 1
                    val maxSide = min(if (xSign < 0) anchor.x else viewport.width - anchor.x,
                        if (ySign < 0) anchor.y else viewport.height - anchor.y)
                    val minimum = min(viewport.width, viewport.height) * 0.1f
                    val side = max((pointer.x - anchor.x) * xSign, (pointer.y - anchor.y) * ySign).coerceIn(minimum, maxSide.coerceAtLeast(minimum))
                    val left = if (xSign < 0) anchor.x - side else anchor.x
                    val top = if (ySign < 0) anchor.y - side else anchor.y
                    latestChange(ProfileVideoCrop((left / viewport.width).toDouble(), (top / viewport.height).toDouble(),
                        (side / min(viewport.width, viewport.height)).toDouble()).bounded(meta))
                }
            })
        }) {
        val rect = rectangle(crop)
        val shade = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addRect(rect) }
        drawPath(shade, Color.Black.copy(alpha = 0.6f))
        drawRect(Color.White, rect.topLeft, rect.size, style = Stroke(1.5.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.8f), rect.width / 2, rect.center, style = Stroke(1.dp.toPx()))
        listOf(rect.topLeft, rect.topRight, rect.bottomLeft, rect.bottomRight).forEach { drawCircle(Color.White, 5.dp.toPx(), it) }
    }
}

internal fun videoSeconds(seconds: Double): String = ((seconds * 100).roundToLong() / 100.0).toString()
internal fun formatProfileVideoBytes(bytes: Long): String = if (bytes < 1024 * 1024) "${(bytes / 1024.0).roundToInt()} KB"
    else "${(bytes / 1024.0 / 1024 * 100).roundToInt() / 100.0} MB"
