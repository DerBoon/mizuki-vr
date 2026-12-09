package com.r3ap3redit.anisurgex.screens.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.PlaybackHandoff
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.platform.AppLockController
import com.r3ap3redit.anisurgex.screens.watch.handoffPlaybackTime
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.theme.MizukiUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/** A handoff can only be accepted while it is unexpired and describes a coherent playback position. */
internal fun isHandoffCurrent(handoff: PlaybackHandoff, now: Instant): Boolean {
    val expiresAt = runCatching { Instant.parse(handoff.expiresAt) }.getOrNull() ?: return false
    if (now >= expiresAt) return false
    if (handoff.currentTime.isNaN() || handoff.currentTime.isInfinite() || handoff.currentTime < 0.0) return false
    if (handoff.duration.isNaN() || handoff.duration.isInfinite() || handoff.duration <= 0.0) return false
    if (handoff.currentTime > handoff.duration) return false
    val episode = handoff.episodeId.removePrefix("ep-").toIntOrNull() ?: return false
    return episode > 0
}

/** Display rounds the remaining time up; the deadline itself is exclusive. */
internal fun handoffRemainingSeconds(handoff: PlaybackHandoff, now: Instant): Long {
    val expiresAt = runCatching { Instant.parse(handoff.expiresAt) }.getOrNull() ?: return 0L
    val remainingMs = expiresAt.toEpochMilliseconds() - now.toEpochMilliseconds()
    if (remainingMs <= 0L) return 0L
    return (remainingMs + 999) / 1000
}

/**
 * Polls the account handoff inbox and offers "continue on this device" when another
 * live session of the same account sends playback over.
 */
@Composable
fun HandoffReceiver(
    enabled: Boolean,
    onAccept: (PlaybackHandoff) -> Unit,
    service: com.r3ap3redit.anisurgex.data.services.ViewingFeaturesService = AppComponent.viewingFeaturesService,
) {
    val strings = LocalAppStrings.current.viewing
    val scope = rememberCoroutineScope()
    var inbox by remember { mutableStateOf<List<PlaybackHandoff>>(emptyList()) }
    var respondingTo by remember { mutableStateOf<String?>(null) }
    var accepted by remember { mutableStateOf<PlaybackHandoff?>(null) }
    var declinedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        var lastHeartbeatAt = 0L
        while (isActive) {
            // Accepting a handoff requires a device heartbeat inside the server's
            // 2-minute TTL; renew ours well before it lapses so this device stays
            // a valid target, and poll gently — handoffs live for 5 minutes.
            val nowMs = Clock.System.now().toEpochMilliseconds()
            if (nowMs - lastHeartbeatAt >= 90_000) {
                service.heartbeat()
                lastHeartbeatAt = nowMs
            }
            val result = service.getHandoffInbox()
            if (result.isSuccess) inbox = result.getOrDefault(emptyList())
            delay(15_000)
        }
    }

    val now = Clock.System.now()
    val current = inbox.filter { isHandoffCurrent(it, now) && it.id != declinedId && it.id != accepted?.id }
    val pending = current.firstOrNull { it.id != respondingTo } ?: current.firstOrNull() ?: return

    fun respond(handoff: PlaybackHandoff, action: String) {
        if (respondingTo != null) return
        respondingTo = handoff.id
        scope.launch {
            try {
                val result = if (action == "accepted") service.acceptHandoff(handoff.id) else service.declineHandoff(handoff.id).let {
                    if (it.isSuccess) Result.success(handoff) else Result.failure(it.exceptionOrNull()!!)
                }
                if (action == "accepted" && result.isSuccess) {
                    accepted = handoff
                    inbox = emptyList()
                    onAccept(handoff)
                } else if (action == "declined" && result.isSuccess) {
                    declinedId = handoff.id
                }
            } finally {
                respondingTo = null
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            // A pending handoff must not be silently dismissed into stale playback; treat as declined.
            respond(pending, "declined")
        },
        modifier = Modifier.widthIn(max = 520.dp),
        shape = MizukiUi.CornerContainer,
        containerColor = MizukiUi.SurfaceGrouped,
        titleContentColor = MizukiUi.LabelPrimary,
        textContentColor = MizukiUi.LabelSecondary,
        title = { Text(strings.handoffTitle, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                Modifier.fillMaxWidth().mizukiGlass(shape = MizukiUi.CornerCard).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(pending.title, color = MizukiUi.LabelPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    strings.handoffIncoming,
                    color = MizukiUi.LabelSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    strings.handoffResumeAt(handoffPlaybackTime(pending.currentTime)),
                    color = MizukiUi.LabelPrimary,
                )
                Text(
                    strings.handoffExpiresIn("${handoffRemainingSeconds(pending, now)}s"),
                    color = MizukiUi.LabelSecondary,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = { respond(pending, "accepted") },
                enabled = respondingTo == null && !AppLockController.needsUnlock.value,
            ) {
                if (respondingTo == pending.id) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                }
                Text(strings.handoffAccept, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = { respond(pending, "declined") },
                enabled = respondingTo == null,
            ) {
                Text(strings.handoffDecline)
            }
        },
    )
}
