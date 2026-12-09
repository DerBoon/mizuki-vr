package com.r3ap3redit.anisurgex.platform

import android.media.MediaMetadataRetriever
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.*
import java.io.File

actual fun profileVideoCacheDirectory(): String = File(androidAppContext.cacheDir, "profile-video").absolutePath
actual suspend fun readProfileVideoMetadata(path: String): ProfileVideoMetadata = withContext(Dispatchers.IO) {
    val reader = MediaMetadataRetriever()
    try {
        reader.setDataSource(path)
        val duration = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toDoubleOrNull()?.div(1000) ?: 0.0
        val width = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val height = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rotation = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation % 180 != 0) ProfileVideoMetadata(duration, height, width) else ProfileVideoMetadata(duration, width, height)
    } finally { reader.release() }
}
actual suspend fun encodeProfileVideo(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, crf: Int, vp9: Boolean, keepAudio: Boolean, chatQuality: Boolean): Int =
    encodeProfileWebm(input, output, meta, selection, scale, vp9, keepAudio, chatQuality)

@Composable
actual fun ProfileVideoEditorPlayer(url: String, start: Double, end: Double, seek: Double?, playing: Boolean,
    onPosition: (Double) -> Unit, onError: (String) -> Unit, modifier: Modifier) {
    val positionCallback by rememberUpdatedState(onPosition)
    val errorCallback by rememberUpdatedState(onError)
    val player = remember(url) { ExoPlayer.Builder(androidAppContext).build().apply {
        volume = 0f
        setMediaItem(MediaItem.fromUri(url))
        seekTo((start * 1000).toLong())
        prepare()
    } }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { errorCallback("Could not play this video. Try another file.") }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LaunchedEffect(player, playing) { player.playWhenReady = playing }
    LaunchedEffect(player, seek) { seek?.let { player.seekTo((it.coerceIn(start, end) * 1000).toLong()) } }
    LaunchedEffect(player, start, end) {
        if (player.currentPosition / 1000.0 !in start..end) player.seekTo((start * 1000).toLong())
        while (isActive) {
            val seconds = player.currentPosition / 1000.0
            if (player.playWhenReady && (seconds >= end || player.playbackState == Player.STATE_ENDED)) {
                player.seekTo((start * 1000).toLong())
                player.play()
            }
            positionCallback(seconds.coerceIn(start, end))
            delay(100)
        }
    }
    AndroidView(factory = { TextureView(it).apply { player.setVideoTextureView(this) } }, modifier = modifier)
}
