package com.r3ap3redit.anisurgex.screens.auth

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.r3ap3redit.anisurgex.R
import com.r3ap3redit.anisurgex.platform.androidAppContext

/**
 * Full-bleed looping auth background.
 *
 * VideoView letterboxes (black bars) even with SCALE_TO_FIT_WITH_CROPPING.
 * ExoPlayer + [AspectRatioFrameLayout.RESIZE_MODE_ZOOM] crops to cover the screen.
 */
@Composable
@OptIn(UnstableApi::class)
actual fun VideoBackground(
    videoUrl: String,
    modifier: Modifier,
) {
    val context = androidAppContext
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            // Prefer bundled asset (works offline); remote URL is legacy fallback only.
            val localUri = "android.resource://${context.packageName}/${R.raw.auth_bg}"
            setMediaItem(MediaItem.fromUri(localUri))
            prepare()
        }
    }

    DisposableEffect(player) {
        onDispose {
            runCatching { player.release() }
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                // Cover: scale until both axes fill, crop overflow (no black bars).
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                this.player = player
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                // Hide the default shutter so we never flash a black frame.
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setBackgroundColor(android.graphics.Color.BLACK)
                // Avoid TV/phone focus stealing from auth text fields.
                isFocusable = false
                isFocusableInTouchMode = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            }
        },
        modifier = modifier.clipToBounds(),
        update = { view ->
            if (view.player !== player) {
                view.player = player
            }
            if (!player.isPlaying && player.playWhenReady) {
                runCatching { player.play() }
            }
        },
        onRelease = { view ->
            view.player = null
        },
    )
}
