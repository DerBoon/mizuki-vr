package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Level rank tiers for chat / profile tags.
 * 1–19 Bronze · 20–39 Silver · 40–49 Gold · 50+ Diamond
 */
enum class RankTier {
    Bronze,
    Silver,
    Gold,
    Diamond,
    Max,
    ;

    companion object {
        fun fromLevel(level: Int): RankTier {
            val lvl = level.coerceAtLeast(1)
            return when {
                lvl >= 50 -> Max
                lvl >= 40 -> Diamond
                lvl >= 20 -> Gold
                lvl >= 5 -> Silver
                else -> Bronze
            }
        }

        fun fromApi(value: String?, level: Int): RankTier {
            return when (value?.lowercase()) {
                "bronze" -> Bronze
                "silver" -> Silver
                "gold" -> Gold
                "diamond" -> Diamond
                "max" -> Max
                else -> fromLevel(level)
            }
        }
    }
}

private data class RankTitle(val minLevel: Int, val title: String)

/** Highest matching threshold wins (mirrors BFF levelStore). */
private val RANK_TITLES = listOf(
    RankTitle(50, "Pirate King"),
    RankTitle(45, "Legend of the Era"),
    RankTitle(40, "Emperor of the Sea"),
    RankTitle(35, "Yonko Commander"),
    RankTitle(30, "Warlord of the Sea"),
    RankTitle(20, "Supernova"),
    RankTitle(10, "Grand Line Voyager"),
    RankTitle(5, "East Blue Rookie"),
    RankTitle(3, "Cabin Boy"),
    RankTitle(1, "Sea Adventurer"),
)

fun rankTitleForLevel(level: Int, serverTitle: String? = null): String {
    if (!serverTitle.isNullOrBlank()) return serverTitle
    val lvl = level.coerceAtLeast(1)
    return RANK_TITLES.firstOrNull { lvl >= it.minLevel }?.title ?: "Sea Adventurer"
}

/** Full roadmap for the Level tab (ascending unlock order). */
fun rankRoadmap(): List<Pair<Int, String>> =
    RANK_TITLES.sortedBy { it.minLevel }.map { it.minLevel to it.title }

data class RankStyle(
    val text: Color,
    val background: Color,
    val border: Color,
    val glow: Color? = null,
    val useGoldSweep: Boolean = false,
    val useDarkSweep: Boolean = false,
)

fun rankStyle(tier: RankTier): RankStyle = when (tier) {
    RankTier.Bronze -> RankStyle(
        text = Color(0xFFE8C4A0),
        background = Color(0xFF3D2A1A),
        border = Color(0xFF8B5A2B),
    )
    RankTier.Silver -> RankStyle(
        text = Color(0xFFE8E8EC),
        background = Color(0xFF2A2A30),
        border = Color(0xFF8A8A96),
    )
    RankTier.Gold -> RankStyle(
        text = Color(0xFFFFF8E1),
        background = Color(0xFF3D3208),
        border = Color(0xFFFFD54F),
        useGoldSweep = true,
    )
    RankTier.Diamond -> RankStyle(
        text = Color(0xFFE0F7FF),
        background = Color(0xFF042C42),
        border = Color(0xFF00BFFF),
        glow = Color(0xFF00BFFF),
    )
    RankTier.Max -> RankStyle(
        text = Color.White,
        background = Color(0xFF00BFFF),
        border = Color(0xFF006699),
        glow = Color(0xFF00BFFF),
        useDarkSweep = true,
    )
}

/**
 * Level chip for chat headers, profile sheets, leaderboard.
 *
 * - [compact]=true (chat): soft translucent chip, Medium 8sp — matches STAFF/PRO
 * - [compact]=false (profile/settings): fuller pill; gold/diamond keep subtle sweeps
 */
@Composable
fun LevelRankTag(
    level: Int,
    modifier: Modifier = Modifier,
    rankTitle: String? = null,
    rankTier: RankTier = RankTier.fromLevel(level),
    showTitle: Boolean = false,
    compact: Boolean = true,
    fontSize: TextUnit = if (compact) 8.sp else 12.sp,
) {
    val style = rankStyle(rankTier)
    val label = if (showTitle) {
        val title = rankTitleForLevel(level, rankTitle)
        "$title • LVL $level"
    } else {
        "Lv$level"
    }

    // Chat path: soft chip, no animation, no heavy fill
    if (compact) {
        SoftBadge(
            label = label,
            textColor = when (rankTier) {
                RankTier.Bronze -> Color(0xFFE0B48A)
                RankTier.Silver -> Color(0xFFD4D4DC)
                RankTier.Gold -> Color(0xFFFEF3C7)
                RankTier.Diamond -> Color(0xFFE0F2FE)
                RankTier.Max -> Color(0xFF38BDF8)
            },
            fill = when (rankTier) {
                RankTier.Gold -> Color(0xFFF59E0B).copy(alpha = 0.16f)
                RankTier.Diamond, RankTier.Max -> Color(0xFF0284C7).copy(alpha = 0.18f)
                else -> Color.White.copy(alpha = 0.08f)
            },
            border = when (rankTier) {
                RankTier.Gold -> Color(0xFFF59E0B).copy(alpha = 0.45f)
                RankTier.Diamond, RankTier.Max -> Color(0xFF38BDF8).copy(alpha = 0.45f)
                else -> Color.White.copy(alpha = 0.16f)
            },
            modifier = modifier,
            compact = true,
            fontSize = fontSize,
        )
        return
    }

    val shape = RoundedCornerShape(999.dp)
    val bgBrush: Brush = when {
        style.useGoldSweep -> {
            val transition = rememberInfiniteTransition(label = "goldSweep")
            val shift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "goldSweepShift",
            )
            val start = shift * 1.4f - 0.2f
            Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFFFFC107),
                    start.coerceIn(0f, 1f) to Color(0xFFFFC107),
                    (start + 0.12f).coerceIn(0f, 1f) to Color(0xFFFFFFFF),
                    (start + 0.24f).coerceIn(0f, 1f) to Color(0xFFFFD54F),
                    1f to Color(0xFFFFB300),
                ),
                start = Offset.Zero,
                end = Offset(220f, 0f),
            )
        }
        style.useDarkSweep -> {
            val transition = rememberInfiniteTransition(label = "darkSweep")
            val shift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "darkSweepShift",
            )
            val start = shift * 1.4f - 0.2f
            Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF00BFFF),
                    start.coerceIn(0f, 1f) to Color(0xFF00BFFF),
                    (start + 0.12f).coerceIn(0f, 1f) to Color(0xFF001B3D),
                    (start + 0.24f).coerceIn(0f, 1f) to Color(0xFF0099CC),
                    1f to Color(0xFF00BFFF),
                ),
                start = Offset.Zero,
                end = Offset(220f, 0f),
            )
        }
        else -> Brush.horizontalGradient(
            listOf(
                style.background,
                style.background.copy(alpha = 0.92f),
                style.border.copy(alpha = 0.35f),
            ),
        )
    }

    val textColor = if (style.useGoldSweep) Color(0xFF2A1A00) else style.text
    val textStyle = TextStyle(
        color = textColor,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        shadow = style.glow?.let {
            Shadow(color = it.copy(alpha = 0.75f), offset = Offset(0f, 0f), blurRadius = 8f)
        },
    )

    Box(
        modifier = modifier
            .then(
                if (style.glow != null) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = style.glow.copy(alpha = 0.4f),
                        spotColor = style.glow.copy(alpha = 0.55f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(bgBrush, shape)
            .border(0.5.dp, style.border.copy(alpha = 0.55f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = label, style = textStyle, maxLines = 1)
    }
}
