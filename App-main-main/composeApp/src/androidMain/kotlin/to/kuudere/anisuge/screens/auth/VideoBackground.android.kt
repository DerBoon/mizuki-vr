package com.r3ap3redit.anisurgex.screens.auth

import android.media.MediaPlayer
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.r3ap3redit.anisurgex.R
import com.r3ap3redit.anisurgex.platform.androidAppContext

@Composable
actual fun VideoBackground(
    videoUrl: String,
    modifier: Modifier
) {
    val context = androidAppContext
    val videoView = remember {
        VideoView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
        }
    }
    val videoHost = remember(videoView) {
        com.r3ap3redit.anisurgex.ui.wrapNonFocusableForCompose(context, videoView)
    }
    val videoUri = Uri.parse("android.resource://${context.packageName}/${R.raw.auth_bg}")

    DisposableEffect(Unit) {
        videoView.setVideoURI(videoUri)
        videoView.setOnPreparedListener { mp ->
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
            videoView.start()
        }
        videoView.setOnErrorListener { _, _, _ ->
            true // Suppress error dialogs
        }

        onDispose {
            runCatching { videoView.clearFocus() }
            videoView.stopPlayback()
        }
    }

    AndroidView(
        factory = { videoHost },
        modifier = modifier,
        onRelease = { com.r3ap3redit.anisurgex.ui.clearFocusQuietly(view = it) },
    ) { host ->
        host.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }
}
