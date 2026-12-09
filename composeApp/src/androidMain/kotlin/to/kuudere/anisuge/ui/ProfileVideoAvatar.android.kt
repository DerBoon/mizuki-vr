package com.r3ap3redit.anisurgex.ui

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.io.File

@Composable
@OptIn(UnstableApi::class)
actual fun ProfileVideoAvatar(
    url: String,
    modifier: Modifier,
    contentDescription: String?,
    play: Boolean,
    muted: Boolean,
) {
    val editorActive by com.r3ap3redit.anisurgex.platform.ProfileVideoEditorPlayback.active.collectAsState()
    if (editorActive) {
        ProfileVideoPoster(url, modifier, contentDescription)
        return
    }

    val context = LocalContext.current
    val playState = rememberUpdatedState(play)
    val mediaSourceFactory = remember(context) {
        DefaultMediaSourceFactory(ProfileVideoCache.dataSourceFactory(context))
    }
    val player = remember(url) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs */ 1_500,
                /* maxBufferMs */ 15_000,
                /* bufferForPlaybackMs */ 250,
                /* bufferForPlaybackAfterRebufferMs */ 500,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
            .apply {
                // Single-item infinite loop (profile clips are ~4–6s).
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = playState.value
                volume = if (muted) 0f else 1f
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                setMediaItem(MediaItem.fromUri(url))
                prepare()
            }
    }

    // Belt-and-suspenders: some short WebM/MP4 streams hit ENDED without seamless REPEAT.
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && playState.value) {
                    player.repeatMode = Player.REPEAT_MODE_ONE
                    player.seekTo(0L)
                    player.playWhenReady = true
                    player.play()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                // Recover transient decode/cache errors so the avatar keeps looping.
                player.repeatMode = Player.REPEAT_MODE_ONE
                player.seekTo(0L)
                player.prepare()
                if (playState.value) {
                    player.playWhenReady = true
                    player.play()
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Keep play/pause in sync when parent toggles (member sheet vs static list).
    LaunchedEffect(play, player) {
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.volume = if (muted) 0f else 1f
        if (play) {
            if (player.playbackState == Player.STATE_ENDED ||
                player.playbackState == Player.STATE_IDLE
            ) {
                player.seekTo(0L)
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
            }
            player.playWhenReady = true
            player.play()
        } else {
            player.playWhenReady = false
            player.pause()
        }
    }

    AndroidView(
        factory = { ctx ->
            val playerView = PlayerView(ctx).apply {
                this.player = player
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                isClickable = false
                isFocusable = false
                isFocusableInTouchMode = false
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setKeepContentOnPlayerReset(true)
                contentDescription?.let { this.contentDescription = it }
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
            wrapNonFocusableForCompose(ctx, playerView)
        },
        update = { host ->
            val view = host.getChildAt(0) as? PlayerView ?: return@AndroidView
            if (view.player !== player) view.player = player
            player.repeatMode = Player.REPEAT_MODE_ONE
            player.volume = if (muted) 0f else 1f
            if (play) {
                player.playWhenReady = true
            }
        },
        onRelease = { clearFocusQuietly(view = it) },
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
private object ProfileVideoCache {
    private const val MAX_BYTES = 128L * 1024L * 1024L
    @Volatile private var cache: SimpleCache? = null

    fun dataSourceFactory(context: android.content.Context): CacheDataSource.Factory {
        val appContext = context.applicationContext
        val resolvedCache = cache ?: synchronized(this) {
            cache ?: SimpleCache(
                File(appContext.cacheDir, "profile-video-cache"),
                LeastRecentlyUsedCacheEvictor(MAX_BYTES),
                StandaloneDatabaseProvider(appContext),
            ).also { cache = it }
        }
        val upstream = DefaultHttpDataSource.Factory()
            .setUserAgent("AniSurge/ProfileVideo")
            .setConnectTimeoutMs(4_000)
            .setReadTimeoutMs(6_000)
            .setAllowCrossProtocolRedirects(true)
        return CacheDataSource.Factory()
            .setCache(resolvedCache)
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
}
