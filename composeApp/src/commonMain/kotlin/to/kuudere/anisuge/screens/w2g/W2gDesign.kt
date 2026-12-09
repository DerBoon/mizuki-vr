package com.r3ap3redit.anisurgex.screens.w2g

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.screens.settings.DockFrostBorderBrush
import com.r3ap3redit.anisurgex.screens.settings.DockFrostCardBrush
import com.r3ap3redit.anisurgex.screens.settings.SettingsRowDivider
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar

/*
 * Surge2Gether · shared UI vocabulary
 *
 * Deliberately built on the app's existing design language rather than a new one:
 *  - colours resolve through AppColors so every theme (Amoled, Purple, Ocean, Light…) works
 *  - containers use the Dock Frost glass card from SettingsScreen
 *  - player/sheet chrome uses mizukiGlass + MizukiSheetHeader + MizukiSegmentedSelector
 *  - typography follows the app scale: 18-21sp Bold headers, 14sp SemiBold rows,
 *    13sp body, 12sp captions, 11sp meta
 */

/*
 * ── Liquid Frosted Obsidian tokens ────────────────────────────────────────────────
 *
 * Ported 1:1 from `mizuki-w2g-design/styles.css` `:root`. These are intentionally
 * literal rather than AppColors-derived: the spec mandates a fixed OLED-black glass
 * palette with amber/emerald/cyan accents and "zero generic purple", so the surface
 * must not drift with the user's theme.
 */

// Core surfaces
internal val W2Oled = Color(0xFF000000)                 // --bg-oled
internal val W2SurfaceDim = Color(0xD90B0C10)           // --bg-surface-dim    .85
internal val W2SurfaceCard = Color(0xB812141A)          // --bg-surface-card   .72

// Glass fills
internal val W2GlassBase = Color(0x0FFFFFFF)            // .06
internal val W2GlassCard = Color(0x14FFFFFF)            // .08
internal val W2GlassElevated = Color(0x1FFFFFFF)        // .12
internal val W2GlassHover = Color(0x24FFFFFF)           // .14
internal val W2GlassActive = Color(0x38F59E0B)          // amber .22

// Specular optics
internal val W2BorderSubtle = Color(0x14FFFFFF)         // .08
internal val W2BorderRegular = Color(0x21FFFFFF)        // .13
internal val W2BorderHighlight = Color(0x3DFFFFFF)      // .24
internal val W2BorderAmber = Color(0x73F59E0B)          // .45
internal val W2BorderEmerald = Color(0x7310B981)        // .45
internal val W2InnerHighlight = Color(0x29FFFFFF)       // inset 0 1px 0 rgba(255,255,255,.16)

// Accents — amber primary/host, emerald live, cyan sync, crimson danger
internal val W2Amber = Color(0xFFF59E0B)
internal val W2AmberLight = Color(0xFFFBBF24)
internal val W2AmberGlass = Color(0x29F59E0B)
internal val W2Emerald = Color(0xFF10B981)
internal val W2EmeraldLight = Color(0xFF34D399)
internal val W2EmeraldGlass = Color(0x2910B981)
internal val W2Cyan = Color(0xFF06B6D4)
internal val W2CyanLight = Color(0xFF22D3EE)
internal val W2Crimson = Color(0xFFEF4444)

// Typography
internal val W2Text = Color(0xFFFFFFFF)                 // --text-primary
internal val W2Muted = Color(0xFF94A3B8)                // --text-secondary
internal val W2Dim = Color(0xFF64748B)                  // --text-muted
internal val W2Disabled = Color(0xFF475569)             // --text-disabled
internal val W2OnBright = Color(0xFF09090B)             // --text-on-bright

// Semantic aliases used across the feature
internal val W2Accent = W2Amber
internal val W2OnAccent = W2OnBright
internal val W2Border = W2BorderRegular
internal val W2Surface = W2SurfaceCard
internal val W2SurfaceHi = W2GlassElevated
internal val W2Error = W2Crimson
internal val W2Glass = W2GlassCard
internal val W2GlassStrong = W2GlassHover
internal val W2GlassBorder = W2BorderRegular
internal val W2OnGlass = W2Text
internal val W2Live = W2Emerald
internal val W2Host = W2Amber
internal val W2Sync = W2Cyan
internal val W2Cinema = W2Oled
internal val W2Tile = W2SurfaceCard

// ── Shapes & metrics ──────────────────────────────────────────────────────────────
internal val W2RadiusSm = RoundedCornerShape(8.dp)
internal val W2RadiusMd = RoundedCornerShape(12.dp)
internal val W2RadiusLg = RoundedCornerShape(16.dp)
internal val W2RadiusXl = RoundedCornerShape(20.dp)
internal val W2Radius2Xl = RoundedCornerShape(26.dp)

internal val W2CardShape = W2RadiusLg
internal val W2FieldShape = W2RadiusMd
internal val W2PillShape = RoundedCornerShape(999.dp)
internal val W2BadgeShape = W2RadiusSm
internal val W2TouchTarget = 44.dp
internal val W2ContentMax = 740.dp

/**
 * Liquid glass surface: frosted obsidian fill plus a specular rim.
 *
 * Compose has no inset box-shadow, so the spec's
 * `1px solid rgba(255,255,255,.13)` + `inset 0 1px 0 rgba(255,255,255,.16)`
 * is approximated with a vertical gradient border — bright at the top edge,
 * falling away toward the bottom, which reads as the same refraction highlight.
 */
@Composable
internal fun Modifier.w2gGlass(
    shape: RoundedCornerShape = W2CardShape,
    fill: Color = W2SurfaceCard,
    tint: Color? = null,
): Modifier = this
    .clip(shape)
    .background(fill)
    .border(
        BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    tint?.copy(alpha = 0.45f) ?: W2InnerHighlight,
                    tint?.copy(alpha = 0.18f) ?: W2BorderRegular,
                    W2BorderSubtle,
                ),
            ),
        ),
        shape,
    )

/** Dock Frost glass card — the app's standard grouped container. */
@Composable
internal fun W2gCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    shape: RoundedCornerShape = W2CardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // PERF: desktop-only shadow. See W2gLobbyRoomCard — per-item elevation is
            // the expensive part on Android, and the specular rim reads fine without it.
            .let {
                if (isDesktopPlatform) {
                    it.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.60f),
                        spotColor = Color.Black.copy(alpha = 0.60f),
                    )
                } else it
            }
            .w2gGlass(shape)
            .padding(padding),
        content = content,
    )
}

/** Section header: accent glyph + 13sp SemiBold label, same as the settings tabs. */
@Composable
internal fun W2gSectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = W2Accent, modifier = Modifier.size(16.dp))
        Text(
            title,
            color = W2Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** 32dp tinted icon badge used at the leading edge of rows. */
@Composable
internal fun W2gIconBadge(
    icon: ImageVector,
    color: Color = W2Accent,
    size: Dp = 32.dp,
    iconSize: Dp = 17.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(W2BadgeShape)
            .background(color.copy(alpha = 0.14f))
            .border(0.8.dp, color.copy(alpha = 0.28f), W2BadgeShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
    }
}

/** Standard row inside a [W2gCard]: badge · title/subtitle · trailing. */
@Composable
internal fun W2gRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = W2Accent,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    titleColor: Color = W2Text,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (onClick != null) it.clip(W2FieldShape).clickable(interaction, null, onClick = onClick) else it
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            icon != null -> {
                W2gIconBadge(icon, iconColor)
                Spacer(Modifier.width(12.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = titleColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = W2Muted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(6.dp))
            Icon(
                W2gIcons.ChevronRight,
                contentDescription = null,
                tint = W2Dim,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Hairline divider between rows — reuses the settings divider for pixel parity. */
@Composable
internal fun W2gRowDivider(modifier: Modifier = Modifier) = SettingsRowDivider(modifier)

/** Primary CTA: accent filled, 48dp, radius 10, 15sp SemiBold. */
@Composable
internal fun W2gPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(height),
        shape = W2FieldShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = W2Accent,
            contentColor = W2OnAccent,
            disabledContainerColor = W2Accent.copy(alpha = 0.35f),
            disabledContentColor = W2OnAccent.copy(alpha = 0.55f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = W2OnAccent,
            )
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Secondary: outlined, 44dp, 13sp Medium, accent glyph. */
@Composable
internal fun W2gSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = W2FieldShape,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = W2Text,
            disabledContentColor = W2Dim,
        ),
        border = BorderStroke(1.dp, W2Border),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = W2Accent)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

/** Destructive: outlined error. */
@Composable
internal fun W2gDangerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(48.dp),
        shape = W2FieldShape,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = W2Error,
            disabledContentColor = W2Error.copy(alpha = 0.4f),
        ),
        border = BorderStroke(
            1.dp,
            if (enabled) W2Error.copy(alpha = 0.55f) else W2Error.copy(alpha = 0.2f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = W2Error)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

/** Frosted circular icon button — the app's chrome control (38dp bar, 36dp action). */
@Composable
internal fun W2gGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    active: Boolean = false,
    tint: Color = W2OnGlass,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "w2gIconScale",
    )
    val bg = when {
        active -> W2Accent.copy(alpha = 0.18f)
        pressed || hovered -> W2GlassStrong
        else -> W2Glass
    }
    val borderColor = if (active) W2Accent.copy(alpha = 0.45f) else W2GlassBorder

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .hoverable(interaction),
        interactionSource = interaction,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) W2Accent else tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Glass top bar used by secondary screens (Continue Watching pattern). */
@Composable
internal fun W2gGlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    applyStatusBarPadding: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val wide = isDesktopPlatform
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.surface.copy(alpha = 0.92f),
                        AppColors.surface.copy(alpha = 0.70f),
                    ),
                ),
            )
            .let { if (applyStatusBarPadding) it.statusBarsPadding() else it }
            .padding(
                start = if (wide) 32.dp else 16.dp,
                end = if (wide) 96.dp else 16.dp,
                top = 10.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            W2gGlassIconButton(
                icon = W2gIcons.Back,
                contentDescription = "Back",
                onClick = onBack,
                size = 38.dp,
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = W2Text,
                fontSize = if (wide) 21.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = W2Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actions != null) {
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions,
            )
        }
    }
}

/** Status pill: 6dp dot + 11sp Medium label, glass fill. */
@Composable
internal fun W2gStatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    pulse: Boolean = false,
    showDot: Boolean = true,
) {
    val dotAlpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "w2gPulse")
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "w2gPulseAlpha",
        ).value
    } else 1f

    Row(
        modifier = modifier
            .clip(W2PillShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.32f), W2PillShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showDot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color.copy(alpha = dotAlpha)))
        }
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Neutral meta pill (counts, codes). */
@Composable
internal fun W2gMetaPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(W2PillShape)
            .background(W2Glass)
            .border(1.dp, W2GlassBorder, W2PillShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = W2Muted, modifier = Modifier.size(12.dp))
        Text(text, color = W2Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Search field: pill OutlinedTextField with Mizuki glass colours. */
@Composable
internal fun W2gSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 48.dp),
        placeholder = { Text(placeholder, color = W2Dim, fontSize = 13.sp) },
        leadingIcon = {
            Icon(W2gIcons.Search, null, tint = W2Muted, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(W2gIcons.Clear, "Clear", tint = W2Muted, modifier = Modifier.size(18.dp))
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MizukiPlayerTokens.BorderBright,
            unfocusedBorderColor = MizukiPlayerTokens.Border,
            focusedContainerColor = MizukiPlayerTokens.GlassLight,
            unfocusedContainerColor = MizukiPlayerTokens.GlassLight,
            focusedTextColor = W2Text,
            unfocusedTextColor = W2Text,
            cursorColor = W2Accent,
        ),
        textStyle = TextStyle(fontSize = 14.sp),
        shape = RoundedCornerShape(50),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
    )
}

/** Inline glass text field for short values (room name, code, episode). */
@Composable
internal fun W2gInlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    monospace: Boolean = false,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(W2FieldShape)
            .background(W2Glass)
            .border(1.dp, W2GlassBorder, W2FieldShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = W2Text,
                fontSize = 14.sp,
                textAlign = textAlign,
                fontFamily = if (monospace) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                letterSpacing = if (monospace) 1.sp else 0.sp,
            ),
            cursorBrush = SolidColor(W2Accent),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = W2Dim,
                        fontSize = 14.sp,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                inner()
            },
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Glass − / + stepper. */
@Composable
internal fun W2gStepper(
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
) {
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(W2FieldShape)
            .background(W2Glass)
            .border(1.dp, W2GlassBorder, W2FieldShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(36.dp)
                .clickable(enabled = canDecrement, onClick = onDecrement),
            contentAlignment = Alignment.Center,
        ) {
            Text("−", color = if (canDecrement) W2Text else W2Dim, fontSize = 18.sp)
        }
        Box(Modifier.width(1.dp).height(16.dp).background(W2GlassBorder))
        Text(
            value,
            color = W2Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 34.dp),
        )
        Box(Modifier.width(1.dp).height(16.dp).background(W2GlassBorder))
        Box(
            Modifier
                .fillMaxHeight()
                .width(36.dp)
                .clickable(enabled = canIncrement, onClick = onIncrement),
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = if (canIncrement) W2Text else W2Dim, fontSize = 17.sp)
        }
    }
}

/** Empty / placeholder state inside a glass card. */
@Composable
internal fun W2gEmptyCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    iconTint: Color = W2Accent,
    action: (@Composable () -> Unit)? = null,
) {
    W2gCard(
        modifier = modifier,
        padding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconTint.copy(alpha = 0.12f))
                    .border(1.dp, iconTint.copy(alpha = 0.26f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                title,
                color = W2Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                color = W2Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(20.dp))
                action()
            }
        }
    }
}

/** Glass panel surface for the chat sidebar / room rail. */
@Composable
internal fun Modifier.w2gGlassPanel(shape: RoundedCornerShape = RoundedCornerShape(20.dp)): Modifier =
    this.mizukiGlass(shape)

/**
 * Compact control chip — the workhorse of the player control bar.
 * 34dp tall so a row of them clears the 44dp touch guidance with padding.
 */
@Composable
internal fun W2gChip(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    active: Boolean = false,
    tint: Color = W2Accent,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        active -> tint.copy(alpha = 0.18f)
        pressed || hovered -> W2GlassStrong
        else -> W2Glass
    }
    val borderColor = if (active) tint.copy(alpha = 0.45f) else W2GlassBorder

    Row(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(W2FieldShape)
            .background(bg)
            .border(1.dp, borderColor, W2FieldShape)
            .let {
                if (onClick != null) it.hoverable(interaction).clickable(interaction, null, enabled = enabled, onClick = onClick) else it
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) tint else W2Muted,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            label,
            color = if (active) tint else W2Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        if (value != null) {
            Text(
                value,
                color = W2Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 110.dp),
            )
        }
        if (showChevron) {
            Icon(
                W2gIcons.ChevronDown,
                contentDescription = null,
                tint = W2Dim,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

/** Overlapping avatar stack with a +N overflow bubble. */
@Composable
internal fun W2gAvatarStack(
    avatars: List<Pair<String?, String?>>,
    modifier: Modifier = Modifier,
    max: Int = 4,
    size: Dp = 28.dp,
    hostIndex: Int = -1,
) {
    val shown = avatars.take(max)
    val overflow = (avatars.size - shown.size).coerceAtLeast(0)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-9).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEachIndexed { index, (url, name) ->
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(AppColors.surface)
                    .border(
                        1.5.dp,
                        if (index == hostIndex) W2Host else AppColors.surface,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ProfileAvatar(
                    url = url,
                    avatarSize = size - 3.dp,
                    contentDescription = name,
                    playVideo = false,
                    animateFrames = false,
                )
            }
        }
        if (overflow > 0) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(W2GlassStrong)
                    .border(1.5.dp, AppColors.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "+$overflow",
                    color = W2Text,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * Blurred "Coming Soon" veil for features whose backend doesn't exist yet.
 *
 * W2G has three host actions (make host, mute, remove) and a "host controls
 * playback" switch with no server support at all — no endpoint, no WS message
 * type, no column. Previously they silently posted a chat message and looked
 * like they worked. This keeps them visible but unmistakably inert.
 *
 * `Modifier.blur` is a no-op below Android 12, so the veil also dims and a
 * scrim carries the label — it reads as disabled on every platform.
 */
@Composable
internal fun W2gComingSoon(
    modifier: Modifier = Modifier,
    label: String = "Coming Soon",
    note: String? = null,
    blurRadius: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        Box(
            Modifier
                .blur(blurRadius)
                .graphicsLayer { alpha = 0.45f },
        ) {
            content()
        }

        // Consume every gesture so nothing underneath can be triggered.
        Box(
            Modifier
                .matchParentSize()
                .clip(W2CardShape)
                .background(AppColors.background.copy(alpha = 0.28f))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    label,
                    color = W2Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier
                        .clip(W2PillShape)
                        .background(AppColors.surface.copy(alpha = 0.92f))
                        .border(1.dp, W2Accent.copy(alpha = 0.45f), W2PillShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
                if (note != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        note,
                        color = W2Muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Connection-loss banner with a real recovery action.
 *
 * The socket backoff loop can't recover by itself (the server drops membership on
 * close), so showing "Reconnecting…" is a lie. This offers an explicit Rejoin.
 */
@Composable
internal fun W2gDisconnectedBanner(
    onRejoin: () -> Unit,
    modifier: Modifier = Modifier,
    isRejoining: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(W2FieldShape)
            .background(W2Error.copy(alpha = 0.12f))
            .border(1.dp, W2Error.copy(alpha = 0.32f), W2FieldShape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(W2Error))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (isRejoining) "Rejoining…" else "Disconnected",
                color = W2Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "You left the room when the connection dropped.",
                color = W2Muted,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        W2gChip(
            label = if (isRejoining) "Rejoining" else "Rejoin",
            active = true,
            enabled = !isRejoining,
            onClick = onRejoin,
        )
    }
}

/**
 * iOS-flavoured icon set for every W2G surface.
 *
 * Material's **Rounded** theme is the closest match to SF Symbols, so cards, chips
 * and tiles pull from here rather than mixing Filled and Outlined glyphs. Swap the
 * theme in one place to restyle the whole feature.
 */
internal object W2gIcons {
    val Back = Icons.AutoMirrored.Rounded.ArrowBack
    val ChevronRight = Icons.AutoMirrored.Rounded.KeyboardArrowRight
    val ChevronDown = Icons.Rounded.KeyboardArrowDown
    val Close = Icons.Rounded.Close
    val Check = Icons.Rounded.Check
    val Add = Icons.Rounded.Add
    val Search = Icons.Rounded.Search
    val Clear = Icons.Rounded.Clear

    val Tv = Icons.Rounded.Tv
    val Play = Icons.Rounded.PlayArrow
    val Group = Icons.Rounded.Group
    val PersonAdd = Icons.Rounded.PersonAdd
    val Lock = Icons.Rounded.Lock
    val Link = Icons.Rounded.Link
    val Copy = Icons.Rounded.ContentCopy

    val Chat = Icons.Rounded.ChatBubbleOutline
    val Send = Icons.AutoMirrored.Rounded.Send
    val Sticker = Icons.Rounded.EmojiEmotions
    val More = Icons.Rounded.MoreHoriz

    val Shield = Icons.Rounded.Shield
    val Visible = Icons.Rounded.Visibility
    val Hidden = Icons.Rounded.VisibilityOff
}

/**
 * Episode selector grid, per the design spec's "1..24 episode selector grid".
 *
 * Replaces free-text episode entry, which had no validation and no idea how many
 * episodes existed. Long-running series are paged into blocks so the grid stays
 * usable at 1000+ episodes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun W2gEpisodeGrid(
    total: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val page = 60
    val pageCount = if (total > 0) ((total - 1) / page) + 1 else 1
    var rangeStart by remember(total) {
        mutableStateOf(((selected - 1).coerceAtLeast(0) / page) * page + 1)
    }
    // Follow the selection if it moves outside the visible block (e.g. ± stepper).
    LaunchedEffect(selected) {
        val blockStart = ((selected - 1).coerceAtLeast(0) / page) * page + 1
        if (blockStart != rangeStart) rangeStart = blockStart
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pageCount > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                (0 until pageCount).forEach { index ->
                    val start = index * page + 1
                    val end = (start + page - 1).coerceAtMost(total)
                    val active = start == rangeStart
                    Box(
                        Modifier
                            .clip(W2FieldShape)
                            .background(if (active) W2Accent.copy(alpha = 0.18f) else W2Glass)
                            .border(
                                1.dp,
                                if (active) W2Accent.copy(alpha = 0.45f) else W2GlassBorder,
                                W2FieldShape,
                            )
                            .clickable { rangeStart = start }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$start–$end",
                            color = if (active) W2Accent else W2Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        val last = (rangeStart + page - 1).coerceAtMost(if (total > 0) total else rangeStart + page - 1)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            (rangeStart..last).forEach { episode ->
                val isSelected = episode == selected
                Box(
                    Modifier
                        .widthIn(min = 44.dp)
                        .height(36.dp)
                        .clip(W2FieldShape)
                        .background(if (isSelected) W2Accent else W2Glass)
                        .border(
                            1.dp,
                            if (isSelected) W2Accent else W2GlassBorder,
                            W2FieldShape,
                        )
                        .clickable { onSelect(episode) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$episode",
                        color = if (isSelected) W2OnAccent else W2Text,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/*
 * ── Lobby room card (SPECIFICATION.md §1) ─────────────────────────────────────────
 *
 * Anatomy required by the spec:
 *   16:9 banner + bottom vignette · live badge with pulsing dot and episode ·
 *   locked badge · host avatar ring + crown + username · member count pill ·
 *   metadata pills (quality / audio / sync mode) · Play or Unlock CTA.
 */

/** Small frosted metadata pill used along the bottom of a room card. */
@Composable
internal fun W2gSpecPill(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(W2PillShape)
            .background(if (tint != null) tint.copy(alpha = 0.16f) else W2GlassBase)
            .border(1.dp, tint?.copy(alpha = 0.45f) ?: W2BorderSubtle, W2PillShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint ?: W2Dim, modifier = Modifier.size(11.dp))
        }
        Text(
            text,
            color = tint ?: W2Muted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            maxLines = 1,
        )
    }
}

/**
 * Live badge: emerald dot plus the current episode.
 *
 * PERF: deliberately **not** animated. This renders once per room card, and an
 * infinite transition per list item keeps Compose's frame clock running forever —
 * the whole lobby redraws at display rate even when idle, which tanked scrolling on
 * mid-range Android. The single pulsing indicator in the lobby header carries the
 * "live" signal for the screen; per-row pulses were noise as well as cost.
 */
@Composable
internal fun W2gLiveBadge(
    episodeLabel: String?,
    modifier: Modifier = Modifier,
) {
    val dot = 1f
    Row(
        modifier = modifier
            .clip(W2PillShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, W2BorderEmerald, W2PillShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(W2Emerald.copy(alpha = dot)))
        Text(
            buildString {
                append("LIVE")
                if (!episodeLabel.isNullOrBlank()) append(" • $episodeLabel")
            },
            color = W2EmeraldLight,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

/** Host identity: avatar with amber ring and a crown. */
@Composable
internal fun W2gHostChip(
    hostName: String?,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .border(1.5.dp, W2Amber, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ProfileAvatar(
                url = avatarUrl,
                avatarSize = 22.dp,
                contentDescription = hostName,
                playVideo = false,
                animateFrames = false,
            )
        }
        Text("♛", color = W2AmberLight, fontSize = 11.sp)
        Text(
            hostName?.takeIf { it.isNotBlank() } ?: "Host",
            color = W2AmberLight,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 130.dp),
        )
    }
}

/**
 * Full lobby room card. Banner on top, identity and metadata below, CTA on the
 * right — "Play" for open rooms, "Unlock" when a passcode is set.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun W2gLobbyRoomCard(
    roomName: String,
    posterUrl: String?,
    animeTitle: String?,
    episodeLabel: String?,
    hostName: String?,
    hostAvatarUrl: String?,
    watching: Int,
    isPrivate: Boolean,
    quality: String?,
    audio: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val lifted = hovered || pressed

    Column(
        modifier = modifier
            .fillMaxWidth()
            // PERF: elevation shadows force an extra render layer per item, which is
            // costly for a scrolling list of image-backed cards. The glass rim already
            // separates cards, so the shadow is desktop-only — and the hover-driven
            // elevation change (which re-rendered the shadow on every hover) is gone.
            .let {
                if (isDesktopPlatform) {
                    it.shadow(
                        elevation = 12.dp,
                        shape = W2RadiusXl,
                        ambientColor = Color.Black.copy(alpha = 0.60f),
                        spotColor = Color.Black.copy(alpha = 0.72f),
                    )
                } else it
            }
            .w2gGlass(W2RadiusXl, tint = if (lifted) W2Amber else null)
            .then(if (isDesktopPlatform) Modifier.hoverable(interaction) else Modifier)
            .clickable(interaction, null, onClick = onClick),
    ) {
        // ── 16:9 banner with bottom vignette ─────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(W2SurfaceDim),
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = animeTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    W2gIcons.Tv,
                    null,
                    tint = W2Dim,
                    modifier = Modifier.align(Alignment.Center).size(34.dp),
                )
            }

            // Vignette fade into the card body
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.35f to Color.Transparent,
                            1f to Color(0xF212141A),
                        ),
                    ),
            )

            W2gLiveBadge(
                episodeLabel = episodeLabel,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            )

            if (isPrivate) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(W2PillShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, W2BorderAmber, W2PillShape)
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(W2gIcons.Lock, "Passcode", tint = W2AmberLight, modifier = Modifier.size(10.dp))
                    Text(
                        "LOCKED",
                        color = W2AmberLight,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                    )
                }
            }

            // Anime title sits over the vignette
            if (!animeTitle.isNullOrBlank()) {
                Text(
                    animeTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                )
            }
        }

        // ── Body ─────────────────────────────────────────────────────────────────
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        roomName,
                        color = W2Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    W2gHostChip(hostName = hostName, avatarUrl = hostAvatarUrl)
                }

                Spacer(Modifier.width(12.dp))

                // Play / Unlock CTA
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(W2PillShape)
                        .background(if (lifted) W2Amber else W2AmberGlass)
                        .border(1.dp, W2BorderAmber, W2PillShape)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (isPrivate) W2gIcons.Lock else W2gIcons.Play,
                        null,
                        tint = if (lifted) W2OnBright else W2AmberLight,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        if (isPrivate) "Unlock" else "Play",
                        color = if (lifted) W2OnBright else W2AmberLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Metadata pills: watchers, quality, audio, sync mode
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                W2gSpecPill(
                    text = "$watching Watching",
                    tint = W2Emerald,
                    icon = W2gIcons.Group,
                )
                quality?.takeIf { it.isNotBlank() }?.let { W2gSpecPill(it.uppercase()) }
                audio?.takeIf { it.isNotBlank() }?.let {
                    W2gSpecPill(if (it.equals("dub", true)) "ENG Dub" else "JPN Sub")
                }
                W2gSpecPill(text = "Strict Host", tint = W2Cyan)
            }
        }
    }
}

/** Monospace invite-code entry used by the lobby capsule and the passcode dialog. */
@Composable
internal fun W2gCodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "ENTER 6-DIGIT ROOM CODE",
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = W2Text,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
        ),
        cursorBrush = SolidColor(W2Amber),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Go,
        ),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    color = W2Dim,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
            }
            inner()
        },
    )
}

/**
 * Passcode dialog — 24dp obsidian, with the spec's shake-error animation.
 * The shake re-fires whenever a new error arrives, so repeated wrong attempts
 * each get feedback rather than only the first.
 */
@Composable
internal fun W2gPasscodeDialog(
    roomName: String,
    password: String,
    onPasswordChange: (String) -> Unit,
    error: String?,
    isJoining: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var shakeKey by remember { mutableStateOf(0) }
    LaunchedEffect(error) { if (error != null) shakeKey++ }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0) {
            shake.snapTo(0f)
            shake.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    0f at 0
                    -12f at 60
                    10f at 120
                    -8f at 190
                    6f at 260
                    -3f at 330
                    0f at 420
                },
            )
        }
    }

    Dialog(onDismissRequest = { if (!isJoining) onDismiss() }) {
        Column(
            modifier = Modifier
                .offset(x = shake.value.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .w2gGlass(RoundedCornerShape(24.dp), fill = W2SurfaceDim)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(W2AmberGlass)
                    .border(1.dp, W2BorderAmber, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(W2gIcons.Lock, null, tint = W2AmberLight, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Enter Passcode",
                color = W2Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "\"$roomName\" is locked.",
                color = W2Muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .w2gGlass(
                        W2PillShape,
                        fill = W2GlassBase,
                        tint = if (error != null) W2Crimson else null,
                    )
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = W2Text,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = 4.sp,
                    ),
                    cursorBrush = SolidColor(W2Amber),
                    visualTransformation = com.r3ap3redit.anisurgex.platform.passwordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = com.r3ap3redit.anisurgex.platform.passwordKeyboardType,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (password.isEmpty()) {
                            Text(
                                "••••••",
                                color = W2Dim,
                                fontSize = 15.sp,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        inner()
                    },
                )
            }
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = W2Crimson, fontSize = 12.5.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(W2PillShape)
                        .background(W2GlassCard)
                        .border(1.dp, W2BorderSubtle, W2PillShape)
                        .clickable(enabled = !isJoining, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", color = W2Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(W2PillShape)
                        .background(Brush.horizontalGradient(listOf(W2AmberLight, W2Amber)))
                        .clickable(enabled = !isJoining, onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (isJoining) "Joining…" else "Unlock",
                        color = W2OnBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
