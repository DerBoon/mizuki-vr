package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.theme.MizukiUi

/**
 * Pure, pristine, ultra-minimalist Apple-style Anime Card across Phone, Desktop, and TV.
 * Uncluttered cover artwork, hairline 0.5dp borders, subtle score rating,
 * and clean iOS 18 typography hierarchy.
 */
@Composable
fun AnimeCard(
    item: AnimeItem,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    showLatestLangBadge: Boolean = false,
    showFullTitle: Boolean = false,
    compact: Boolean = false,
    showScore: Boolean = true,
    rankIndex: Int? = null,
    animateEnter: Boolean = false,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onDpad: ((androidx.compose.ui.input.key.Key) -> Boolean)? = null,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val pressed by inter.collectIsPressedAsState()

    // Smooth hover elevation lift & tactile press physics
    val lift by animateDpAsState(
        targetValue = if (hovered && !pressed) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "card_lift",
    )
    val targetScale = when {
        pressed -> 0.96f
        hovered -> 1.035f
        else -> 1f
    }
    val cardScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "card_scale",
    )
    val innerImgScale by animateFloatAsState(
        targetValue = if (hovered && !pressed) 1.05f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "card_img_scale",
    )

    // Optional enter pop
    var entered by remember(animateEnter) { mutableStateOf(!animateEnter) }
    LaunchedEffect(animateEnter) {
        if (animateEnter) entered = true
    }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "anime_card_enter",
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "anime_card_alpha",
    )

    val posterShape = MizukiUi.CornerCard
    val posterBorder = if (hovered) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
    } else {
        BorderStroke(0.5.dp, MizukiUi.Separator)
    }

    Column(
        modifier = modifier
            .then(
                if (animateEnter) {
                    Modifier.graphicsLayer {
                        scaleX = enterScale
                        scaleY = enterScale
                        alpha = enterAlpha
                    }
                } else {
                    Modifier
                }
            )
            .hoverable(inter)
            .tvFocusableClick(
                focusRequester = focusRequester,
                focusProps = focusProps,
                interactionSource = inter,
                onDpad = onDpad,
                onClick = onClick,
            )
            .offset(y = -lift)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
    ) {
        // ── Apple TV / iOS Poster Box ─────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4.4f)
                .shadow(
                    elevation = if (hovered) 16.dp else 4.dp,
                    shape = posterShape,
                    ambientColor = Color.Black.copy(alpha = 0.5f),
                    spotColor = Color.Black.copy(alpha = 0.7f),
                )
                .clip(posterShape)
                .background(MizukiUi.SurfaceGrouped)
                .border(posterBorder, posterShape)
        ) {
            val url = when {
                item.imageUrl.startsWith("http") -> item.imageUrl
                item.imageUrl.isNotBlank() -> com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(item.imageUrl)
                else -> ""
            }
            AsyncImage(
                model = url,
                contentDescription = item.resolveDisplayTitle(),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = innerImgScale
                        scaleY = innerImgScale
                    },
            )

            // Subtle Apple Bottom Vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                            ),
                            startY = 120f,
                        )
                    )
            )

            // ── Minimal Floating Top-Start Pill (Rank, Score, or Badge) ──────
            if (rankIndex != null) {
                val (rankBg, rankText) = when (rankIndex) {
                    0 -> Brush.linearGradient(listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A))) to Color.Black
                    1 -> Brush.linearGradient(listOf(Color(0xFFE5E5EA), Color(0xFFAEB2B8))) to Color.Black
                    2 -> Brush.linearGradient(listOf(Color(0xFFFF9F0A), Color(0xFFC97600))) to Color.White
                    else -> Brush.linearGradient(listOf(Color(0xD91C1C1E), Color(0xD91C1C1E))) to Color.White
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(rankBg)
                        .border(0.5.dp, MizukiUi.Separator, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#${rankIndex + 1}",
                        color = rankText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, MizukiUi.Separator, RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else if (showScore && (item.score ?: 0) > 0) {
                val rawScore = item.score?.toDouble() ?: 0.0
                val normalizedScore = if (rawScore > 10.0) rawScore / 10.0 else rawScore
                val formattedScore = "${((normalizedScore * 10).toInt() / 10.0).let { if (it == it.toInt().toDouble()) "${it.toInt()}.0" else "$it" }}"

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, MizukiUi.Separator, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = MizukiUi.Orange,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = formattedScore,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // ── Apple TV Frosted Glass Play Overlay on Hover / Focus ─────────
            val overlayAlpha by animateFloatAsState(
                targetValue = if (hovered) 1f else 0f,
                animationSpec = tween(160),
                label = "overlay_alpha",
            )
            val playScale by animateFloatAsState(
                targetValue = if (hovered) 1f else 0.72f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "play_scale",
            )
            if (overlayAlpha > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f * overlayAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .scale(playScale)
                            .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.8f))
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.96f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp).offset(x = 1.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(7.dp))

        // ── Clean Apple Typography ───────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 1.dp)
        ) {
            Text(
                text = item.resolveDisplayTitle(),
                color = MizukiUi.LabelPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                maxLines = if (showFullTitle) Int.MAX_VALUE else 2,
                overflow = if (showFullTitle) TextOverflow.Clip else TextOverflow.Ellipsis,
                lineHeight = 16.5.sp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 33.dp),
            )

            Spacer(Modifier.height(2.dp))

            val metaText = buildString {
                if (!item.type.isNullOrBlank()) append(item.type)
                val epOrDur = when {
                    item.epCount != null && item.epCount!! > 0 -> "${item.epCount} eps"
                    !item.duration.isNullOrBlank() && item.duration != "0" -> {
                        val clean = item.duration.trim().removeSuffix("m").trim()
                        if (clean.isNotBlank() && clean != "0") "${clean}m" else ""
                    }
                    else -> ""
                }
                if (epOrDur.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(epOrDur)
                }
            }
            if (metaText.isNotBlank()) {
                Text(
                    text = metaText,
                    color = MizukiUi.LabelSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.height(13.dp))
            }
        }
    }
}
