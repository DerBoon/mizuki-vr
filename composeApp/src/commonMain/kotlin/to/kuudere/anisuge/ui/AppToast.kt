package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppleTheme

/**
 * Unified toast surface for the whole app — Berries rewards, auth errors, settings
 * confirmations, extension installs, arcade results, and announcements all render
 * through [AppToastCard] in an Apple iOS 18 Dynamic Island / Capsule HUD style.
 */
enum class AppToastKind {
    /** Positive confirmation (saved, claimed, installed…). */
    Success,

    /** Failure / destructive outcome. */
    Error,

    /** Neutral information. */
    Info,

    /** Berries earned / spent — golden treatment with the Beli mark. */
    Berries,

    /** In-flight work (uploading, sending…). */
    Loading,
}

/** Beli / Berries currency mark. */
private const val BELI_GLYPH = "฿"

/**
 * [SnackbarVisuals] carrying the toast [kind] and an optional bold [title] line so
 * `SnackbarHostState` based screens can show the redesigned toast without losing styling.
 */
data class AppToastVisuals(
    override val message: String,
    val kind: AppToastKind = AppToastKind.Info,
    val title: String? = null,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
) : SnackbarVisuals

/**
 * Show a toast styled by [kind]. Falls back to [inferAppToastKind] when the caller only
 * has a message string (most legacy call sites).
 */
suspend fun SnackbarHostState.showAppToast(
    message: String,
    kind: AppToastKind = inferAppToastKind(message),
    title: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
): SnackbarResult {
    return showSnackbar(
        AppToastVisuals(
            message = message,
            kind = kind,
            title = title,
            duration = duration,
            actionLabel = actionLabel,
            withDismissAction = withDismissAction,
        )
    )
}

/** Best-effort kind detection for plain message strings. */
fun inferAppToastKind(message: String): AppToastKind {
    val m = message.lowercase()
    if (m.contains("berries") || m.contains(BELI_GLYPH) || m.contains("beli")) {
        return if (m.contains("lost") || m.contains("not enough") || m.contains("no prize")) {
            AppToastKind.Error
        } else {
            AppToastKind.Berries
        }
    }
    val errorWords = listOf(
        "fail", "error", "could not", "couldn't", "cannot", "can't", "invalid",
        "denied", "wrong", "unable", "missing", "crashed", "expired", "no ",
    )
    if (errorWords.any { m.contains(it) }) return AppToastKind.Error
    val loadingWords = listOf("ing…", "ing...", "sending", "uploading", "loading", "installing")
    if (loadingWords.any { m.contains(it) }) return AppToastKind.Loading
    val successWords = listOf(
        "success", "saved", "copied", "added", "claimed", "sent", "posted", "updated",
        "connected", "installed", "removed", "won", "correct", "complete", "attached",
        "enabled", "disabled", "restored", "unlocked", "synced",
    )
    if (successWords.any { m.contains(it) }) return AppToastKind.Success
    return AppToastKind.Info
}

private data class ToastPalette(
    val accent: Color,
    val backgroundDisc: Color,
)

@Composable
private fun paletteFor(kind: AppToastKind): ToastPalette = when (kind) {
    AppToastKind.Success -> ToastPalette(
        accent = AppleTheme.Green,
        backgroundDisc = AppleTheme.Green.copy(alpha = 0.16f),
    )
    AppToastKind.Error -> ToastPalette(
        accent = AppleTheme.Red,
        backgroundDisc = AppleTheme.Red.copy(alpha = 0.16f),
    )
    AppToastKind.Berries -> ToastPalette(
        accent = AppleTheme.Orange,
        backgroundDisc = AppleTheme.Orange.copy(alpha = 0.18f),
    )
    AppToastKind.Loading -> ToastPalette(
        accent = AppleTheme.Blue,
        backgroundDisc = AppleTheme.Blue.copy(alpha = 0.16f),
    )
    AppToastKind.Info -> ToastPalette(
        accent = AppleTheme.Teal,
        backgroundDisc = AppleTheme.Teal.copy(alpha = 0.16f),
    )
}

/**
 * iOS 18 Dynamic Island / Capsule HUD toast card.
 * High-opacity dark glass surface with 0.5dp hairline separator, a spring pop-scale entrance,
 * circular icon disc, and refined SF typography.
 */
@Composable
fun AppToastCard(
    kind: AppToastKind,
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val palette = paletteFor(kind)

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val enter by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "toast_enter",
    )

    val shape = AppleTheme.CornerPill

    Surface(
        shape = shape,
        color = Color(0xF2161618),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(min = 160.dp, max = 460.dp)
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                val scale = 0.86f + (0.14f * enter)
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onDismiss != null) {
                    Modifier.pointerInput(Unit) { detectTapToDismiss(onDismiss) }
                } else {
                    Modifier
                }
            ),
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .border(0.5.dp, AppleTheme.Separator, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Icon disc indicator
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.backgroundDisc),
                contentAlignment = Alignment.Center,
            ) {
                ToastIcon(kind = kind, palette = palette)
            }

            // Message / Title hierarchy
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        color = AppleTheme.LabelPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = message,
                    color = if (title.isNullOrBlank()) AppleTheme.LabelPrimary else AppleTheme.LabelSecondary,
                    fontSize = if (title.isNullOrBlank()) 13.sp else 12.sp,
                    fontWeight = if (title.isNullOrBlank()) FontWeight.Medium else FontWeight.Normal,
                    lineHeight = 16.sp,
                    letterSpacing = (-0.1).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Optional action button
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Box(
                    modifier = Modifier
                        .clip(AppleTheme.CornerPill)
                        .background(palette.accent.copy(alpha = 0.18f))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.1).sp,
                    )
                }
            }

            // Optional explicit dismiss button
            if (withDismissAction && onDismiss != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(AppleTheme.Separator)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = AppleTheme.LabelSecondary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToastIcon(kind: AppToastKind, palette: ToastPalette) {
    when (kind) {
        AppToastKind.Berries -> Text(
            text = BELI_GLYPH,
            color = palette.accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        AppToastKind.Loading -> CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = palette.accent,
            strokeWidth = 2.dp,
            trackColor = palette.accent.copy(alpha = 0.20f),
            strokeCap = StrokeCap.Round,
        )
        AppToastKind.Success -> Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp),
        )
        AppToastKind.Error -> Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp),
        )
        AppToastKind.Info -> Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp),
        )
    }
}

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTapToDismiss(
    onDismiss: () -> Unit,
) {
    detectTapGestures(onTap = { onDismiss() })
}

/**
 * Drop-in replacement for `SnackbarHost` that renders [AppToastCard] in an Apple HUD capsule.
 * Centered horizontally with subtle edge padding. Pass [alignment] to anchor the toast
 * (e.g. `Alignment.TopCenter` for Dynamic Island style over video player).
 */
@Composable
fun AppToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    alignment: Alignment? = null,
) {
    val host: @Composable () -> Unit = {
        SnackbarHost(
            hostState = hostState,
            modifier = if (alignment == null) modifier else Modifier,
        ) { data ->
            val visuals = data.visuals
            val toast = visuals as? AppToastVisuals
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppToastCard(
                    kind = toast?.kind ?: inferAppToastKind(visuals.message),
                    message = visuals.message,
                    title = toast?.title,
                    actionLabel = visuals.actionLabel,
                    withDismissAction = visuals.withDismissAction,
                    onAction = if (visuals.actionLabel != null) { { data.performAction() } } else null,
                    onDismiss = { data.dismiss() },
                )
            }
        }
    }

    if (alignment == null) {
        host()
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = alignment,
        ) {
            host()
        }
    }
}

/**
 * Inline (non-snackbar) toast band for screens that render feedback inside their own
 * layout instead of a `Scaffold` host.
 */
@Composable
fun AppToastBand(
    message: String,
    modifier: Modifier = Modifier,
    kind: AppToastKind = inferAppToastKind(message),
    title: String? = null,
    onDismiss: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppToastCard(
            kind = kind,
            message = message,
            title = title,
            onDismiss = onDismiss,
        )
    }
}
