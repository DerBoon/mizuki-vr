package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.LatestEpisodeLang
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.data.models.latestEpisodeLang
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle

/**
 * Reusable anime card — 1:1 replica of the SvelteKit AnimeCard.svelte.
 *
 * Layout (matches CSS exactly):
 *  ┌──────────────────────┐
 *  │ ★ 8.5                │  ← .rating-badge-top  (top:8, left:8)
 *  │                      │
 *  │  CC 12  🎤 3         │  ← .episode-badges    (bottom:8, left:8)
 *  └──────────────────────┘     .image-container   (aspect-ratio:3/4, border-radius:8px, margin-bottom:12px)
 *  ● Title                     .title-row          (gap:8px, margin-bottom:6px)
 *    TV • 24m                  .metadata-row        (gap:6px)
 */
@Composable
fun AnimeCard(
    item: AnimeItem,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    /** When true, shows a SUB / DUB / SUB·DUB badge for the latest aired episode (top-right). */
    showLatestLangBadge: Boolean = false,
    /** When true, wraps the title instead of clamping it to one line. */
    showFullTitle: Boolean = false,
    /** Dantotsu compact mode: smaller visual, corner score. */
    compact: Boolean = false,
    /** Control visibility of score/rating badges. */
    showScore: Boolean = true,
    /** TV: park focus + explicit D-pad neighbors via [tvFocusableClick]. */
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onDpad: ((androidx.compose.ui.input.key.Key) -> Boolean)? = null,
    onClick: () -> Unit,
) {
    val inter   = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    // translateY(-4px) on hover
    val lift by animateDpAsState(if (hovered) 4.dp else 0.dp, tween(200))

    // Dantotsu-inspired fast snappy scale pop on appear (overshoot-like via spring)
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        )
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = enterScale
                scaleY = enterScale
            }
            .hoverable(inter)
            .tvFocusableClick(
                focusRequester = focusRequester,
                focusProps = focusProps,
                onDpad = onDpad,
                onClick = onClick,
            )
            .offset(y = -lift)
    ) {
        // ── .image-container ─────────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(20.dp))
                .background(AppColors.surfaceVariant)
                .border(
                    width = if (hovered) 1.5.dp else 1.dp,
                    color = if (hovered) AppColors.accent else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            // main-image
            val url = when {
                item.imageUrl.startsWith("http") -> item.imageUrl
                item.imageUrl.isNotBlank()        -> "https://api.reanime.to/img/poster/${item.imageUrl}"
                else                              -> ""
            }
            AsyncImage(
                model              = url,
                contentDescription = item.resolveDisplayTitle(),
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )

            // ── .rating-badge-top ────────────────────────────────────────────
            if (!badgeText.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.70f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (showScore && (item.score ?: 0) > 0) {
                val scoreModifier = if (compact) {
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                } else {
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                }
                Row(
                    modifier = scoreModifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.70f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                    )
                    Text(
                        text = (item.score?.toDouble() ?: 0.0).let { d ->
                            val i = d.toInt()
                            if (d == i.toDouble()) "$i.0" else "${(d * 10).toInt() / 10.0}"
                        },
                        color = Color.White,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ── Latest-episode language badge (top-right, opt-in) ────────────
            if (showLatestLangBadge) {
                item.latestEpisodeLang?.let { lang ->
                    LatestLangBadge(
                        lang = lang,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    )
                }
            }

            // Bottom gradient for badge readability
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.45f)
                    .align(Alignment.BottomCenter)
                    .drawWithCache {
                        val gradient = Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.65f)
                        )
                        onDrawBehind { drawRect(gradient) }
                    }
            )

            // ── .episode-badges ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val subCount = item.subbed.let { if (it > 0) it else item.epCount ?: 0 }
                EpisodeBadge(
                    icon = Icons.Default.ClosedCaption,
                    count = subCount
                )
                val dubCount = item.dubbed
                if (dubCount > 0) {
                    EpisodeBadge(
                        icon = Icons.Default.Mic,
                        count = dubCount
                    )
                }
            }

            // ── .hover-overlay ───────────────────────────────────────────────
            val overlayAlpha by animateFloatAsState(
                targetValue = if (hovered) 1f else 0f,
                animationSpec = tween(200)
            )
            val playScale by animateFloatAsState(
                targetValue = if (hovered) 1f else 0.8f,
                animationSpec = tween(200)
            )
            if (overlayAlpha > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f * overlayAlpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(playScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(Modifier.padding(horizontal = 2.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AppColors.accent)
                )
                Text(
                    text       = item.resolveDisplayTitle(),
                    color      = AppColors.text,
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines   = if (showFullTitle) Int.MAX_VALUE else 1,
                    overflow   = if (showFullTitle) TextOverflow.Clip else TextOverflow.Ellipsis,
                    lineHeight = 17.sp,
                    modifier   = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!item.type.isNullOrBlank()) {
                    Text(item.type, color = AppColors.textMuted, fontSize = 12.sp)
                }
                if (!item.type.isNullOrBlank()) {
                    Text("•", color = AppColors.textDim, fontSize = 12.sp)
                }
                Text("${item.duration}m", color = AppColors.textMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EpisodeBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.70f))
            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LatestLangBadge(
    lang: LatestEpisodeLang,
    modifier: Modifier = Modifier,
) {
    val (label, bg) = when (lang) {
        LatestEpisodeLang.SUB -> "SUB" to Color(0xFF2563EB)
        LatestEpisodeLang.DUB -> "DUB" to Color(0xFF9333EA)
        LatestEpisodeLang.SUB_DUB -> "SUB·DUB" to Color(0xFF059669)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg.copy(alpha = 0.92f))
            .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
