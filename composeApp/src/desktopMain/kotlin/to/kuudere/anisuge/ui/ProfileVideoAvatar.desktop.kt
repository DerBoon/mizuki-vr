package com.r3ap3redit.anisurgex.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.r3ap3redit.anisurgex.player.VideoPlayerConfig
import com.r3ap3redit.anisurgex.player.VideoPlayerState
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import java.util.concurrent.atomic.AtomicInteger

/**
 * libmpv is **not** safe for many concurrent tiny players (chat scroll).
 * Creating/destroying several MPV handles at once races the internal event
 * queue and aborts the JVM:
 *   `dispatch.c: queue_dtor: Assertion '!queue->lock_requests' failed`
 *
 * Cap concurrent avatar players to 1 and fall back to a static poster for the rest.
 * Full episode playback still uses a single dedicated [MpvPlayer].
 */
private object DesktopProfileVideoSlots {
    /** One animated avatar at a time is enough; more causes hard crashes on Linux. */
    private const val MAX = 1
    private val active = AtomicInteger(0)

    fun tryAcquire(): Boolean {
        while (true) {
            val cur = active.get()
            if (cur >= MAX) return false
            if (active.compareAndSet(cur, cur + 1)) return true
        }
    }

    fun release() {
        active.updateAndGet { (it - 1).coerceAtLeast(0) }
    }
}

@Composable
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

    // When not asked to play, never mount MPV.
    if (!play) {
        ProfileVideoPoster(
            url = url,
            modifier = modifier,
            contentDescription = contentDescription,
        )
        return
    }

    var slotHeld by remember(url) { mutableStateOf(false) }
    DisposableEffect(url) {
        val ok = DesktopProfileVideoSlots.tryAcquire()
        slotHeld = ok
        onDispose {
            if (ok) DesktopProfileVideoSlots.release()
            slotHeld = false
        }
    }

    if (!slotHeld) {
        // Other avatar already owns the only MPV slot — show poster (no crash).
        ProfileVideoPoster(
            url = url,
            modifier = modifier,
            contentDescription = contentDescription,
        )
        return
    }

    val state = remember(url) {
        VideoPlayerState(
            VideoPlayerConfig(
                url = url,
                loop = true,
                muted = muted,
                showControls = false,
                enableSubs = false,
                embeddedFonts = false,
                autoPlay = true,
                // Avatar decode must not touch CUDA/Vulkan/VDPAU — those fail and thrash
                // while chat is creating more players.
                hwdec = "no",
            ),
        )
    }
    // Keep last frame when paused; resume must re-enable play (loop-file is set in config).
    state.pauseRequested = !play
    VideoPlayerSurface(
        state = state,
        modifier = modifier,
        onFinished = if (play) {
            {
                state.seekTarget = 0.0
                state.pauseRequested = false
            }
        } else {
            null
        },
    )
}
