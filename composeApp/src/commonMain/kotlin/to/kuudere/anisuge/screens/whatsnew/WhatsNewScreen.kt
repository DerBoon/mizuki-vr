package com.r3ap3redit.anisurgex.screens.whatsnew

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.theme.AppColors

private data class WhatsNewHighlight(
    val icon: ImageVector,
    val tag: String,
    val tagColor: Color,
    val title: String,
    val body: String,
)

private val HIGHLIGHTS = listOf(
    WhatsNewHighlight(
        icon = Icons.Filled.AutoAwesome,
        tag = "DESIGN",
        tagColor = Color(0xFFF59E0B),
        title = "Unified Liquid Glass",
        body = "Obsidian frosted glass styling now powers Home, the player, Watch Together, and Community Chat for a cohesive, cinematic feel.",
    ),
    WhatsNewHighlight(
        icon = Icons.Filled.Dashboard,
        tag = "NAVIGATION",
        tagColor = Color(0xFF38BDF8),
        title = "Fluid Floating Dock",
        body = "Instantly switch between Home, Search, Watchlist, Schedule, Downloads, and Settings with our tactile glass dock, always in reach.",
    ),
    WhatsNewHighlight(
        icon = Icons.Filled.ChatBubbleOutline,
        tag = "COMMUNITY",
        tagColor = Color(0xFFA855F7),
        title = "Community Chat, Rebuilt",
        body = "Grouped chat bubbles, live connection status, online member count, message reporting, and per-user moderation tools.",
    ),
    WhatsNewHighlight(
        icon = Icons.Filled.Groups,
        tag = "PLAYBACK",
        tagColor = Color(0xFF10B981),
        title = "Seamless Watch Together",
        body = "Chat smoothly opens and toggles in fullscreen mode, synchronized playback stays locked, and room controls respond instantly.",
    ),
)

/**
 * One-time reveal shown right after an app update — see [com.r3ap3redit.anisurgex.navigation.Screen.WhatsNew].
 * Not shown on fresh installs (nothing to compare against yet).
 */
@Composable
fun WhatsNewScreen(
    onContinue: () -> Unit,
) {
    var startAnimation by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        startAnimation = true
        runCatching { focusRequester.requestFocus() }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(500),
        label = "whats_new_alpha",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.backgroundGradient)
            .focusRequester(focusRequester)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && (event.key == Key.Enter || event.key == Key.Spacebar)) {
                    onContinue()
                    true
                } else {
                    false
                }
            }
            .focusable(),
    ) {
        val isCompact = maxWidth < 760.dp

        // Atmospheric amber ambient glow, top-right
        Box(
            modifier = Modifier
                .size(540.dp)
                .align(Alignment.TopEnd)
                .offset(x = 160.dp, y = (-140).dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            MizukiPlayerTokens.Amber.copy(alpha = 0.16f),
                            MizukiPlayerTokens.Amber.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )

        // Subtle purple / indigo ambient glow, bottom-left
        Box(
            modifier = Modifier
                .size(480.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-140).dp, y = 140.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFA855F7).copy(alpha = 0.10f),
                            Color(0xFFA855F7).copy(alpha = 0.02f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )

        // Centered responsive content container
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .align(Alignment.Center)
                .alpha(contentAlpha)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (isCompact) 20.dp else 36.dp,
                    vertical = if (isCompact) 28.dp else 44.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Pill header badge
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MizukiPlayerTokens.Amber.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, MizukiPlayerTokens.Amber.copy(alpha = 0.38f)), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MizukiPlayerTokens.Amber,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    "WHAT'S NEW IN MIZUKI",
                    color = MizukiPlayerTokens.AmberSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Experience the new update",
                color = Color.White,
                fontSize = if (isCompact) 28.sp else 36.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.8).sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "A unified liquid-glass design, faster navigation, and revamped social features crafted for you.",
                color = MizukiPlayerTokens.TextSecondary,
                fontSize = if (isCompact) 13.5.sp else 15.sp,
                lineHeight = if (isCompact) 20.sp else 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 560.dp),
            )

            Spacer(Modifier.height(32.dp))

            // Highlights Grid (2x2 on desktop, single column on compact/mobile)
            if (!isCompact) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HighlightCard(HIGHLIGHTS[0], Modifier.weight(1f))
                        HighlightCard(HIGHLIGHTS[1], Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HighlightCard(HIGHLIGHTS[2], Modifier.weight(1f))
                        HighlightCard(HIGHLIGHTS[3], Modifier.weight(1f))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HIGHLIGHTS.forEach { highlight ->
                        HighlightCard(highlight, Modifier.fillMaxWidth())
                    }
                }
            }

            Spacer(Modifier.height(36.dp))

            // Continue Action Button
            val btnInter = remember { MutableInteractionSource() }
            val btnHovered by btnInter.collectIsHoveredAsState()
            val btnPressed by btnInter.collectIsPressedAsState()
            val btnScale by animateFloatAsState(
                targetValue = when {
                    btnPressed -> 0.96f
                    btnHovered -> 1.025f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                label = "whats_new_btn_scale",
            )

            Button(
                onClick = onContinue,
                interactionSource = btnInter,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A),
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .graphicsLayer {
                        scaleX = btnScale
                        scaleY = btnScale
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Continue to Mizuki",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Press Enter or click to continue",
                color = MizukiPlayerTokens.TextTertiary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HighlightCard(
    highlight: WhatsNewHighlight,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isHovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
        label = "highlight_card_scale",
    )

    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1E293B).copy(alpha = if (isHovered) 0.60f else 0.40f),
                        Color(0xFF0F172A).copy(alpha = if (isHovered) 0.85f else 0.72f),
                    ),
                ),
            )
            .border(
                BorderStroke(
                    1.dp,
                    if (isHovered) highlight.tagColor.copy(alpha = 0.50f)
                    else Color.White.copy(alpha = 0.10f),
                ),
                cardShape,
            )
            .padding(20.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Feature Icon Box
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(highlight.tagColor.copy(alpha = 0.14f))
                        .border(
                            BorderStroke(1.dp, highlight.tagColor.copy(alpha = 0.35f)),
                            RoundedCornerShape(13.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        highlight.icon,
                        contentDescription = null,
                        tint = highlight.tagColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Category Tag Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(highlight.tagColor.copy(alpha = 0.12f))
                        .border(
                            BorderStroke(0.5.dp, highlight.tagColor.copy(alpha = 0.28f)),
                            RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        highlight.tag,
                        color = highlight.tagColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                highlight.title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                highlight.body,
                color = MizukiPlayerTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}
