package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.skiaCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

@Composable
actual fun ApngBytesOverlay(
    bytes: ByteArray,
    modifier: Modifier,
    isPlaying: Boolean,
) {
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    // A separate state holder prevents drawing an old lease after bytes, size, or play mode change.
    val current = remember(bytes, measuredSize, isPlaying) { mutableStateOf<DesktopApngCache.Lease?>(null) }
    DisposableEffect(current) {
        onDispose { current.value?.close() }
    }
    LaunchedEffect(current) {
        var lease: DesktopApngCache.Lease? = null
        try {
            lease = desktopApngCache.acquire(bytes, measuredSize.width, measuredSize.height, isPlaying)
            currentCoroutineContext().ensureActive()
            current.value = lease
            kotlinx.coroutines.awaitCancellation()
        } finally {
            // Idempotent with onDispose, including cancellation before the result was published.
            lease?.close()
            current.value = null
        }
    }
    val lease = current.value
    var frame by remember(lease, isPlaying) { mutableIntStateOf(0) }
    LaunchedEffect(lease, isPlaying) {
        if (isPlaying && lease != null && lease.frameCount > 1) {
            val start = withFrameNanos { it }
            while (currentCoroutineContext().isActive) {
                withFrameNanos { frame = lease.frameIndexAt(it - start) }
            }
        }
    }
    Canvas(modifier = modifier.onSizeChanged { measuredSize = it }) {
        lease?.draw(drawContext.canvas.skiaCanvas, size.width, size.height, if (isPlaying) frame else 0)
    }
}
