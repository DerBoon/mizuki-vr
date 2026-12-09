package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.layout.PaddingValues
import com.r3ap3redit.anisurgex.ui.OfflineState
import com.r3ap3redit.anisurgex.ui.AppToastHost
import com.r3ap3redit.anisurgex.ui.AppToastKind
import com.r3ap3redit.anisurgex.ui.showAppToast
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.scale
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.r3ap3redit.anisurgex.player.ColorPreset
import com.r3ap3redit.anisurgex.player.PlayerEnhancementOptions
import com.r3ap3redit.anisurgex.player.PlayerEnhancementSettings
import com.r3ap3redit.anisurgex.player.ShaderCost
import com.r3ap3redit.anisurgex.player.ShaderPreset
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.ic_discord
import anisurge.composeapp.generated.resources.ic_telegram
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.painter.Painter

import com.r3ap3redit.anisurgex.data.models.Comment
import com.r3ap3redit.anisurgex.data.models.StorageInfo
import com.r3ap3redit.anisurgex.data.models.AnimeFolderInfo
import com.r3ap3redit.anisurgex.data.models.catalogServers
import com.r3ap3redit.anisurgex.data.models.extensionServers
import com.r3ap3redit.anisurgex.data.models.isServerVisibleInSettings
import com.r3ap3redit.anisurgex.data.models.hidesServer
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.AppBuildNumber
import com.r3ap3redit.anisurgex.platform.PlatformName
import com.r3ap3redit.anisurgex.ui.ConfirmDialog
import com.r3ap3redit.anisurgex.i18n.AppStrings
import com.r3ap3redit.anisurgex.i18n.AppLocale
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.screens.settings.SettingsTab
import com.r3ap3redit.anisurgex.platform.DiscordLoginDialog
import com.r3ap3redit.anisurgex.platform.openUrl
import com.r3ap3redit.anisurgex.utils.isDebugBuild
import com.r3ap3redit.anisurgex.utils.rememberDownloadDirectoryPicker
import com.r3ap3redit.anisurgex.theme.AppThemeId
import com.r3ap3redit.anisurgex.theme.AppUiMetrics
import com.r3ap3redit.anisurgex.theme.AppColors
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import io.ktor.client.call.body
import io.ktor.client.request.get

// ── Colors ── theme-driven (see theme/AppColors.kt) ──────────────────────────────
private val BG: Color get() = AppColors.background
private val BG_CARD: Color get() = AppColors.surface
private val BG_HOVER: Color get() = AppColors.surfaceVariant
private val BORDER: Color get() = AppColors.border
private val MUTED: Color get() = AppColors.textMuted
private val TEXT: Color get() = AppColors.text
private val SETTINGS_SIDEBAR_W = 280.dp
private val SETTINGS_CONTENT_MAX = 740.dp
private val SETTINGS_CARD_R = 22.dp
private val SETTINGS_ICON_R = 14.dp
/** Content pane background (dynamic theme / AMOLED pure black). */
private val SETTINGS_SHEET: Color
    get() = AppColors.background
private val SETTINGS_GROUP: Color
    get() = if (AppColors.background == Color.Black) AppColors.background else AppColors.surface
private val SETTINGS_GROUP_BORDER: Color
    get() = if (AppColors.background == Color.Black) AppColors.text.copy(alpha = 0.20f) else AppColors.border

/** Settings navigation uses the selected app theme's accent instead of a second palette. */
private fun settingsIconColor(@Suppress("UNUSED_PARAMETER") tab: SettingsTab): Color = AppColors.accent

private fun settingsNavSubtitle(tab: SettingsTab): String = when (tab) {
    is SettingsTab.Profile -> "Account, photo, frames"
    is SettingsTab.Shop -> "Frames and stickers"
    is SettingsTab.Berries -> "Balance, claim, redeem"
    is SettingsTab.Level -> "XP, ranks, perks"
    is SettingsTab.Servers -> "Stream source order"
    is SettingsTab.Extensions -> "Third-party sources"
    is SettingsTab.Preferences -> "Playback and language"
    is SettingsTab.Appearance -> "Theme and layout"
    is SettingsTab.Sync -> "MAL and AniList"
    is SettingsTab.Backup -> "Export and restore"
    is SettingsTab.Discord -> "RPC and channel"
    is SettingsTab.Community -> "Posts and leaderboard"
    is SettingsTab.Storage -> "Downloads and cache"
    is SettingsTab.Status -> "Service health"
    is SettingsTab.Sessions -> "Signed-in devices"
    is SettingsTab.Security -> "Lock and 2FA"
    is SettingsTab.Notifications -> "Episode alerts"
    is SettingsTab.Developer -> "Debug capture"
    is SettingsTab.Connect -> "Linked accounts"
}

// ── Dock Frost tokens — now theme-aware Mizuki glass (same recipe as Modifier.mizukiGlass) ──
internal val DockFrostCardBrush: Brush
    get() = Brush.verticalGradient(
        listOf(
            AppColors.text.copy(alpha = if (AppColors.isDark) 0.07f else 0.03f),
            AppColors.surfaceVariant.copy(alpha = 0.90f),
            AppColors.surface.copy(alpha = 0.94f),
        )
    )

internal val DockFrostCardHoverBrush: Brush
    get() = Brush.verticalGradient(
        listOf(
            AppColors.text.copy(alpha = if (AppColors.isDark) 0.11f else 0.05f),
            AppColors.surfaceVariant.copy(alpha = 0.96f),
            AppColors.surface.copy(alpha = 0.97f),
        )
    )

internal val DockFrostBorderBrush: Brush
    get() = Brush.verticalGradient(
        listOf(
            AppColors.text.copy(alpha = 0.16f),
            AppColors.text.copy(alpha = 0.06f),
            AppColors.text.copy(alpha = 0.03f),
            AppColors.text.copy(alpha = 0.09f),
        )
    )

internal val DockFrostHoverBorderBrush: Brush
    get() = Brush.verticalGradient(
        listOf(
            AppColors.accent.copy(alpha = 0.55f),
            AppColors.accent.copy(alpha = 0.20f),
            AppColors.text.copy(alpha = 0.05f),
            AppColors.accent.copy(alpha = 0.30f),
        )
    )

internal val DockFrostWellBg: Color get() = AppColors.background.copy(alpha = 0.35f)
internal val DockFrostWellBorder: BorderStroke get() = BorderStroke(1.dp, AppColors.text.copy(alpha = 0.08f))

/**
 * Redesigned page header: large colored icon tile + title stack.
 * Visually distinct from the old plain text titles.
 */
@Composable
internal fun SettingsPageHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    icon: ImageVector? = null,
    iconColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val tint = iconColor ?: AppColors.accent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).padding(end = if (trailing != null) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppColors.text.copy(alpha = 0.08f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.16f), CircleShape),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = AppColors.text,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    tint.copy(alpha = 0.26f),
                                    tint.copy(alpha = 0.10f),
                                ),
                            ),
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        tint.copy(alpha = 0.60f),
                                        AppColors.text.copy(alpha = 0.18f),
                                        tint.copy(alpha = 0.35f),
                                    )
                                )
                            ),
                            RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                // iOS large title.
                Text(
                    title,
                    color = TEXT,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        color = MUTED,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

/**
 * Dock Frost Liquid Glass Segment Control:
 * - Frosted obsidian capsule trough with specular rim
 * - High-contrast tactile active segment with specular white reflection
 */
@Composable
internal fun SettingsSegmentControl(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = AppColors.accent,
) {
    val troughShape = RoundedCornerShape(14.dp)
    val segmentShape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .height(44.dp)
            .shadow(
                elevation = 12.dp,
                shape = troughShape,
                ambientColor = Color.Black.copy(alpha = 0.40f),
                spotColor = Color.Black.copy(alpha = 0.60f),
            )
            .clip(troughShape)
            .background(DockFrostCardBrush)
            .border(
                BorderStroke(1.dp, DockFrostBorderBrush),
                troughShape,
            )
            .padding(4.dp),
    ) {
        options.forEach { (key, label) ->
            val selected = key == selectedKey
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = 6.dp,
                                    shape = segmentShape,
                                    ambientColor = Color.Black.copy(alpha = 0.4f),
                                    spotColor = AppColors.text.copy(alpha = 0.35f)
                                )
                                .clip(segmentShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            AppColors.text,
                                            AppColors.text.copy(alpha = 0.90f),
                                        )
                                    )
                                )
                                .border(
                                    BorderStroke(1.dp, AppColors.text),
                                    segmentShape,
                                )
                        } else {
                            Modifier
                                .clip(segmentShape)
                                .background(AppColors.text.copy(alpha = 0.08f))
                                .border(
                                    BorderStroke(0.5.dp, AppColors.text.copy(alpha = 0.12f)),
                                    segmentShape,
                                )
                        }
                    )
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) AppColors.surface else AppColors.text.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Colored rounded icon badge used across settings nav + rows with tactile depth. */
@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
    useBeli: Boolean = false,
) {
    // iOS Settings badge: solid colour fill, white glyph, no gradient or glass rim.
    val shape = RoundedCornerShape(SETTINGS_ICON_R)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        if (useBeli) {
            BerryIcon(size = iconSize, color = AppColors.text)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppColors.text,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

private const val ANISURGE_STATUS_URL = "https://status.anisurge.lol/"
private const val ANISURGE_DISCORD_URL = "https://discord.gg/yR4T2dbeCx"
private const val ANISURGE_TELEGRAM_URL = "https://t.me/anisurge"
private val PREMIUM_BENEFITS = listOf(
    "No chat cooldown",
    "50-episode season downloads",
    "Faster parallel downloads",
    "300 Berries per purchase",
    "Lifetime animated/MP4 PFP",
    "Premium chat badge and gradient name",
    "40% off shop items",
)

// ── Data ────────────────────────────────────────────────────────────────────────
@Composable
private fun SupportAndGiveawaysSection(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SETTINGS_GROUP)
            .border(1.dp, SETTINGS_GROUP_BORDER, RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Text(
            "Community & Support",
            color = TEXT,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Official updates, feature requests & giveaways",
            color = MUTED,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 2.dp),
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Discord Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF5865F2).copy(alpha = 0.18f))
                    .border(1.dp, Color(0xFF5865F2).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { uriHandler.openUri(ANISURGE_DISCORD_URL) }
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Res.drawable.ic_discord),
                            contentDescription = "Discord",
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Discord",
                            color = TEXT,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF5865F2),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Telegram Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF24A1DE).copy(alpha = 0.18f))
                    .border(1.dp, Color(0xFF24A1DE).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { uriHandler.openUri(ANISURGE_TELEGRAM_URL) }
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Res.drawable.ic_telegram),
                            contentDescription = "Telegram",
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Telegram",
                            color = TEXT,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF24A1DE),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportBrandLinkRow(
    icon: Painter,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                label,
                color = TEXT,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MUTED,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Stable AnimatedContent key so detail tab survives until the exit transition finishes. */
private sealed class MobileSettingsTarget {
    data object List : MobileSettingsTarget()
    data object Account : MobileSettingsTarget()
    data class Detail(val tab: SettingsTab) : MobileSettingsTarget()
}

// ── Main Screen ─────────────────────────────────────────────────────────────────
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onLogout: () -> Unit,
    onRefresh: () -> Unit = {},
    isLoggingOut: Boolean = false,
    initialTab: SettingsTab? = null,
    onExit: () -> Unit = {},
    onOpenHomeLayout: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    var selectedTab by remember { mutableStateOf<SettingsTab>(initialTab ?: SettingsTab.Profile) }
    var showSettingsSearch by remember { mutableStateOf(false) }
    var highlightedSearchEntry by remember { mutableStateOf<SettingsSearchEntry?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            selectedTab = initialTab
        }
    }



    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showAppToast(
                message = localizedSettingsMessage(it, strings),
                kind = AppToastKind.Error,
            )
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showAppToast(
                message = localizedSettingsMessage(it, strings),
                kind = AppToastKind.Success,
            )
            viewModel.clearMessages()
            // Refresh global session on success for security/profile stuff
            if (it.contains("Password", ignoreCase = true) ||
                it.contains("Profile", ignoreCase = true)
            ) {
                onRefresh()
            }
        }
    }

    LaunchedEffect(selectedTab) {
        viewModel.onTabSelected(selectedTab)
    }


    val navItems = buildList {
        fun item(tab: SettingsTab, label: String, icon: ImageVector, useBeli: Boolean = false) =
            SettingsNavItem(
                tab = tab,
                label = label,
                icon = icon,
                useBeliIcon = useBeli,
                accent = settingsIconColor(tab),
                subtitle = settingsNavSubtitle(tab),
            )
        add(item(SettingsTab.Profile, strings.profile, Icons.Rounded.Person))
        add(item(SettingsTab.Shop, "Store", Icons.Rounded.ShoppingBag))
        add(item(SettingsTab.Berries, "Berries", Icons.Rounded.Star, useBeli = true))
        add(item(SettingsTab.Level, "Level", Icons.Rounded.EmojiEvents))
        add(item(SettingsTab.Servers, strings.servers, Icons.Rounded.Dns))
        add(item(SettingsTab.Extensions, "Extensions", Icons.Rounded.Extension))
        add(item(SettingsTab.Preferences, strings.preferences, Icons.Rounded.Settings))
        add(item(SettingsTab.Appearance, strings.appearance, Icons.Rounded.Visibility))
        add(item(SettingsTab.Sync, strings.sync, Icons.Rounded.Sync))
        add(item(SettingsTab.Backup, "Backup & Restore", Icons.Rounded.Storage))
        add(item(SettingsTab.Connect, "Linked Accounts", Icons.Rounded.Link))
        add(item(SettingsTab.Discord, "Discord", Icons.Rounded.Link))
        // Community — not ready yet
        // add(item(SettingsTab.Community, "Community", Icons.Rounded.Sync))
        add(item(SettingsTab.Storage, strings.storage, Icons.Rounded.Storage))
        add(item(SettingsTab.Status, "Status", Icons.Rounded.Info))
        add(item(SettingsTab.Sessions, strings.sessions, Icons.Rounded.Devices))
        add(item(SettingsTab.Security, "Security", Icons.Rounded.Security))
        add(item(SettingsTab.Notifications, strings.notifications, Icons.Rounded.Notifications))
        add(item(SettingsTab.Developer, "Developer", Icons.Rounded.BugReport))
    }

    Scaffold(
        snackbarHost = {
            AppToastHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (uiState.floatingBottomNav) 88.dp else 16.dp),
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.backgroundGradient)
                .padding(padding)
        ) {
            val isLargeScreen = maxWidth >= 900.dp
            val isUltraWide = maxWidth >= 1400.dp

            if (isLargeScreen) {
                // Desktop: Pure Bento Grid Dashboard (No sidebar!)
                val isShopTab = selectedTab is SettingsTab.Shop
                val isExtensionsTab = selectedTab is SettingsTab.Extensions
                val isDashboard = selectedTab is SettingsTab.Profile && !uiState.showProfileAccount
                val scrollState = rememberScrollState()

                var isHeaderVisible by remember { mutableStateOf(true) }
                var lastScrollOffset by remember { mutableIntStateOf(0) }

                LaunchedEffect(selectedTab, uiState.showProfileAccount) {
                    isHeaderVisible = true
                    lastScrollOffset = 0
                    scrollState.scrollTo(0)
                }

                LaunchedEffect(scrollState) {
                    snapshotFlow { scrollState.value }
                        .distinctUntilChanged()
                        .collect { currentOffset ->
                            val delta = currentOffset - lastScrollOffset
                            if (currentOffset <= 20) {
                                isHeaderVisible = true
                            } else if (delta > 8) {
                                isHeaderVisible = false
                            } else if (delta < -8) {
                                isHeaderVisible = true
                            }
                            lastScrollOffset = currentOffset
                        }
                }

                val desktopCanvasGradient = Brush.verticalGradient(
                    listOf(
                        AppColors.background,
                        AppColors.background,
                        AppColors.background,
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(desktopCanvasGradient),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Desktop Settings Header with Liquid Glass Navigation Dock (Auto-hides on scroll)
                    val currentNavItem = if (uiState.showProfileAccount) {
                        SettingsNavItem(
                            tab = SettingsTab.Profile,
                            label = "Account & Profile",
                            icon = Icons.Rounded.Person,
                            accent = Color(0xFF8B5CF6),
                            subtitle = "Manage your username, bio, photo and security",
                        )
                    } else {
                        navItems.find { it.tab == selectedTab }
                    }

                    val isScrolled = scrollState.value > 0
                    val headerBgAlpha by animateFloatAsState(
                        targetValue = if (isScrolled) 0.96f else 0.70f,
                        animationSpec = tween(200),
                    )
                    val headerBorderAlpha by animateFloatAsState(
                        targetValue = if (isScrolled) 0.10f else 0.03f,
                        animationSpec = tween(200),
                    )

                    AnimatedVisibility(
                        visible = isHeaderVisible,
                        enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            AppColors.background.copy(alpha = headerBgAlpha),
                                            AppColors.background.copy(alpha = headerBgAlpha),
                                        )
                                    )
                                )
                                .drawBehind {
                                    drawLine(
                                        color = AppColors.text.copy(alpha = headerBorderAlpha),
                                        start = Offset(0f, size.height),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = 0.75.dp.toPx(),
                                    )
                                }
                                .padding(top = 18.dp, bottom = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 1440.dp)
                                .fillMaxWidth()
                                .padding(horizontal = if (isUltraWide) 44.dp else 28.dp),
                        ) {
                            // Left: Header Title & Subtitle (pinned to start, max width prevents collision)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .widthIn(max = 340.dp),
                            ) {
                                Text(
                                    text = if (isDashboard) "Settings" else (currentNavItem?.label ?: "Settings"),
                                    color = AppColors.text,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                )
                                Text(
                                    text = if (isDashboard) {
                                        "Manage your account, playback, sources and preferences"
                                    } else {
                                        currentNavItem?.detailSubtitle ?: "Configuration & options"
                                    },
                                    color = AppColors.textMuted,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 1.dp),
                                )
                            }

                            // Center: Liquid Glass Settings Navigation Dock (LOCKED to true center of screen!)
                            Box(
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                SettingsTopDock(
                                    navItems = navItems,
                                    selectedTab = selectedTab,
                                    showProfileAccount = uiState.showProfileAccount,
                                    onTabSelect = { tab ->
                                        selectedTab = tab
                                        viewModel.onTabSelected(tab)
                                        viewModel.closeProfileAccount()
                                    },
                                    onOverview = {
                                        selectedTab = SettingsTab.Profile
                                        viewModel.onTabSelected(SettingsTab.Profile)
                                        viewModel.closeProfileAccount()
                                    },
                                    onOpenAccount = {
                                        selectedTab = SettingsTab.Profile
                                        viewModel.openProfileAccount()
                                    },
                                )
                            }

                            // Right: Liquid Glass Berries & Search Pills (pinned to end)
                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Berries Pill
                                val userCoins = uiState.userProfile?.coins ?: 0
                                Row(
                                    modifier = Modifier
                                        .shadow(8.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.5f))
                                        .clip(CircleShape)
                                        .background(DockFrostCardBrush)
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0xFFFBBF24).copy(alpha = 0.75f),
                                                        AppColors.text.copy(alpha = 0.20f),
                                                        Color(0xFFF59E0B).copy(alpha = 0.35f),
                                                    )
                                                )
                                            ),
                                            CircleShape
                                        )
                                        .clickable {
                                            selectedTab = SettingsTab.Berries
                                            viewModel.onTabSelected(SettingsTab.Berries)
                                            viewModel.closeProfileAccount()
                                        }
                                        .padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text("฿", color = Color(0xFFFBBF24), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "$userCoins",
                                        color = AppColors.text,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                // Pro Badge
                                if (uiState.userProfile?.isPremium == true) {
                                    Box(
                                        modifier = Modifier
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFFFBBF24), Color(0xFFD97706))
                                                )
                                            )
                                            .border(1.dp, AppColors.text.copy(alpha = 0.70f), CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("PRO ✨", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                // Search Pill
                                Row(
                                    modifier = Modifier
                                        .shadow(8.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.5f))
                                        .clip(CircleShape)
                                        .background(DockFrostCardBrush)
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                DockFrostBorderBrush,
                                            ),
                                            CircleShape
                                        )
                                        .clickable { showSettingsSearch = true }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = AppColors.text.copy(alpha = 0.75f),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        "Search…",
                                        color = AppColors.text.copy(alpha = 0.75f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }

                    // Top fade mask animation
                    val topFadeAlpha by animateFloatAsState(
                        targetValue = if (!isShopTab && !isExtensionsTab && scrollState.value > 10) 1f else 0f,
                        animationSpec = tween(180),
                    )

                    // Content Area (Scrollable tab content underneath pinned top bar)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(
                                if (!isShopTab && !isExtensionsTab) Modifier.verticalScroll(scrollState) else Modifier,
                            )
                            .then(
                                if (topFadeAlpha > 0f) {
                                    Modifier
                                        .graphicsLayer {
                                            compositingStrategy = CompositingStrategy.Offscreen
                                        }
                                        .drawWithContent {
                                            drawContent()
                                            val fadeHeight = 24.dp.toPx()
                                            if (size.height > 0f) {
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        0.0f to Color.Black.copy(alpha = 1f - topFadeAlpha),
                                                        (fadeHeight / size.height).coerceIn(0f, 1f) to Color.Black,
                                                        1.0f to Color.Black,
                                                    ),
                                                    blendMode = BlendMode.DstIn,
                                                )
                                            }
                                        }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 1440.dp)
                                .fillMaxWidth()
                                .then(if (isShopTab || isExtensionsTab) Modifier.fillMaxSize() else Modifier)
                                .padding(
                                    start = if (isUltraWide) 44.dp else 28.dp,
                                    end = if (isUltraWide) 44.dp else 28.dp,
                                    top = 16.dp,
                                    bottom = 16.dp,
                                ),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            // Sub-tab Breadcrumb Indicator when not on Overview dashboard
                        if (!isDashboard) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val backInter = remember { MutableInteractionSource() }
                                val backHovered by backInter.collectIsHoveredAsState()
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (backHovered) AppColors.text.copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.08f))
                                        .border(
                                            0.75.dp,
                                            if (backHovered) AppColors.text.copy(alpha = 0.35f) else AppColors.text.copy(alpha = 0.16f),
                                            CircleShape
                                        )
                                        .clickable(
                                            interactionSource = backInter,
                                            indication = null,
                                            onClick = {
                                                selectedTab = SettingsTab.Profile
                                                viewModel.onTabSelected(SettingsTab.Profile)
                                                if (uiState.showProfileAccount) {
                                                    viewModel.closeProfileAccount()
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Overview",
                                        tint = if (backHovered) AppColors.text else AppColors.textMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }

                                Text(
                                    "Overview",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.textMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedTab = SettingsTab.Profile
                                            viewModel.onTabSelected(SettingsTab.Profile)
                                            if (uiState.showProfileAccount) {
                                                viewModel.closeProfileAccount()
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )

                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = AppColors.text.copy(alpha = 0.30f),
                                    modifier = Modifier.size(13.dp),
                                )

                                if (currentNavItem != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        AppColors.surfaceVariant.copy(alpha = 0.92f),
                                                        AppColors.surface.copy(alpha = 0.97f),
                                                    )
                                                )
                                            )
                                            .border(
                                                BorderStroke(
                                                    1.dp,
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            currentNavItem.iconColor.copy(alpha = 0.65f),
                                                            AppColors.text.copy(alpha = 0.08f),
                                                        )
                                                    )
                                                ),
                                                CircleShape
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                    ) {
                                        if (currentNavItem.useBeliIcon) {
                                            Text("฿", color = currentNavItem.iconColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(currentNavItem.icon, contentDescription = null, tint = currentNavItem.iconColor, modifier = Modifier.size(13.dp))
                                        }
                                        Text(currentNavItem.label, color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        highlightedSearchEntry?.takeIf { it.tab == selectedTab }?.let { entry ->
                            SettingsSearchHighlight(
                                entry = entry,
                                onDismiss = { highlightedSearchEntry = null },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            )
                        }

                        SettingsContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            navItems = navItems,
                            onLogout = onLogout,
                            viewModel = viewModel,
                            onOpenHomeLayout = onOpenHomeLayout,
                            isLoggingOut = isLoggingOut,
                            onTabSelect = { tab ->
                                selectedTab = tab
                                viewModel.onTabSelected(tab)
                            },
                            modifier = Modifier
                                .then(
                                    if (isShopTab || isExtensionsTab) {
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    },
                                )
                                .padding(
                                    top = 0.dp,
                                    bottom = if (isShopTab || isExtensionsTab) 24.dp else 160.dp,
                                ),
                        )
                    }
                }
            }
        } else {
                // Mobile: List menu with navigation to detail screens
                val mobileListScrollState = rememberScrollState()
                val showProfileAccount = uiState.showProfileAccount
                val showDetail = uiState.mobileSettingsDetailTab
                val mobileTarget = when {
                    showProfileAccount -> MobileSettingsTarget.Account
                    showDetail != null -> MobileSettingsTarget.Detail(showDetail)
                    else -> MobileSettingsTarget.List
                }

                AnimatedContent(
                    targetState = mobileTarget,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                    },
                    label = "mobile_settings",
                ) { screen ->
                    when (screen) {
                        MobileSettingsTarget.Account -> MobileProfileAccountDetail(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { viewModel.closeProfileAccount() },
                        )

                        is MobileSettingsTarget.Detail -> MobileSettingsDetail(
                            tab = screen.tab,
                            navItems = navItems,
                            uiState = uiState,
                            onBack = { viewModel.closeMobileSettingsDetail() },
                            onLogout = onLogout,
                            viewModel = viewModel,
                            onOpenHomeLayout = onOpenHomeLayout,
                        )

                        MobileSettingsTarget.List -> MobileSettingsList(
                            navItems = navItems.filter { it.tab != SettingsTab.Profile },
                            uiState = uiState,
                            scrollState = mobileListScrollState,
                            onLogout = onLogout,
                            isLoggingOut = isLoggingOut,
                            onBuyPremium = { viewModel.startPremiumCheckout(uriHandler::openUri) },
                            onRetry = { viewModel.refresh() },
                            onProfileClick = { viewModel.openProfileAccount() },
                            onSearchClick = { showSettingsSearch = true },
                            onItemClick = {
                                viewModel.openMobileSettingsDetail(it)
                                viewModel.onTabSelected(it)
                            },
                        )
                    }
                }
            }
            if (!isLargeScreen) {
                highlightedSearchEntry?.let { entry ->
                    SettingsSearchHighlight(
                        entry = entry,
                        onDismiss = { highlightedSearchEntry = null },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 62.dp, start = 16.dp, end = 16.dp)
                            .zIndex(4f),
                    )
                }
            }
        }

        if (showSettingsSearch) {
            SettingsSearchDialog(
                onDismiss = { showSettingsSearch = false },
                onSelect = { entry ->
                    showSettingsSearch = false
                    highlightedSearchEntry = entry
                    selectedTab = entry.tab
                    viewModel.onTabSelected(entry.tab)
                    if (entry.tab == SettingsTab.Profile) {
                        viewModel.openProfileAccount()
                    } else {
                        viewModel.openMobileSettingsDetail(entry.tab)
                    }
                },
            )
        }

        // Confirmation Dialogs
        if (uiState.showClearCacheConfirm) {
            ConfirmDialog(
                title = strings.clearFontCache,
                message = strings.clearFontCacheMessage,
                confirmLabel = strings.clear,
                onConfirm = {
                    viewModel.setShowClearCacheConfirm(false)
                    viewModel.clearFontCache()
                },
                onDismiss = { viewModel.setShowClearCacheConfirm(false) }
            )
        }

        uiState.deleteAnimeId?.let { animeId ->
            ConfirmDialog(
                title = strings.deleteDownloads,
                message = strings.deleteDownloadsMessage(uiState.deleteAnimeTitle ?: strings.thisAnime),
                confirmLabel = strings.delete,
                onConfirm = {
                    viewModel.setDeleteAnime(null, null)
                    viewModel.deleteAnimeDownloads(animeId)
                },
                onDismiss = { viewModel.setDeleteAnime(null, null) }
            )
        }
    }
}

@Composable
private fun SettingsSearchHighlight(
    entry: SettingsSearchEntry,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.accent.copy(alpha = 0.14f))
            .border(1.dp, AppColors.accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.title, color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("Opened in ${entry.category}", color = MUTED, fontSize = 11.sp)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = MUTED)
        }
    }
}

private fun localizedSettingsMessage(message: String, strings: AppStrings): String = when (message) {
    "Settings saved successfully" -> strings.preferencesSavedSuccessfully
    "Failed to save settings" -> strings.failedToSavePreferences
    "Failed to load settings" -> strings.failedToLoadPreferences
    "Failed to load user profile" -> strings.failedToLoadUserProfile
    "Server priority saved" -> strings.serverPrioritySaved
    "Reset to default priority" -> strings.resetToDefaultPriority
    else -> message
}

@Composable
private fun SettingsSearchDialog(
    onDismiss: () -> Unit,
    onSelect: (SettingsSearchEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { searchSettings(query) }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Category → color mapping for result icons
    val categoryColor: (String) -> Color = { cat ->
        when {
            cat.contains("Player", ignoreCase = true)     -> Color(0xFF3B82F6)
            cat.contains("Appearance", ignoreCase = true) -> Color(0xFF8B5CF6)
            cat.contains("Download", ignoreCase = true)   -> Color(0xFF10B981)
            cat.contains("Server", ignoreCase = true)     -> Color(0xFFF59E0B)
            cat.contains("Profile", ignoreCase = true)    -> Color(0xFFEC4899)
            cat.contains("Backup", ignoreCase = true)     -> Color(0xFF06B6D4)
            cat.contains("Security", ignoreCase = true)   -> Color(0xFFEF4444)
            cat.contains("Discord", ignoreCase = true)    -> Color(0xFF5865F2)
            else                                           -> AppColors.accent
        }
    }

    Dialog(
        onDismissRequest = { focusManager.safeClearFocus(force = true); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 48.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (AppColors.background == Color.Black) AppColors.surface else AppColors.surface)
                    .border(1.dp, AppColors.border, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // ── Pill search field ──────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(AppColors.surfaceVariant)
                        .border(1.dp, AppColors.border, RoundedCornerShape(27.dp))
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = AppColors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                "Search settings…",
                                color = AppColors.textMuted,
                                fontSize = 16.sp,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            textStyle = TextStyle(
                                color = AppColors.text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(AppColors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(AppColors.border)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = AppColors.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.border.copy(alpha = 0.5f))
                                .clickable { focusManager.safeClearFocus(force = true); onDismiss() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Esc", color = AppColors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // ── Results / hint ─────────────────────────────────────────
                if (query.isBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "QUICK ACCESS",
                            color = AppColors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                        listOf(
                            "player" to Icons.Rounded.PlayArrow,
                            "appearance" to Icons.Rounded.Palette,
                            "downloads" to Icons.Rounded.Download,
                            "servers" to Icons.Rounded.Dns,
                        ).forEach { (kw, icon) ->
                            val col = categoryColor(kw)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { query = kw }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(col.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    kw.replaceFirstChar { it.uppercase() },
                                    color = AppColors.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.weight(1f))
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = AppColors.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                } else if (results.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = AppColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("No matching settings for \"$query\"", color = AppColors.textMuted, fontSize = 13.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "${results.size} RESULT${if (results.size != 1) "S" else ""}",
                            color = AppColors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        )
                        results.forEach { entry ->
                            val col = categoryColor(entry.category)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AppColors.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable { onSelect(entry) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(col.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = col,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.title,
                                        color = AppColors.text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        entry.category,
                                        color = col,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(top = 1.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(col.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text("Go →", color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }
}

@Composable
private fun SettingsNavLeadingIcon(
    item: SettingsNavItem,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    if (item.useBeliIcon) {
        BerryIcon(size = size, color = tint)
    } else {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

// ── Sidebar ─────────────────────────────────────────────────────────────────────
@Composable
private fun Sidebar(
    navItems: List<SettingsNavItem>,
    selectedTab: SettingsTab,
    onTabSelect: (SettingsTab) -> Unit,
    uiState: SettingsUiState,
    onLogout: () -> Unit,
    isLoggingOut: Boolean,
    onBuyPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    val scroll = rememberScrollState()
    val displayPlatform = PlatformName
        .let { p ->
            if (p.lowercase() == "macos") "macOS"
            else p.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

    val accountTabs = setOf(
        SettingsTab.Profile, SettingsTab.Shop, SettingsTab.Berries, SettingsTab.Level,
    )
    val appTabs = setOf(
        SettingsTab.Servers, SettingsTab.Preferences, SettingsTab.Appearance, SettingsTab.Extensions,
    )
    val dataTabs = setOf(
        SettingsTab.Sync, SettingsTab.Backup, SettingsTab.Discord, SettingsTab.Storage, SettingsTab.Status, SettingsTab.Connect,
    )
    val securityTabs = setOf(
        SettingsTab.Sessions, SettingsTab.Security, SettingsTab.Notifications, SettingsTab.Developer,
    )

    fun groupItems(tabs: Set<SettingsTab>) = navItems.filter { it.tab in tabs }

    val railBg = if (AppColors.isDark) {
        AppColors.background
    } else {
        BG_HOVER.copy(alpha = 0.72f)
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(railBg)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll),
        ) {
            SettingsSidebarProfile(
                uiState = uiState,
                onOpenProfile = { onTabSelect(SettingsTab.Profile) },
            )

            Spacer(Modifier.height(14.dp))

            SettingsNavGroup(title = "Account", items = groupItems(accountTabs), selectedTab, onTabSelect)
            SettingsNavGroup(title = "App", items = groupItems(appTabs), selectedTab, onTabSelect)
            SettingsNavGroup(title = "Data", items = groupItems(dataTabs), selectedTab, onTabSelect)
            SettingsNavGroup(title = "System", items = groupItems(securityTabs), selectedTab, onTabSelect)

            Spacer(Modifier.height(10.dp))
            SupportAndGiveawaysSection(modifier = Modifier.padding(vertical = 4.dp))

            if (uiState.userProfile?.isPremium != true) {
                PremiumSidebarRow(uiState = uiState, onBuyPremium = onBuyPremium)
            }

            SettingsSidebarAction(
                icon = Icons.Rounded.Favorite,
                label = "Donate",
                color = Color(0xFFE91E63),
                onClick = { uriHandler.openUri("https://mizuki.to/donate") },
            )
            SettingsSidebarAction(
                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                label = strings.logout,
                color = Color(0xFFE50914),
                loading = isLoggingOut,
                onClick = onLogout,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        HorizontalDivider(color = BORDER, thickness = 0.5.dp)
        AppStatsSection(
            version = "$AppVersion+$AppBuildNumber",
            platform = displayPlatform,
            userId = uiState.userProfile?.id ?: "Not logged in",
            modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun SettingsSidebarProfile(
    uiState: SettingsUiState,
    onOpenProfile: () -> Unit,
) {
    val user = uiState.userProfile
    val name = user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.username?.takeIf { it.isNotBlank() }
        ?: "Guest"
    val email = user?.email?.takeIf { it.isNotBlank() } ?: "Not signed in"
    val accent = AppColors.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        AppColors.surfaceVariant,
                    ),
                ),
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenProfile)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (user != null) {
                com.r3ap3redit.anisurgex.ui.ProfileAvatar(
                    url = user.effectiveAvatar,
                    avatarSize = 44.dp,
                    frameUrl = user.equippedFrameUrl,
                    frameCacheKey = user.equippedFrameItemId,
                    contentDescription = name,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Person, null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    color = TEXT,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    email,
                    color = MUTED,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Icon(
                Icons.Rounded.Settings,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsNavGroup(
    title: String,
    items: List<SettingsNavItem>,
    selectedTab: SettingsTab,
    onTabSelect: (SettingsTab) -> Unit,
) {
    if (items.isEmpty()) return
    Text(
        title.uppercase(),
        color = MUTED,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp),
    )
    items.forEach { item ->
        SettingsNavRow(
            item = item,
            selected = selectedTab == item.tab,
            onClick = { onTabSelect(item.tab) },
        )
    }
}

@Composable
private fun SettingsNavRow(
    item: SettingsNavItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = when {
            selected -> item.iconColor.copy(alpha = 0.22f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "settings_nav_bg",
    )
    val borderColor = if (selected) item.iconColor.copy(alpha = 0.45f) else Color.Transparent
    val labelColor = if (selected) TEXT else MUTED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(
            icon = item.icon,
            color = item.iconColor,
            size = 34.dp,
            iconSize = 17.dp,
            useBeli = item.useBeliIcon,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            item.label,
            color = labelColor,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(item.iconColor)
            )
        }
    }
}

@Composable
private fun SettingsSidebarAction(
    icon: ImageVector,
    label: String,
    color: Color,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(SETTINGS_ICON_R))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = color,
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
            }
        } else {
            SettingsIconBadge(icon = icon, color = color, size = 32.dp, iconSize = 16.dp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PremiumSidebarRow(
    uiState: SettingsUiState,
    onBuyPremium: () -> Unit,
) {
    if (uiState.userProfile?.isPremium == true) return
    SettingsSidebarAction(
        icon = Icons.Rounded.WorkspacePremium,
        label = "Buy Premium",
        color = Color(0xFFFFD54F),
        loading = uiState.isStartingPremiumCheckout,
        onClick = onBuyPremium,
    )
}

@Composable
private fun AppStatItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label.uppercase(), color = MUTED, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp)
        Text(
            value,
            color = TEXT.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AppStatsSection(
    version: String,
    platform: String,
    userId: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 8.dp)) {
        Text(
            "App Stats",
            color = MUTED,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        AppStatItem("Client Version", version)
        AppStatItem("Platform", platform)
        AppStatItem("User ID", userId)
    }
}

// ── Mobile Settings List ───────────────────────────────────────────────────────
@Composable
private fun MobileSettingsList(
    navItems: List<SettingsNavItem>,
    uiState: SettingsUiState,
    scrollState: ScrollState,
    onLogout: () -> Unit,
    onItemClick: (SettingsTab) -> Unit,
    onProfileClick: () -> Unit = {},
    isLoggingOut: Boolean = false,
    onBuyPremium: () -> Unit,
    onRetry: () -> Unit = {},
    onSearchClick: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Settings",
                color = AppColors.text,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Berries Balance Pill
                uiState.userProfile?.let { user ->
                    Row(
                        modifier = Modifier
                            .shadow(2.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(AppColors.surfaceVariant, AppColors.surface)
                                )
                            )
                            .border(0.75.dp, Color(0xFFFFD54F).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable { onItemClick(SettingsTab.Berries) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("฿", color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${user.coins}",
                            color = AppColors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Search Glass Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.13f),
                                    AppColors.text.copy(alpha = 0.05f),
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                0.75.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        AppColors.text.copy(alpha = 0.25f),
                                        AppColors.text.copy(alpha = 0.07f),
                                    )
                                )
                            ),
                            CircleShape
                        )
                        .clickable(onClick = onSearchClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Search settings",
                        tint = AppColors.text.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Profile Card at the Top
        if (uiState.isOffline && uiState.userProfile == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BG_CARD)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MUTED,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Internet connection lost", color = MUTED, fontSize = 14.sp)
                    TextButton(onClick = onRetry) {
                        Text("Retry", color = TEXT, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (uiState.userProfile != null) {
            ModernMobileProfileDashboard(
                uiState = uiState,
                onTabSelect = onItemClick,
                onOpenAccount = onProfileClick,
                onBuyPremium = onBuyPremium,
            )
        } else if (uiState.isLoadingProfile) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AppColors.accent, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }

        // iOS Bento Widgets Grid (Store, Berries, Servers, Playback)
        IosSettingsBentoGrid(
            uiState = uiState,
            onItemClick = onItemClick,
        )

        // Quick Controls Circle Row (Theme, Sync, Level, Storage, Status)
        IosQuickControlsRow(
            onItemClick = onItemClick,
        )

        if (uiState.userProfile?.isPremium != true) {
            MobileSettingsItem(
                icon = Icons.Rounded.WorkspacePremium,
                label = "Buy Premium",
                tint = Color(0xFFFFD54F),
                isLoading = uiState.isStartingPremiumCheckout,
                onClick = onBuyPremium,
            )
        }
        PremiumBenefitsDropdown()

        // ── Grouped Categorized Navigation Cards ──
        // Keep every destination discoverable in the same grouped navigation. These
        // groups intentionally cover the entire SettingsTab set so a feature cannot
        // disappear from mobile navigation when its shortcut card is absent.
        val accountGroup = navItems.filter {
            it.tab in listOf(
                SettingsTab.Shop, SettingsTab.Berries, SettingsTab.Level,
                SettingsTab.Sessions, SettingsTab.Security,
            )
        }
        val playbackGroup = navItems.filter {
            it.tab in listOf(SettingsTab.Preferences, SettingsTab.Servers, SettingsTab.Extensions)
        }
        val appGroup = navItems.filter {
            it.tab in listOf(
                SettingsTab.Appearance, SettingsTab.Storage, SettingsTab.Backup,
                SettingsTab.Discord, SettingsTab.Sync, SettingsTab.Connect,
            )
        }
        val systemGroup = navItems.filter {
            it.tab in listOf(SettingsTab.Status, SettingsTab.Notifications, SettingsTab.Developer)
        }

        if (accountGroup.isNotEmpty()) {
            Text(
                "Account & Security",
                color = TEXT,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            MobileSettingsCardGroup(items = accountGroup, onItemClick = onItemClick)
        }

        if (playbackGroup.isNotEmpty()) {
            Text(
                "Playback & Streaming",
                color = TEXT,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            MobileSettingsCardGroup(items = playbackGroup, onItemClick = onItemClick)
        }

        if (appGroup.isNotEmpty()) {
            Text(
                "App & Integrations",
                color = TEXT,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            MobileSettingsCardGroup(items = appGroup, onItemClick = onItemClick)
        }

        if (systemGroup.isNotEmpty()) {
            Text(
                "System & Info",
                color = TEXT,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            MobileSettingsCardGroup(items = systemGroup, onItemClick = onItemClick)
        }

        SupportAndGiveawaysSection()

        // Logout
        MobileSettingsItem(
            icon = Icons.AutoMirrored.Rounded.ExitToApp,
            label = "Logout",
            tint = Color(0xFFE50914),
            onClick = onLogout,
            isLoading = isLoggingOut,
        )

        MobileSettingsItem(
            icon = Icons.Rounded.Favorite,
            label = "Donate",
            tint = Color(0xFFE91E63),
            onClick = { uriHandler.openUri("https://mizuki.to/donate") },
        )

        HorizontalDivider(thickness = 0.5.dp, color = BORDER)

        // App Stats
        val displayPlatform = PlatformName
            .let { p ->
                if (p.lowercase() == "macos") "macOS"
                else p.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }

        AppStatsSection(
            version = "$AppVersion+$AppBuildNumber",
            platform = displayPlatform,
            userId = uiState.userProfile?.id ?: "Not logged in",
        )

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun MobileSettingsCardGroup(
    items: List<SettingsNavItem>,
    onItemClick: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.75f),
            )
            .clip(RoundedCornerShape(20.dp))
            .background(DockFrostCardBrush)
            .border(
                1.dp,
                DockFrostBorderBrush,
                RoundedCornerShape(20.dp),
            ),
    ) {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onItemClick(item.tab) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black.copy(alpha = 0.45f))
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.text.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    item.iconColor.copy(alpha = 0.55f),
                                    AppColors.text.copy(alpha = 0.16f),
                                ),
                            ),
                            RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.useBeliIcon) {
                        Text(
                            "฿",
                            color = item.iconColor,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = item.iconColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.label,
                        color = TEXT,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!item.detailSubtitle.isNullOrBlank()) {
                        Text(
                            item.detailSubtitle,
                            color = MUTED,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(AppColors.text.copy(alpha = 0.08f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AppColors.text.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            if (index < items.lastIndex) {
                SettingsRowDivider(
                    modifier = Modifier.padding(start = 58.dp, end = 12.dp),
                )
            }
        }
    }
}

// ── iOS Bento Grid Widgets (Inspired by iOS Widget Grid UI with Dock Frost Styling) ──
@Composable
private fun IosSettingsBentoGrid(
    uiState: SettingsUiState,
    onItemClick: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = uiState.userProfile
    val shopAccent = Color(0xFF8B5CF6)
    val berriesAccent = Color(0xFFF59E0B)
    val playbackAccent = Color(0xFF3B82F6)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left Column: Tall Featured Bento Widget (Store & Cosmetics)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(216.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.75f),
                )
                .clip(RoundedCornerShape(24.dp))
                .background(DockFrostCardBrush)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            shopAccent.copy(alpha = 0.65f),
                            AppColors.text.copy(alpha = 0.22f),
                            AppColors.text.copy(alpha = 0.06f),
                            AppColors.text.copy(alpha = 0.20f),
                        ),
                    ),
                    RoundedCornerShape(24.dp),
                )
                .clickable { onItemClick(SettingsTab.Shop) }
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(2.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black.copy(alpha = 0.45f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.text.copy(alpha = 0.12f))
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        shopAccent.copy(alpha = 0.65f),
                                        AppColors.text.copy(alpha = 0.18f),
                                    ),
                                ),
                                RoundedCornerShape(12.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = shopAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.12f))
                            .border(
                                1.dp,
                                AppColors.text.copy(alpha = 0.18f),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AppColors.text.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Column {
                    Text(
                        "Store &\nCosmetics",
                        color = AppColors.text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 21.sp,
                        letterSpacing = (-0.3).sp,
                    )
                    Text(
                        "Frames & Stickers",
                        color = AppColors.text.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }

        // Right Column: Stacked 2 Bento Widgets
        Column(
            modifier = Modifier
                .weight(1f)
                .height(216.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Right: Berries & Rewards
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color.Black.copy(alpha = 0.5f),
                        spotColor = Color.Black.copy(alpha = 0.7f),
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(DockFrostCardBrush)
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                berriesAccent.copy(alpha = 0.65f),
                                AppColors.text.copy(alpha = 0.22f),
                                AppColors.text.copy(alpha = 0.06f),
                                AppColors.text.copy(alpha = 0.20f),
                            ),
                        ),
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { onItemClick(SettingsTab.Berries) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            berriesAccent.copy(alpha = 0.65f),
                                            AppColors.text.copy(alpha = 0.18f),
                                        ),
                                    ),
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "฿",
                                color = berriesAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.12f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = AppColors.text.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            "Berries & Rewards",
                            color = AppColors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "฿ ${user?.coins ?: 0} • Claim Daily",
                            color = Color(0xFFFFD54F),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
            }

            // Bottom Right: Playback & Audio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color.Black.copy(alpha = 0.5f),
                        spotColor = Color.Black.copy(alpha = 0.7f),
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(DockFrostCardBrush)
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                playbackAccent.copy(alpha = 0.65f),
                                AppColors.text.copy(alpha = 0.22f),
                                AppColors.text.copy(alpha = 0.06f),
                                AppColors.text.copy(alpha = 0.20f),
                            ),
                        ),
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { onItemClick(SettingsTab.Preferences) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            playbackAccent.copy(alpha = 0.65f),
                                            AppColors.text.copy(alpha = 0.18f),
                                        ),
                                    ),
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = playbackAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.12f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = AppColors.text.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            "Playback & Audio",
                            color = AppColors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Auto-skip, subs & speed",
                            color = AppColors.textMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

// ── Quick Controls Circle Row ────────────────────────────────────────────────
@Composable
private fun IosQuickControlsRow(
    onItemClick: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quickItems = remember {
        listOf(
            Triple(SettingsTab.Appearance, "Theme", Pair(Icons.Rounded.Visibility, Color(0xFFA855F7))),
            Triple(SettingsTab.Sync, "Sync", Pair(Icons.Rounded.Sync, Color(0xFF14B8A6))),
            Triple(SettingsTab.Level, "Level", Pair(Icons.Rounded.EmojiEvents, Color(0xFFEAB308))),
            Triple(SettingsTab.Storage, "Storage", Pair(Icons.Rounded.Storage, Color(0xFF0EA5E9))),
            Triple(SettingsTab.Status, "Status", Pair(Icons.Rounded.Info, Color(0xFF22C55E))),
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Quick Controls",
            color = AppColors.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            quickItems.forEach { (tab, label, iconInfo) ->
                val (icon, bgTint) = iconInfo
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onItemClick(tab) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.55f),
                                spotColor = Color.Black.copy(alpha = 0.75f),
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF222433),
                                        AppColors.surfaceVariant,
                                    ),
                                ),
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        bgTint.copy(alpha = 0.6f),
                                        AppColors.text.copy(alpha = 0.08f),
                                    ),
                                ),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(bgTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                icon,
                                contentDescription = label,
                                tint = bgTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        label,
                        color = AppColors.text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileSettingsItem(
    icon: ImageVector,
    label: String,
    useBeliIcon: Boolean = false,
    tint: Color = TEXT,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.7f),
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.surfaceVariant,
                        AppColors.surface,
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.16f),
                        AppColors.text.copy(alpha = 0.03f),
                    ),
                ),
                RoundedCornerShape(20.dp),
            )
            .clickable(
                onClick = if (isLoading) ({}) else onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLoading) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = tint,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            }
        } else {
            SettingsIconBadge(
                icon = icon,
                color = tint,
                size = 40.dp,
                iconSize = 20.dp,
                useBeli = useBeliIcon,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                color = TEXT,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = MUTED,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MUTED,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ── iOS Inline Mobile Header (Pinned at Top) ──────────────────────────────────────────
@Composable
private fun IosPageHeader(
    title: String,
    subtitle: String = "",
    icon: ImageVector? = null,
    useBeliIcon: Boolean = false,
    iconColor: Color = AppColors.accent,
    onBack: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.surfaceVariant.copy(alpha = 0.96f),
                        AppColors.surface.copy(alpha = 0.92f),
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        // Subtle top gloss sheen line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            AppColors.text.copy(alpha = 0.15f),
                            AppColors.text.copy(alpha = 0.05f),
                            Color.Transparent,
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Back Button + Title Section
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                // Tactile Circular Glass Back Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.13f),
                                    AppColors.text.copy(alpha = 0.05f),
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                0.75.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        AppColors.text.copy(alpha = 0.25f),
                                        AppColors.text.copy(alpha = 0.07f),
                                    )
                                )
                            ),
                            CircleShape
                        )
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = AppColors.text,
                        modifier = Modifier.size(17.dp),
                    )
                }

                // Illuminated Icon Well
                if (icon != null || useBeliIcon) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        iconColor.copy(alpha = 0.24f),
                                        iconColor.copy(alpha = 0.08f),
                                    )
                                )
                            )
                            .border(
                                BorderStroke(
                                    0.75.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            iconColor.copy(alpha = 0.50f),
                                            iconColor.copy(alpha = 0.15f),
                                        )
                                    )
                                ),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (useBeliIcon) {
                            Text(
                                "฿",
                                color = iconColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (icon != null) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Title & Subtitle Stack
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = title,
                        color = AppColors.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = AppColors.textMuted.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            letterSpacing = (-0.1).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 0.5.dp),
                        )
                    }
                }
            }

            // Trailing actions if any
            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    trailingContent()
                }
            }
        }

        // Bottom hairline border separator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            AppColors.text.copy(alpha = 0.16f),
                            AppColors.text.copy(alpha = 0.06f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

// ── Mobile Settings Detail ─────────────────────────────────────────────────────
@Composable
private fun MobileSettingsDetail(
    tab: SettingsTab,
    navItems: List<SettingsNavItem>,
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel,
    onOpenHomeLayout: () -> Unit,
) {
    val navItem = navItems.find { it.tab == tab }
    val uriHandler = LocalUriHandler.current
    val pickPfp = com.r3ap3redit.anisurgex.platform.rememberProfileImagePicker(viewModel::onCustomPfpPicked, viewModel::uploadCustomPfp)
    val isShopTab = tab is SettingsTab.Shop
    val isExtensionsTab = tab is SettingsTab.Extensions
    var exSortDialog by remember { mutableStateOf(false) }
    var exRuntimeDialog by remember { mutableStateOf(false) }
    var exRepoDialog by remember { mutableStateOf(false) }

    val detailScrollState = rememberScrollState()
    var isHeaderVisible by remember { mutableStateOf(true) }
    var lastScrollOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab) {
        isHeaderVisible = true
        lastScrollOffset = 0
        detailScrollState.scrollTo(0)
    }

    LaunchedEffect(detailScrollState) {
        snapshotFlow { detailScrollState.value }
            .distinctUntilChanged()
            .collect { currentOffset ->
                val delta = currentOffset - lastScrollOffset
                if (currentOffset <= 20) {
                    isHeaderVisible = true
                } else if (delta > 8) {
                    isHeaderVisible = false
                } else if (delta < -8) {
                    isHeaderVisible = true
                }
                lastScrollOffset = currentOffset
            }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(BG)
    ) {
        // Top Header with auto-hide on scroll
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
            IosPageHeader(
                title = navItem?.label ?: "",
                subtitle = navItem?.tab?.let { settingsNavSubtitle(it) } ?: "",
                icon = navItem?.icon ?: Icons.Rounded.Settings,
                useBeliIcon = navItem?.useBeliIcon ?: false,
                iconColor = navItem?.tab?.let { settingsIconColor(it) } ?: AppColors.accent,
                onBack = onBack,
                trailingContent = if (isExtensionsTab) {
                    {
                        ExtensionsSettingsButton(
                            Icons.AutoMirrored.Rounded.Sort,
                            "Sort",
                            onClick = { exSortDialog = true },
                        )
                        ExtensionsSettingsButton(Icons.Rounded.Build, "Runtime", onClick = { exRuntimeDialog = true })
                        ExtensionsSettingsButton(Icons.Rounded.Settings, "Repos", onClick = { exRepoDialog = true })
                    }
                } else null,
            )
        }

        // Content Area fills the rest of the screen viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (!isShopTab && !isExtensionsTab) Modifier.verticalScroll(detailScrollState) else Modifier,
                )
                .padding(horizontal = if (isExtensionsTab) 0.dp else 20.dp)
                .padding(top = 8.dp, bottom = if (isShopTab || isExtensionsTab) 0.dp else 120.dp),
        ) {
                when (tab) {
                    is SettingsTab.Profile -> MobileProfileContent(
                        uiState = uiState,
                        onRetry = { viewModel.refresh() },
                        onPickCustomPfp = pickPfp,
                        onEquipFrame = viewModel::equipShopFrame,
                        onEditProfile = viewModel::openProfileAccount,
                        onBuyPremium = { viewModel.startPremiumCheckout(uriHandler::openUri) },
                        onTabSelect = viewModel::onTabSelected,
                    )

                    is SettingsTab.Shop -> ShopSettingsTab(
                        uiState = uiState,
                        onRefresh = viewModel::loadShop,
                        onLoadMore = viewModel::loadMoreShop,
                        onKindChange = viewModel::setShopKind,
                        onPurchase = viewModel::purchaseShopItem,
                        modifier = Modifier.fillMaxSize(),
                        showPageHeader = false,
                    )

                    is SettingsTab.Berries -> BerriesSettingsTab(
                        uiState = uiState,
                        onCodeChange = viewModel::setRedeemCodeDraft,
                        onRedeem = viewModel::redeemShopCode,
                        onClaimDaily = viewModel::claimDailyReward,
                        onBuyPremium = { viewModel.startBerryPurchase(uriHandler::openUri) },
                        showPageHeader = false,
                    )

                    is SettingsTab.Level -> LevelSettingsTab(
                        uiState = uiState,
                        onClearClaimResult = viewModel::clearLevelClaimResult,
                        onRefresh = { viewModel.onTabSelected(SettingsTab.Level) },
                        onSaveNameColor = viewModel::saveNameColor,
                        onOpenNameColorPicker = { viewModel.setNameColorPickerOpen(true) },
                        showPageHeader = false,
                    )

                    is SettingsTab.Preferences -> PreferencesTab(
                        uiState = uiState,
                        onAutoPlayChange = viewModel::setAutoPlay,
                        onAutoNextChange = viewModel::setAutoNext,
                        onSkipIntroChange = viewModel::setSkipIntro,
                        onSkipOutroChange = viewModel::setSkipOutro,
                        onIncludeHentaiChange = viewModel::setIncludeHentai,
                        onDefaultLangChange = viewModel::setDefaultLang,
                        onRememberAudioLangChange = viewModel::setRememberAudioLang,
                        onSyncPercentageChange = viewModel::setSyncPercentage,
                        onSubtitleSizeChange = viewModel::setSubtitleSize,
                        onDownloadPathChange = viewModel::setDownloadPath,
                        onAppLocaleChange = viewModel::setAppLocale,
                        onPlayerEnhancementsChange = viewModel::setPlayerEnhancements,
                        onResetPlayerEnhancements = viewModel::resetPlayerEnhancements,
                        onPlayerUtilitiesChange = viewModel::setPlayerUtilities,
                        onSave = viewModel::saveSettings,
                        onShareNowPlayingChange = viewModel::setShareNowPlaying,
                        onRotateNowPlayingKey = viewModel::rotateNowPlayingKey,
                    )

                    is SettingsTab.Appearance -> AppearanceTab(
                        uiState = uiState,
                        onFloatingBottomNavChange = viewModel::setFloatingBottomNav,
                        onLiquidGlassBottomNavChange = viewModel::setLiquidGlassBottomNav,
                        onQuickActionMenuChange = viewModel::setQuickActionMenu,
                        onPreferRomajiAnimeTitlesChange = viewModel::setPreferRomajiAnimeTitles,
                        onShowFullAnimeTitlesChange = viewModel::setShowFullAnimeTitles,
                        onLegacyScheduleUiChange = viewModel::setLegacyScheduleUi,
                        onThemeSelected = viewModel::setThemeId,
                        onOpenHomeLayout = onOpenHomeLayout,
                        onCompactCardsChange = viewModel::setCompactCards,
                        onShowScoreBadgesChange = viewModel::setShowScoreBadges,
                        onSeasonalEffectsChange = viewModel::setSeasonalEffects,
                        onHomeDesignChange = viewModel::setHomeDesign,
                        showPageHeader = false,
                    )

                    is SettingsTab.Sync -> SyncTab(
                        uiState = uiState,
                        onConnectMal = { viewModel.connectMal { url -> openUrl(url) } },
                        onDisconnectMal = viewModel::disconnectMal,
                        onConnectAnilist = { viewModel.connectAnilist { url -> openUrl(url) } },
                        onDisconnectAnilist = viewModel::disconnectAnilist,
                        onImportFromMAL = viewModel::importLibraryFromMal,
                        onImportFromAniList = viewModel::importLibraryFromAniList,
                        onSyncToMAL = viewModel::syncAllToMAL,
                        onSyncToAniList = viewModel::syncAllToAniList,
                        onAutoSyncChange = viewModel::setTrackerAutoSync,
                        showPageHeader = false,
                    )

                    is SettingsTab.Backup -> BackupTab(
                        uiState = uiState,
                        onCreateBackup = viewModel::createBackup,
                        onRestoreBackup = viewModel::restoreBackup,
                        onBackupError = viewModel::reportBackupError,
                        showPageHeader = false,
                    )

                    is SettingsTab.Connect -> ConnectTab(
                        uiState = uiState,
                        onConnectReanime = viewModel::connectReanime,
                        onDisconnectReanime = viewModel::disconnectReanime,
                        onConnectDiscord = { viewModel.connectDiscordAccount { url -> openUrl(url) } },
                        onDisconnectDiscord = viewModel::disconnectDiscordAccount,
                        onRefreshProfile = viewModel::loadUserProfile,
                        onSyncLibrary = viewModel::syncLibraryWithReanime,
                        onImportReanime = viewModel::importLibraryFromReanime,
                        onExportReanime = viewModel::exportLibraryToReanime,
                        onConnectLunar = { viewModel.connectLunar { url -> openUrl(url) } },
                        onDisconnectLunar = viewModel::disconnectLunar,
                        onImportLunar = viewModel::importLibraryFromLunar,
                        onExportLunar = viewModel::exportLibraryToLunar,
                        showPageHeader = false,
                    )

                    is SettingsTab.Discord -> {
                        DiscordRichPresenceTab(
                            uiState = uiState,
                            onConnect = { viewModel.setDiscordRichPresence(true) },
                            onDisconnect = { viewModel.setDiscordRichPresence(false) },
                            onStartLogin = viewModel::startDiscordLogin,
                            onRefreshConnection = viewModel::refreshDiscordConnection,
                            onConnectDiscordChannel = { viewModel.connectDiscordAccount { url -> openUrl(url) } },
                            onDisconnectDiscordChannel = viewModel::disconnectDiscordAccount,
                            showPageHeader = false,
                        )
                        if (uiState.showDiscordLoginDialog) {
                            DiscordLoginDialog(
                                onDismiss = viewModel::dismissDiscordLogin,
                                onToken = {
                                    viewModel.dismissDiscordLogin()
                                    viewModel.saveDiscordToken(it)
                                },
                            )
                        }
                    }

                    is SettingsTab.Community -> SettingsComingSoon(Modifier.fillMaxSize())

                    is SettingsTab.Storage -> StorageTab(
                        uiState = uiState,
                        onRefresh = viewModel::loadStorageInfo,
                        onClearFontCache = { viewModel.setShowClearCacheConfirm(true) },
                        onDeleteAnime = { id, title ->
                            viewModel.setDeleteAnime(id, title)
                        },
                        formatBytes = viewModel::formatBytes,
                        formatBytesCompact = viewModel::formatBytesCompact
                    )

                    is SettingsTab.Servers -> MobileServersContent(
                        uiState = uiState,
                        onReorder = viewModel::updateServerPriority,
                        onSave = viewModel::saveServerPriority,
                        onReset = viewModel::resetServerPriority,
                        onServerVisibilityChange = viewModel::setServerVisible,
                        onRename = viewModel::setServerLabel,
                        onDefaultServerMode = viewModel::setDefaultServerMode,
                    )

                    is SettingsTab.Status -> StatusTab(
                        onOpenStatus = { uriHandler.openUri(ANISURGE_STATUS_URL) },
                        showPageHeader = false,
                    )

                    is SettingsTab.Extensions -> ExtensionsSettings(
                        modifier = Modifier.fillMaxSize(),
                        sortDialogVisible = exSortDialog,
                        onSortDialogVisibleChange = { exSortDialog = it },
                        runtimeDialogVisible = exRuntimeDialog,
                        onRuntimeDialogVisibleChange = { exRuntimeDialog = it },
                        repoDialogVisible = exRepoDialog,
                        onRepoDialogVisibleChange = { exRepoDialog = it },
                        showPageHeader = false,
                    )

                    is SettingsTab.Notifications -> NotificationsTab(
                        enabled = uiState.notificationsEnabled,
                        newEpisodes = uiState.notificationsNewEpisode,
                        reminderMinutes = uiState.notificationReminderMinutes,
                        hasChanges = uiState.hasNotificationPrefsChanges,
                        onEnabledChange = viewModel::setNotificationsEnabled,
                        onNewEpisodesChange = viewModel::setNotificationsNewEpisode,
                        onReminderMinutesChange = viewModel::setNotificationReminderMinutes,
                        onSave = viewModel::saveNotificationPreferences,
                        showPageHeader = false,
                    )

                    is SettingsTab.Sessions -> SessionsTab(
                        sessions = uiState.authSessions,
                        isLoading = uiState.isLoadingAuthSessions,
                        revokingId = uiState.revokingSessionId,
                        isRevokingOthers = uiState.isRevokingOtherSessions,
                        onRefresh = viewModel::loadAuthSessions,
                        onRevoke = viewModel::revokeAuthSession,
                        onRevokeOthers = viewModel::revokeOtherAuthSessions,
                        showPageHeader = false,
                    )

                    is SettingsTab.Security -> SecurityTab(
                        appLockAvailable = uiState.appLockAvailable,
                        appLockEnabled = uiState.appLockEnabled,
                        onAppLockChange = viewModel::setAppLockEnabled,
                        totpEnabled = uiState.totpEnabled,
                        isLoadingTotp = uiState.isLoadingTotp,
                        isBusy = uiState.isTotpBusy,
                        setupSecret = uiState.totpSetupSecret,
                        setupOtpauthUrl = uiState.totpSetupOtpauthUrl,
                        backupCodes = uiState.totpBackupCodes,
                        passwordField = uiState.totpPasswordField,
                        codeField = uiState.totpCodeField,
                        onPasswordChange = viewModel::onTotpPasswordChange,
                        onCodeChange = viewModel::onTotpCodeChange,
                        onStartSetup = viewModel::startTotpSetup,
                        onConfirmSetup = viewModel::confirmTotpSetup,
                        onCancelSetup = viewModel::cancelTotpSetup,
                        onDisable = viewModel::disableTotp,
                        onRegenerateBackupCodes = viewModel::regenerateTotpBackupCodes,
                        onDismissBackupCodes = viewModel::dismissTotpBackupCodes,
                        errorMessage = uiState.totpErrorMessage,
                        showPageHeader = false,
                    )

                    is SettingsTab.Developer -> DeveloperTab(
                        debugCaptureEnabled = uiState.debugCaptureEnabled,
                        debugLogCount = uiState.debugLogCount,
                        debugEventCount = uiState.debugEventCount,
                        onCaptureToggle = viewModel::setDebugCaptureEnabled,
                        feedbackWhatDidYouDo = uiState.debugFeedbackWhatDidYouDo,
                        feedbackWhatWasExpected = uiState.debugFeedbackWhatWasExpected,
                        feedbackWhatActuallyHappened = uiState.debugFeedbackWhatActuallyHappened,
                        showFeedbackDialog = uiState.debugShowFeedbackDialog,
                        isSubmitting = uiState.debugIsSubmitting,
                        onWhatDidYouDoChange = viewModel::setDebugFeedbackWhatDidYouDo,
                        onWhatWasExpectedChange = viewModel::setDebugFeedbackWhatWasExpected,
                        onWhatActuallyHappenedChange = viewModel::setDebugFeedbackWhatActuallyHappened,
                        onDismissFeedback = viewModel::dismissDebugFeedbackDialog,
                        onSubmitFeedback = viewModel::submitDebugSession,
                        showPageHeader = false,
                    )
                }
            }
        }
    }

@Composable
private fun ExtensionsSettingsButton(icon: ImageVector, contentDesc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.13f),
                        AppColors.text.copy(alpha = 0.05f),
                    )
                )
            )
            .border(
                BorderStroke(
                    0.65.dp,
                    Brush.verticalGradient(
                        listOf(
                            AppColors.text.copy(alpha = 0.21f),
                            AppColors.text.copy(alpha = 0.06f),
                        )
                    )
                ),
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDesc, tint = AppColors.text.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
    }
}

// ── Content ─────────────────────────────────────────────────────────────────────
@Composable
private fun SettingsContent(
    selectedTab: SettingsTab,
    uiState: SettingsUiState,
    navItems: List<SettingsNavItem>,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel,
    onOpenHomeLayout: () -> Unit,
    onTabSelect: (SettingsTab) -> Unit = {},
    isLoggingOut: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    Box(modifier = modifier.fillMaxSize()) {
        when (selectedTab) {
            is SettingsTab.Profile -> ProfileTab(
                uiState = uiState,
                onUploadVideo = viewModel::uploadCustomPfp,
                onRetry = { viewModel.refresh() },
                onPickCustomPfp = viewModel::onCustomPfpPicked,
                onOpenAccount = viewModel::openProfileAccount,
                onCloseAccount = viewModel::closeProfileAccount,
                onUsernameChange = viewModel::setUsernameDraft,
                onSaveUsername = viewModel::saveUsername,
                onBioChange = viewModel::setBioDraft,
                onWebsiteChange = viewModel::setWebsiteDraft,
                onSaveProfileDetails = viewModel::saveProfileDetails,
                onCurrentPasswordChange = viewModel::setCurrentPassword,
                onNewPasswordChange = viewModel::setNewPassword,
                onConfirmPasswordChange = viewModel::setConfirmPassword,
                onChangePassword = viewModel::changePassword,
                onEquipFrame = viewModel::equipShopFrame,
                onChatProfilePrivacyChange = viewModel::setChatProfilePrivate,
                onBuyPremium = { viewModel.startPremiumCheckout(uriHandler::openUri) },
                onTabSelect = onTabSelect,
                onLogout = onLogout,
                isLoggingOut = isLoggingOut,
            )

            is SettingsTab.Shop -> ShopSettingsTab(
                uiState = uiState,
                onRefresh = viewModel::loadShop,
                onLoadMore = viewModel::loadMoreShop,
                onKindChange = viewModel::setShopKind,
                onPurchase = viewModel::purchaseShopItem,
                modifier = modifier.fillMaxSize(),
            )

            is SettingsTab.Berries -> BerriesSettingsTab(
                uiState = uiState,
                onCodeChange = viewModel::setRedeemCodeDraft,
                onRedeem = viewModel::redeemShopCode,
                onClaimDaily = viewModel::claimDailyReward,
                onBuyPremium = { viewModel.startBerryPurchase(uriHandler::openUri) },
            )

            is SettingsTab.Level -> LevelSettingsTab(
                uiState = uiState,
                onClearClaimResult = viewModel::clearLevelClaimResult,
                onRefresh = { viewModel.onTabSelected(SettingsTab.Level) },
                onSaveNameColor = viewModel::saveNameColor,
                onOpenNameColorPicker = { viewModel.setNameColorPickerOpen(true) },
            )

            is SettingsTab.Preferences -> PreferencesTab(
                uiState = uiState,
                onAutoPlayChange = viewModel::setAutoPlay,
                onAutoNextChange = viewModel::setAutoNext,
                onSkipIntroChange = viewModel::setSkipIntro,
                onSkipOutroChange = viewModel::setSkipOutro,
                onIncludeHentaiChange = viewModel::setIncludeHentai,
                onDefaultLangChange = viewModel::setDefaultLang,
                onRememberAudioLangChange = viewModel::setRememberAudioLang,
                onSyncPercentageChange = viewModel::setSyncPercentage,
                onSubtitleSizeChange = viewModel::setSubtitleSize,
                onDownloadPathChange = viewModel::setDownloadPath,
                onAppLocaleChange = viewModel::setAppLocale,
                onPlayerEnhancementsChange = viewModel::setPlayerEnhancements,
                onResetPlayerEnhancements = viewModel::resetPlayerEnhancements,
                onPlayerUtilitiesChange = viewModel::setPlayerUtilities,
                onSave = viewModel::saveSettings,
                onShareNowPlayingChange = viewModel::setShareNowPlaying,
                onRotateNowPlayingKey = viewModel::rotateNowPlayingKey,
            )

            is SettingsTab.Appearance -> AppearanceTab(
                uiState = uiState,
                onFloatingBottomNavChange = viewModel::setFloatingBottomNav,
                onLiquidGlassBottomNavChange = viewModel::setLiquidGlassBottomNav,
                onQuickActionMenuChange = viewModel::setQuickActionMenu,
                onPreferRomajiAnimeTitlesChange = viewModel::setPreferRomajiAnimeTitles,
                onShowFullAnimeTitlesChange = viewModel::setShowFullAnimeTitles,
                onLegacyScheduleUiChange = viewModel::setLegacyScheduleUi,
                onThemeSelected = viewModel::setThemeId,
                onOpenHomeLayout = onOpenHomeLayout,
                onCompactCardsChange = viewModel::setCompactCards,
                onShowScoreBadgesChange = viewModel::setShowScoreBadges,
                onSeasonalEffectsChange = viewModel::setSeasonalEffects,
                onHomeDesignChange = viewModel::setHomeDesign,
            )

            is SettingsTab.Sync -> SyncTab(
                uiState = uiState,
                onConnectMal = { viewModel.connectMal { url -> openUrl(url) } },
                onDisconnectMal = viewModel::disconnectMal,
                onConnectAnilist = { viewModel.connectAnilist { url -> openUrl(url) } },
                onDisconnectAnilist = viewModel::disconnectAnilist,
                onImportFromMAL = viewModel::importLibraryFromMal,
                onImportFromAniList = viewModel::importLibraryFromAniList,
                onSyncToMAL = viewModel::syncAllToMAL,
                onSyncToAniList = viewModel::syncAllToAniList,
                onAutoSyncChange = viewModel::setTrackerAutoSync,
            )

            is SettingsTab.Backup -> BackupTab(
                uiState = uiState,
                onCreateBackup = viewModel::createBackup,
                onRestoreBackup = viewModel::restoreBackup,
                onBackupError = viewModel::reportBackupError,
            )

            is SettingsTab.Connect -> ConnectTab(
                uiState = uiState,
                onConnectReanime = viewModel::connectReanime,
                onDisconnectReanime = viewModel::disconnectReanime,
                onConnectDiscord = { viewModel.connectDiscordAccount { url -> openUrl(url) } },
                onDisconnectDiscord = viewModel::disconnectDiscordAccount,
                onRefreshProfile = viewModel::loadUserProfile,
                onSyncLibrary = viewModel::syncLibraryWithReanime,
                onImportReanime = viewModel::importLibraryFromReanime,
                onExportReanime = viewModel::exportLibraryToReanime,
                onConnectLunar = { viewModel.connectLunar { url -> openUrl(url) } },
                onDisconnectLunar = viewModel::disconnectLunar,
                onImportLunar = viewModel::importLibraryFromLunar,
                onExportLunar = viewModel::exportLibraryToLunar,
            )

            is SettingsTab.Discord -> {
                DiscordRichPresenceTab(
                    uiState = uiState,
                    onConnect = { viewModel.setDiscordRichPresence(true) },
                    onDisconnect = { viewModel.setDiscordRichPresence(false) },
                    onStartLogin = viewModel::startDiscordLogin,
                    onRefreshConnection = viewModel::refreshDiscordConnection,
                    onConnectDiscordChannel = { viewModel.connectDiscordAccount { url -> openUrl(url) } },
                    onDisconnectDiscordChannel = viewModel::disconnectDiscordAccount,
                )
                if (uiState.showDiscordLoginDialog) {
                    DiscordLoginDialog(
                        onDismiss = viewModel::dismissDiscordLogin,
                        onToken = {
                            viewModel.dismissDiscordLogin()
                            viewModel.saveDiscordToken(it)
                        },
                    )
                }
            }

            is SettingsTab.Community -> SettingsComingSoon(Modifier.fillMaxSize())

            is SettingsTab.Storage -> StorageTab(
                uiState = uiState,
                onRefresh = viewModel::loadStorageInfo,
                onClearFontCache = { viewModel.setShowClearCacheConfirm(true) },
                onDeleteAnime = { id, title ->
                    viewModel.setDeleteAnime(id, title)
                },
                formatBytes = viewModel::formatBytes,
                formatBytesCompact = viewModel::formatBytesCompact
            )

            is SettingsTab.Servers -> ServersTab(
                uiState = uiState,
                onReorder = viewModel::updateServerPriority,
                onSave = viewModel::saveServerPriority,
                onReset = viewModel::resetServerPriority,
                onServerVisibilityChange = viewModel::setServerVisible,
                onRename = viewModel::setServerLabel,
                onDefaultServerMode = viewModel::setDefaultServerMode,
            )

            is SettingsTab.Status -> StatusTab(onOpenStatus = { uriHandler.openUri(ANISURGE_STATUS_URL) })

            is SettingsTab.Extensions -> ExtensionsSettings(
                modifier = Modifier.fillMaxSize(),
                showPageHeader = true,
            )

            is SettingsTab.Notifications -> NotificationsTab(
                enabled = uiState.notificationsEnabled,
                newEpisodes = uiState.notificationsNewEpisode,
                reminderMinutes = uiState.notificationReminderMinutes,
                hasChanges = uiState.hasNotificationPrefsChanges,
                onEnabledChange = viewModel::setNotificationsEnabled,
                onNewEpisodesChange = viewModel::setNotificationsNewEpisode,
                onReminderMinutesChange = viewModel::setNotificationReminderMinutes,
                onSave = viewModel::saveNotificationPreferences
            )

            is SettingsTab.Sessions -> SessionsTab(
                sessions = uiState.authSessions,
                isLoading = uiState.isLoadingAuthSessions,
                revokingId = uiState.revokingSessionId,
                isRevokingOthers = uiState.isRevokingOtherSessions,
                onRefresh = viewModel::loadAuthSessions,
                onRevoke = viewModel::revokeAuthSession,
                onRevokeOthers = viewModel::revokeOtherAuthSessions,
            )

            is SettingsTab.Security -> SecurityTab(
                appLockAvailable = uiState.appLockAvailable,
                appLockEnabled = uiState.appLockEnabled,
                onAppLockChange = viewModel::setAppLockEnabled,
                totpEnabled = uiState.totpEnabled,
                isLoadingTotp = uiState.isLoadingTotp,
                isBusy = uiState.isTotpBusy,
                setupSecret = uiState.totpSetupSecret,
                setupOtpauthUrl = uiState.totpSetupOtpauthUrl,
                backupCodes = uiState.totpBackupCodes,
                passwordField = uiState.totpPasswordField,
                codeField = uiState.totpCodeField,
                onPasswordChange = viewModel::onTotpPasswordChange,
                onCodeChange = viewModel::onTotpCodeChange,
                onStartSetup = viewModel::startTotpSetup,
                onConfirmSetup = viewModel::confirmTotpSetup,
                onCancelSetup = viewModel::cancelTotpSetup,
                onDisable = viewModel::disableTotp,
                onRegenerateBackupCodes = viewModel::regenerateTotpBackupCodes,
                onDismissBackupCodes = viewModel::dismissTotpBackupCodes,
                errorMessage = uiState.totpErrorMessage,
            )

            is SettingsTab.Developer -> DeveloperTab(
                debugCaptureEnabled = uiState.debugCaptureEnabled,
                debugLogCount = uiState.debugLogCount,
                debugEventCount = uiState.debugEventCount,
                onCaptureToggle = viewModel::setDebugCaptureEnabled,
                feedbackWhatDidYouDo = uiState.debugFeedbackWhatDidYouDo,
                feedbackWhatWasExpected = uiState.debugFeedbackWhatWasExpected,
                feedbackWhatActuallyHappened = uiState.debugFeedbackWhatActuallyHappened,
                showFeedbackDialog = uiState.debugShowFeedbackDialog,
                isSubmitting = uiState.debugIsSubmitting,
                onWhatDidYouDoChange = viewModel::setDebugFeedbackWhatDidYouDo,
                onWhatWasExpectedChange = viewModel::setDebugFeedbackWhatWasExpected,
                onWhatActuallyHappenedChange = viewModel::setDebugFeedbackWhatActuallyHappened,
                onDismissFeedback = viewModel::dismissDebugFeedbackDialog,
                onSubmitFeedback = viewModel::submitDebugSession,
            )
        }
    }
}

// ── Preferences Tab ─────────────────────────────────────────────────────────────
@Composable
private fun StatusTab(
    onOpenStatus: () -> Unit,
    showPageHeader: Boolean = true,
) {
    var isLoading by remember { mutableStateOf(true) }
    var statusTitle by remember { mutableStateOf("Checking status...") }
    var lastUpdated by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }

    fun stripHtml(value: String): String = value
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace(Regex("\\s+"), " ")
        .trim()

    LaunchedEffect(Unit) {
        isLoading = true
        statusError = null
        try {
            val html = com.r3ap3redit.anisurgex.AppComponent.httpClient
                .get("${ANISURGE_STATUS_URL}overview")
                .body<String>()
            statusTitle = Regex("<h1[^>]*>(.*?)</h1>", RegexOption.DOT_MATCHES_ALL)
                .find(html)
                ?.groupValues
                ?.getOrNull(1)
                ?.let(::stripHtml)
                ?.takeIf { it.isNotBlank() }
                ?: "Status unavailable"
            lastUpdated = Regex("Last updated on ([^<]+)")
                .find(html)
                ?.groupValues
                ?.getOrNull(1)
                ?.let(::stripHtml)
        } catch (e: Exception) {
            statusTitle = "Status unavailable"
            statusError = e.message ?: "Could not load status"
        } finally {
            isLoading = false
        }
    }

    val isHealthy = statusTitle.contains("operational", ignoreCase = true) ||
            statusTitle.contains("online", ignoreCase = true) ||
            statusTitle.contains("all systems", ignoreCase = true) ||
            (statusTitle.contains("up", ignoreCase = true) &&
                !statusTitle.contains("unavailable", ignoreCase = true))
    val statusColor = when {
        isLoading -> AppColors.accent
        isHealthy -> Color(0xFF4ADE80)
        statusError != null -> Color(0xFFF87171)
        else -> Color(0xFFFBBF24)
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val heroShape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(
                    Brush.verticalGradient(
                        listOf(statusColor.copy(alpha = 0.22f), statusColor.copy(alpha = 0.05f), Color.Transparent),
                        endY = 420f,
                    )
                )
                .border(BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)), heroShape)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(listOf(statusColor.copy(alpha = 0.35f), Color.Transparent)),
                            CircleShape,
                        )
                )
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp, color = statusColor)
                } else {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(statusColor))
                }
            }
            Text(
                statusTitle,
                color = TEXT,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            lastUpdated?.let { stamp ->
                val clean = stamp.removePrefix("Last updated on ").removePrefix("Last updated ").trim()
                Text("Updated $clean", color = MUTED, fontSize = 12.sp)
            }
            statusError?.let {
                Text(it, color = Color(0xFFF87171), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(DockFrostCardBrush)
                .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenStatus)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = AppColors.accent, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text("Open status page", color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Live status from Better Stack", color = MUTED, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = MUTED, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 90f })
        }
    }
}

@Composable
private fun AppearanceTab(
    uiState: SettingsUiState,
    onFloatingBottomNavChange: (Boolean) -> Unit,
    onLiquidGlassBottomNavChange: (Boolean) -> Unit,
    onQuickActionMenuChange: (Boolean) -> Unit,
    onPreferRomajiAnimeTitlesChange: (Boolean) -> Unit,
    onShowFullAnimeTitlesChange: (Boolean) -> Unit,
    onLegacyScheduleUiChange: (Boolean) -> Unit,
    onThemeSelected: (AppThemeId) -> Unit,
    onOpenHomeLayout: () -> Unit,
    onCompactCardsChange: (Boolean) -> Unit,
    onShowScoreBadgesChange: (Boolean) -> Unit,
    onSeasonalEffectsChange: (Boolean) -> Unit,
    onHomeDesignChange: (String) -> Unit,
    showPageHeader: Boolean = false,
) {
    val strings = LocalAppStrings.current
    val design = uiState.homeDesign.ifBlank { "classic" }
    val homeDesigns = listOf(
        "classic" to "Classic",
        "expanded" to "Expanded",
        "minimalistic" to "Minimalistic",
        "neo" to "Neo",
    )
    val designCaption = when (design) {
        "expanded" -> "Large hero carousel with full details"
        "minimalistic" -> "Clean pager hero + sleek cards"
        "neo" -> "Premium banner, stats, and rich carousels"
        else -> "Standard hero carousel and traditional rows"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SettingCard(
            title = "Theme",
            description = "Dantotsu / ReDantotsu also apply matching layout style",
            modifier = Modifier.fillMaxWidth(),
        ) {
            ThemeDropdown(current = uiState.themeId, onSelect = onThemeSelected)
        }

        SettingCard(
            title = strings.animeTitlesDisplay,
            description = strings.animeTitlesDisplayDescription,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsToggleRow(
                    title = strings.animeTitlesPreferJapanese,
                    checked = uiState.preferRomajiAnimeTitles,
                    onCheckedChange = onPreferRomajiAnimeTitlesChange,
                    caption = "Romaji / Japanese-style titles when available",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.animeTitlesShowFull,
                    checked = uiState.showFullAnimeTitles,
                    onCheckedChange = onShowFullAnimeTitlesChange,
                    caption = strings.animeTitlesShowFullDescription,
                )
            }
        }

        SettingCard(
            title = "Home screen",
            description = "Layout, quick actions, and schedule",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                var homeDesignExpanded by remember { mutableStateOf(false) }
                @OptIn(ExperimentalMaterial3Api::class)
                ExposedDropdownMenuBox(
                    expanded = homeDesignExpanded,
                    onExpandedChange = { homeDesignExpanded = it },
                ) {
                    OutlinedTextField(
                        value = homeDesigns.firstOrNull { it.first == design }?.second ?: "Classic",
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = homeDesignExpanded) },
                        modifier = Modifier.menuAnchor(androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.accent,
                            unfocusedBorderColor = AppColors.text.copy(alpha = 0.12f),
                            focusedTextColor = TEXT,
                            unfocusedTextColor = TEXT,
                            focusedContainerColor = AppColors.text.copy(alpha = 0.05f),
                            unfocusedContainerColor = AppColors.text.copy(alpha = 0.03f),
                        ),
                    )
                    ExposedDropdownMenu(
                        expanded = homeDesignExpanded,
                        onDismissRequest = { homeDesignExpanded = false },
                    ) {
                        homeDesigns.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    onHomeDesignChange(value)
                                    homeDesignExpanded = false
                                },
                                leadingIcon = if (design == value) {
                                    { Icon(Icons.Rounded.Check, null, tint = AppColors.accent) }
                                } else null,
                            )
                        }
                    }
                }
                Text(designCaption, color = MUTED, fontSize = 12.sp, lineHeight = 16.sp)

                SettingsRowDivider()

                SettingsToggleRow(
                    title = "Quick action menu",
                    checked = uiState.quickActionMenu,
                    onCheckedChange = onQuickActionMenuChange,
                    caption = if (uiState.quickActionMenu) {
                        "Compact menu for Surge2Gether, downloads, and notifications"
                    } else {
                        "Separate toolbar buttons for downloads and Surge2Gether"
                    },
                )

                SettingsRowDivider()

                // Clean Apple-style action row for Home Layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.text.copy(alpha = 0.06f))
                        .border(0.75.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable { onOpenHomeLayout() }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        strings.homeLayout,
                        color = AppColors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AppColors.text.copy(alpha = 0.40f),
                        modifier = Modifier.size(16.dp),
                    )
                }

                SettingsRowDivider()

                SettingsToggleRow(
                    title = "Old schedule layout",
                    checked = uiState.legacyScheduleUi,
                    onCheckedChange = onLegacyScheduleUiChange,
                    caption = if (uiState.legacyScheduleUi) {
                        "Classic compact calendar list"
                    } else {
                        "New release-guide calendar layout"
                    },
                )
            }
        }

        SettingCard(
            title = "Cards & badges",
            description = "Media cards in lists and rows",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsToggleRow(
                    title = "Compact media cards",
                    checked = uiState.compactCards,
                    onCheckedChange = onCompactCardsChange,
                    caption = "Smaller rounded cards with corner score",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = "Score badges",
                    checked = uiState.showScoreBadges,
                    onCheckedChange = onShowScoreBadgesChange,
                    caption = "Show score on anime cards",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = "Seasonal effects",
                    checked = uiState.seasonalEffects,
                    onCheckedChange = onSeasonalEffectsChange,
                    caption = "Snow and holiday decorations in December",
                )
            }
        }

        SettingCard(
            title = strings.mobileNavigation,
            description = strings.mobileNavigationDescription,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsToggleRow(
                    title = strings.floatingBottomNavigation,
                    checked = uiState.floatingBottomNav,
                    onCheckedChange = onFloatingBottomNavChange,
                    caption = when {
                        !uiState.floatingBottomNav -> strings.currentStyleNormalBar
                        uiState.liquidGlassBottomNav -> strings.currentStyleLiquidGlass
                        else -> strings.currentStyleFloatingPill
                    },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.liquidGlassFloatingStyle,
                    checked = uiState.floatingBottomNav && uiState.liquidGlassBottomNav,
                    onCheckedChange = onLiquidGlassBottomNavChange,
                    enabled = uiState.floatingBottomNav,
                    caption = "Frosted floating pill style on mobile",
                )
            }
        }
    }
}

@Composable
private fun ThemePresetChip(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) AppColors.accent else BG_HOVER)
            .border(
                width = 1.dp,
                color = if (selected) AppColors.accent else BORDER,
                shape = RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(themePreviewColor(theme))
                .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
        )
        Text(
            theme.label,
            color = if (selected) AppColors.onAccent else TEXT,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun themePreviewColor(theme: AppThemeId): Color = when (theme) {
    AppThemeId.Light -> Color(0xFFF5F6F8)
    AppThemeId.Default -> AppColors.text
    AppThemeId.Amoled -> AppColors.surfaceVariant
    AppThemeId.Purple -> Color(0xFFBF80FF)
    AppThemeId.Red -> Color(0xFFE50914)
    AppThemeId.Ocean -> Color(0xFF38BDF8)
    AppThemeId.Midnight -> Color(0xFF818CF8)
    AppThemeId.HighContrast -> Color(0xFFFFFF00)
    AppThemeId.Dantotsu -> Color(0xFF91A6FF)
    AppThemeId.ReDantotsu -> Color(0xFF0091FF)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeDropdown(
    current: AppThemeId,
    onSelect: (AppThemeId) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = current.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("App theme") },
            leadingIcon = {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(themePreviewColor(current))
                        .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor(androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.accent,
                unfocusedBorderColor = AppColors.text.copy(alpha = 0.12f),
                focusedLabelColor = AppColors.accent,
                unfocusedLabelColor = MUTED,
                focusedContainerColor = AppColors.text.copy(alpha = 0.05f),
                unfocusedContainerColor = AppColors.text.copy(alpha = 0.03f),
                focusedTextColor = AppColors.text,
                unfocusedTextColor = AppColors.text,
            )
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            AppThemeId.entries.forEach { theme ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(themePreviewColor(theme))
                                    .border(1.dp, Color.Black.copy(alpha = 0.15f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    theme.label,
                                    color = TEXT,
                                    fontSize = 14.sp,
                                    fontWeight = if (theme == current) FontWeight.SemiBold else FontWeight.Medium
                                )
                                Text(
                                    theme.description,
                                    color = MUTED,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (theme == current) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AppColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(theme)
                        expanded = false
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}


@Composable
private fun NowPlayingSettingsCard(
    uiState: SettingsUiState,
    onShareNowPlayingChange: (Boolean) -> Unit,
    onRotateNowPlayingKey: () -> Unit,
) {

    var copied by remember { mutableStateOf<String?>(null) }
    val username = uiState.userProfile?.username?.takeIf { it.isNotBlank() }
    val publicUrl = username?.let {
        "${com.r3ap3redit.anisurgex.data.services.AnisurgeApi.resolvedBaseUrl}/v1/users/$it/now-playing"
    }
    val privateUrl = uiState.nowPlayingKey?.let { key -> publicUrl?.let { "$it?key=$key" } }

    fun copy(label: String, value: String) {
        com.r3ap3redit.anisurgex.platform.copyToClipboard(value)
        copied = label
    }

    SettingCard(
        title = "Now playing",
        description = "Off by default. Turn it on to show what you are watching on a public link.",
        modifier = Modifier.fillMaxWidth(),
    ) {
        SettingsToggleRow(
            title = if (uiState.shareNowPlaying) "Sharing on" else "Sharing off",
            checked = uiState.shareNowPlaying,
            onCheckedChange = onShareNowPlayingChange,
            enabled = uiState.isSignedIn && !uiState.nowPlayingBusy && !uiState.isOffline,
            caption = "Updates about every 12 seconds while a video is open. Leaving the player clears it.",
        )
        publicUrl?.let { url ->
            CopyLine("Public link", url, copied == "public") { copy("public", url) }
        }
        uiState.nowPlayingKey?.let { key ->
            CopyLine("Private key", key, copied == "key") { copy("key", key) }
            Text(
                "The key is optional. A site can add ?key= to read your status while Sharing is off. It cannot change your account.",
                color = MUTED,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        privateUrl?.let { url ->
            CopyLine("Private link", url, copied == "private") { copy("private", url) }
        }
        if (uiState.isSignedIn) {
            TextButton(onClick = onRotateNowPlayingKey, enabled = !uiState.nowPlayingBusy) {
                Text("New key")
            }
        }
    }
}

@Composable
private fun CopyLine(
    label: String,
    value: String,
    justCopied: Boolean,
    onCopy: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onCopy)
            .padding(vertical = 6.dp),
    ) {
        Text(
            if (justCopied) "$label copied" else "$label · tap to copy",
            color = if (justCopied) AppColors.accent else MUTED,
            fontSize = 11.sp,
        )
        Text(value, color = TEXT, fontSize = 12.sp)
    }
}

@Composable
private fun SyncTab(
    uiState: SettingsUiState,
    onConnectMal: () -> Unit,
    onDisconnectMal: () -> Unit,
    onConnectAnilist: () -> Unit,
    onDisconnectAnilist: () -> Unit,
    onImportFromMAL: () -> Unit,
    onImportFromAniList: () -> Unit,
    onSyncToMAL: () -> Unit,
    onSyncToAniList: () -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    showPageHeader: Boolean = true,
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        TrackingSection(
            uiState = uiState,
            onConnectMal = onConnectMal,
            onDisconnectMal = onDisconnectMal,
            onConnectAnilist = onConnectAnilist,
            onDisconnectAnilist = onDisconnectAnilist,
        )

        val autoSyncAvailable = uiState.malConnected || uiState.anilistConnected
        SettingCard(
            title = "Automatic tracking sync",
            description = if (autoSyncAvailable) {
                "Mirror list changes and completed episodes to connected trackers"
            } else {
                "Connect MAL or AniList to enable automatic tracker sync"
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().alpha(if (autoSyncAvailable) 1f else 0.45f)) {
                if (uiState.trackerAutoSyncBusy) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = AppColors.accent)
                        Text("Syncing…", color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    SettingsToggleRow(
                        title = if (uiState.trackerAutoSync) "Auto sync on" else "Auto sync off",
                        checked = uiState.trackerAutoSync,
                        onCheckedChange = onAutoSyncChange,
                        enabled = autoSyncAvailable && !uiState.isOffline,
                        caption = buildString {
                            append(if (uiState.malConnected) "MAL connected" else "MAL not connected")
                            append("  ·  ")
                            append(if (uiState.anilistConnected) "AniList connected" else "AniList not connected")
                        },
                    )
                }
                if (uiState.trackerPendingCount > 0) {
                    Text(
                        "${uiState.trackerPendingCount} pending change${if (uiState.trackerPendingCount == 1) "" else "s"} will retry automatically.",
                        color = Color(0xFFFFC857),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                uiState.trackerLastSuccessAt?.let { timestamp ->
                    Text(
                        "Last successful sync: ${
                            kotlin.time.Instant.fromEpochMilliseconds(timestamp)
                        }",
                        color = MUTED,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (uiState.trackerAutoSyncBusy) {
                    val total = uiState.watchHistoryTotal
                    val progress = if (total > 0) {
                        (uiState.watchHistoryCurrent.toFloat() / total).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        color = AppColors.accent,
                        trackColor = BORDER,
                    )
                    Text(
                        uiState.watchHistoryDetail ?: "Merging connected libraries...",
                        color = MUTED,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                uiState.trackerMalError?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
                uiState.trackerAnilistError?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        val trackingBusy =
            uiState.isSyncingMal ||
                    uiState.isSyncingAnilist ||
                    uiState.isImportingMal ||
                    uiState.isImportingAnilist ||
                    uiState.isOffline
        SettingCard(
            title = "Import & export",
            description = "Pull lists in or push progress out",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TrackerSyncButton(
                        label = "Import MAL",
                        loading = uiState.isImportingMal,
                        enabled = uiState.malConnected && !trackingBusy,
                        onClick = onImportFromMAL,
                        modifier = Modifier.weight(1f),
                    )
                    TrackerSyncButton(
                        label = "Import AniList",
                        loading = uiState.isImportingAnilist,
                        enabled = uiState.anilistConnected && !trackingBusy,
                        onClick = onImportFromAniList,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TrackerSyncButton(
                        label = "Sync to MAL",
                        loading = uiState.isSyncingMal,
                        enabled = uiState.malConnected && !trackingBusy,
                        onClick = onSyncToMAL,
                        modifier = Modifier.weight(1f),
                    )
                    TrackerSyncButton(
                        label = "Sync to AniList",
                        loading = uiState.isSyncingAnilist,
                        enabled = uiState.anilistConnected && !trackingBusy,
                        onClick = onSyncToAniList,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (uiState.isImportingMal || uiState.isImportingAnilist) {
                    val total = uiState.trackingImportTotal
                    val progress = if (total > 0) {
                        (uiState.trackingImportCurrent.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF6C4AB6),
                        trackColor = BORDER.copy(alpha = 0.3f),
                    )
                    Text(
                        text = if (total > 0) {
                            "Importing ${uiState.trackingImportCurrent} / $total"
                        } else {
                            "Preparing import..."
                        },
                        color = MUTED,
                        fontSize = 12.sp,
                    )
                    uiState.trackingImportDetail?.takeIf { it.isNotBlank() }?.let { detail ->
                        Text(
                            text = detail,
                            color = TEXT,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun BackupTab(
    uiState: SettingsUiState,
    onCreateBackup: ((String, String) -> Unit) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onBackupError: (String) -> Unit,
    showPageHeader: Boolean = true,
) {
    val backupFiles = com.r3ap3redit.anisurgex.platform.rememberBackupFileActions(
        onImport = onRestoreBackup,
        onError = onBackupError,
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!backupFiles.supported) {
            Text("Backup files are not supported on this platform yet.", color = MUTED)
            return@Column
        }
        Text(
            "Sessions and integration tokens are never included.",
            color = MUTED,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            @Composable
            fun ActionTile(title: String, sub: String, icon: ImageVector, primary: Boolean, onClick: () -> Unit, modifier: Modifier) {
                Column(
                    modifier = modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(DockFrostCardBrush)
                        .border(1.dp, if (primary) AppColors.accent.copy(alpha = 0.55f) else AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                        .clickable(enabled = !uiState.isBackupBusy, onClick = onClick)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.accent.copy(alpha = if (primary) 0.22f else 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = AppColors.accent, modifier = Modifier.size(20.dp)) }
                    Text(title, color = TEXT, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(sub, color = MUTED, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            ActionTile(
                "Create backup", "Export settings and library to a file", Icons.Rounded.Storage, true,
                onClick = { onCreateBackup { fileName, content -> backupFiles.export(fileName, content) } },
                modifier = Modifier.weight(1f),
            )
            ActionTile(
                "Restore", "Import a backup file from this or another device", Icons.Rounded.Sync, false,
                onClick = backupFiles.import,
                modifier = Modifier.weight(1f),
            )
        }
        if (uiState.isBackupBusy) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                color = AppColors.accent,
                trackColor = BORDER,
            )
        }
    }
}

@Composable
private fun TrackerSyncButton(
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, if (enabled) AppColors.accent.copy(alpha = 0.45f) else BORDER),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (enabled) TEXT else MUTED,
            disabledContentColor = MUTED.copy(alpha = 0.55f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = AppColors.accent,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun CommunityTab(
    uiState: SettingsUiState,
    onRefresh: () -> Unit,
    onSortChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onLeaderboardPeriodChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onVote: (String, Int) -> Unit,
    onDraftTitleChange: (String) -> Unit,
    onDraftContentChange: (String) -> Unit,
    onDraftCategoryChange: (String) -> Unit,
    onDraftFlairChange: (String) -> Unit,
    onDraftSpoilerChange: (Boolean) -> Unit,
    onCreatePost: () -> Unit,
    onOpenPost: (String) -> Unit,
    onDismissPostDetail: () -> Unit,
    onCommentDraftChange: (String) -> Unit,
    onCommentSpoilerChange: (Boolean) -> Unit,
    onSubmitComment: () -> Unit,
    onImageClick: (String) -> Unit,
    onDismissFullscreenImage: () -> Unit,
) {
    val sortOptions = listOf("hot", "new", "top", "old")
    val periodOptions = listOf("all", "weekly", "monthly")

    uiState.communityFullscreenImageUrl?.let { url ->
        CommunityFullscreenMediaDialog(imageUrl = url, onDismiss = onDismissFullscreenImage)
    }

    uiState.communityDetailPostId?.let { pid ->
        CommunityPostDetailDialog(
            uiState = uiState,
            postId = pid,
            onDismiss = onDismissPostDetail,
            onVote = onVote,
            onCommentDraftChange = onCommentDraftChange,
            onCommentSpoilerChange = onCommentSpoilerChange,
            onSubmitComment = onSubmitComment,
            onImageClick = onImageClick,
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingCard(
                title = "Online",
                description = "Users online now",
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    "${uiState.communityStats?.onlineCount ?: 0}",
                    color = TEXT,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            SettingCard(
                title = "Members",
                description = "Community members",
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    "${uiState.communityStats?.members ?: 0}",
                    color = TEXT,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            SettingCard(
                title = "Unread",
                description = "Unread community posts",
                modifier = Modifier.weight(1f),
            ) {
                Text("${uiState.communityUnreadCount}", color = TEXT, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingCard(
            title = "Filters",
            description = "Sort and category",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sortOptions.forEach { option ->
                        val selected = uiState.communitySort == option
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) AppColors.text else BG_CARD)
                                .border(1.dp, if (selected) AppColors.text else BORDER, RoundedCornerShape(999.dp))
                                .clickable { onSortChange(option) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                option.uppercase(),
                                color = if (selected) Color.Black else AppColors.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh", maxLines = 1, softWrap = false)
                    }
                }

                val categories = listOf("all") + uiState.communityCategories.map { it.slug }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { slug ->
                        val selected = uiState.communityCategory == slug
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) BG_HOVER else BG_CARD)
                                .border(
                                    1.dp,
                                    if (selected) TEXT.copy(alpha = 0.38f) else BORDER,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { onCategoryChange(slug) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(slug, color = TEXT, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingCard(
            title = "Create Post",
            description = "Requires logged-in account",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.communityDraftTitle,
                    onValueChange = onDraftTitleChange,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = uiState.communityDraftContent,
                    onValueChange = onDraftContentChange,
                    label = { Text("Content") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    maxLines = 6,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.communityDraftCategory,
                        onValueChange = onDraftCategoryChange,
                        label = { Text("Category slug") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = uiState.communityDraftFlair,
                        onValueChange = onDraftFlairChange,
                        label = { Text("Flair") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SkeuoSwitch(
                        checked = uiState.communityDraftSpoiler,
                        onCheckedChange = onDraftSpoilerChange,
                    )
                    Text("Mark as spoiler", color = TEXT, fontSize = 13.sp)
                }
                Button(
                    onClick = onCreatePost,
                    enabled = !uiState.isCreatingCommunityPost,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (uiState.isCreatingCommunityPost) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.onAccent
                        )
                    } else {
                        Text("Create Community Post")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingCard(
            title = "Leaderboard",
            description = "Top aura contributors",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    periodOptions.forEach { option ->
                        val selected = uiState.communityLeaderboardPeriod == option
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) AppColors.text else BG_CARD)
                                .border(1.dp, if (selected) AppColors.text else BORDER, RoundedCornerShape(999.dp))
                                .clickable { onLeaderboardPeriodChange(option) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                option.uppercase(),
                                color = if (selected) Color.Black else AppColors.text,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
                if (uiState.communityLeaderboard.isEmpty()) {
                    Text("No leaderboard data.", color = MUTED, fontSize = 13.sp)
                } else {
                    uiState.communityLeaderboard.take(10).forEach { user ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "#${user.rank} ${user.displayName ?: user.name}",
                                color = TEXT,
                                fontSize = 13.sp
                            )
                            Text("${user.aura} aura", color = MUTED, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingCard(
                title = "Posts",
                description = "Community feed",
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (uiState.isLoadingCommunity) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
                        }
                    } else if (uiState.communityPosts.isEmpty()) {
                        Text("No posts found.", color = MUTED, fontSize = 13.sp)
                    } else {
                        uiState.communityPosts.forEach { post ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BG_HOVER)
                                    .border(1.dp, BORDER, RoundedCornerShape(10.dp))
                                    .clickable { onOpenPost(post.id) }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(post.title, color = TEXT, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                CommunityPostContent(
                                    rawContent = post.content,
                                    onMediaClick = onImageClick,
                                )
                                Text(
                                    "${post.category} • ${post.comments} comments • ${post.views} views • ${post.time ?: ""}",
                                    color = MUTED,
                                    fontSize = 11.sp,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val voting = uiState.isVotingCommunityPostIds.contains(post.id)
                                    OutlinedButton(
                                        onClick = { onVote(post.id, 1) },
                                        enabled = !voting,
                                    ) { Text("▲ ${post.votes}") }
                                    OutlinedButton(
                                        onClick = { onVote(post.id, -1) },
                                        enabled = !voting,
                                    ) { Text("▼") }
                                    OutlinedButton(
                                        onClick = { onVote(post.id, 0) },
                                        enabled = !voting,
                                    ) { Text("Clear vote") }
                                }
                            }
                        }
                    }
                    if (uiState.communityHasMore) {
                        Button(
                            onClick = onLoadMore,
                            enabled = !uiState.isLoadingCommunityMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.isLoadingCommunityMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AppColors.onAccent
                                )
                            } else {
                                Text("Load More")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityFullscreenMediaDialog(
    imageUrl: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.background),
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Fullscreen media",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AppColors.text)
            }
        }
    }
}

@Composable
private fun CommunityPostDetailDialog(
    uiState: SettingsUiState,
    postId: String,
    onDismiss: () -> Unit,
    onVote: (String, Int) -> Unit,
    onCommentDraftChange: (String) -> Unit,
    onCommentSpoilerChange: (Boolean) -> Unit,
    onSubmitComment: () -> Unit,
    onImageClick: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val post = uiState.communityDetailPost
        val voting = uiState.isVotingCommunityPostIds.contains(postId)
        val loggedIn = uiState.userProfile != null

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = AppColors.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TEXT,
                        )
                    }
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            "Post",
                            color = TEXT,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                HorizontalDivider(color = BORDER)

                if (post == null) {
                    Box(
                        Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isLoadingCommunityDetail) {
                            CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
                        } else {
                            Text("Post could not be loaded.", color = MUTED, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(post.title, color = TEXT, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${post.category}${post.flair?.let { " • $it" } ?: ""} • ${post.comments} comments • ${post.views} views • ${post.time ?: ""}",
                                    color = MUTED,
                                    fontSize = 11.sp,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onVote(postId, 1) }, enabled = !voting) {
                                        Text("▲ ${post.votes}")
                                    }
                                    OutlinedButton(
                                        onClick = { onVote(postId, -1) },
                                        enabled = !voting
                                    ) { Text("▼") }
                                    OutlinedButton(
                                        onClick = { onVote(postId, 0) },
                                        enabled = !voting
                                    ) { Text("Clear vote") }
                                }
                                CommunityPostContent(
                                    rawContent = post.content,
                                    maxBodyLines = 10_000,
                                    previewImageCap = 10_000,
                                    onMediaClick = onImageClick,
                                )
                            }
                        }

                        item {
                            Text(
                                "Comments (${uiState.communityDetailComments.size})",
                                color = TEXT,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        items(uiState.communityDetailComments, key = { it.id }) { c ->
                            CommunityCommentCard(comment = c, onMediaClick = onImageClick)
                        }
                    }
                }

                if (!loggedIn) {
                    Text(
                        "Log in to reply to this post.",
                        color = MUTED,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                } else if (post != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(BG_HOVER)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = uiState.communityDetailCommentDraft,
                            onValueChange = onCommentDraftChange,
                            label = { Text("Write a comment") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 140.dp),
                            maxLines = 5,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SkeuoSwitch(
                                checked = uiState.communityDetailCommentSpoiler,
                                onCheckedChange = onCommentSpoilerChange,
                            )
                            Text("Spoiler", color = TEXT, fontSize = 13.sp)
                        }
                        Button(
                            onClick = onSubmitComment,
                            enabled = !uiState.isPostingCommunityComment && uiState.communityDetailCommentDraft.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.isPostingCommunityComment) {
                                CircularProgressIndicator(
                                    Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AppColors.onAccent,
                                )
                            } else {
                                Text("Post comment")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityCommentCard(
    comment: Comment,
    onMediaClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BG_HOVER)
            .border(1.dp, BORDER, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val name = comment.authorDisplayName?.takeIf { it.isNotBlank() } ?: comment.author.orEmpty()
        Text(name, color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(comment.created_at ?: "", color = MUTED, fontSize = 10.sp)
        CommunityPostContent(
            rawContent = comment.content,
            maxBodyLines = 10_000,
            previewImageCap = 10_000,
            onMediaClick = onMediaClick,
        )
    }
}

private val markdownImageRegex = Regex("!\\[[^\\]]*\\]\\(([^)\\s]+)\\)")
private val bareImageUrlRegex = Regex("""https?://\S+\.(?:png|jpe?g|gif|webp)(?:\?\S*)?""", RegexOption.IGNORE_CASE)

@Composable
private fun CommunityPostContent(
    rawContent: String,
    maxBodyLines: Int = 6,
    previewImageCap: Int = 3,
    onMediaClick: ((String) -> Unit)? = null,
) {
    if (rawContent.isBlank()) return

    val markdownImageMatches = markdownImageRegex.findAll(rawContent).map { it.groupValues[1] }.toList()
    val bareImageMatches = bareImageUrlRegex.findAll(rawContent).map { it.value }.toList()
    val imageUrls = (markdownImageMatches + bareImageMatches).distinct()

    val textWithoutMarkdownImages = markdownImageRegex.replace(rawContent, "")
    val cleanedText = imageUrls.fold(textWithoutMarkdownImages) { acc, url ->
        acc.replace(url, "")
    }.trim()

    val bodyUnlimited = maxBodyLines >= 1000

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (cleanedText.isNotBlank()) {
            Text(
                cleanedText,
                color = TEXT.copy(alpha = 0.75f),
                fontSize = 12.sp,
                maxLines = if (bodyUnlimited) Int.MAX_VALUE else maxBodyLines,
                overflow = if (bodyUnlimited) TextOverflow.Visible else TextOverflow.Ellipsis,
            )
        }

        val shownImages = if (previewImageCap >= 1000) imageUrls else imageUrls.take(previewImageCap)
        shownImages.forEach { imageUrl ->
            val base = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, BORDER, RoundedCornerShape(10.dp))
            AsyncImage(
                model = imageUrl,
                contentDescription = "Community media",
                contentScale = ContentScale.Crop,
                modifier =
                    if (onMediaClick != null) base.clickable { onMediaClick(imageUrl) } else base,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesTab(
    uiState: SettingsUiState,
    onAutoPlayChange: (Boolean) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onSkipIntroChange: (Boolean) -> Unit,
    onSkipOutroChange: (Boolean) -> Unit,
    onIncludeHentaiChange: (Boolean) -> Unit,
    onDefaultLangChange: (Boolean) -> Unit,
    onRememberAudioLangChange: (Boolean) -> Unit = {},
    onSyncPercentageChange: (Int) -> Unit,
    onSubtitleSizeChange: (Int) -> Unit,
    onDownloadPathChange: (String) -> Unit,
    onAppLocaleChange: (AppLocale) -> Unit,
    onPlayerEnhancementsChange: (PlayerEnhancementSettings) -> Unit,
    onResetPlayerEnhancements: () -> Unit,
    onPlayerUtilitiesChange: (PlayerUtilitySettings) -> Unit,
    onSave: () -> Unit,
    onShareNowPlayingChange: (Boolean) -> Unit,
    onRotateNowPlayingKey: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val launchDirectoryPicker = rememberDownloadDirectoryPicker { path ->
        path?.let {
            com.r3ap3redit.anisurgex.platform.persistFolderPermission(path)
            onDownloadPathChange(path)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (com.r3ap3redit.anisurgex.platform.isQuestBuild) {
            SettingCard(
                title = "VR panel",
                description = "Follow mode, size, position and opacity",
                modifier = Modifier.fillMaxWidth(),
            ) {
                com.r3ap3redit.anisurgex.platform.QuestPanelSettingsSection()
            }
        }
        NowPlayingSettingsCard(uiState, onShareNowPlayingChange, onRotateNowPlayingKey)
        SettingCard(
            title = strings.defaultAudioLanguage,
            description = strings.defaultAudioLanguageDescription,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsInlineRow(
                title = "Preferred Audio Track",
                caption = "Default audio language shown first when opening episodes",
                icon = Icons.Rounded.Headphones,
                iconColor = Color(0xFFA855F7),
            ) {
                SubDubDefaultSelector(
                    dubSelected = uiState.settings.defaultLang,
                    onSelect = onDefaultLangChange,
                )
            }
            SettingsRowDivider()
            SettingsToggleRow(
                title = "Remember Sub/Dub choice",
                caption = "Skip the audio format prompt and play your preferred track directly",
                checked = uiState.rememberAudioLang,
                onCheckedChange = onRememberAudioLangChange,
                icon = Icons.Rounded.History,
                iconColor = Color(0xFF8B5CF6),
            )
        }

        SettingCard(
            title = strings.appLanguage,
            description = strings.appLanguageDescription,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsInlineRow(
                title = "Interface Language",
                caption = strings.systemDefaultEnglishFallback,
                icon = Icons.Rounded.Translate,
                iconColor = Color(0xFF10B981),
            ) {
                AppLanguageSelector(
                    selectedLocale = uiState.appLocale,
                    onLocaleSelected = onAppLocaleChange,
                    modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
                    showFallbackHint = false,
                )
            }
        }

        SettingCard(
            title = "Playback & Automation",
            description = "Auto-play, next episode, and skip ranges",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsToggleRow(
                    title = strings.autoPlay,
                    caption = strings.autoPlayDescription,
                    checked = uiState.settings.autoPlay,
                    onCheckedChange = onAutoPlayChange,
                    icon = Icons.Rounded.PlayCircle,
                    iconColor = Color(0xFF3B82F6),
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.autoNext,
                    caption = strings.autoNextDescription,
                    checked = uiState.settings.autoNext,
                    onCheckedChange = onAutoNextChange,
                    icon = Icons.Rounded.SkipNext,
                    iconColor = Color(0xFF6366F1),
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.skipIntro,
                    caption = strings.skipIntroDescription,
                    checked = uiState.settings.skipIntro,
                    onCheckedChange = onSkipIntroChange,
                    icon = Icons.Rounded.FastForward,
                    iconColor = Color(0xFFF59E0B),
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.skipOutro,
                    caption = strings.skipOutroDescription,
                    checked = uiState.settings.skipOutro,
                    onCheckedChange = onSkipOutroChange,
                    icon = Icons.AutoMirrored.Rounded.LastPage,
                    iconColor = Color(0xFFF97316),
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    title = strings.includeHentai,
                    caption = strings.includeHentaiDescription,
                    checked = uiState.includeHentai,
                    onCheckedChange = onIncludeHentaiChange,
                    icon = Icons.Rounded.Explicit,
                    iconColor = Color(0xFFEC4899),
                )
            }
        }

        SettingCard(
            title = strings.watchProgressSync,
            description = strings.watchProgressSyncDescription,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsInlineRow(
                    title = "Completion Threshold",
                    caption = "Episode is marked as watched when video reaches this threshold",
                    icon = Icons.Rounded.CheckCircle,
                    iconColor = Color(0xFF06B6D4),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.text.copy(alpha = 0.08f))
                            .border(0.75.dp, AppColors.text.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            "${uiState.settings.syncPercentage.toInt()}%",
                            color = AppColors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                SkeuoSlider(
                    value = uiState.settings.syncPercentage.toFloat(),
                    onValueChange = { onSyncPercentageChange(kotlin.math.round(it).toInt()) },
                    valueRange = 50f..100f,
                    activeColor = Color(0xFF06B6D4),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Presets:", color = MUTED, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(70, 80, 85, 90, 95).forEach { preset ->
                            val active = uiState.settings.syncPercentage.toInt() == preset
                            SkeuoPresetChip(
                                label = "$preset%",
                                active = active,
                                activeColor = Color(0xFF06B6D4),
                                onClick = { onSyncPercentageChange(preset) },
                            )
                        }
                    }
                }
            }
        }

        SettingCard(
            title = strings.subtitleSize,
            description = strings.subtitleSizeDescription,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsInlineRow(
                    title = "Caption Text Scale",
                    caption = "Adjust caption font scale for embedded and external subtitles",
                    icon = Icons.Rounded.TextFields,
                    iconColor = Color(0xFFA855F7),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.text.copy(alpha = 0.08f))
                            .border(0.75.dp, AppColors.text.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            "${uiState.subtitleSize}%",
                            color = AppColors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                SkeuoSlider(
                    value = uiState.subtitleSize.toFloat(),
                    onValueChange = { onSubtitleSizeChange(kotlin.math.round(it).toInt()) },
                    valueRange = 60f..200f,
                    activeColor = Color(0xFFA855F7),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Presets:", color = MUTED, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            80 to "80%",
                            100 to "100%",
                            120 to "120%",
                            140 to "140%",
                        ).forEach { (size, label) ->
                            val active = uiState.subtitleSize == size
                            SkeuoPresetChip(
                                label = label,
                                active = active,
                                activeColor = Color(0xFFA855F7),
                                onClick = { onSubtitleSizeChange(size) },
                            )
                        }
                    }
                }
            }
        }

        if (!com.r3ap3redit.anisurgex.platform.isQuestBuild) {
            SettingCard(
                title = "External player",
                description = "Choose an installed player for this device",
                modifier = Modifier.fillMaxWidth(),
            ) {
                ExternalPlayerPreferences()
            }
        }

        if (isAndroidPlatform || isDesktopPlatform) {
            SettingCard(
                title = "Player enhancements",
                description = "Global defaults for Anime4K, color, and mpv rendering. Player changes remain session-only.",
                modifier = Modifier.fillMaxWidth(),
            ) {
                GlobalEnhancementSettings(
                    settings = uiState.playerEnhancements,
                    onChange = onPlayerEnhancementsChange,
                    onReset = onResetPlayerEnhancements,
                )
            }

            SettingCard(
                title = "Player utilities",
                description = "Global subtitle styling, sync, and double-tap seek defaults.",
                modifier = Modifier.fillMaxWidth(),
            ) {
                GlobalPlayerUtilitySettings(
                    settings = uiState.playerUtilities,
                    onChange = onPlayerUtilitiesChange,
                )
            }
        }

        // Download Path Section - Full Width
        SettingCard(
            title = strings.downloadPath,
            description = strings.downloadPathDescription,
            modifier = Modifier.fillMaxWidth()
        ) {
            val fixedAndroidDownloadPath = PlatformName == "Android"
            val isPathValid = remember(uiState.downloadPath) {
                if (fixedAndroidDownloadPath || uiState.downloadPath.isBlank()) true
                else com.r3ap3redit.anisurgex.platform.isFolderWritable(uiState.downloadPath)
            }

            SettingsInlineRow(
                title = "Download Location",
                caption = if (fixedAndroidDownloadPath) {
                    "Downloads/Mizuki"
                } else if (isPathValid) {
                    com.r3ap3redit.anisurgex.platform.formatDisplayPath(uiState.downloadPath)
                } else {
                    strings.locationUnavailable
                },
                icon = Icons.Rounded.Folder,
                iconColor = Color(0xFF10B981),
            ) {
                if (!fixedAndroidDownloadPath) {
                    Button(
                        onClick = { launchDirectoryPicker() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981).copy(alpha = 0.16f),
                            contentColor = Color(0xFF10B981),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change folder", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Debug-only: shipping this crash trigger to production let real users kill the app.
        if (isDebugBuild()) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { throw RuntimeException("Test Crash triggered by user in Settings") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF4444),
                    contentColor = AppColors.text
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Trigger Test Crash", fontWeight = FontWeight.Bold)
            }
        }

        // Save Button
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onSave,
            enabled = uiState.hasSettingsChanges && !uiState.isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.hasSettingsChanges) AppColors.accent else BG_CARD,
                contentColor = if (uiState.hasSettingsChanges) AppColors.onAccent else MUTED,
                disabledContainerColor = BG_CARD,
                disabledContentColor = MUTED
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.align(Alignment.End)
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = AppColors.onAccent,
                    strokeWidth = 2.dp
                )
            } else {
                Text(strings.saveChanges, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ── Apple-Style Liquid Frosted Glass Switch & Controls ───────────────────────
@Composable
internal fun SkeuoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** iOS system green — every switch in iOS Settings uses it, not the row's tint. */
    activeColor: Color = Color(0xFF34C759),
) {
    // iOS UISwitch metrics: 51×31 track, 27 thumb, 2pt inset.
    val trackWidth = 51.dp
    val trackHeight = 31.dp
    val thumbSize = 27.dp
    val padding = 2.dp
    val maxOffset = trackWidth - thumbSize - (padding * 2)

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) maxOffset else 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "switch_thumb",
    )

    val shape = CircleShape
    // iOS switches are green regardless of the row's icon tint.
    val onTrack = activeColor
    val offTrack = if (AppColors.isDark) Color(0xFF39393D) else Color(0xFFE9E9EA)
    val trackColor by animateColorAsState(
        targetValue = if (checked) onTrack else offTrack,
        animationSpec = tween(180),
        label = "switch_track",
    )

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(shape)
            .background(trackColor.copy(alpha = if (enabled) 1f else 0.45f))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(padding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.35f),
                )
                .clip(CircleShape)
                .background(AppColors.text),
        )
    }
}

/**
 * Liquid Glass Tactile Slider (Desktop Dock UI/UX):
 * - Built on Compose's standard Slider for 100% reliable mouse drag, track-tap, and keyboard control on Desktop & Mobile
 * - Pure white circular thumb (matches the dock active slot) with drop shadow
 * - Vibrant active track with translucent frosted obsidian inactive track
 */
@Composable
internal fun SkeuoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFF3B82F6),
    enabled: Boolean = true,
) {
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp),
        colors = SliderDefaults.colors(
            thumbColor = AppColors.text,
            activeTrackColor = activeColor,
            inactiveTrackColor = AppColors.text.copy(alpha = 0.16f),
            disabledThumbColor = AppColors.text.copy(alpha = 0.35f),
            disabledActiveTrackColor = activeColor.copy(alpha = 0.35f),
            disabledInactiveTrackColor = AppColors.text.copy(alpha = 0.08f),
        ),
    )
}

/**
 * Clean Liquid Frosted Glass Preset Pill (Apple Settings UI/UX)
 */
@Composable
internal fun SkeuoPresetChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    activeColor: Color = Color(0xFF3B82F6),
    modifier: Modifier = Modifier,
) {
    val chipShape = RoundedCornerShape(8.dp)
    val inter = remember { MutableInteractionSource() }
    val isHovered by inter.collectIsHoveredAsState()

    Box(
        modifier = modifier
            .shadow(
                elevation = if (active) 4.dp else 0.dp,
                shape = chipShape,
                ambientColor = Color.Black.copy(alpha = 0.3f),
                spotColor = if (active) activeColor.copy(alpha = 0.35f) else Color.Transparent,
            )
            .clip(chipShape)
            .background(
                when {
                    active -> activeColor.copy(alpha = 0.22f)
                    isHovered -> AppColors.text.copy(alpha = 0.12f)
                    else -> AppColors.text.copy(alpha = 0.06f)
                }
            )
            .border(
                BorderStroke(
                    0.75.dp,
                    when {
                        active -> activeColor.copy(alpha = 0.65f)
                        isHovered -> AppColors.text.copy(alpha = 0.25f)
                        else -> AppColors.text.copy(alpha = 0.12f)
                    }
                ),
                chipShape,
            )
            .hoverable(inter)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) activeColor else if (isHovered) AppColors.text else AppColors.text.copy(alpha = 0.75f),
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = (-0.1).sp,
        )
    }
}

// ── Setting Card Component (Mizuki glass group) ───────────────────────────
@Composable
private fun SettingCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(20.dp)

    Column(modifier = modifier.padding(bottom = 22.dp)) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .width(3.5.dp)
                    .height(if (description.isNotBlank()) 30.dp else 16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(AppColors.accent, AppColors.accent.copy(alpha = 0.65f))))
            )
            Column {
                Text(
                    text = title,
                    color = AppColors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DockFrostCardBrush)
                .border(BorderStroke(1.dp, DockFrostBorderBrush), cardShape)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            content()
        }
    }
}

/** iOS hairline separator between rows inside a [SettingCard] group. */
@Composable
internal fun SettingsRowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(
                if (AppColors.isDark) AppColors.text.copy(alpha = 0.11f)
                else Color.Black.copy(alpha = 0.10f),
            ),
    )
}

@Composable
private fun SubDubDefaultSelector(
    dubSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val troughShape = RoundedCornerShape(10.dp)
    val pillShape = RoundedCornerShape(8.dp)

    // Inset Frosted Well
    Row(
        modifier = modifier
            .clip(troughShape)
            .background(AppColors.text.copy(alpha = 0.06f))
            .border(
                0.75.dp,
                AppColors.text.copy(alpha = 0.12f),
                troughShape,
            )
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("sub" to "Sub", "dub" to "Dub").forEach { (key, label) ->
            val isSelected = if (key == "dub") dubSelected else !dubSelected
            Box(
                modifier = Modifier
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(
                                    elevation = 3.dp,
                                    shape = pillShape,
                                    ambientColor = Color.Black.copy(alpha = 0.35f),
                                    spotColor = Color.Black.copy(alpha = 0.5f),
                                )
                                .clip(pillShape)
                                .background(AppColors.text.copy(alpha = 0.16f))
                                .border(0.75.dp, AppColors.text.copy(alpha = 0.30f), pillShape)
                        } else {
                            Modifier
                                .clip(pillShape)
                                .background(Color.Transparent)
                        }
                    )
                    .clickable { onSelect(key == "dub") }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (isSelected) AppColors.text else AppColors.text.copy(alpha = 0.55f),
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

/**
 * Settings list row: title (+ optional caption) on the left, tactile [SkeuoSwitch] on the right.
 * Subtle Apple-style tinted icon badge.
 */
@Composable
internal fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    caption: String? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    iconColor: Color = AppColors.accent,
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val isHovered by inter.collectIsHoveredAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isHovered) AppColors.text.copy(alpha = 0.03f) else Color.Transparent)
            .hoverable(inter)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .heightIn(min = 44.dp)
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) SettingsIosGlyph(icon, iconColor)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) TEXT else MUTED.copy(alpha = 0.55f),
                // iOS body metrics rather than a dense 13.5sp SemiBold.
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 21.sp,
            )
            if (!caption.isNullOrBlank()) {
                Text(
                    caption,
                    color = MUTED,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        SkeuoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/**
 * iOS Settings icon badge: solid rounded square, white glyph.
 * The old tinted-plus-bordered treatment is a Material idiom, not an Apple one.
 */
@Composable
private fun SettingsIosGlyph(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(29.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.text,
            modifier = Modifier.size(17.dp),
        )
    }
}

/**
 * Modern settings inline row: colored icon tile on the left, title (+ optional caption),
 * and custom trailing control (e.g. segmented pill, dropdown, badge, or button) on the right.
 */
@Composable
internal fun SettingsInlineRow(
    title: String,
    caption: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = AppColors.accent,
    modifier: Modifier = Modifier,
    trailingContent: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) SettingsIosGlyph(icon, iconColor)
        Column(
            modifier = Modifier.weight(1f, fill = true),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                title,
                color = TEXT,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 21.sp,
            )
            if (!caption.isNullOrBlank()) {
                Text(
                    caption,
                    color = MUTED,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Box(
            modifier = Modifier.wrapContentSize(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            trailingContent()
        }
    }
}

@Composable
private fun SettingToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    enabled: Boolean = true,
) {
    SettingsToggleRow(
        title = label,
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
    )
}

@Composable
private fun GlobalEnhancementSettings(
    settings: PlayerEnhancementSettings,
    onChange: (PlayerEnhancementSettings) -> Unit,
    onReset: () -> Unit,
) {
    var pendingShader by remember { mutableStateOf<ShaderPreset?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }

    pendingShader?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingShader = null },
            title = { Text("Use ${preset.cost.label} shader?") },
            text = { Text("This mode can increase heat and battery use and may drop frames on some devices.") },
            confirmButton = {
                TextButton(onClick = {
                    onChange(settings.copy(shaderPreset = preset.id))
                    pendingShader = null
                }) { Text("Use shader") }
            },
            dismissButton = {
                TextButton(onClick = { pendingShader = null }) { Text("Cancel") }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsChoice(
            label = "Anime4K shader",
            selected = ShaderPreset.fromId(settings.shaderPreset).label,
            values = ShaderPreset.entries.map { it.id to "${it.label} • ${it.cost.label}" },
        ) { id ->
            val preset = ShaderPreset.fromId(id)
            if (preset.cost == ShaderCost.HEAVY || preset.cost == ShaderCost.VERY_HEAVY) {
                pendingShader = preset
            } else {
                onChange(settings.copy(shaderPreset = preset.id))
            }
        }

        SettingsChoice(
            label = "Color preset",
            selected = ColorPreset.fromId(settings.colorPreset).label,
            values = ColorPreset.entries.filter { it != ColorPreset.CUSTOM }.map { it.id to it.label },
        ) { id ->
            onChange(settings.withColorPreset(ColorPreset.fromId(id)))
        }

        listOf(
            "Brightness" to settings.brightness,
            "Contrast" to settings.contrast,
            "Saturation" to settings.saturation,
            "Gamma" to settings.gamma,
            "Hue" to settings.hue,
        ).forEach { (label, current) ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = TEXT, fontSize = 13.sp)
                    Text(current.toString(), color = MUTED, fontSize = 12.sp)
                }
                SkeuoSlider(
                    value = current.toFloat(),
                    onValueChange = { raw ->
                        val value = kotlin.math.round(raw).toInt()
                        val updated = when (label) {
                            "Brightness" -> settings.copy(brightness = value)
                            "Contrast" -> settings.copy(contrast = value)
                            "Saturation" -> settings.copy(saturation = value)
                            "Gamma" -> settings.copy(gamma = value)
                            else -> settings.copy(hue = value)
                        }
                        onChange(updated.copy(colorPreset = ColorPreset.CUSTOM.id))
                    },
                    valueRange = -100f..100f,
                    activeColor = AppColors.accent,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        SettingToggle(settings.deband, { onChange(settings.copy(deband = it)) }, "Debanding")
        SettingsChoice(
            "Interpolation mode",
            settings.interpolationMode,
            listOf(
                "off" to "Off",
                "auto" to "Auto",
                "60" to "60fps",
                "90" to "90fps",
                "120" to "120fps",
            ),
        ) { onChange(settings.copy(interpolationMode = it)) }
        if (settings.interpolationMode != "off") {
            SettingsChoice(
                "Interpolation quality",
                settings.interpolationQuality,
                listOf(
                    "oversample" to "Fast",
                    "mitchell" to "Balanced",
                    "spline36" to "Quality",
                    "ginseng" to "Best",
                ),
            ) { onChange(settings.copy(interpolationQuality = it)) }
            if (settings.interpolationMode == "auto") {
                Text(
                    "Uses extra GPU — recommended for powerful devices",
                    color = MUTED,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                )
            } else {
                Text(
                    "Explicit FPS targets are heavy — use Auto on mobile",
                    color = MUTED,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                )
            }
        }
        SettingToggle(settings.temporalDither, { onChange(settings.copy(temporalDither = it)) }, "Temporal dithering")

        TextButton(onClick = { showAdvanced = !showAdvanced }) {
            Icon(
                if (showAdvanced) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
            )
            Spacer(Modifier.width(6.dp))
            Text("Advanced rendering")
        }

        if (showAdvanced) {
            SettingsChoice("Upscaling", settings.scale, PlayerEnhancementOptions.scalers.map { it to it }) {
                onChange(settings.copy(scale = it))
            }
            SettingsChoice("Chroma scaling", settings.cscale, PlayerEnhancementOptions.scalers.map { it to it }) {
                onChange(settings.copy(cscale = it))
            }
            SettingsChoice("Downscaling", settings.dscale, PlayerEnhancementOptions.downscalers.map { it to it }) {
                onChange(settings.copy(dscale = it))
            }
            SettingsChoice(
                "Dither depth",
                settings.ditherDepth,
                PlayerEnhancementOptions.ditherDepths.map { it to it }) {
                onChange(settings.copy(ditherDepth = it))
            }
            SettingsChoice(
                "Tone mapping",
                settings.toneMapping,
                PlayerEnhancementOptions.toneMappings.map { it to it }) {
                onChange(settings.copy(toneMapping = it))
            }
            SettingsChoice("Video sync", settings.videoSync, PlayerEnhancementOptions.videoSyncModes.map { it to it }) {
                onChange(settings.copy(videoSync = it))
            }
            SettingsChoice(
                "Decoder",
                if (settings.decoder == "no") "Software" else "Auto",
                listOf("auto" to "Auto", "no" to "Software"),
            ) {
                onChange(settings.copy(decoder = it))
            }
        }

        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Reset enhancements")
        }
    }
}

@Composable
private fun GlobalPlayerUtilitySettings(
    settings: PlayerUtilitySettings,
    onChange: (PlayerUtilitySettings) -> Unit,
) {
    var showSubtitleStyle by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsUtilityDelaySlider("Subtitle delay", settings.subtitleDelaySeconds) {
            onChange(settings.copy(subtitleDelaySeconds = it))
        }
        SettingsUtilityDelaySlider("Audio delay", settings.audioDelaySeconds) {
            onChange(settings.copy(audioDelaySeconds = it))
        }
        SettingsChoice(
            label = "Double-tap seek",
            selected = "${settings.doubleTapSeekSeconds} seconds",
            values = PlayerUtilitySettings.seekDurations.map { it.toString() to "$it seconds" },
        ) { onChange(settings.copy(doubleTapSeekSeconds = it.toInt())) }
        SettingsChoice(
            label = "Playback buffer",
            selected = PlayerUtilitySettings.bufferLabel(settings.playbackBufferMb),
            values = PlayerUtilitySettings.bufferSizesMb.map {
                it.toString() to PlayerUtilitySettings.bufferLabel(it)
            },
        ) { onChange(settings.copy(playbackBufferMb = it.toInt())) }
        Text(
            "A larger buffer can reduce interruptions on unstable connections, but uses more memory.",
            color = MUTED,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        TextButton(
            onClick = { showSubtitleStyle = !showSubtitleStyle },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                if (showSubtitleStyle) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
            )
            Spacer(Modifier.width(6.dp))
            Text("Subtitle style", modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
            Text(if (showSubtitleStyle) "Hide" else "Show", color = MUTED, fontSize = 12.sp)
        }

        if (showSubtitleStyle) {
            SubtitleStylePreview(settings)
            SettingsChoice(
                "Font",
                settings.subtitleFont,
                PlayerUtilitySettings.fonts.map { it to it },
            ) { onChange(settings.copy(subtitleFont = it)) }
            SettingsChoice(
                "Text color",
                PlayerUtilitySettings.colors.firstOrNull { it.first == settings.subtitleColor }?.second
                    ?: settings.subtitleColor,
                PlayerUtilitySettings.colors,
            ) { onChange(settings.copy(subtitleColor = it)) }
            SettingsChoice(
                "Outline color",
                PlayerUtilitySettings.colors.firstOrNull { it.first == settings.subtitleOutlineColor }?.second
                    ?: settings.subtitleOutlineColor,
                PlayerUtilitySettings.colors,
            ) { onChange(settings.copy(subtitleOutlineColor = it)) }
            SettingsChoice(
                "Background color",
                PlayerUtilitySettings.colors.firstOrNull { it.first == settings.subtitleBackgroundColor }?.second
                    ?: settings.subtitleBackgroundColor,
                PlayerUtilitySettings.colors,
            ) { onChange(settings.copy(subtitleBackgroundColor = it)) }
            SettingsChoice(
                "Alignment",
                subtitleChoiceLabel(
                    settings.subtitleHorizontalAlignment,
                    subtitleHorizontalAlignmentChoices,
                ),
                subtitleHorizontalAlignmentChoices,
            ) { onChange(settings.copy(subtitleHorizontalAlignment = it)) }
            SettingsToggleRow(
                title = "Bold subtitles",
                checked = settings.subtitleBold,
                onCheckedChange = { onChange(settings.copy(subtitleBold = it)) },
                caption = "Use a heavier subtitle weight",
            )
            SettingsUtilityIntSlider("Outline width", settings.subtitleOutlineWidth, 0..10) {
                onChange(settings.copy(subtitleOutlineWidth = it))
            }
            SettingsUtilityIntSlider("Subtitle opacity", settings.subtitleOpacity, 10..100, "%") {
                onChange(settings.copy(subtitleOpacity = it))
            }
            SettingsUtilityIntSlider("Background opacity", settings.subtitleBackgroundOpacity, 0..100, "%") {
                onChange(settings.copy(subtitleBackgroundOpacity = it))
            }
            SettingsUtilityIntSlider("Line spacing", settings.subtitleLineSpacing, 0..20, " px") {
                onChange(settings.copy(subtitleLineSpacing = it))
            }
            SettingsUtilityIntSlider("Maximum subtitle width", settings.subtitleMaxWidthPercent, 50..100, "%") {
                onChange(settings.copy(subtitleMaxWidthPercent = it))
            }
            SettingsChoice(
                "Background mode",
                subtitleChoiceLabel(settings.subtitleBackgroundMode, subtitleBackgroundModeChoices),
                subtitleBackgroundModeChoices,
            ) { onChange(settings.copy(subtitleBackgroundMode = it)) }
            SettingsChoice(
                "Shadow",
                subtitleChoiceLabel(settings.subtitleShadow, subtitleShadowChoices),
                subtitleShadowChoices,
            ) { onChange(settings.copy(subtitleShadow = it)) }
            SettingsUtilityIntSlider("Vertical position from bottom", settings.subtitleBottomMargin, 0..25, "%") {
                onChange(settings.copy(subtitleBottomMargin = it))
            }
            OutlinedButton(
                onClick = {
                    onChange(settings.resetSubtitleAppearance())
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset subtitle style")
            }
        }
    }
}

private val subtitleHorizontalAlignmentChoices = listOf(
    PlayerUtilitySettings.SUBTITLE_ALIGNMENT_LEFT to "Left",
    PlayerUtilitySettings.SUBTITLE_ALIGNMENT_CENTER to "Center",
    PlayerUtilitySettings.SUBTITLE_ALIGNMENT_RIGHT to "Right",
)
private val subtitleBackgroundModeChoices = listOf(
    PlayerUtilitySettings.SUBTITLE_BACKGROUND_NONE to "None",
    PlayerUtilitySettings.SUBTITLE_BACKGROUND_OUTLINE to "Outline",
    PlayerUtilitySettings.SUBTITLE_BACKGROUND_BOX to "Box",
)
private val subtitleShadowChoices = listOf(
    PlayerUtilitySettings.SUBTITLE_SHADOW_OFF to "Off",
    PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT to "Soft",
    PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG to "Strong",
)

private fun subtitleChoiceLabel(value: String, choices: List<Pair<String, String>>): String =
    choices.firstOrNull { it.first == value }?.second ?: value

private fun subtitlePreviewColor(value: String, fallback: Color): Color {
    val hex = value.removePrefix("#")
    return if (hex.length == 6) {
        hex.toLongOrNull(16)?.let {
            Color(
                red = ((it shr 16) and 0xFF).toInt(),
                green = ((it shr 8) and 0xFF).toInt(),
                blue = (it and 0xFF).toInt(),
            )
        } ?: fallback
    } else {
        fallback
    }
}

@Composable
private fun SubtitleStylePreview(settings: PlayerUtilitySettings) {
    val alignment = when (settings.subtitleHorizontalAlignment) {
        PlayerUtilitySettings.SUBTITLE_ALIGNMENT_LEFT -> Alignment.BottomStart
        PlayerUtilitySettings.SUBTITLE_ALIGNMENT_RIGHT -> Alignment.BottomEnd
        else -> Alignment.BottomCenter
    }
    val textAlign = when (settings.subtitleHorizontalAlignment) {
        PlayerUtilitySettings.SUBTITLE_ALIGNMENT_LEFT -> TextAlign.Start
        PlayerUtilitySettings.SUBTITLE_ALIGNMENT_RIGHT -> TextAlign.End
        else -> TextAlign.Center
    }
    val textColor = subtitlePreviewColor(settings.subtitleColor, AppColors.text)
        .copy(alpha = settings.subtitleOpacity.coerceIn(10, 100) / 100f)
    val backgroundColor = subtitlePreviewColor(settings.subtitleBackgroundColor, Color.Black)
        .copy(alpha = settings.subtitleBackgroundOpacity.coerceIn(0, 100) / 100f)
    val outlineColor = subtitlePreviewColor(settings.subtitleOutlineColor, Color.Black)
    val shadow = when (settings.subtitleShadow) {
        PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG ->
            Shadow(Color.Black.copy(alpha = 0.9f), Offset(2f, 3f), 5f)
        PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT ->
            Shadow(Color.Black.copy(alpha = 0.65f), Offset(1f, 2f), 3f)
        else -> if (
            settings.subtitleBackgroundMode == PlayerUtilitySettings.SUBTITLE_BACKGROUND_OUTLINE &&
            settings.subtitleOutlineWidth > 0
        ) {
            Shadow(
                outlineColor.copy(alpha = 0.95f),
                Offset.Zero,
                settings.subtitleOutlineWidth.coerceIn(1, 10).toFloat(),
            )
        } else {
            null
        }
    }
    val previewWidth = settings.subtitleMaxWidthPercent.coerceIn(50, 100) / 100f
    val textModifier = Modifier.fillMaxWidth(previewWidth).let { base ->
        when (settings.subtitleBackgroundMode) {
            PlayerUtilitySettings.SUBTITLE_BACKGROUND_BOX -> base
                .clip(RoundedCornerShape(5.dp))
                .background(backgroundColor)
                .padding(horizontal = 8.dp, vertical = 4.dp)
            else -> base.padding(horizontal = 8.dp, vertical = 4.dp)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Preview", color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, BORDER, RoundedCornerShape(10.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFDDD8CF), Color(0xFF777B82), AppColors.surfaceVariant),
                    ),
                ),
        ) {
            Text(
                text = "This is how subtitles will look.\nA second line shows spacing and width.",
                color = textColor,
                fontSize = 16.sp,
                lineHeight = (19 + settings.subtitleLineSpacing.coerceIn(0, 20)).sp,
                fontWeight = if (settings.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                textAlign = textAlign,
                style = TextStyle(shadow = shadow),
                modifier = textModifier
                    .align(alignment)
                    .offset(y = -(settings.subtitleBottomMargin.coerceIn(0, 25) * 2).dp),
            )
        }
        Text(
            "Visual sample only; player rendering can vary by platform and subtitle track.",
            color = MUTED,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun SettingsUtilityDelaySlider(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = TEXT, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.text.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    "${if (value > 0) "+" else ""}${((value * 10).toInt() / 10.0)}s",
                    color = AppColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        SkeuoSlider(
            value = value.toFloat(),
            onValueChange = { onValueChange((it * 10).toInt() / 10.0) },
            valueRange = -10f..10f,
            activeColor = AppColors.accent,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun SettingsUtilityIntSlider(
    label: String,
    value: Int,
    range: IntRange,
    valueSuffix: String = "",
    onValueChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = TEXT, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.text.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    "$value$valueSuffix",
                    color = AppColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        SkeuoSlider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            activeColor = AppColors.accent,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun SettingsChoice(
    label: String,
    selected: String,
    values: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val inter = remember { MutableInteractionSource() }
    val isHovered by inter.collectIsHoveredAsState()

    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isHovered) AppColors.text.copy(alpha = 0.08f) else AppColors.text.copy(alpha = 0.04f))
                .border(0.75.dp, if (isHovered) AppColors.text.copy(alpha = 0.22f) else AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                .clickable(interactionSource = inter, indication = null) { expanded = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                color = AppColors.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    selected,
                    color = AppColors.text.copy(alpha = 0.60f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AppColors.text.copy(alpha = 0.40f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { (id, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onSelected(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AppLanguageSelector(
    selectedLocale: AppLocale,
    onLocaleSelected: (AppLocale) -> Unit,
    modifier: Modifier = Modifier,
    showFallbackHint: Boolean = true,
) {
    val strings = LocalAppStrings.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.wrapContentWidth()) {
            val inter = remember { MutableInteractionSource() }
            val isHovered by inter.collectIsHoveredAsState()
            val buttonShape = RoundedCornerShape(12.dp)

            Row(
                modifier = Modifier
                    .shadow(3.dp, buttonShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                    .clip(buttonShape)
                    .background(
                        Brush.verticalGradient(
                            if (isHovered) {
                                listOf(Color(0xFF26283B), AppColors.surfaceVariant)
                            } else {
                                listOf(Color(0xFF1F2132), AppColors.surfaceVariant)
                            }
                        )
                    )
                    .border(
                        BorderStroke(
                            0.85.dp,
                            Brush.verticalGradient(
                                if (isHovered) {
                                    listOf(AppColors.text.copy(alpha = 0.38f), AppColors.text.copy(alpha = 0.09f))
                                } else {
                                    listOf(AppColors.text.copy(alpha = 0.21f), AppColors.text.copy(alpha = 0.04f))
                                }
                            )
                        ),
                        buttonShape
                    )
                    .clickable(
                        interactionSource = inter,
                        indication = null,
                        onClick = { expanded = true }
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )

                Text(
                    text = "${selectedLocale.nativeName} (${selectedLocale.displayName})",
                    color = AppColors.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                val arrowRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = tween(durationMillis = 200),
                    label = "arrow_rot",
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (isHovered) AppColors.text else AppColors.textMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = arrowRotation },
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AppColors.surfaceVariant,
                                AppColors.surfaceVariant,
                            )
                        )
                    )
                    .border(
                        BorderStroke(0.85.dp, AppColors.text.copy(alpha = 0.19f)),
                        RoundedCornerShape(14.dp)
                    ),
            ) {
                AppLocale.entries.forEach { locale ->
                    val isSelected = locale == selectedLocale
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    locale.nativeName,
                                    color = if (isSelected) AppColors.text else AppColors.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                                if (locale.nativeName != locale.displayName) {
                                    Text(
                                        locale.displayName,
                                        color = AppColors.textMuted,
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onLocaleSelected(locale)
                        },
                    )
                }
            }
        }

        if (showFallbackHint) {
            Text(
                strings.systemDefaultEnglishFallback,
                color = MUTED,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
    }
}


// ── About Tab (Desktop) ─────────────────────────────────────────────────────────
@Composable
private fun AboutTab() {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingCard(
            title = "Anisuge",
            description = "v$AppVersion",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Anisuge is a Kuudere client for streaming anime content.",
                    color = TEXT,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                Text(
                    "Anonymous device metrics (install id, platform, app version) may be sent to help improve the app. No account or personal data is included. An opt-out setting may be added later.",
                    color = MUTED,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }

        SettingCard(
            title = "App Stats",
            description = "Current build and host telemetry",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                DesktopAboutStatRow("Hostname", "Project.R")
                SettingsRowDivider(modifier = Modifier.padding(vertical = 10.dp))
                DesktopAboutStatRow("Version", AppVersion)
            }
        }
    }
}

@Composable
private fun DesktopAboutStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MUTED, fontSize = 14.sp)
        Text(value, color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}


// ── Mobile Content Composables ──────────────────────────────────────────────────

@Composable
private fun MobilePreferencesContent(
    uiState: SettingsUiState,
    onAutoPlayChange: (Boolean) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onSkipIntroChange: (Boolean) -> Unit,
    onSkipOutroChange: (Boolean) -> Unit,
    onIncludeHentaiChange: (Boolean) -> Unit,
    onDefaultLangChange: (Boolean) -> Unit,
    onRememberAudioLangChange: (Boolean) -> Unit = {},
    onSyncPercentageChange: (Int) -> Unit,
    onSubtitleSizeChange: (Int) -> Unit,
    onDownloadPathChange: (String) -> Unit,
    onAppLocaleChange: (AppLocale) -> Unit,
    onPlayerEnhancementsChange: (PlayerEnhancementSettings) -> Unit,
    onResetPlayerEnhancements: () -> Unit,
    onPlayerUtilitiesChange: (PlayerUtilitySettings) -> Unit,
    onSave: () -> Unit,
    onShareNowPlayingChange: (Boolean) -> Unit,
    onRotateNowPlayingKey: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val launchDirectoryPicker = rememberDownloadDirectoryPicker { path ->
        path?.let {
            com.r3ap3redit.anisurgex.platform.persistFolderPermission(path)
            onDownloadPathChange(path)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (com.r3ap3redit.anisurgex.platform.isQuestBuild) {
            com.r3ap3redit.anisurgex.platform.QuestPanelSettingsSection()
            HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))
        }
        NowPlayingSettingsCard(uiState, onShareNowPlayingChange, onRotateNowPlayingKey)
        Text(
            strings.defaultAudioLanguage,
            color = TEXT,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            strings.defaultAudioLanguageDescription,
            color = MUTED,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        SubDubDefaultSelector(
            dubSelected = uiState.settings.defaultLang,
            onSelect = onDefaultLangChange,
        )
        HorizontalDivider(thickness = 0.5.dp, color = BORDER, modifier = Modifier.padding(vertical = 8.dp))
        SettingsToggleRow(
            title = "Remember Sub/Dub choice",
            checked = uiState.rememberAudioLang,
            onCheckedChange = onRememberAudioLangChange,
            caption = "Skip the Sub/Dub prompt when starting an episode",
        )

        HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))

        Text(
            strings.appLanguage,
            color = TEXT,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            strings.appLanguageDescription,
            color = MUTED,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        AppLanguageSelector(
            selectedLocale = uiState.appLocale,
            onLocaleSelected = onAppLocaleChange
        )

        HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))

        MobileSettingRow(
            title = strings.autoPlay,
            description = strings.autoPlayDescription,
            checked = uiState.settings.autoPlay,
            onCheckedChange = onAutoPlayChange
        )
        MobileSettingRow(
            title = strings.autoNext,
            description = strings.autoNextDescription,
            checked = uiState.settings.autoNext,
            onCheckedChange = onAutoNextChange
        )
        MobileSettingRow(
            title = strings.skipIntro,
            description = strings.skipIntroDescription,
            checked = uiState.settings.skipIntro,
            onCheckedChange = onSkipIntroChange
        )
        MobileSettingRow(
            title = strings.skipOutro,
            description = strings.skipOutroDescription,
            checked = uiState.settings.skipOutro,
            onCheckedChange = onSkipOutroChange
        )
        MobileSettingRow(
            title = strings.includeHentai,
            description = strings.includeHentaiDescription,
            checked = uiState.includeHentai,
            onCheckedChange = onIncludeHentaiChange
        )
        HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))
        if (!com.r3ap3redit.anisurgex.platform.isQuestBuild) {
            Text("External player", color = TEXT, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            ExternalPlayerPreferences(modifier = Modifier.padding(top = 12.dp))
            HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))
        }

        if (isAndroidPlatform || isDesktopPlatform) {
            Text("Player enhancements", color = TEXT, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Global Anime4K and mpv rendering defaults",
                color = MUTED,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            GlobalEnhancementSettings(
                settings = uiState.playerEnhancements,
                onChange = onPlayerEnhancementsChange,
                onReset = onResetPlayerEnhancements,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text("Player utilities", color = TEXT, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Global subtitle styling, sync, and seek defaults",
                color = MUTED,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            GlobalPlayerUtilitySettings(
                settings = uiState.playerUtilities,
                onChange = onPlayerUtilitiesChange,
            )
            HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))
        }

        Text(
            strings.watchProgressSync,
            color = TEXT,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            strings.watchProgressSyncDescription,
            color = MUTED,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeuoSlider(
                value = uiState.settings.syncPercentage.toFloat(),
                onValueChange = { onSyncPercentageChange(kotlin.math.round(it).toInt()) },
                valueRange = 50f..100f,
                activeColor = AppColors.accent,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                "${uiState.settings.syncPercentage.toInt()}%",
                color = TEXT,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))

        Text(
            strings.subtitleSize,
            color = TEXT,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            strings.subtitleSizeDescription,
            color = MUTED,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeuoSlider(
                value = uiState.subtitleSize.toFloat(),
                onValueChange = { onSubtitleSizeChange(kotlin.math.round(it).toInt()) },
                valueRange = 60f..200f,
                activeColor = AppColors.accent,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text("${uiState.subtitleSize}%", color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        HorizontalDivider(thickness = 1.dp, color = BORDER, modifier = Modifier.padding(vertical = 16.dp))

        Text(
            "Download Path",
            color = TEXT,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            "Custom directory for your downloaded anime files",
            color = MUTED,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BG)
                .border(1.dp, BORDER, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val fixedAndroidDownloadPath = PlatformName == "Android"
            val isPathValid = remember(uiState.downloadPath) {
                if (fixedAndroidDownloadPath || uiState.downloadPath.isBlank()) true
                else com.r3ap3redit.anisurgex.platform.isFolderWritable(uiState.downloadPath)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (fixedAndroidDownloadPath) {
                        "Downloads/Mizuki"
                    } else if (isPathValid) {
                        com.r3ap3redit.anisurgex.platform.formatDisplayPath(uiState.downloadPath)
                    } else {
                        "Location Restricted"
                    },
                    color = if (fixedAndroidDownloadPath || uiState.downloadPath.isBlank() || !isPathValid) MUTED else TEXT,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!fixedAndroidDownloadPath && !isPathValid) {
                    Text(
                        "Choose a folder with write access.",
                        color = Color.Red.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (!fixedAndroidDownloadPath) {
                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Change",
                    color = AppColors.onAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.accent)
                        .clickable { launchDirectoryPicker() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Debug-only: shipping this crash trigger to production let real users kill the app.
        if (isDebugBuild()) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { throw RuntimeException("Test Crash triggered by user in Mobile Settings") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF4444),
                    contentColor = AppColors.text
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Trigger Test Crash", fontWeight = FontWeight.Bold)
            }
        }

        if (uiState.hasSettingsChanges) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onSave,
                enabled = !uiState.isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.text,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AppColors.text,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save Changes", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun MobileSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = TEXT, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (description.isNotBlank()) {
                Text(description, color = MUTED, fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        SkeuoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}


// ── About Content ───────────────────────────────────────────────────────────────
@Composable
private fun MobileAboutContent() {
    Column(modifier = Modifier.fillMaxWidth()) {
        // App Icon / Logo area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // App name/logo placeholder
                Text(
                    "Anisuge",
                    color = TEXT,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "v$AppVersion",
                    color = MUTED,
                    fontSize = 14.sp
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = BORDER)

        // App Stats Section
        Text(
            "APP STATS",
            color = MUTED,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        AboutStatItem("Hostname", "Project.R")
        AboutStatItem("Version", AppVersion)

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider(thickness = 1.dp, color = BORDER)

        // Credits / Info
        Text(
            "ABOUT",
            color = MUTED,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Text(
            "Anisuge is a Kuudere client for streaming anime content.",
            color = TEXT,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Anonymous device metrics (install id, platform, app version) may be sent to help improve the app. No account or personal data is included. An opt-out setting may be added later.",
            color = MUTED,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun AboutStatItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MUTED, fontSize = 14.sp)
        Text(value, color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Helpers ─────────────────────────────────────────────────────────────────────
private fun formatRelativeTime(timestamp: String): String {
    return try {
        val instant = kotlin.time.Instant.parse(timestamp)
        val now = kotlin.time.Clock.System.now()
        val diff = now - instant

        when {
            diff.inWholeMinutes < 1 -> "just now"
            diff.inWholeMinutes < 60 -> "${diff.inWholeMinutes}m ago"
            diff.inWholeHours < 24 -> "${diff.inWholeHours}h ago"
            diff.inWholeDays < 30 -> "${diff.inWholeDays}d ago"
            else -> "${diff.inWholeDays / 30}mo ago"
        }
    } catch (e: Exception) {
        timestamp
    }
}

// ── Storage Tab ────────────────────────────────────────────────────────────────
@Composable
private fun StorageTab(
    uiState: SettingsUiState,
    onRefresh: () -> Unit,
    onClearFontCache: () -> Unit,
    onDeleteAnime: (String, String) -> Unit,
    formatBytes: (Long) -> String,
    formatBytesCompact: (Long) -> String,
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (uiState.isLoadingStorage) {
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.accent)
            }
        } else {
            val storageInfo = uiState.storageInfo
            val downloadInfo = uiState.downloadStorageInfo

            if (storageInfo != null) {
                SettingCard(
                    title = "Disk usage",
                    description = "Downloads, cache, and free space on this device",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StorageOverviewCard(storageInfo, formatBytes, formatBytesCompact, embedded = true)
                }

                SettingCard(
                    title = "Downloads",
                    description = if (downloadInfo != null && downloadInfo.animeFolders.isNotEmpty()) {
                        "${downloadInfo.animeFolders.size} series on disk"
                    } else {
                        "Offline episode files"
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (downloadInfo != null && downloadInfo.animeFolders.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            downloadInfo.animeFolders.forEach { anime ->
                                AnimeStorageCard(
                                    anime = anime,
                                    formatBytes = formatBytes,
                                    onDelete = { onDeleteAnime(anime.animeId, anime.title) },
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("No downloads yet", color = MUTED, fontSize = 13.sp)
                        }
                    }
                }

                SettingCard(
                    title = "Cache",
                    description = "Does not remove downloads",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onClearFontCache,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914).copy(alpha = 0.14f),
                                contentColor = Color(0xFFE50914),
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(40.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Text(
                                "Clear fonts (${formatBytesCompact(storageInfo.fontCache.size)})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TEXT),
                            border = BorderStroke(0.5.dp, BORDER),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(40.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Text("Refresh", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageOverviewCard(
    storageInfo: StorageInfo,
    formatBytes: (Long) -> String,
    formatBytesCompact: (Long) -> String,
    embedded: Boolean = false,
) {
    val totalSpace = storageInfo.totalUsed + storageInfo.freeSpace
    val usedPercent = if (totalSpace > 0) (storageInfo.totalUsed * 100 / totalSpace).toInt() else 0

    Column(
        modifier = if (embedded) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SETTINGS_CARD_R))
                .background(BG_CARD)
                .border(0.5.dp, BORDER, RoundedCornerShape(SETTINGS_CARD_R))
                .padding(16.dp)
        },
    ) {
            if (!embedded) {
                Text(
                    "Storage usage",
                    color = TEXT,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BG_HOVER)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Downloads
                    val downloadsPercent = if (storageInfo.totalUsed > 0) {
                        (storageInfo.downloads.size.toFloat() / storageInfo.totalUsed)
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(downloadsPercent.coerceAtLeast(0.01f))
                            .background(Color(0xFF3B82F6))
                    )
                    // Font Cache
                    val fontPercent = if (storageInfo.totalUsed > 0) {
                        (storageInfo.fontCache.size.toFloat() / storageInfo.totalUsed)
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(fontPercent.coerceAtLeast(0.01f))
                            .background(Color(0xFF8B5CF6))
                    )
                    // Settings
                    val settingsPercent = if (storageInfo.totalUsed > 0) {
                        (storageInfo.settings.size.toFloat() / storageInfo.totalUsed)
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(settingsPercent.coerceAtLeast(0.01f))
                            .background(Color(0xFF10B981))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "${formatBytes(storageInfo.totalUsed)} used of ${formatBytes(totalSpace)} ($usedPercent%)",
                color = MUTED,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StorageLegendItem(
                    color = Color(0xFF3B82F6),
                    label = "Downloads",
                    value = formatBytesCompact(storageInfo.downloads.size),
                )
                StorageLegendItem(
                    color = Color(0xFF8B5CF6),
                    label = "Font cache",
                    value = formatBytesCompact(storageInfo.fontCache.size),
                )
                StorageLegendItem(
                    color = Color(0xFF10B981),
                    label = "Settings",
                    value = formatBytesCompact(storageInfo.settings.size),
                )
            }
    }
}

@Composable
private fun StorageLegendItem(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, color = MUTED, fontSize = 12.sp)
            Text(value, color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AnimeStorageCard(
    anime: com.r3ap3redit.anisurgex.data.models.AnimeFolderInfo,
    formatBytes: (Long) -> String,
    onDelete: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BG_CARD)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    anime.title,
                    color = TEXT,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${anime.episodeCount} episodes • ${formatBytes(anime.size)}",
                    color = MUTED,
                    fontSize = 13.sp
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFFE50914)
                )
            }
        }
    }
}

// ── Mobile Storage Content ─────────────────────────────────────────────────────
@Composable
private fun MobileStorageContent(
    uiState: SettingsUiState,
    onRefresh: () -> Unit,
    onClearFontCache: () -> Unit,
    onDeleteAnime: (String, String) -> Unit,
    formatBytes: (Long) -> String,
    formatBytesCompact: (Long) -> String,
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (uiState.isLoadingStorage) {
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.accent)
            }
        } else {
            val storageInfo = uiState.storageInfo
            val downloadInfo = uiState.downloadStorageInfo

            if (storageInfo != null) {
                // Storage Overview
                MobileStorageOverview(storageInfo, formatBytes, formatBytesCompact)

                Spacer(modifier = Modifier.height(24.dp))

                // Downloads Section
                if (downloadInfo != null && downloadInfo.animeFolders.isNotEmpty()) {
                    Row(
                        Modifier.padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .width(3.5.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MizukiPlayerTokens.Amber)
                        )
                        Text(
                            "Downloads · ${downloadInfo.animeFolders.size} anime",
                            color = TEXT,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    downloadInfo.animeFolders.forEach { anime ->
                        AnimeStorageCard(
                            anime = anime,
                            formatBytes = formatBytes,
                            onDelete = { onDeleteAnime(anime.animeId, anime.title) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mizukiGlass(shape = RoundedCornerShape(20.dp))
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No downloads yet",
                            color = MUTED,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Cache Actions
                OutlinedButton(
                    onClick = onClearFontCache,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE50914)),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            Color(0xFFE50914).copy(alpha = 0.5f)
                        )
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Clear Font Cache (${formatBytesCompact(storageInfo.fontCache.size)})")
                }
            }
        }
    }
}

@Composable
private fun MobileStorageOverview(
    storageInfo: StorageInfo,
    formatBytes: (Long) -> String,
    formatBytesCompact: (Long) -> String,
) {
    val totalSpace = storageInfo.totalUsed + storageInfo.freeSpace
    val usedPercent = if (totalSpace > 0) (storageInfo.totalUsed * 100 / totalSpace).toInt() else 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BG_CARD)
            .padding(20.dp)
    ) {
        Column {
            Text(
                formatBytes(storageInfo.totalUsed),
                color = TEXT,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "used of ${formatBytes(totalSpace)}",
                color = MUTED,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BG_HOVER)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(
                                if (storageInfo.totalUsed > 0)
                                    (storageInfo.downloads.size.toFloat() / storageInfo.totalUsed).coerceAtLeast(
                                        0.01f
                                    )
                                else 0.01f
                            )
                            .background(Color(0xFF3B82F6))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(
                                if (storageInfo.totalUsed > 0)
                                    (storageInfo.fontCache.size.toFloat() / storageInfo.totalUsed).coerceAtLeast(
                                        0.01f
                                    )
                                else 0.01f
                            )
                            .background(Color(0xFF8B5CF6))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(
                                if (storageInfo.totalUsed > 0)
                                    (storageInfo.settings.size.toFloat() / storageInfo.totalUsed).coerceAtLeast(
                                        0.01f
                                    )
                                else 0.01f
                            )
                            .background(Color(0xFF10B981))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StorageLegendItem(
                    color = Color(0xFF3B82F6),
                    label = "Downloads",
                    value = formatBytesCompact(storageInfo.downloads.size)
                )
                StorageLegendItem(
                    color = Color(0xFF8B5CF6),
                    label = "Font Cache",
                    value = formatBytesCompact(storageInfo.fontCache.size)
                )
                StorageLegendItem(
                    color = Color(0xFF10B981),
                    label = "Settings",
                    value = formatBytesCompact(storageInfo.settings.size)
                )
            }
        }
    }
}

// ── Servers Tab (Redesigned Dock Frost UI/UX) ──────────────────────────────
@Composable
private fun ServersTab(
    uiState: SettingsUiState,
    onReorder: (List<String>) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onServerVisibilityChange: (String, Boolean) -> Unit,
    onRename: (String, String) -> Unit,
    onDefaultServerMode: (String) -> Unit = {},
) {
    ServersSettingsTab(
        uiState = uiState,
        onReorder = onReorder,
        onSave = onSave,
        onReset = onReset,
        onServerVisibilityChange = onServerVisibilityChange,
        onRename = onRename,
        onDefaultServerMode = onDefaultServerMode,
        isMobile = false,
    )
}

// ── Mobile Servers Content ─────────────────────────────────────────────────────
@Composable
private fun MobileServersContent(
    uiState: SettingsUiState,
    onReorder: (List<String>) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onServerVisibilityChange: (String, Boolean) -> Unit,
    onRename: (String, String) -> Unit,
    onDefaultServerMode: (String) -> Unit = {},
) {
    ServersSettingsTab(
        uiState = uiState,
        onReorder = onReorder,
        onSave = onSave,
        onReset = onReset,
        onServerVisibilityChange = onServerVisibilityChange,
        onRename = onRename,
        onDefaultServerMode = onDefaultServerMode,
        isMobile = true,
    )
}


@Composable
private fun ChangePfpButton(
    isUploading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Full-width card action — not a floating 65%-width pill (that looked broken on desktop).
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SETTINGS_CARD_R))
                .background(BG_CARD)
                .border(0.5.dp, BORDER, RoundedCornerShape(SETTINGS_CARD_R))
                .clickable(enabled = !isUploading, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isUploading) {
                CircularProgressIndicator(
                    color = TEXT,
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MUTED,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isUploading) "Uploading…" else "Change profile photo",
                    color = TEXT,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    "JPEG, PNG, GIF, WebP · max 2.5 MB",
                    color = MUTED,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MUTED,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ── Profile summary / account (hero redesign) ───────────────────────────────────
@Composable
private fun ProfileSummaryCard(
    user: com.r3ap3redit.anisurgex.data.models.UserProfile,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    isUploadingPfp: Boolean = false,
    onChangePfp: (() -> Unit)? = null,
) {

    val accent = AppColors.accent
    val isDark = AppColors.isDark

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.75f),
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (isDark) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.12f),
                        AppColors.surfaceVariant,
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.6f),
                        AppColors.text.copy(alpha = 0.05f),
                    ),
                ),
                RoundedCornerShape(26.dp),
            )
            .padding(20.dp),
    ) {
        // Hero Avatar & Display Info
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                com.r3ap3redit.anisurgex.ui.ProfileAvatar(
                    url = user.effectiveAvatar,
                    avatarSize = 80.dp,
                    frameUrl = user.equippedFrameUrl,
                    frameCacheKey = user.equippedFrameItemId,
                    contentDescription = user.displayName,
                )
                if (onChangePfp != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .border(2.dp, SETTINGS_GROUP, CircleShape)
                            .clickable(enabled = !isUploadingPfp, onClick = onChangePfp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isUploadingPfp) {
                            CircularProgressIndicator(
                                color = AppColors.text,
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.5.dp,
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Change photo",
                                tint = AppColors.text,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.displayName ?: user.username ?: "Anonymous",
                        color = TEXT,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (user.isPremium) {
                        Spacer(Modifier.width(6.dp))
                        ProBadge()
                    }
                }

                // UID copy pill with vector icon
                Surface(
                    onClick = {
                        user.id?.let { uid ->
                            com.r3ap3redit.anisurgex.platform.copyToClipboard(uid)
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = AppColors.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.5.dp, AppColors.border),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "UID: ${(user.id ?: "").take(10)}…",
                            color = MUTED,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy UID",
                            tint = MUTED,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                if (!user.bio.isNullOrBlank()) {
                    Text(
                        user.bio,
                        color = TEXT.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            if (showChevron && onClick != null) {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant)
                        .border(0.5.dp, AppColors.border, CircleShape),
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "Account Settings",
                        tint = TEXT,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 3-Stat Counter Pill Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (isDark) Color.Black.copy(alpha = 0.35f) else AppColors.surfaceVariant.copy(alpha = 0.5f))
                .border(0.5.dp, AppColors.border, RoundedCornerShape(18.dp))
                .padding(vertical = 12.dp, horizontal = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Lvl ${user.level}",
                        color = TEXT,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Rank Tier",
                        color = MUTED,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(AppColors.border),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${user.xp}",
                        color = TEXT,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Total XP",
                        color = MUTED,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(AppColors.border),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${user.coins} ฿",
                        color = Color(0xFFFFD54F),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Berries",
                        color = MUTED,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick Action Glass Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = { onClick?.invoke() },
                shape = RoundedCornerShape(12.dp),
                color = AppColors.surfaceVariant,
                border = BorderStroke(0.5.dp, AppColors.border),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit", color = TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                onClick = { onClick?.invoke() },
                shape = RoundedCornerShape(12.dp),
                color = AppColors.surfaceVariant,
                border = BorderStroke(0.5.dp, AppColors.border),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Frames", color = TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                onClick = { onClick?.invoke() },
                shape = RoundedCornerShape(12.dp),
                color = AppColors.surfaceVariant,
                border = BorderStroke(0.5.dp, AppColors.border),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Perks", color = TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = if (AppColors.isDark) 0.28f else 0.04f))
            .border(0.5.dp, SETTINGS_GROUP_BORDER, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label.uppercase(), color = MUTED, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
        Text(value, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PremiumProfileCard(
    uiState: SettingsUiState,
    onBuyPremium: () -> Unit,
) {
    val user = uiState.userProfile ?: return
    val expiry = user.premiumExpiresAt?.substringBefore("T")?.takeIf { it.isNotBlank() }
    val isPremium = user.isPremium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SETTINGS_CARD_R))
            .background(Color(0xFFFFD54F).copy(alpha = if (AppColors.isDark) 0.08f else 0.12f))
            .border(0.5.dp, Color(0xFFFFD54F).copy(alpha = 0.28f), RoundedCornerShape(SETTINGS_CARD_R))
            .then(
                if (!isPremium) {
                    Modifier.clickable(enabled = !uiState.isStartingPremiumCheckout) { onBuyPremium() }
                } else {
                    Modifier
                }
            )
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (uiState.isStartingPremiumCheckout) {
                CircularProgressIndicator(
                    color = Color(0xFFFFD54F),
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isPremium) "Premium active" else "Buy Premium",
                    color = TEXT,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when {
                        isPremium && expiry != null -> "Expires $expiry"
                        isPremium -> "Premium downloads, chat, shop, and profile perks enabled"
                        else -> "Unlock downloads, chat perks, shop discount, and animated profile media"
                    },
                    color = MUTED,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            if (!isPremium) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        // Compact benefit strip (not a wall of bullets)
        if (!isPremium) {
            Spacer(Modifier.height(8.dp))
            Text(
                PREMIUM_BENEFITS.take(3).joinToString(" · "),
                color = MUTED,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PremiumBenefitsDropdown() {
    val expanded = remember { mutableStateOf(false) }
    val gold = Color(0xFFFFD54F)
    val isDark = AppColors.isDark
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        gold.copy(alpha = if (isDark) 0.14f else 0.08f),
                        SETTINGS_GROUP,
                    ),
                ),
            )
            .border(0.75.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded.value = !expanded.value }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(gold.copy(alpha = 0.18f))
                    .border(0.5.dp, gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Upgrade to Premium",
                        color = TEXT,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(gold)
                            .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    ) {
                        Text("PRO", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    "Unlock downloads, chat perks, shop discount & more",
                    color = MUTED,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Icon(
                imageVector = if (expanded.value) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(20.dp),
            )
        }
        AnimatedVisibility(visible = expanded.value) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = gold.copy(alpha = 0.20f), modifier = Modifier.padding(bottom = 6.dp))
                PREMIUM_BENEFITS.forEach { benefit ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("✓", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            benefit,
                            color = TEXT,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePfpAndFramesSection(
    uiState: SettingsUiState,
    onPickCustomPfp: () -> Unit,
    onEquipFrame: (com.r3ap3redit.anisurgex.data.models.BffShopItem?) -> Unit,
    showPfpPicker: Boolean = true,
) {
    val user = uiState.userProfile ?: return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showPfpPicker) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    com.r3ap3redit.anisurgex.ui.ProfileAvatar(
                        url = user.effectiveAvatar,
                        avatarSize = 96.dp,
                        frameUrl = user.equippedFrameUrl,
                        frameCacheKey = user.equippedFrameItemId,
                        contentDescription = user.displayName,
                    )
                    if (uiState.isUploadingPfp) {
                        Box(
                            Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = AppColors.text,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Change photo",
                    color = AppColors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(
                        enabled = !uiState.isUploadingPfp,
                        onClick = onPickCustomPfp,
                    ),
                )
                Text(
                    "JPEG, PNG, GIF, WebP max 2.5 MB · Premium video is cropped square and trimmed to 6s WebM",
                    color = MUTED,
                    fontSize = 11.sp,
                )
            }
        }

        ProfileFramePickerSection(
            user = user,
            ownedFrames = uiState.shopOwned,
            selectedItemId = user.equippedFrameItemId,
            isSaving = uiState.isSavingEquippedFrame,
            isLoadingOwned = uiState.isLoadingOwnedFrames,
            onSelectFrame = onEquipFrame,
        )
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppColors.text,
    unfocusedTextColor = AppColors.text,
    focusedBorderColor = AppColors.accent,
    unfocusedBorderColor = AppColors.text.copy(alpha = 0.15f),
    cursorColor = AppColors.accent,
    focusedContainerColor = AppColors.text.copy(alpha = 0.08f),
    unfocusedContainerColor = AppColors.text.copy(alpha = 0.03f),
)

/** Theme-aware liquid glass section: icon chip + title/description header, then content. */
@Composable
private fun ProfileSectionCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DockFrostCardBrush)
            .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.accent.copy(alpha = 0.16f))
                    .border(0.75.dp, AppColors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = AppColors.accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = AppColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (description.isNotBlank()) {
                    Text(description, color = AppColors.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }
        content()
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.07f),
                        AppColors.text.copy(alpha = 0.03f),
                    )
                )
            )
            .border(BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.12f)), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = valueColor, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = AppColors.textMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun ProfileHeroCard(
    uiState: SettingsUiState,
    user: com.r3ap3redit.anisurgex.data.models.UserProfile,
    onPickCustomPfp: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val badges = resolveUserBadges(user)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DockFrostCardBrush)
            .border(BorderStroke(1.dp, DockFrostBorderBrush), shape),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth()) {
                ProfileCoverBanner(coverUrl = user.chatWallpaperUrl, height = 130)

                // Seated avatar on banner seam without negative offset collision
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(top = 70.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(108.dp)
                            .shadow(16.dp, CircleShape, ambientColor = AppColors.accent.copy(alpha = 0.45f))
                            .border(2.5.dp, AppColors.background, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        com.r3ap3redit.anisurgex.ui.ProfileAvatar(
                            url = user.effectiveAvatar,
                            avatarSize = 92.dp,
                            frameUrl = user.equippedFrameUrl,
                            frameCacheKey = user.equippedFrameItemId,
                            contentDescription = user.displayName,
                        )
                        if (uiState.isUploadingPfp) {
                            Box(
                                Modifier.size(92.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = AppColors.text, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            }
                        }
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        user.displayName ?: user.username ?: "Anonymous",
                        color = AppColors.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (user.isPremium) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = ProfileGoldAccent,
                        ) {
                            Text(
                                "PRO",
                                color = Color.Black,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                user.username?.takeIf { it.isNotBlank() }?.let {
                    Text("@$it", color = AppColors.textMuted, fontSize = 13.sp)
                }

                // Badges Shelf using FlowRow
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    badges.forEach { badge ->
                        ProfileBadgePill(badge.label, badge.color, icon = badge.icon)
                    }
                }

                // Change Photo Tactile Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.14f),
                                    AppColors.text.copy(alpha = 0.06f),
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                0.75.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        AppColors.text.copy(alpha = 0.28f),
                                        AppColors.text.copy(alpha = 0.08f),
                                    )
                                )
                            ),
                            RoundedCornerShape(12.dp),
                        )
                        .clickable(enabled = !uiState.isUploadingPfp, onClick = onPickCustomPfp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.Edit,
                            null,
                            tint = AppColors.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            if (uiState.isUploadingPfp) "Uploading…" else "Change photo",
                            color = AppColors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    "PNG, JPG, GIF · max 2.5 MB",
                    color = AppColors.textMuted.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                )

                ProfileLevelProgressBar(
                    level = user.level,
                    xp = user.xp,
                    xpToNext = user.xpToNext,
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatTile("Berries", "฿ ${user.coins}", ProfileGoldAccent, Modifier.weight(1f))
                    ProfileStatTile("Level", "${user.level}", Color(0xFF38BDF8), Modifier.weight(1f))
                    ProfileStatTile("Total XP", "${user.xp}", AppColors.text, Modifier.weight(1f))
                }
                Text(
                    "Account ID · ${user.email?.substringBefore("@") ?: "guest"}",
                    color = AppColors.textMuted.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable

private fun ProfileAccountSection(
    uiState: SettingsUiState,
    onPickCustomPfp: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onSaveUsername: () -> Unit,
    onBioChange: (String) -> Unit,
    onWebsiteChange: (String) -> Unit,
    onSaveProfileDetails: () -> Unit,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onChangePassword: () -> Unit,
    onEquipFrame: (com.r3ap3redit.anisurgex.data.models.BffShopItem?) -> Unit,
    onChatProfilePrivacyChange: (Boolean) -> Unit,
) {
    val user = uiState.userProfile ?: return
    val profileDetailsChanged =
        uiState.bioDraft.trim() != user.bio.orEmpty() ||
                uiState.websiteDraft.trim() != user.website.orEmpty()
    val usernameChanged = uiState.usernameDraft.trim() != (user.username ?: "") && uiState.usernameDraft.isNotBlank()
    val fieldColors = profileFieldColors()

    val hero: @Composable () -> Unit = { ProfileHeroCard(uiState, user, onPickCustomPfp) }

    val frames: @Composable () -> Unit = {
        ProfileSectionCard(
            icon = Icons.Rounded.Palette,
            title = "Avatar frames",
            description = "Equipped frames sync instantly to your profile, chat and comments.",
        ) {
            ProfileFramePickerSection(
                user = user,
                ownedFrames = uiState.shopOwned,
                selectedItemId = user.equippedFrameItemId,
                isSaving = uiState.isSavingEquippedFrame,
                isLoadingOwned = uiState.isLoadingOwnedFrames,
                showChrome = false,
                onSelectFrame = onEquipFrame,
            )
        }
    }

    val identity: @Composable () -> Unit = {
        ProfileSectionCard(
            icon = Icons.Rounded.Person,
            title = "Username",
            description = "Unique to Anisurge — shown across chat, comments and your profile.",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = uiState.usernameDraft,
                    onValueChange = onUsernameChange,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Text("@", color = MUTED, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                    placeholder = { Text(user.username ?: "Enter username", color = MUTED) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                )
                Button(
                    onClick = onSaveUsername,
                    enabled = usernameChanged && !uiState.isSavingUsername,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.accent,
                        contentColor = AppColors.onAccent,
                        disabledContainerColor = AppColors.text.copy(alpha = 0.08f),
                        disabledContentColor = AppColors.textMuted,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(56.dp),
                ) {
                    if (uiState.isSavingUsername) {
                        CircularProgressIndicator(color = AppColors.onAccent, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val about: @Composable () -> Unit = {
        ProfileSectionCard(
            icon = Icons.Rounded.Edit,
            title = "About you",
            description = "Bio and link shown when people tap your avatar in Community Chat.",
        ) {
            Column {
                Text("Bio", color = AppColors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = uiState.bioDraft,
                    onValueChange = onBioChange,
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("What you watch, favorite genres…", color = AppColors.textMuted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                )
                Text(
                    "${uiState.bioDraft.length}/280",
                    color = if (uiState.bioDraft.length > 280) Color(0xFFEF4444) else AppColors.textMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                )
            }
            Column {
                Text("Website / social link", color = AppColors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = uiState.websiteDraft,
                    onValueChange = onWebsiteChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Link, null, tint = AppColors.textMuted, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("https://your-site.com", color = AppColors.textMuted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                )
            }
            if (profileDetailsChanged) {
                Button(
                    onClick = onSaveProfileDetails,
                    enabled = !uiState.isSavingProfileDetails,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (uiState.isSavingProfileDetails) {
                        CircularProgressIndicator(color = AppColors.onAccent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Save changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val privacy: @Composable () -> Unit = {
        ProfileSectionCard(
            icon = Icons.Rounded.Security,
            title = "Privacy",
            description = if (user.isPremium) "Control what others see when inspecting your chat profile." else "Premium required to change chat profile privacy.",
        ) {
            SettingToggle(
                checked = user.chatProfilePrivate,
                onCheckedChange = onChatProfilePrivacyChange,
                label = "Hide watchlist on chat profile",
                enabled = user.isPremium && !uiState.isSavingChatProfilePrivacy,
            )
        }
    }

    val password: @Composable () -> Unit = {
        ProfileSectionCard(
            icon = Icons.Rounded.Security,
            title = "Password",
            description = "Update the password for this Anisurge account.",
        ) {
            ChangePasswordSection(
                uiState = uiState,
                onCurrentPasswordChange = onCurrentPasswordChange,
                onNewPasswordChange = onNewPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange,
                onChangePassword = onChangePassword,
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 900.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(0.85f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    hero()
                    frames()
                }
                Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    identity()
                    about()
                    privacy()
                    password()
                    Spacer(Modifier.height(80.dp))
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                hero()
                identity()
                frames()
                about()
                privacy()
                password()
                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun ChangePasswordSection(
    uiState: SettingsUiState,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onChangePassword: () -> Unit,
) {
    val canSubmit = uiState.currentPassword.isNotBlank() &&
            uiState.newPassword.length >= 8 &&
            uiState.confirmPassword.isNotBlank() &&
            !uiState.isChangingPassword

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsPasswordField(
            value = uiState.currentPassword,
            onValueChange = onCurrentPasswordChange,
            placeholder = "Current password",
        )
        SettingsPasswordField(
            value = uiState.newPassword,
            onValueChange = onNewPasswordChange,
            placeholder = "New password (min 8 characters)",
        )
        SettingsPasswordField(
            value = uiState.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = "Retype new password",
        )
        Button(
            onClick = onChangePassword,
            enabled = canSubmit,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.accent,
                contentColor = AppColors.onAccent,
                disabledContainerColor = AppColors.text.copy(alpha = 0.08f),
                disabledContentColor = AppColors.textMuted,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
            if (uiState.isChangingPassword) {
                CircularProgressIndicator(
                    color = AppColors.onAccent,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text("Update Password", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = MUTED) },
        visualTransformation = if (passwordVisible) VisualTransformation.None else com.r3ap3redit.anisurgex.platform.passwordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    tint = MUTED,
                    modifier = Modifier.size(19.dp),
                )
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = profileFieldColors(),
    )
}

@Composable
private fun MobileProfileAccountDetail(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val pickPfp = com.r3ap3redit.anisurgex.platform.rememberProfileImagePicker(viewModel::onCustomPfpPicked, viewModel::uploadCustomPfp)
    val accountScrollState = rememberScrollState()
    var isHeaderVisible by remember { mutableStateOf(true) }
    var lastScrollOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(accountScrollState) {
        snapshotFlow { accountScrollState.value }
            .distinctUntilChanged()
            .collect { currentOffset ->
                val delta = currentOffset - lastScrollOffset
                if (currentOffset <= 20) {
                    isHeaderVisible = true
                } else if (delta > 8) {
                    isHeaderVisible = false
                } else if (delta < -8) {
                    isHeaderVisible = true
                }
                lastScrollOffset = currentOffset
            }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(BG)
    ) {
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
            IosPageHeader(
                title = "Account",
                subtitle = "Email, photo, and username stay on Anisurge only",
                icon = Icons.Rounded.Person,
                iconColor = settingsIconColor(SettingsTab.Profile),
                onBack = onBack,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(accountScrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .padding(bottom = 120.dp),
        ) {
            if (uiState.userProfile != null) {
                ProfileAccountSection(
                    uiState = uiState,
                    onPickCustomPfp = pickPfp,
                    onUsernameChange = viewModel::setUsernameDraft,
                    onSaveUsername = viewModel::saveUsername,
                    onBioChange = viewModel::setBioDraft,
                    onWebsiteChange = viewModel::setWebsiteDraft,
                    onSaveProfileDetails = viewModel::saveProfileDetails,
                    onCurrentPasswordChange = viewModel::setCurrentPassword,
                    onNewPasswordChange = viewModel::setNewPassword,
                    onConfirmPasswordChange = viewModel::setConfirmPassword,
                    onChangePassword = viewModel::changePassword,
                    onEquipFrame = viewModel::equipShopFrame,
                    onChatProfilePrivacyChange = viewModel::setChatProfilePrivate,
                )
            }
        }
    }
}

// ── Bento Nav Card Component (Dock Frost Liquid Glass UI/UX) ────────────────
@Composable
internal fun BentoSectionHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(AppColors.text.copy(alpha = 0.65f))
        )
        Text(
            text = title.uppercase(),
            color = AppColors.text.copy(alpha = 0.65f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.75.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            AppColors.text.copy(alpha = 0.16f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

@Composable
internal fun BentoNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val cardShape = RoundedCornerShape(20.dp)

    val lift by animateDpAsState(
        targetValue = if (hovered) (-3).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "bento_lift",
    )

    Box(
        modifier = modifier
            .offset(y = lift)
            .shadow(
                elevation = if (hovered) 18.dp else 6.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = 0.50f),
                spotColor = Color.Black.copy(alpha = 0.75f),
            )
            .clip(cardShape)
            .background(if (hovered) DockFrostCardHoverBrush else DockFrostCardBrush)
            .border(
                BorderStroke(
                    1.dp,
                    if (hovered) {
                        Brush.verticalGradient(
                            listOf(
                                iconColor.copy(alpha = 0.85f),
                                AppColors.text.copy(alpha = 0.25f),
                                AppColors.text.copy(alpha = 0.08f),
                                iconColor.copy(alpha = 0.40f),
                            )
                        )
                    } else {
                        DockFrostBorderBrush
                    }
                ),
                cardShape,
            )
            .hoverable(inter)
            .clickable(interactionSource = inter, indication = null, onClick = onClick)
            .padding(18.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Inset Frosted Well for icon (matching dock slot style)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.14f),
                                    AppColors.text.copy(alpha = 0.08f),
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        AppColors.text.copy(alpha = 0.35f),
                                        iconColor.copy(alpha = 0.45f),
                                    )
                                )
                            ),
                            RoundedCornerShape(13.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(21.dp))
                }

                // Frosted glass chevron indicator
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AppColors.text.copy(alpha = if (hovered) 0.18f else 0.08f))
                        .border(0.75.dp, AppColors.text.copy(alpha = if (hovered) 0.30f else 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (hovered) AppColors.text else AppColors.textMuted.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                title,
                color = AppColors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                color = AppColors.text.copy(alpha = 0.60f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

// ── Desktop Bento Dashboard Component (Liquid Glass UI/UX) ──────────────────
@Composable
private fun DesktopBentoDashboard(
    uiState: SettingsUiState,
    onTabSelect: (SettingsTab) -> Unit,
    onOpenAccount: () -> Unit,
    onBuyPremium: () -> Unit,
    onLogout: () -> Unit = {},
    isLoggingOut: Boolean = false,
) {
    val user = uiState.userProfile
    val text = AppColors.text
    val muted = AppColors.textMuted
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ROW 1: Giant Profile Hero Card (Left) + 2x2 Bento Action Tiles (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Profile Hero Card (Liquid Glass Master Slab)
            val heroShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .shadow(
                        elevation = 20.dp,
                        shape = heroShape,
                        ambientColor = Color.Black.copy(alpha = 0.50f),
                        spotColor = Color.Black.copy(alpha = 0.75f),
                    )
                    .clip(heroShape)
                    .background(DockFrostCardBrush)
                    .border(
                        BorderStroke(1.dp, DockFrostBorderBrush),
                        heroShape,
                    )
                    .padding(22.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.r3ap3redit.anisurgex.ui.ProfileAvatar(
                            url = user?.effectiveAvatar,
                            avatarSize = 64.dp,
                            frameUrl = user?.equippedFrameUrl,
                            frameCacheKey = user?.equippedFrameItemId,
                            contentDescription = user?.displayName ?: "User",
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    user?.displayName ?: user?.username ?: "Guest",
                                    color = AppColors.text,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (user?.isPremium == true) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .shadow(4.dp, RoundedCornerShape(6.dp))
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0xFFFBBF24),
                                                        Color(0xFFD97706),
                                                    )
                                                )
                                            )
                                            .border(1.dp, AppColors.text.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text("PRO ✨", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Text(
                                "UID: ${user?.id ?: "guest_user"}",
                                color = AppColors.text.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = onOpenAccount,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.12f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.20f), CircleShape),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Edit Profile", tint = AppColors.text, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Stats Banner (Liquid Glass Inset Well)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .border(
                                BorderStroke(
                                    1.dp,
                                    AppColors.text.copy(alpha = 0.08f)
                                ),
                                RoundedCornerShape(16.dp),
                            )
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Lvl ${user?.level ?: 1}", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Rank Tier", color = AppColors.text.copy(alpha = 0.55f), fontSize = 10.5.sp)
                        }
                        Box(Modifier.width(1.dp).height(20.dp).background(AppColors.text.copy(alpha = 0.12f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${user?.xp ?: 0}", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Total XP", color = AppColors.text.copy(alpha = 0.55f), fontSize = 10.5.sp)
                        }
                        Box(Modifier.width(1.dp).height(20.dp).background(AppColors.text.copy(alpha = 0.12f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${uiState.shopCoins} ฿", color = Color(0xFFF59E0B), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Berries", color = AppColors.text.copy(alpha = 0.55f), fontSize = 10.5.sp)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Action Buttons Row (Liquid Glass Pills)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AppColors.text.copy(alpha = 0.06f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                .clickable { onOpenAccount() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✏ Edit", color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AppColors.text.copy(alpha = 0.04f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.09f), RoundedCornerShape(999.dp))
                                .clickable { onTabSelect(SettingsTab.Shop) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("🛍 Frames", color = AppColors.text.copy(alpha = 0.85f), fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AppColors.text.copy(alpha = 0.04f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.09f), RoundedCornerShape(999.dp))
                                .clickable { onTabSelect(SettingsTab.Level) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("★ Perks", color = AppColors.text.copy(alpha = 0.85f), fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            // Right Block: 2x2 Bento Action Tiles (Store, Berries, Level, Sessions)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoNavCard(
                        title = "Store",
                        subtitle = "Frames & Stickers",
                        icon = Icons.Rounded.ShoppingBag,
                        iconColor = Color(0xFFEC4899),
                        onClick = { onTabSelect(SettingsTab.Shop) },
                        modifier = Modifier.weight(1f),
                    )
                    BentoNavCard(
                        title = "Berries",
                        subtitle = "Balance & Claim",
                        icon = Icons.Rounded.Star,
                        iconColor = Color(0xFFF59E0B),
                        onClick = { onTabSelect(SettingsTab.Berries) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoNavCard(
                        title = "Level",
                        subtitle = "Rank & Leaderboard",
                        icon = Icons.Rounded.EmojiEvents,
                        iconColor = Color(0xFFEAB308),
                        onClick = { onTabSelect(SettingsTab.Level) },
                        modifier = Modifier.weight(1f),
                    )
                    BentoNavCard(
                        title = "Sessions",
                        subtitle = "Active Devices",
                        icon = Icons.Rounded.Devices,
                        iconColor = Color(0xFF8B5CF6),
                        onClick = { onTabSelect(SettingsTab.Sessions) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Section: Streaming & Interface
        BentoSectionHeader("Streaming & Interface")

        // ROW 2: App Settings Bento Row (4 Columns)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Servers",
                subtitle = "Source Priority",
                icon = Icons.Rounded.Dns,
                iconColor = Color(0xFF3B82F6),
                onClick = { onTabSelect(SettingsTab.Servers) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Preferences",
                subtitle = "Playback & Audio",
                icon = Icons.Rounded.Settings,
                iconColor = Color(0xFFA855F7),
                onClick = { onTabSelect(SettingsTab.Preferences) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Appearance",
                subtitle = "Theme & Layout",
                icon = Icons.Rounded.Visibility,
                iconColor = Color(0xFF6366F1),
                onClick = { onTabSelect(SettingsTab.Appearance) },
                modifier = Modifier.weight(1f),
            )
        }

        // Section: Data & Integrations
        BentoSectionHeader("Data & Integrations")

        // ROW 3: Integration & System Bento Row (4 Columns)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Sync",
                subtitle = "MAL & AniList",
                icon = Icons.Rounded.Sync,
                iconColor = Color(0xFF14B8A6),
                onClick = { onTabSelect(SettingsTab.Sync) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Backup",
                subtitle = "Restore & Export",
                icon = Icons.Rounded.Storage,
                iconColor = Color(0xFF0EA5E9),
                onClick = { onTabSelect(SettingsTab.Backup) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Discord",
                subtitle = "Rich Presence",
                icon = Icons.Rounded.Link,
                iconColor = Color(0xFF5865F2),
                onClick = { onTabSelect(SettingsTab.Discord) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Storage",
                subtitle = "Cache & Downloads",
                icon = Icons.Rounded.Storage,
                iconColor = Color(0xFF64748B),
                onClick = { onTabSelect(SettingsTab.Storage) },
                modifier = Modifier.weight(1f),
            )
        }

        // Section: System & Diagnostics
        BentoSectionHeader("System & Diagnostics")

        // ROW 4: Security & Diagnostics Bento Row (4 Columns)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Security",
                subtitle = "App Lock & Password",
                icon = Icons.Rounded.Security,
                iconColor = Color(0xFFEF4444),
                onClick = { onTabSelect(SettingsTab.Security) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Notifications",
                subtitle = "Episode Alerts",
                icon = Icons.Rounded.Notifications,
                iconColor = Color(0xFFF43F5E),
                onClick = { onTabSelect(SettingsTab.Notifications) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Status",
                subtitle = "Service Health",
                icon = Icons.Rounded.Info,
                iconColor = Color(0xFF10B981),
                onClick = { onTabSelect(SettingsTab.Status) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Developer",
                subtitle = "Debug Tools & Logs",
                icon = Icons.Rounded.BugReport,
                iconColor = Color(0xFFE11D48),
                onClick = { onTabSelect(SettingsTab.Developer) },
                modifier = Modifier.weight(1f),
            )
        }

        // ROW 5b: Premium Card — Dock Frost Amber Glass
        val isPremium = uiState.userProfile?.isPremium == true
        val premiumExpiry = uiState.userProfile?.premiumExpiresAt?.substringBefore("T")?.takeIf { it.isNotBlank() }
        val premiumShape = RoundedCornerShape(20.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = premiumShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color(0xFFF59E0B).copy(alpha = 0.25f),
                )
                .clip(premiumShape)
                .background(DockFrostCardBrush)
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFBBF24).copy(alpha = 0.70f),
                                AppColors.text.copy(alpha = 0.25f),
                                Color(0xFFF59E0B).copy(alpha = 0.35f),
                            )
                        )
                    ),
                    premiumShape,
                )
                .then(
                    if (!isPremium) Modifier.clickable(enabled = !uiState.isStartingPremiumCheckout) { onBuyPremium() }
                    else Modifier
                )
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFBBF24).copy(alpha = 0.60f),
                                        Color(0xFFF59E0B).copy(alpha = 0.25f),
                                    )
                                )
                            ),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uiState.isStartingPremiumCheckout) {
                        CircularProgressIndicator(
                            color = Color(0xFFF59E0B),
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isPremium) "Premium Active" else "Upgrade to Premium",
                            color = AppColors.text,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isPremium) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                                    .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("PRO ✨", color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        when {
                            isPremium && premiumExpiry != null -> "Active · Renews $premiumExpiry · Downloads, chat perks & shop discounts enabled"
                            isPremium -> "Downloads, animated profiles, chat perks & shop discounts enabled"
                            else -> "Unlock downloads, animated profiles, chat perks, shop discount & more"
                        },
                        color = AppColors.text.copy(alpha = 0.60f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    if (!isPremium) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Downloads", "Chat", "Shop 10%", "Animated PFP").forEach { benefit ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AppColors.text.copy(alpha = 0.10f))
                                        .border(0.75.dp, AppColors.text.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                ) {
                                    Text(benefit, color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (!isPremium) {
                    Box(
                        modifier = Modifier
                            .shadow(6.dp, RoundedCornerShape(12.dp), spotColor = Color(0xFFF59E0B).copy(alpha = 0.5f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFBBF24),
                                        Color(0xFFF59E0B),
                                    )
                                )
                            )
                            .border(1.dp, AppColors.text.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text("Get Pro", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // ROW 6: Community & Support + Version Info + Logout / Donate (Dock Frost Liquid Glass)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Community & Support wide card (2.5 weight)
            val supportShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .weight(2.5f)
                    .shadow(
                        elevation = 14.dp,
                        shape = supportShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.70f),
                    )
                    .clip(supportShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), supportShape)
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(
                            "Community & Support",
                            color = AppColors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Official updates, feature requests & giveaways",
                            color = AppColors.text.copy(alpha = 0.60f),
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Discord Pill
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF5865F2).copy(alpha = 0.12f))
                                .border(1.dp, Color(0xFF5865F2).copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .clickable { uriHandler.openUri(ANISURGE_DISCORD_URL) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(Res.drawable.ic_discord),
                                        contentDescription = "Discord",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Discord", color = AppColors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF5865F2),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        // Telegram Pill
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF24A1DE).copy(alpha = 0.12f))
                                .border(1.dp, Color(0xFF24A1DE).copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .clickable { uriHandler.openUri(ANISURGE_TELEGRAM_URL) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(Res.drawable.ic_telegram),
                                        contentDescription = "Telegram",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Telegram", color = AppColors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF24A1DE),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Version / App info card
            val versionShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .shadow(
                        elevation = 14.dp,
                        shape = versionShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.70f),
                    )
                    .clip(versionShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), versionShape)
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Text(
                        "Anisurge v$AppVersion",
                        color = AppColors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Build #$AppBuildNumber · ${PlatformName.replaceFirstChar { it.uppercase() }}",
                        color = AppColors.text.copy(alpha = 0.55f),
                        fontSize = 10.5.sp,
                    )
                }
            }

            // Donate card
            val donateShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .shadow(
                        elevation = 14.dp,
                        shape = donateShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.70f),
                    )
                    .clip(donateShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), donateShape)
                    .clickable { uriHandler.openUri("https://mizuki.to/donate") }
                    .padding(16.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF4081).copy(alpha = 0.18f))
                            .border(1.dp, Color(0xFFFF4081).copy(alpha = 0.40f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF4081),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Text("Donate", color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Support Mizuki", color = AppColors.text.copy(alpha = 0.55f), fontSize = 10.5.sp)
                }
            }
        }

        // Logout row (Frosted Crimson Liquid Glass)
        val logoutShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = logoutShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color(0xFFFF3B30).copy(alpha = 0.25f),
                )
                .clip(logoutShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AppColors.surfaceVariant.copy(alpha = 0.85f),
                            AppColors.surfaceVariant.copy(alpha = 0.92f),
                            AppColors.surface.copy(alpha = 0.95f),
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFF3B30).copy(alpha = 0.50f),
                                AppColors.text.copy(alpha = 0.20f),
                                Color(0xFFFF3B30).copy(alpha = 0.30f),
                            )
                        )
                    ),
                    logoutShape,
                )
                .clickable(enabled = !isLoggingOut) { onLogout() }
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF3B30).copy(alpha = 0.18f))
                        .border(1.dp, Color(0xFFFF3B30).copy(alpha = 0.40f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoggingOut) {
                        CircularProgressIndicator(
                            color = Color(0xFFFF3B30),
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            tint = Color(0xFFFF3B30),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column {
                    Text("Logout", color = Color(0xFFFF3B30), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Sign out of your account", color = AppColors.text.copy(alpha = 0.55f), fontSize = 11.5.sp)
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

// ── Profile Tab ──────────────────────────────────────────────────────────────────
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileTab(
    uiState: SettingsUiState,
    onUploadVideo: suspend (com.r3ap3redit.anisurgex.platform.ChatImagePick) -> Result<Unit>,
    onRetry: () -> Unit = {},
    onPickCustomPfp: (com.r3ap3redit.anisurgex.platform.ChatImagePick?) -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onCloseAccount: () -> Unit = {},
    onUsernameChange: (String) -> Unit = {},
    onSaveUsername: () -> Unit = {},
    onBioChange: (String) -> Unit = {},
    onWebsiteChange: (String) -> Unit = {},
    onSaveProfileDetails: () -> Unit = {},
    onCurrentPasswordChange: (String) -> Unit = {},
    onNewPasswordChange: (String) -> Unit = {},
    onConfirmPasswordChange: (String) -> Unit = {},
    onChangePassword: () -> Unit = {},
    onEquipFrame: (com.r3ap3redit.anisurgex.data.models.BffShopItem?) -> Unit = {},
    onChatProfilePrivacyChange: (Boolean) -> Unit = {},
    onBuyPremium: () -> Unit = {},
    onTabSelect: (SettingsTab) -> Unit = {},
    onLogout: () -> Unit = {},
    isLoggingOut: Boolean = false,
) {
    val pickPfp = com.r3ap3redit.anisurgex.platform.rememberProfileImagePicker(onPickCustomPfp, onUploadVideo)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isDesktopBento = maxWidth >= 600.dp
        Column(modifier = Modifier.fillMaxWidth()) {
        if (uiState.isOffline && uiState.userProfile == null) {
            OfflineState(
                onRetry = onRetry,
                isLoading = uiState.isLoadingProfile,
                modifier = Modifier.fillMaxWidth().height(400.dp),
            )
        } else if (uiState.isLoadingProfile && uiState.userProfile == null) {
            // Spinner only on first load — never hide a cached profile for a soft refresh.
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
            }
        } else if (!uiState.isSignedIn || uiState.userProfile == null) {
            // Prefer signed-out CTA over raw BFF host / transport error strings.
            if (uiState.errorMessage != null && uiState.isSignedIn) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.errorMessage, color = MUTED, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.accent,
                                contentColor = AppColors.onAccent,
                            ),
                        ) {
                            Text("Retry")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text("Please log in to view your profile", color = MUTED)
                }
            }
        } else if (uiState.showProfileAccount) {
            ProfileAccountSection(
                uiState = uiState,
                onPickCustomPfp = pickPfp,
                onUsernameChange = onUsernameChange,
                onSaveUsername = onSaveUsername,
                onBioChange = onBioChange,
                onWebsiteChange = onWebsiteChange,
                onSaveProfileDetails = onSaveProfileDetails,
                onCurrentPasswordChange = onCurrentPasswordChange,
                onNewPasswordChange = onNewPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange,
                onChangePassword = onChangePassword,
                onEquipFrame = onEquipFrame,
                onChatProfilePrivacyChange = onChatProfilePrivacyChange,
            )
        } else {
            val user = uiState.userProfile
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isDesktop = maxWidth >= 760.dp
                if (isDesktop) {
                    ModernDesktopProfileDashboard(
                        uiState = uiState,
                        onTabSelect = onTabSelect,
                        onOpenAccount = onOpenAccount,
                        onBuyPremium = onBuyPremium,
                    )
                } else {
                    ModernMobileProfileDashboard(
                        uiState = uiState,
                        onTabSelect = onTabSelect,
                        onOpenAccount = onOpenAccount,
                        onBuyPremium = onBuyPremium,
                    )
                }
            }
            if (!isDesktopBento) {
                SettingCard(
                    title = "Animated frames",
                    description = "Tap a frame to equip — saves instantly for profile and chat",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ProfileFramePickerSection(
                        user = user,
                        ownedFrames = uiState.shopOwned,
                        selectedItemId = user.equippedFrameItemId,
                        isSaving = uiState.isSavingEquippedFrame,
                        isLoadingOwned = uiState.isLoadingOwnedFrames,
                        showChrome = false,
                        onSelectFrame = onEquipFrame,
                    )
                }
            }
            // ════════ XP moved to Level tab ════════
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackingSection(
    uiState: SettingsUiState,
    onConnectMal: () -> Unit,
    onDisconnectMal: () -> Unit,
    onConnectAnilist: () -> Unit,
    onDisconnectAnilist: () -> Unit,
) {
    // MAL Row
    TrackingServiceRow(
        icon = "MAL",
        connected = uiState.malConnected,
        username = uiState.malUsername,
        isLoading = uiState.isConnectingMal,
        onConnect = onConnectMal,
        onDisconnect = onDisconnectMal,
    )
    Spacer(modifier = Modifier.height(12.dp))
    // AniList Row
    TrackingServiceRow(
        icon = "AniList",
        connected = uiState.anilistConnected,
        username = uiState.anilistUsername,
        isLoading = uiState.isConnectingAnilist,
        onConnect = onConnectAnilist,
        onDisconnect = onDisconnectAnilist,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackingServiceRow(
    icon: String,
    connected: Boolean,
    username: String?,
    isLoading: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val brandColor = if (icon.contains("MAL", ignoreCase = true)) Color(0xFF2E51A2) else Color(0xFF02A9FF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(DockFrostCardBrush)
            .border(
                if (connected) {
                    BorderStroke(1.dp, brandColor.copy(alpha = 0.50f))
                } else {
                    BorderStroke(1.dp, DockFrostBorderBrush)
                },
                shape,
            )
            .combinedClickable(
                onClick = { if (!connected && !isLoading) onConnect() },
                onLongClick = { if (connected) onDisconnect() }
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Inset Well for Icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brandColor.copy(alpha = 0.14f))
                        .border(
                            0.75.dp,
                            brandColor.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp),
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = icon.take(2),
                        color = brandColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = icon,
                            color = TEXT,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (connected) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                    .border(0.5.dp, Color(0xFF10B981).copy(alpha = 0.35f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text("CONNECTED", color = Color(0xFF10B981), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = when {
                            isLoading -> "Connecting..."
                            connected -> if (username != null) "@$username" else "Linked"
                            else -> "Tap to connect"
                        },
                        color = MUTED,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    if (connected) {
                        Text(
                            text = "Long press to disconnect",
                            color = Color(0xFFEF4444).copy(alpha = 0.75f),
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = AppColors.text
                )
            } else if (!connected) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AppColors.text.copy(alpha = 0.10f))
                        .border(0.75.dp, AppColors.text.copy(alpha = 0.20f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Connect", color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.15f))
                        .border(0.5.dp, Color(0xFF10B981).copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Connected",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailItem(label: String, value: String) {
    Column {
        Text(label, color = MUTED, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = TEXT, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Mobile Profile Content ───────────────────────────────────────────────────────
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileProfileContent(
    uiState: SettingsUiState,
    onRetry: () -> Unit = {},
    onPickCustomPfp: () -> Unit = {},
    onEquipFrame: (com.r3ap3redit.anisurgex.data.models.BffShopItem?) -> Unit = {},
    onEditProfile: () -> Unit = {},
    onBuyPremium: () -> Unit = {},
    onTabSelect: (SettingsTab) -> Unit = {},
) {
    if (uiState.isOffline && uiState.userProfile == null) {
        OfflineState(
            onRetry = onRetry,
            isLoading = uiState.isLoadingProfile,
            modifier = Modifier.fillMaxWidth().height(400.dp)
        )
    } else if (uiState.isLoadingProfile && uiState.userProfile == null) {
        // First load only — re-entering Settings keeps the cached profile painted.
        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.text)
        }
    } else if (!uiState.isSignedIn || uiState.userProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (uiState.isSignedIn && uiState.errorMessage != null) {
                    Text(uiState.errorMessage, color = MUTED, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onRetry) { Text("Retry") }
                } else {
                    Text("Please log in to view your profile", color = MUTED)
                }
            }
        }
    } else {
        ModernMobileProfileDashboard(
            uiState = uiState,
            onTabSelect = onTabSelect,
            onOpenAccount = onEditProfile,
            onBuyPremium = onBuyPremium,
        )
    }
}


@Composable
private fun VerifiedBadge(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AppColors.text),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Verified",
            tint = Color.Black,
            modifier = Modifier.size(size * 0.65f)
        )
    }
}

@Composable
private fun ProBadge() {
    com.r3ap3redit.anisurgex.ui.ProBadge()
}

@Composable
private fun DiscordRichPresenceTab(
    uiState: SettingsUiState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onStartLogin: () -> Unit,
    onRefreshConnection: () -> Unit,
    onConnectDiscordChannel: () -> Unit,
    onDisconnectDiscordChannel: () -> Unit,
    showPageHeader: Boolean = true,
) {
    val manager = com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager
    val availability = manager.availability
    val loggedIn = manager.isAuthenticated || !uiState.discordToken.isNullOrBlank()
    val connected = loggedIn && uiState.discordRichPresence && availability.supported

    LaunchedEffect(Unit) { onRefreshConnection() }

    Column(modifier = Modifier.fillMaxWidth()) {
        DiscordOptionCard(
            icon = painterResource(Res.drawable.ic_discord),
            title = "Connect for RPC",
            status = if (connected) "RPC connected" else "RPC not connected",
            actionLabel = if (connected) "Disconnect" else "Connect",
            action = if (!loggedIn) onStartLogin else if (connected) onDisconnect else onConnect,
            actionColor = Color(0xFF5865F2),
        )

        Spacer(Modifier.height(12.dp))

        DiscordChannelConnectionCard(
            uiState = uiState,
            onConnect = onConnectDiscordChannel,
            onDisconnect = onDisconnectDiscordChannel,
        )
    }
}

@Composable
private fun DiscordOptionCard(
    icon: Painter,
    title: String,
    status: String,
    actionLabel: String,
    action: () -> Unit,
    actionColor: Color,
) {
    SettingCard(
        title = title,
        description = "Discord desktop app must be running for rich presence",
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(painter = icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(status, color = MUTED, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Button(
                onClick = action,
                colors = ButtonDefaults.buttonColors(containerColor = actionColor),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(actionLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DiscordChannelConnectionCard(
    uiState: SettingsUiState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val connected = uiState.userProfile?.discordConnected == true

    SettingCard(
        title = "Discord channel",
        description = "Roles and account perks on the Anisurge server",
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_discord),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (connected) "Connected" else "Not connected",
                    color = TEXT,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (connected) {
                        uiState.userProfile.discordUsername
                            ?.takeIf { it.isNotBlank() }
                            ?.let { "@$it" }
                            ?: "Account linked"
                    } else {
                        "Link for channel access"
                    },
                    color = MUTED,
                    fontSize = 11.sp,
                )
            }
            Button(
                onClick = if (connected) onDisconnect else onConnect,
                enabled = if (connected) !uiState.isDisconnectingDiscordAccount else !uiState.isConnectingDiscordAccount,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (connected) Color(0xFFE50914) else Color(0xFF5865F2),
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                if (uiState.isConnectingDiscordAccount || uiState.isDisconnectingDiscordAccount) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AppColors.text,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        if (connected) "Disconnect" else "Connect",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectTab(
    uiState: SettingsUiState,
    onConnectReanime: (String, String) -> Unit,
    onDisconnectReanime: () -> Unit,
    onConnectDiscord: () -> Unit,
    onDisconnectDiscord: () -> Unit,
    onRefreshProfile: () -> Unit,
    onSyncLibrary: () -> Unit,
    onImportReanime: () -> Unit,
    onExportReanime: () -> Unit,
    onConnectLunar: () -> Unit,
    onDisconnectLunar: () -> Unit,
    onImportLunar: () -> Unit,
    onExportLunar: () -> Unit,
    showPageHeader: Boolean = true,
) {
    var showConnectReanimeDialog by remember { mutableStateOf(false) }
    var reanimeEmail by remember { mutableStateOf("") }
    var reanimePassword by remember { mutableStateOf("") }

    LaunchedEffect(uiState.userProfile?.reanimeConnected) {
        if (uiState.userProfile?.reanimeConnected == true) {
            showConnectReanimeDialog = false
            reanimeEmail = ""
            reanimePassword = ""
        }
    }

    val focusManager = LocalFocusManager.current
    if (showConnectReanimeDialog) {
        Dialog(
            onDismissRequest = {
                if (!uiState.isConnectingReanime) {
                    focusManager.safeClearFocus(force = true)
                    showConnectReanimeDialog = false
                }
            }
        ) {
            val dialogShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .width(360.dp)
                    .shadow(16.dp, dialogShape, ambientColor = Color.Black.copy(alpha = 0.7f), spotColor = Color.Black.copy(alpha = 0.85f))
                    .clip(dialogShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), dialogShape)
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Connect ReAnime",
                        color = TEXT,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Text(
                        "Enter your ReAnime email/username and password to sync your library.",
                        color = MUTED,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    OutlinedTextField(
                        value = reanimeEmail,
                        onValueChange = { reanimeEmail = it },
                        placeholder = { Text("Email or Username", color = MUTED) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TEXT,
                            unfocusedTextColor = TEXT,
                            focusedBorderColor = BORDER,
                            unfocusedBorderColor = BORDER,
                            cursorColor = AppColors.text,
                        )
                    )

                    OutlinedTextField(
                        value = reanimePassword,
                        onValueChange = { reanimePassword = it },
                        placeholder = { Text("Password", color = MUTED) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                        visualTransformation = com.r3ap3redit.anisurgex.platform.passwordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TEXT,
                            unfocusedTextColor = TEXT,
                            focusedBorderColor = BORDER,
                            unfocusedBorderColor = BORDER,
                            cursorColor = AppColors.text,
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = { showConnectReanimeDialog = false },
                            enabled = !uiState.isConnectingReanime,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MUTED)
                        }

                        Button(
                            onClick = { onConnectReanime(reanimeEmail, reanimePassword) },
                            enabled = !uiState.isConnectingReanime && reanimeEmail.isNotBlank() && reanimePassword.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C4AB6)),
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isConnectingReanime) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Connect", color = AppColors.text)
                            }
                        }
                    }
                }
            }
        }
    }

    val connCardShape = RoundedCornerShape(18.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        // ReAnime Section
        Text(
            "ReAnime",
            color = TEXT,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (uiState.userProfile?.reanimeConnected == true) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ServiceLogo(
                                model = "https://reanime.to/logo.png",
                                fallbackText = "RA",
                                backgroundColor = Color(0xFF6C4AB6),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "ReAnime Account",
                                    color = TEXT,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Connected as @${uiState.userProfile.reanimeUsername ?: uiState.userProfile.username}",
                                    color = MUTED,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Button(
                            onClick = onDisconnectReanime,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isDisconnectingReanime
                        ) {
                            if (uiState.isDisconnectingReanime) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Disconnect", color = AppColors.text, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onImportReanime,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C4AB6)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isLoading && !uiState.isImportingReanime && !uiState.isExportingReanime
                        ) {
                            if (uiState.isImportingReanime) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    "Import",
                                    color = AppColors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Button(
                            onClick = onExportReanime,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C4AB6)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isLoading && !uiState.isImportingReanime && !uiState.isExportingReanime
                        ) {
                            if (uiState.isExportingReanime) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    "Export",
                                    color = AppColors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (uiState.isImportingLunar || uiState.isExportingLunar) {
                        Spacer(modifier = Modifier.height(12.dp))
                        if (uiState.lunarSyncTotal > 0) {
                            val progress =
                                (uiState.lunarSyncCurrent.toFloat() / uiState.lunarSyncTotal.toFloat()).coerceIn(
                                    0f,
                                    1f
                                )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF2196F3),
                                trackColor = AppColors.text.copy(alpha = 0.08f),
                            )
                            Text(
                                text = "${uiState.lunarSyncCurrent} / ${uiState.lunarSyncTotal}",
                                color = MUTED,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF2196F3),
                                trackColor = AppColors.text.copy(alpha = 0.08f),
                            )
                        }
                        uiState.lunarSyncDetail?.trim()?.takeIf { it.isNotEmpty() }?.let { detail ->
                            Text(
                                detail,
                                color = AppColors.text.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .clickable { showConnectReanimeDialog = true }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ServiceLogo(
                            model = "https://reanime.to/logo.png",
                            fallbackText = "RA",
                            backgroundColor = BG_HOVER,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "ReAnime Account",
                                color = TEXT,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Not connected", color = MUTED, fontSize = 12.sp)
                        }
                    }
                    Text("Connect", color = Color(0xFFBF80FF), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Discord",
            color = TEXT,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (uiState.userProfile?.discordConnected == true) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ServiceLogo(
                                model = null,
                                fallbackText = "D",
                                backgroundColor = Color(0xFF5865F2),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Discord Account",
                                    color = TEXT,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Connected${
                                        uiState.userProfile.discordUsername?.takeIf { it.isNotBlank() }
                                            ?.let { " as @$it" } ?: ""
                                    }",
                                    color = MUTED,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Button(
                            onClick = onDisconnectDiscord,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isDisconnectingDiscordAccount
                        ) {
                            if (uiState.isDisconnectingDiscordAccount) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Disconnect", color = AppColors.text, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onRefreshProfile,
                        enabled = !uiState.isLoadingProfile,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Refresh connection", color = TEXT)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .clickable { if (!uiState.isConnectingDiscordAccount) onConnectDiscord() }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceLogo(
                            model = null,
                            fallbackText = "D",
                            backgroundColor = BG_HOVER,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Discord Account",
                                color = TEXT,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Link Discord for server roles and account perks",
                                color = MUTED,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    if (uiState.isConnectingDiscordAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.text,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Connect",
                            color = Color(0xFF5865F2),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // LunarAnime Section
        Text(
            "LunarAnime",
            color = TEXT,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (uiState.lunarConnected) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ServiceLogo(
                                model = null,
                                fallbackText = "LA",
                                backgroundColor = Color(0xFF2196F3),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "LunarAnime Account",
                                    color = TEXT,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Connected as @${uiState.lunarUsername ?: "User"}",
                                    color = MUTED,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Button(
                            onClick = onDisconnectLunar,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isConnectingLunar
                        ) {
                            if (uiState.isConnectingLunar) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Disconnect", color = AppColors.text, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onImportLunar,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isImportingLunar && !uiState.isExportingLunar
                        ) {
                            if (uiState.isImportingLunar) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    "Import",
                                    color = AppColors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Button(
                            onClick = onExportLunar,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !uiState.isImportingLunar && !uiState.isExportingLunar
                        ) {
                            if (uiState.isExportingLunar) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AppColors.text,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    "Export",
                                    color = AppColors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, connCardShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .clip(connCardShape)
                    .background(DockFrostCardBrush)
                    .border(BorderStroke(1.dp, DockFrostBorderBrush), connCardShape)
                    .clickable { if (!uiState.isConnectingLunar) onConnectLunar() }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ServiceLogo(
                            model = null,
                            fallbackText = "LA",
                            backgroundColor = BG_HOVER,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "LunarAnime Account",
                                color = TEXT,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Not connected", color = MUTED, fontSize = 12.sp)
                        }
                    }
                    if (uiState.isConnectingLunar) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.text,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Connect",
                            color = Color(0xFF2196F3),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceLogo(
    model: String?,
    fallbackText: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor.copy(alpha = 0.18f))
            .border(0.8.dp, backgroundColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!model.isNullOrBlank()) {
            var isError by remember { mutableStateOf(false) }
            if (!isError) {
                AsyncImage(
                    model = model,
                    contentDescription = fallbackText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { isError = true }
                )
            } else {
                Text(fallbackText, color = AppColors.text, fontWeight = FontWeight.Bold)
            }
        } else {
            Text(fallbackText, color = AppColors.text, fontWeight = FontWeight.Bold)
        }
    }
}
