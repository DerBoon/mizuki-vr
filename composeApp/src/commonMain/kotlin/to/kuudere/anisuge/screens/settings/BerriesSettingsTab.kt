package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors

@Composable
private fun Modifier.bouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    hoverScale: Float = 1.02f,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1.0f
            isPressed -> pressedScale
            isHovered -> hoverScale
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "berriesBouncyScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

@Composable
fun BerriesSettingsTab(
    uiState: SettingsUiState,
    onCodeChange: (String) -> Unit,
    onRedeem: () -> Unit,
    onClaimDaily: () -> Unit,
    onBuyPremium: () -> Unit,
    showPageHeader: Boolean = true,
) {
    val cardShape = RoundedCornerShape(20.dp)

    // Animated rolling counter for Berries balance
    val animatedCoins by animateIntAsState(
        targetValue = uiState.shopCoins,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "coinsRoll",
    )

    // Breathing pulse for Beli symbol
    val infiniteTransition = rememberInfiniteTransition(label = "berriesPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "symbolPulse",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Berries",
                subtitle = "Cosmetic currency — earn, top up, or redeem",
                icon = Icons.Rounded.Star,
                iconColor = AppColors.accent,
            )
        }

        // ── HERO BENTO CARD: Balance & Daily Claim ───────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DockFrostCardBrush)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            AppColors.accent.copy(alpha = 0.55f),
                            AppColors.text.copy(alpha = 0.16f),
                            AppColors.text.copy(alpha = 0.04f),
                            AppColors.accent.copy(alpha = 0.20f),
                        ),
                    ),
                    cardShape,
                )
                .padding(22.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            BELI_SYMBOL,
                            color = AppColors.accent,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.graphicsLayer {
                                if (uiState.rewardsCanClaimDaily) {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                            },
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            formatBerries(animatedCoins),
                            color = AppColors.text,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        )
                    }

                    if (uiState.rewardsLoginStreak > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(AppColors.accent.copy(alpha = 0.15f))
                                .border(0.8.dp, AppColors.accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "🔥  ${uiState.rewardsLoginStreak} Day Streak",
                                color = AppColors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Daily Claim Button with Tactile Physics
                val claimEnabled = uiState.rewardsCanClaimDaily && !uiState.isClaimingDailyReward
                Button(
                    onClick = onClaimDaily,
                    enabled = claimEnabled,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.accent,
                        contentColor = AppColors.onAccent,
                        disabledContainerColor = AppColors.surfaceVariant.copy(alpha = 0.7f),
                        disabledContentColor = AppColors.textDim,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .bouncyClick(enabled = claimEnabled, onClick = onClaimDaily),
                ) {
                    if (uiState.isClaimingDailyReward) {
                        CircularProgressIndicator(
                            color = AppColors.onAccent,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                        )
                    } else if (uiState.rewardsCanClaimDaily) {
                        Text(
                            "🎁  Claim Daily Berries (+${uiState.rewardsNextDaily})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                "Daily Claimed Today",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            }
        }

        // ── ASYMMETRIC BENTO GRID: Earn Berries & Buy Berries ─────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Bento Tile 1: Earn Berries
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(cardShape)
                    .background(DockFrostCardBrush)
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                AppColors.accent.copy(alpha = 0.40f),
                                AppColors.text.copy(alpha = 0.16f),
                                AppColors.text.copy(alpha = 0.04f),
                                AppColors.accent.copy(alpha = 0.15f),
                            ),
                        ),
                        cardShape,
                    )
                    .padding(18.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppColors.accent.copy(alpha = 0.15f))
                                .border(0.8.dp, AppColors.accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = AppColors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Earn Bonus",
                        color = AppColors.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Watch episodes & chat daily to earn up to +150 ฿",
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            // Bento Tile 2: Buy Berries / Top Up
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(cardShape)
                    .background(DockFrostCardBrush)
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                AppColors.accent.copy(alpha = 0.55f),
                                AppColors.text.copy(alpha = 0.18f),
                                AppColors.text.copy(alpha = 0.05f),
                                AppColors.accent.copy(alpha = 0.20f),
                            ),
                        ),
                        cardShape,
                    )
                    .bouncyClick(onClick = onBuyPremium)
                    .padding(18.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppColors.accent.copy(alpha = 0.15f))
                                .border(0.8.dp, AppColors.accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                BELI_SYMBOL,
                                color = AppColors.accent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AppColors.surfaceVariant)
                                .border(0.8.dp, AppColors.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.NorthEast,
                                contentDescription = null,
                                tint = AppColors.accent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Top Up",
                        color = AppColors.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Top up for APNG frames & exclusive cosmetics",
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // ── BENTO TILE 3: Redeem Promo Code ──────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DockFrostCardBrush)
                .border(1.dp, DockFrostBorderBrush, cardShape)
                .padding(20.dp),
        ) {
            Column {
                Text(
                    "Redeem Promo Code",
                    color = AppColors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Enter a promotional code to add Berries instantly to your balance.",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.redeemCodeDraft,
                        onValueChange = onCodeChange,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("LAUNCH-2026", color = AppColors.textDim, fontSize = 13.sp) },
                        singleLine = true,
                        enabled = !uiState.isRedeemingCode,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = AppColors.text,
                            unfocusedTextColor = AppColors.text,
                            focusedBorderColor = AppColors.accent,
                            unfocusedBorderColor = AppColors.border,
                            cursorColor = AppColors.accent,
                            focusedContainerColor = AppColors.surface,
                            unfocusedContainerColor = AppColors.surface.copy(alpha = 0.7f),
                        ),
                    )
                    val canRedeem = uiState.redeemCodeDraft.isNotBlank() && !uiState.isRedeemingCode
                    Button(
                        onClick = onRedeem,
                        enabled = canRedeem,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.accent,
                            contentColor = AppColors.onAccent,
                            disabledContainerColor = AppColors.surfaceVariant,
                            disabledContentColor = AppColors.textDim,
                        ),
                        modifier = Modifier
                            .height(50.dp)
                            .bouncyClick(enabled = canRedeem, onClick = onRedeem),
                    ) {
                        if (uiState.isRedeemingCode) {
                            CircularProgressIndicator(
                                color = AppColors.onAccent,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Redeem", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
