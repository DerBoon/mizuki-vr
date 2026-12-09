package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.r3ap3redit.anisurgex.theme.AppColors

data class SettingsNavItem(
    val tab: SettingsTab,
    val label: String,
    val icon: ImageVector,
    /** Berries tab uses the Beli mark (฿) instead of [icon]. */
    val useBeliIcon: Boolean = false,
    val accent: Color = Color.Unspecified,
    val subtitle: String = "",
) {
    val iconColor: Color
        get() = if (accent != Color.Unspecified) accent else AppColors.accent
    val detailSubtitle: String
        get() = subtitle
}

// ── Desktop Settings Floating Navigation Dock (Mizuki Liquid Glass) ──────────

private data class SettingsTopDockItem(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val useBeli: Boolean = false,
    val isDividerBefore: Boolean = false,
    val isSelected: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
internal fun SettingsTopDock(
    navItems: List<SettingsNavItem>,
    selectedTab: SettingsTab,
    showProfileAccount: Boolean,
    onTabSelect: (SettingsTab) -> Unit,
    onOverview: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDashboard = selectedTab is SettingsTab.Profile && !showProfileAccount
    var showMoreSettings by remember { mutableStateOf(false) }
    val pinnedSettings = setOf(
        SettingsTab.Preferences, SettingsTab.Appearance, SettingsTab.Servers,
    )
    val overflowItems = remember(navItems) { navItems.filter { it.tab !in pinnedSettings } }

    val dockItems = remember(selectedTab, showProfileAccount, showMoreSettings) {
        listOf(
            SettingsTopDockItem(
                key = "overview",
                label = "Overview",
                icon = Icons.Rounded.GridView,
                isSelected = isDashboard,
                onClick = onOverview,
            ),
            SettingsTopDockItem(
                key = "preferences",
                label = "Preferences",
                icon = Icons.Rounded.Tune,
                isSelected = !showProfileAccount && selectedTab is SettingsTab.Preferences,
                onClick = { onTabSelect(SettingsTab.Preferences) },
            ),
            SettingsTopDockItem(
                key = "appearance",
                label = "Appearance",
                icon = Icons.Rounded.Palette,
                isSelected = !showProfileAccount && selectedTab is SettingsTab.Appearance,
                onClick = { onTabSelect(SettingsTab.Appearance) },
            ),
            SettingsTopDockItem(
                key = "servers",
                label = "Servers",
                icon = Icons.Rounded.Dns,
                isSelected = !showProfileAccount && selectedTab is SettingsTab.Servers,
                onClick = { onTabSelect(SettingsTab.Servers) },
            ),
            SettingsTopDockItem(
                key = "more",
                label = "More settings",
                icon = Icons.Rounded.MoreVert,
                isSelected = !isDashboard && !showProfileAccount && selectedTab !in pinnedSettings,
                onClick = { showMoreSettings = true },
            ),
            SettingsTopDockItem(
                key = "account",
                label = "Account",
                icon = Icons.Rounded.Person,
                isDividerBefore = true,
                isSelected = showProfileAccount,
                onClick = onOpenAccount,
            ),
        )
    }

    val dockShape = CircleShape

    Box(
        modifier = modifier
            .shadow(
                elevation = 28.dp,
                shape = dockShape,
                spotColor = Color.Black.copy(alpha = 0.85f),
                ambientColor = Color.Black.copy(alpha = 0.50f),
            )
            .clip(dockShape)
            .background(DockFrostCardBrush)
            .border(
                BorderStroke(
                    1.dp,
                    DockFrostBorderBrush,
                ),
                dockShape,
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dockItems.forEach { item ->
                if (item.isDividerBefore) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(0.75.dp)
                            .height(18.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        AppColors.text.copy(alpha = 0.20f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                }

                if (item.key == "more") {
                    Box {
                        SettingsDockSlot(item = item)
                        DropdownMenu(
                            expanded = showMoreSettings,
                            onDismissRequest = { showMoreSettings = false },
                        ) {
                            overflowItems.forEach { entry ->
                                DropdownMenuItem(
                                    text = { Text(entry.label) },
                                    leadingIcon = {
                                        if (entry.useBeliIcon) Text("฿", color = AppColors.accent, fontWeight = FontWeight.Bold)
                                        else Icon(entry.icon, contentDescription = null, tint = AppColors.accent)
                                    },
                                    onClick = {
                                        showMoreSettings = false
                                        onTabSelect(entry.tab)
                                    },
                                )
                            }
                        }
                    }
                } else {
                    SettingsDockSlot(item = item)
                }
            }
        }
    }
}

@Composable
private fun SettingsDockSlot(
    item: SettingsTopDockItem,
    baseSize: Dp = 38.dp,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val slotShape = CircleShape

    val slotBg = when {
        item.isSelected -> Brush.verticalGradient(
            listOf(
                Color(0xFFFFFFFF),
                Color(0xFFE8EAEE),
            )
        )
        hovered -> Brush.verticalGradient(
            listOf(
                AppColors.text.copy(alpha = 0.22f),
                AppColors.text.copy(alpha = 0.12f),
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                AppColors.text.copy(alpha = 0.12f),
                AppColors.text.copy(alpha = 0.06f),
            )
        )
    }

    val slotBorder = when {
        item.isSelected -> BorderStroke(1.dp, AppColors.text)
        hovered -> BorderStroke(1.dp, AppColors.text.copy(alpha = 0.32f))
        else -> BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.18f))
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            item.isSelected -> AppColors.surface
            hovered -> AppColors.text
            else -> AppColors.text
        },
        animationSpec = tween(150),
        label = "settings_dock_tint"
    )

    Box(
        modifier = Modifier.size(baseSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hoverable(inter)
                .then(
                    if (item.isSelected) {
                        Modifier.shadow(
                            elevation = 14.dp,
                            shape = slotShape,
                            spotColor = AppColors.text.copy(alpha = 0.45f),
                            ambientColor = AppColors.text.copy(alpha = 0.25f),
                        )
                    } else Modifier
                )
                .clip(slotShape)
                .background(slotBg)
                .border(slotBorder, slotShape)
                .clickable(
                    interactionSource = inter,
                    indication = null,
                    onClick = item.onClick
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (item.useBeli) {
                Text(
                    "฿",
                    color = if (item.isSelected) AppColors.surface else Color(0xFFFBBF24),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            } else if (item.icon != null) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = iconTint,
                    modifier = Modifier.size(baseSize * 0.48f),
                )
            }
        }

        // Minimalist Frosted Tooltip on Hover
        AnimatedVisibility(
            visible = hovered && !item.isSelected,
            enter = fadeIn(tween(80)) + slideInVertically(tween(80)) { it / 2 },
            exit = fadeOut(tween(60)) + slideOutVertically(tween(60)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = baseSize + 6.dp)
                .zIndex(20f),
        ) {
            Box(
                modifier = Modifier
                    .shadow(12.dp, CircleShape, spotColor = Color.Black.copy(0.80f))
                    .clip(CircleShape)
                    .background(AppColors.surfaceVariant.copy(alpha = 0.95f))
                    .border(0.6.dp, AppColors.text.copy(0.22f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.label,
                    color = AppColors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.1).sp,
                    maxLines = 1,
                )
            }
        }
    }
}



@Composable
internal fun SettingsComingSoon(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxSize()
                .blur(18.dp)
                .graphicsLayer { alpha = 0.48f }
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            repeat(3) {
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = AppColors.surfaceVariant,
                    border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Spacer(Modifier.fillMaxWidth(0.35f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(AppColors.text.copy(alpha = 0.16f)))
                        Spacer(Modifier.fillMaxWidth(0.78f).height(10.dp).clip(RoundedCornerShape(8.dp)).background(AppColors.text.copy(alpha = 0.10f)))
                        Spacer(Modifier.fillMaxWidth(0.56f).height(10.dp).clip(RoundedCornerShape(8.dp)).background(AppColors.text.copy(alpha = 0.08f)))
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .background(AppColors.background.copy(alpha = 0.52f)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "Coming Soon",
                color = AppColors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.surface.copy(alpha = 0.94f))
                    .border(1.dp, AppColors.accent.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
            Text(
                "Community posts and leaderboards are still in progress.",
                color = AppColors.textMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp, start = 24.dp, end = 24.dp),
            )
        }
    }
}
