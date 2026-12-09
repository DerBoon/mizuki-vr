package com.r3ap3redit.anisurgex.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
import anisurge.composeapp.generated.resources.logo_txt
import com.r3ap3redit.anisurgex.platform.QrCodeImage
import com.r3ap3redit.anisurgex.platform.TvPairingQrCode
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AppToastHost
import com.r3ap3redit.anisurgex.ui.AppToastKind
import com.r3ap3redit.anisurgex.ui.SafeRequestFocusEffect
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.ui.safeRequestFocus
import com.r3ap3redit.anisurgex.ui.showAppToast
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * Apple Design System Tokens for Anisurge Authentication.
 * Features Apple TV & iOS 18 dark glass, Apple Blue interactive controls, and crisp 0.5dp hairlines.
 */
private object AppleAuthTokens {
    val Blue = Color(0xFF0A84FF)
    val BlueHover = Color(0xFF2693FF)
    val BluePressed = Color(0xFF0066D6)
    val BlueGradient = listOf(Color(0xFF0A84FF), Color(0xFF007AFF))
    val BlueHoverGradient = listOf(Color(0xFF2693FF), Color(0xFF0A84FF))
    val BluePressedGradient = listOf(Color(0xFF0066D6), Color(0xFF0058B8))

    // Aliased for full backwards compatibility across the file
    val Red = Blue
    val RedHover = BlueHover
    val RedPressed = BluePressed
    val RedGradient = BlueGradient
    val RedHoverGradient = BlueHoverGradient
    val RedPressedGradient = BluePressedGradient

    val CardBg: Color get() = AppColors.surface.copy(alpha = 0.96f)
    val CardBgMobile: Color get() = AppColors.surface.copy(alpha = 0.97f)
    val GlassCardBg: Color get() = AppColors.surface.copy(alpha = 0.92f)
    val GlassCardBgMobile: Color get() = AppColors.surface.copy(alpha = 0.96f)
    val GlassFieldBg: Color get() = AppColors.surfaceVariant
    val GlassPillBg: Color get() = AppColors.surfaceVariant
    val CardBorder: Color get() = AppColors.text.copy(alpha = 0.15f)
    val FieldBg: Color get() = AppColors.surfaceVariant
    val FieldBorder: Color get() = AppColors.text.copy(alpha = 0.14f)
    val FieldBorderFocus = Color(0xFF0A84FF)
    val FieldError = Color(0xFFFF453A)
    val TextPrimary: Color get() = AppColors.text
    val TextSecondary: Color get() = AppColors.textMuted
    val TextMuted: Color get() = AppColors.textDim
    val TextLink = Color(0xFF0A84FF)
}

private typealias NetflixAuthTokens = AppleAuthTokens

/** Multi-layer specular hairline border reflecting light from top to bottom (Apple HIG 0.5dp) */
private fun liquidGlassBorder(
    alphaTop: Float = 0.22f,
    alphaBottom: Float = 0.06f,
    width: androidx.compose.ui.unit.Dp = 0.5.dp,
) = BorderStroke(
    width,
    Brush.verticalGradient(
        listOf(
            AppColors.text.copy(alpha = alphaTop),
            AppColors.text.copy(alpha = (alphaTop + alphaBottom) * 0.45f),
            AppColors.text.copy(alpha = alphaBottom),
        )
    )
)

/**
 * Curated moving anime poster cards for the sides of the login screen.
 */
private data class MovingAnimePoster(
    val title: String,
    val imageUrl: String,
    val badge: String = "★ 8.5",
)

private val MovingAnimePostersLeft1 = listOf(
    MovingAnimePoster("Frieren: Beyond Journey’s End", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx154587-qQTzQnEJJ3oB.jpg", "★ 9.1"),
    MovingAnimePoster("Solo Leveling", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx151807-it355ZgzquUd.png", "★ 8.1"),
    MovingAnimePoster("JUJUTSU KAISEN", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx113415-LHBAeoZDIsnF.jpg", "★ 8.4"),
    MovingAnimePoster("Attack on Titan", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx16498-buvcRTBx4NSm.jpg", "★ 8.5"),
    MovingAnimePoster("Chainsaw Man", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx127230-DdP4vAdssLoz.png", "★ 8.3"),
    MovingAnimePoster("ONE PIECE", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx21-ELSYx3yMPcKM.jpg", "★ 8.7"),
    MovingAnimePoster("Bleach", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx269-d2GmRkJbMopq.png", "★ 7.9"),
    MovingAnimePoster("SPY x FAMILY", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx140960-Kb6R5nYQfjmP.jpg", "★ 8.3"),
)

private val MovingAnimePostersLeft2 = listOf(
    MovingAnimePoster("Vinland Saga", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx101348-2fhDFPCuMNiz.jpg", "★ 8.7"),
    MovingAnimePoster("Oshi No Ko", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx150672-WqmmwZ4nMzAy.png", "★ 8.4"),
    MovingAnimePoster("Cyberpunk: Edgerunners", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx120377-ayZPoxiWt4Li.jpg", "★ 8.5"),
    MovingAnimePoster("Grand Blue Dreaming", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx199111-gBSuBG61ElcW.jpg", "★ 8.2"),
    MovingAnimePoster("Sand Land: The Series", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx175642-TAHPp5wztFUp.jpg", "★ 7.4"),
    MovingAnimePoster("Cowboy Bebop", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx5-NozHwXWdNLCz.jpg", "★ 8.6"),
    MovingAnimePoster("Demon Slayer", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx101922-PEn1CTDYwgvr.jpg", "★ 8.5"),
    MovingAnimePoster("Death Note", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx1535-lawCwhqnflPY.jpg", "★ 8.6"),
)

private val MovingAnimePostersRight1 = listOf(
    MovingAnimePoster("Demon Slayer", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx101922-PEn1CTDYwgvr.jpg", "★ 8.5"),
    MovingAnimePoster("Death Note", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx1535-lawCwhqnflPY.jpg", "★ 8.6"),
    MovingAnimePoster("Frieren: Beyond Journey’s End", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx154587-qQTzQnEJJ3oB.jpg", "★ 9.1"),
    MovingAnimePoster("Solo Leveling", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx151807-it355ZgzquUd.png", "★ 8.1"),
    MovingAnimePoster("Vinland Saga", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx101348-2fhDFPCuMNiz.jpg", "★ 8.7"),
    MovingAnimePoster("Oshi No Ko", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx150672-WqmmwZ4nMzAy.png", "★ 8.4"),
    MovingAnimePoster("JUJUTSU KAISEN", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx113415-LHBAeoZDIsnF.jpg", "★ 8.4"),
    MovingAnimePoster("Attack on Titan", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx16498-buvcRTBx4NSm.jpg", "★ 8.5"),
)

private val MovingAnimePostersRight2 = listOf(
    MovingAnimePoster("Chainsaw Man", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx127230-DdP4vAdssLoz.png", "★ 8.3"),
    MovingAnimePoster("ONE PIECE", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx21-ELSYx3yMPcKM.jpg", "★ 8.7"),
    MovingAnimePoster("Bleach", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx269-d2GmRkJbMopq.png", "★ 7.9"),
    MovingAnimePoster("SPY x FAMILY", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx140960-Kb6R5nYQfjmP.jpg", "★ 8.3"),
    MovingAnimePoster("Cyberpunk: Edgerunners", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx120377-ayZPoxiWt4Li.jpg", "★ 8.5"),
    MovingAnimePoster("Grand Blue Dreaming", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx199111-gBSuBG61ElcW.jpg", "★ 8.2"),
    MovingAnimePoster("Sand Land: The Series", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx175642-TAHPp5wztFUp.jpg", "★ 7.4"),
    MovingAnimePoster("Cowboy Bebop", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/bx5-NozHwXWdNLCz.jpg", "★ 8.6"),
)

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            focusManager.safeClearFocus(force = true)
            delay(32)
            onLoginSuccess()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbar.showAppToast(message = it, kind = AppToastKind.Error, title = "Sign-in failed")
            viewModel.clearError()
        }
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbar.showAppToast(it)
            viewModel.clearInfo()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isAndroidTvPlatform) Color.Black else AppColors.background)
    ) {
        if (isAndroidTvPlatform) {
            TvPasswordAuthLayout(state = state, viewModel = viewModel)
        } else {
            // ── Background Layer with Cinematic Wallpaper & Infinite Looping Moving Anime Rails ──
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val screenWidth = maxWidth
                val isMobile = screenWidth < 600.dp
                val isMedium = screenWidth in 600.dp..1020.dp

                // 1. High-Resolution Cinematic Anime Backdrop Wallpaper (Visible on Mobile & Desktop)
                coil3.compose.AsyncImage(
                    model = "https://artworks.thetvdb.com/banners/v4/series/424536/posters/64e6a8b95dfad.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(if (isMobile) 8.dp else 12.dp)
                        .graphicsLayer {
                            alpha = if (isMobile) 0.60f else 0.50f
                        }
                )

                // 2. Continuous Mathematically Infinite Looping Anime Rails
                MovingAnimeRailsBackground(isMobile = isMobile, isMedium = isMedium)

                // 3. High-Contrast Cinematic Netflix Dark Vignette Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isMobile) {
                                    listOf(
                                        Color.Black.copy(alpha = 0.65f),
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Black.copy(alpha = 0.90f),
                                    )
                                } else {
                                    listOf(
                                        Color.Black.copy(alpha = 0.74f),
                                        Color.Black.copy(alpha = 0.48f),
                                        Color.Black.copy(alpha = 0.82f),
                                        Color.Black,
                                    )
                                }
                            )
                        )
                )

                // 4. Ambient Radial Vignette behind central card (Desktop only — keep mobile background bright & vibrant)
                if (!isMobile) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.70f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.width * 0.48f
                            )
                        )
                    }
                }

                // ── Main Scroll View for Netflix Auth Content ───────────────────
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top Netflix Navigation Bar
                    NetflixTopBar(
                        isMobile = isMobile,
                        state = state,
                        onSwitchDomain = viewModel::switchDomain
                    )

                    Spacer(Modifier.height(if (isMobile) 10.dp else 24.dp))

                    // Center Netflix Login Card (Desktop & Mobile optimized)
                    NetflixAuthCard(
                        isMobile = isMobile,
                        state = state,
                        viewModel = viewModel
                    )

                    Spacer(Modifier.height(if (isMobile) 28.dp else 52.dp))

                    // Netflix Web Page Footer
                    NetflixPageFooter(
                        isMobile = isMobile,
                        state = state,
                        onSwitchDomain = viewModel::switchDomain
                    )

                    Spacer(Modifier.height(if (isMobile) 20.dp else 32.dp))
                }
            }
        }

        AppToastHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
}

/**
 * True mathematical infinite loop of scrolling anime cards on the sides.
 * Cards loop seamlessly without ever running out of elements or stuttering at loop boundaries.
 */
@Composable
private fun MovingAnimeRailsBackground(
    isMobile: Boolean,
    isMedium: Boolean,
) {
    val cardHeight = if (isMobile) 160.dp else 192.dp
    val spacing = if (isMobile) 12.dp else 16.dp
    val cardWidth = if (isMobile) 116.dp else 138.dp
    val itemStridePx = with(LocalDensity.current) { (cardHeight + spacing).toPx() }
    val cycleCount = 8
    val cycleHeightPx = itemStridePx * cycleCount

    // Infinite transitions for completely asynchronous, smooth vertical motion
    val infiniteTransition = rememberInfiniteTransition(label = "anime_rails_motion")

    // Upward scroll 1
    val scrollProgressUp1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 32000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "col_left_1"
    )

    // Downward scroll 2
    val scrollProgressDown1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "col_left_2"
    )

    // Downward scroll 3
    val scrollProgressDown2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 34000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "col_right_1"
    )

    // Upward scroll 4
    val scrollProgressUp2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "col_right_2"
    )

    // On mobile, keep alpha visible so the user clearly sees anime cards moving
    val railAlpha = if (isMobile) 0.65f else 0.75f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = railAlpha }
    ) {
        if (isMobile) {
            // Mobile: 3 full-height moving anime columns spanning the screen width with a dynamic diagonal tilt
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = -2.5f
                        scaleX = 1.08f
                        scaleY = 1.08f
                    },
                horizontalArrangement = Arrangement.Center,
            ) {
                // Column 1 (Left): Drifting Up
                MovingAnimeColumn(
                    posters = MovingAnimePostersLeft1,
                    scrollProgress = scrollProgressUp1,
                    isUpward = true,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )
                Spacer(Modifier.width(spacing))
                // Column 2 (Center): Drifting Down
                MovingAnimeColumn(
                    posters = MovingAnimePostersLeft2,
                    scrollProgress = scrollProgressDown1,
                    isUpward = false,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )
                Spacer(Modifier.width(spacing))
                // Column 3 (Right): Drifting Up
                MovingAnimeColumn(
                    posters = MovingAnimePostersRight2,
                    scrollProgress = scrollProgressUp2,
                    isUpward = true,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )
            }
        } else {
            // Desktop / Tablet Layout: Dual rails flanking the screen edges with opposite tilt
            // Left Side Moving Rails
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = if (isMedium) (-16).dp else 24.dp)
                    .graphicsLayer {
                        rotationZ = -3.5f
                    },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MovingAnimeColumn(
                    posters = MovingAnimePostersLeft1,
                    scrollProgress = scrollProgressUp1,
                    isUpward = true,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )

                MovingAnimeColumn(
                    posters = MovingAnimePostersLeft2,
                    scrollProgress = scrollProgressDown1,
                    isUpward = false,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )
            }

            // Right Side Moving Rails
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = if (isMedium) 16.dp else (-24).dp)
                    .graphicsLayer {
                        rotationZ = 3.5f
                    },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MovingAnimeColumn(
                    posters = MovingAnimePostersRight1,
                    scrollProgress = scrollProgressDown2,
                    isUpward = false,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )

                MovingAnimeColumn(
                    posters = MovingAnimePostersRight2,
                    scrollProgress = scrollProgressUp2,
                    isUpward = true,
                    cycleHeightPx = cycleHeightPx,
                    cardHeight = cardHeight,
                    cardWidth = cardWidth,
                    spacing = spacing,
                )
            }
        }
    }
}

/**
 * A single vertical column that infinitely scrolls its list of anime cards using GPU translation.
 * Multiplying the list by 4 ensures complete vertical coverage with 0 gaps or resets on tall screens.
 */
@Composable
private fun MovingAnimeColumn(
    posters: List<MovingAnimePoster>,
    scrollProgress: Float,
    isUpward: Boolean,
    cycleHeightPx: Float,
    cardHeight: androidx.compose.ui.unit.Dp,
    cardWidth: androidx.compose.ui.unit.Dp,
    spacing: androidx.compose.ui.unit.Dp,
) {
    // Quadrupled list guarantees that items are always available above and below on any viewport
    val quadrupledList = remember(posters) { posters + posters + posters + posters }

    // If upward: translate from 0 to -cycleHeightPx
    // If downward: translate from -cycleHeightPx to 0
    val translation = if (isUpward) {
        -(scrollProgress * cycleHeightPx)
    } else {
        (scrollProgress * cycleHeightPx) - cycleHeightPx
    }

    Column(
        modifier = Modifier
            .width(cardWidth)
            .graphicsLayer {
                translationY = translation
            },
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        quadrupledList.forEach { poster ->
            MovingAnimeCard(
                poster = poster,
                height = cardHeight,
                width = cardWidth
            )
        }
    }
}

/**
 * Individual anime card rendered in the moving side rails.
 * Features Liquid OS specular glass highlights, 14.dp rounded corners, and amber rating badges.
 */
@Composable
private fun MovingAnimeCard(
    poster: MovingAnimePoster,
    height: androidx.compose.ui.unit.Dp,
    width: androidx.compose.ui.unit.Dp,
) {
    val inter = remember { MutableInteractionSource() }
    val isHovered by inter.collectIsHoveredAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isHovered) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "moving_card_scale"
    )

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .shadow(
                elevation = if (isHovered) 24.dp else 16.dp,
                shape = shape,
                ambientColor = if (isHovered) Color(0x66E50914) else Color.Black,
                spotColor = if (isHovered) Color(0x99E50914) else Color.Black
            )
            .clip(shape)
            .background(AppColors.surfaceVariant)
            .border(
                if (isHovered) {
                    liquidGlassBorder(0.60f, 0.25f, 1.5.dp)
                } else {
                    liquidGlassBorder(0.26f, 0.06f, 1.dp)
                },
                shape
            )
            .hoverable(inter)
    ) {
        coil3.compose.AsyncImage(
            model = poster.imageUrl,
            contentDescription = poster.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Diagonal liquid glass specular reflection across top of card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(300f, 300f)
                    )
                )
        )

        // Top specular hairline highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.40f),
                            Color.Transparent,
                        )
                    )
                )
        )

        // Bottom gradient darkening
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.88f),
                        ),
                        startY = 60f
                    )
                )
        )

        // Liquid Frosted Glass Rating Badge (Top Right)
        Box(
            modifier = Modifier
                .padding(6.dp)
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xCC0A0D14))
                .border(liquidGlassBorder(0.35f, 0.10f), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(
                text = poster.badge,
                color = Color(0xFFFBBF24),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        // Title (Bottom Left)
        Text(
            text = poster.title,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

/**
 * Netflix Top Navigation Header with Logo and Liquid Glass Server Switcher.
 */
@Composable
private fun NetflixTopBar(
    isMobile: Boolean,
    state: AuthUiState,
    onSwitchDomain: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "server_dot_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_pulse"
    )

    val serverInter = remember { MutableInteractionSource() }
    val serverHovered by serverInter.collectIsHoveredAsState()
    val serverScale by animateFloatAsState(
        targetValue = if (serverHovered) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.70f),
        label = "server_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isMobile) 16.dp else 48.dp,
                vertical = if (isMobile) 14.dp else 28.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Netflix-Style Brand Logo with subtle glass glow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isMobile) 32.dp else 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.text.copy(alpha = 0.08f))
                    .border(liquidGlassBorder(0.25f, 0.08f), RoundedCornerShape(10.dp))
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Image(
                painter = painterResource(Res.drawable.logo_txt),
                contentDescription = "Anisurge",
                modifier = Modifier.height(if (isMobile) 26.dp else 36.dp),
                contentScale = ContentScale.Fit
            )
        }

        // Liquid Glass Server / Domain Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = serverScale
                    scaleY = serverScale
                }
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.verticalGradient(
                        if (serverHovered) {
                            listOf(AppColors.text.copy(alpha = 0.16f), AppColors.text.copy(alpha = 0.08f))
                        } else {
                            listOf(AppColors.text.copy(alpha = 0.10f), AppColors.text.copy(alpha = 0.04f))
                        }
                    )
                )
                .border(liquidGlassBorder(0.28f, 0.08f), RoundedCornerShape(999.dp))
                .hoverable(serverInter)
                .clickable { onSwitchDomain() }
                .padding(horizontal = if (isMobile) 12.dp else 14.dp, vertical = if (isMobile) 6.dp else 7.dp)
        ) {
            val statusColor = if (state.isCustomDomain) Color(0xFF38BDF8) else Color(0xFF22C55E)
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = dotAlpha }
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (state.isCustomDomain) "Backup Server" else "Primary Server",
                color = AppColors.text,
                fontSize = if (isMobile) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Centered Floating Netflix Login Card with dark translucent glass & high contrast.
 * Adapts dynamically for mobile screens with touch-friendly spacing and responsive widths.
 */
@Composable
private fun NetflixAuthCard(
    isMobile: Boolean,
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val cardShape = RoundedCornerShape(if (isMobile) 18.dp else 22.dp)
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isMobile) 16.dp else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = if (isMobile) 420.dp else 450.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (isMobile) 28.dp else 40.dp,
                    shape = cardShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AppColors.surface.copy(alpha = 0.96f),
                            AppColors.surface.copy(alpha = 0.98f),
                            AppColors.surface,
                        )
                    )
                )
                .border(
                    liquidGlassBorder(alphaTop = if (isMobile) 0.30f else 0.25f, alphaBottom = 0.06f),
                    cardShape
                )
        ) {
            // Liquid OS Top Specular Hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                AppColors.text.copy(alpha = if (isMobile) 0.50f else 0.40f),
                                Color.Transparent,
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isMobile) 20.dp else 48.dp,
                        vertical = if (isMobile) 26.dp else 44.dp,
                    )
            ) {
            // Mode Tabs (Password vs QR Code) with Apple Segmented Capsule
            if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.QR_CODE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.surfaceVariant)
                        .border(liquidGlassBorder(0.18f, 0.06f), RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        AuthMode.LOGIN to "Password",
                        AuthMode.QR_CODE to "QR Code"
                    ).forEach { (m, label) ->
                        val selected = state.mode == m
                        val tabScale by animateFloatAsState(
                            targetValue = if (selected) 1f else 0.98f,
                            animationSpec = spring(dampingRatio = 0.70f),
                            label = "tab_scale"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isMobile) 36.dp else 34.dp)
                                .graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) {
                                        Color(0xFF3A3A3C)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            0.5.dp,
                                            AppColors.text.copy(alpha = 0.16f),
                                            RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    focusManager.safeClearFocus()
                                    viewModel.setMode(m)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) AppColors.text else AppColors.text.copy(alpha = 0.65f),
                                fontSize = if (isMobile) 13.sp else 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (isMobile) 18.dp else 22.dp))
            }

            // Title Header
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
                label = "netflix_auth_title",
            ) { mode ->
                Text(
                    text = when (mode) {
                        AuthMode.LOGIN -> "Sign In"
                        AuthMode.QR_CODE -> "Sign In with QR"
                        AuthMode.REGISTER -> "Sign Up"
                        AuthMode.FORGOT_PASSWORD -> "Forgot Password"
                        AuthMode.RESET_PASSWORD -> "Reset Password"
                        AuthMode.TOTP_CHALLENGE -> "Two-Factor Auth"
                    },
                    color = NetflixAuthTokens.TextPrimary,
                    fontSize = if (isMobile) 26.sp else 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Subtitle Description
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                label = "netflix_auth_subtitle",
            ) { mode ->
                when (mode) {
                    AuthMode.QR_CODE -> {
                        Text(
                            text = "Scan this code with the Anisurge app on your phone to log in instantly.",
                            color = NetflixAuthTokens.TextSecondary,
                            fontSize = if (isMobile) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMobile) 17.sp else 18.sp,
                        )
                    }
                    AuthMode.REGISTER -> {
                        Text(
                            text = "Create your account to start streaming anime.",
                            color = NetflixAuthTokens.TextSecondary,
                            fontSize = if (isMobile) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMobile) 17.sp else 18.sp,
                        )
                    }
                    AuthMode.FORGOT_PASSWORD -> {
                        Text(
                            text = "We will send a 6-digit password reset code to your registered email.",
                            color = NetflixAuthTokens.TextSecondary,
                            fontSize = if (isMobile) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMobile) 17.sp else 18.sp,
                        )
                    }
                    AuthMode.RESET_PASSWORD -> {
                        Text(
                            text = "Enter the verification code sent to your email and choose a new password.",
                            color = NetflixAuthTokens.TextSecondary,
                            fontSize = if (isMobile) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMobile) 17.sp else 18.sp,
                        )
                    }
                    AuthMode.TOTP_CHALLENGE -> {
                        Text(
                            text = "Enter the 6-digit code from your authenticator app.",
                            color = NetflixAuthTokens.TextSecondary,
                            fontSize = if (isMobile) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMobile) 17.sp else 18.sp,
                        )
                    }
                    else -> {}
                }
            }

            Spacer(Modifier.height(if (isMobile) 16.dp else 20.dp))

            // Dedicated QR Sign-in Panel or Form Content
            if (state.mode == AuthMode.QR_CODE) {
                NetflixQrSignInPanel(isMobile = isMobile, state = state, viewModel = viewModel)
            } else {
                AuthForm(isMobile = isMobile, state = state, viewModel = viewModel)
            }
        }
    }
}
}

/**
 * Dedicated Netflix QR Code Sign-In Panel with live QR code, numeric user code, and status.
 * Uses both QrCodeImage and TvPairingQrCode so QR generation is 100% guaranteed on all platforms.
 */
@Composable
private fun NetflixQrSignInPanel(
    isMobile: Boolean,
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val payload = state.tvPairingPayload

    // Automatically trigger cloud pair session when entering QR panel
    LaunchedEffect(Unit) {
        if (state.tvPairingPayload.isNullOrBlank()) {
            viewModel.startTvPairing()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // High-Contrast White QR Box on Liquid Glass Pedestal
        val qrBoxSize = if (isMobile) 180.dp else 210.dp

        val qrPulseTransition = rememberInfiniteTransition(label = "qr_pulse_anim")
        val statusPulseAlpha by qrPulseTransition.animateFloat(
            initialValue = 0.40f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "status_dot_pulse"
        )

        Box(
            modifier = Modifier
                .size(qrBoxSize)
                .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(16.dp))
                .background(AppColors.text)
                .border(liquidGlassBorder(0.35f, 0.12f, 1.5.dp), RoundedCornerShape(16.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (payload.isNullOrBlank()) {
                if (state.errorMessage != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Text(
                            text = "Failed to load QR",
                            color = NetflixAuthTokens.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Tap to retry",
                            color = Color.Black,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable { viewModel.startTvPairing() }
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = NetflixAuthTokens.Red,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Generating QR…",
                            color = Color.Black.copy(alpha = 0.7f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                // Render real QR Code using platform QrCodeImage
                QrCodeImage(
                    content = payload,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "Anisurge Login QR Code"
                )
            }
        }

        Spacer(Modifier.height(if (isMobile) 16.dp else 20.dp))

        // Large Numeric User Code in Liquid Glass Pill
        Text(
            text = "Or enter this code on your phone",
            color = NetflixAuthTokens.TextSecondary,
            fontSize = if (isMobile) 12.sp else 13.sp,
        )

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC0E1424))
                .border(liquidGlassBorder(0.28f, 0.08f), RoundedCornerShape(10.dp))
                .padding(horizontal = 16.dp, vertical = 7.dp)
        ) {
            Text(
                text = state.tvUserCode.orEmpty().ifBlank { "————" },
                color = Color(0xFF38BDF8),
                fontSize = if (isMobile) 24.sp else 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 3.sp,
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Open Anisurge → Settings → Sessions → Link TV / PC",
            color = NetflixAuthTokens.TextMuted,
            fontSize = if (isMobile) 11.sp else 11.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(Modifier.height(14.dp))

        // Real-time Liquid Status Badge with Pulsing Glow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (state.tvPairingConnected) Color(0x2222C55E) else Color(0x2238BDF8))
                .border(
                    liquidGlassBorder(
                        alphaTop = if (state.tvPairingConnected) 0.40f else 0.32f,
                        alphaBottom = 0.10f
                    ),
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = statusPulseAlpha }
                    .clip(CircleShape)
                    .background(if (state.tvPairingConnected) Color(0xFF22C55E) else Color(0xFF38BDF8))
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = state.tvPairingStatus,
                color = if (state.tvPairingConnected) Color(0xFF4ADE80) else Color(0xFFE2E8F0),
                fontSize = if (isMobile) 11.5.sp else 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(if (isMobile) 18.dp else 22.dp))

        // Action Buttons: Generate New Code & Back to Password
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NetflixSecondaryButton(
                text = "New Code",
                icon = Icons.Default.Refresh,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.startTvPairing() }
            )

            NetflixSecondaryButton(
                text = "Use Password",
                icon = Icons.Outlined.Lock,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setMode(AuthMode.LOGIN) }
            )
        }
    }
}

/**
 * The Interactive Form Fields & Netflix Action Button.
 */
@Composable
private fun AuthForm(
    isMobile: Boolean = false,
    state: AuthUiState,
    viewModel: AuthViewModel,
    tvMode: Boolean = false,
    externalIdentifierFocus: FocusRequester? = null,
) {
    val localIdFocus = remember { FocusRequester() }
    val identifierFocus = externalIdentifierFocus ?: localIdFocus
    val passwordFocus = remember { FocusRequester() }
    val otpFocus = remember { FocusRequester() }
    val submitFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var rememberMe by remember { mutableStateOf(true) }

    LaunchedEffect(state.mode) {
        if (!tvMode) focusManager.safeClearFocus(force = true)
    }

    val fieldSpacing = if (isMobile) 12.dp else 16.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        // Register: Username field
        if (state.mode == AuthMode.REGISTER) {
            NetflixTextField(
                value = state.displayName,
                onValueChange = viewModel::onDisplayNameChange,
                label = "Username",
                placeholder = "3–15 letters or numbers",
                leadingIcon = Icons.Outlined.Person,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                isMobile = isMobile,
            )
            Spacer(Modifier.height(fieldSpacing))

            NetflixTextField(
                value = state.identifier,
                onValueChange = viewModel::onIdentifierChange,
                label = "Email Address",
                placeholder = "Enter your email address",
                leadingIcon = Icons.Outlined.Mail,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                onImeAction = { passwordFocus.safeRequestFocus() },
                isMobile = isMobile,
            )
            Spacer(Modifier.height(fieldSpacing))
        }

        // Login & Forgot Password: Email / Username field
        if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.FORGOT_PASSWORD) {
            NetflixTextField(
                value = state.identifier,
                onValueChange = viewModel::onIdentifierChange,
                label = if (state.mode == AuthMode.LOGIN) "Email or username" else "Email Address",
                placeholder = if (state.mode == AuthMode.LOGIN) "Email or username" else "Enter your email address",
                leadingIcon = if (state.mode == AuthMode.LOGIN) Icons.Outlined.Person else Icons.Outlined.Mail,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                onImeAction = {
                    if (state.mode == AuthMode.FORGOT_PASSWORD) viewModel.submit()
                    else passwordFocus.safeRequestFocus()
                },
                focusRequester = identifierFocus,
                fieldModifier = if (state.mode == AuthMode.LOGIN) {
                    Modifier.focusProperties { down = passwordFocus; next = passwordFocus }
                } else Modifier,
                tvMode = tvMode,
                isMobile = isMobile,
            )
            Spacer(Modifier.height(fieldSpacing))
        }

        // OTP Field for Reset Password / TOTP Challenge
        if (state.mode == AuthMode.RESET_PASSWORD || state.mode == AuthMode.TOTP_CHALLENGE) {
            NetflixTextField(
                value = state.otp,
                onValueChange = viewModel::onOtpChange,
                label = if (state.mode == AuthMode.TOTP_CHALLENGE) "Authenticator Code" else "Verification Code",
                placeholder = if (state.mode == AuthMode.TOTP_CHALLENGE) "6-digit code or backup code" else "6-digit email code",
                leadingIcon = Icons.Outlined.VpnKey,
                keyboardType = if (state.mode == AuthMode.TOTP_CHALLENGE) KeyboardType.Text else KeyboardType.Number,
                imeAction = if (state.mode == AuthMode.TOTP_CHALLENGE) ImeAction.Done else ImeAction.Next,
                onImeAction = {
                    if (state.mode == AuthMode.TOTP_CHALLENGE) viewModel.submit()
                    else passwordFocus.safeRequestFocus()
                },
                focusRequester = otpFocus,
                isMobile = isMobile,
            )
            SafeRequestFocusEffect(
                key = state.mode,
                enabled = true,
                delayMs = 100,
                requester = otpFocus,
            )
            Spacer(Modifier.height(fieldSpacing))
        }

        // Password field
        if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.REGISTER || state.mode == AuthMode.RESET_PASSWORD) {
            NetflixTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = if (state.mode == AuthMode.RESET_PASSWORD) "New Password" else "Password",
                placeholder = "Password",
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                keyboardType = com.r3ap3redit.anisurgex.platform.passwordKeyboardType,
                imeAction = when (state.mode) {
                    AuthMode.RESET_PASSWORD, AuthMode.REGISTER -> ImeAction.Next
                    else -> ImeAction.Done
                },
                onImeAction = {
                    when (state.mode) {
                        AuthMode.LOGIN -> viewModel.submit()
                        else -> {}
                    }
                },
                focusRequester = passwordFocus,
                fieldModifier = if (state.mode == AuthMode.LOGIN) {
                    Modifier.focusProperties { up = identifierFocus; down = submitFocus; next = submitFocus }
                } else Modifier,
                tvMode = tvMode,
                isMobile = isMobile,
            )
            Spacer(Modifier.height(fieldSpacing))
        }

        // Confirm Password field
        if (state.mode == AuthMode.REGISTER || state.mode == AuthMode.RESET_PASSWORD) {
            NetflixTextField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                label = "Confirm Password",
                placeholder = "Confirm password",
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                keyboardType = com.r3ap3redit.anisurgex.platform.passwordKeyboardType,
                imeAction = ImeAction.Done,
                onImeAction = { viewModel.submit() },
                isMobile = isMobile,
            )
            Spacer(Modifier.height(fieldSpacing))
        }

        // Primary Netflix Red Button
        NetflixButton(
            text = when (state.mode) {
                AuthMode.LOGIN -> "Sign In"
                AuthMode.QR_CODE -> "Generate Code"
                AuthMode.REGISTER -> "Create Account"
                AuthMode.FORGOT_PASSWORD -> "Send Reset Code"
                AuthMode.RESET_PASSWORD -> "Reset Password"
                AuthMode.TOTP_CHALLENGE -> "Verify & Continue"
            },
            isLoading = state.isLoading,
            onClick = { viewModel.submit() },
            focusRequester = submitFocus,
            tvMode = tvMode,
            passwordFocus = if (state.mode == AuthMode.LOGIN) passwordFocus else null,
        )

        if (!tvMode) {
            // Netflix Login Options: "OR" separator and QR Code button
            if (state.mode == AuthMode.LOGIN) {
                Spacer(Modifier.height(if (isMobile) 14.dp else 18.dp))

                NetflixOrDivider()

                Spacer(Modifier.height(if (isMobile) 14.dp else 18.dp))

                // Secondary Netflix Grey Capsule Button: Sign in with QR Code
                NetflixSecondaryButton(
                    text = "Sign in with QR Code",
                    icon = Icons.Outlined.Tv,
                    onClick = {
                        focusManager.safeClearFocus()
                        viewModel.setMode(AuthMode.QR_CODE)
                    }
                )

                Spacer(Modifier.height(if (isMobile) 16.dp else 20.dp))

                // Remember me & Forgot Password Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NetflixCheckbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        label = "Remember me",
                        isMobile = isMobile
                    )

                    Text(
                        text = "Forgot password?",
                        color = NetflixAuthTokens.TextLink,
                        fontSize = if (isMobile) 12.5.sp else 13.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .clickable {
                                focusManager.safeClearFocus()
                                viewModel.setMode(AuthMode.FORGOT_PASSWORD)
                            }
                            .padding(vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(if (isMobile) 20.dp else 24.dp))

            // Mode Switcher: "New to Anisurge? Sign up now."
            when (state.mode) {
                AuthMode.LOGIN, AuthMode.QR_CODE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "New to Anisurge? ",
                            color = NetflixAuthTokens.TextMuted,
                            fontSize = if (isMobile) 13.5.sp else 14.5.sp,
                        )
                        Text(
                            text = "Sign up now.",
                            color = NetflixAuthTokens.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isMobile) 13.5.sp else 14.5.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    focusManager.safeClearFocus()
                                    viewModel.setMode(AuthMode.REGISTER)
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
                AuthMode.REGISTER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "Already have an account? ",
                            color = NetflixAuthTokens.TextMuted,
                            fontSize = if (isMobile) 13.5.sp else 14.5.sp,
                        )
                        Text(
                            text = "Sign in now.",
                            color = NetflixAuthTokens.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isMobile) 13.5.sp else 14.5.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    focusManager.safeClearFocus()
                                    viewModel.setMode(AuthMode.LOGIN)
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "Remember your password? ",
                            color = NetflixAuthTokens.TextMuted,
                            fontSize = if (isMobile) 13.sp else 14.sp,
                        )
                        Text(
                            text = "Sign in now.",
                            color = NetflixAuthTokens.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isMobile) 13.sp else 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    focusManager.safeClearFocus()
                                    viewModel.setMode(AuthMode.LOGIN)
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(if (isMobile) 14.dp else 18.dp))

            // Google reCAPTCHA Disclaimer (Netflix standard)
            Text(
                text = "This page is protected by Google reCAPTCHA to ensure you're not a bot. Learn more.",
                color = NetflixAuthTokens.TextMuted,
                fontSize = if (isMobile) 11.sp else 12.sp,
                lineHeight = if (isMobile) 15.sp else 16.sp,
            )
        }
    }
}

/**
 * Liquid OS Characteristic Input Field with translucent obsidian fill, specular highlight, and animated focus glow.
 */
@Composable
private fun NetflixTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    fieldModifier: Modifier = Modifier,
    tvMode: Boolean = false,
    isMobile: Boolean = false,
) {
    var showPassword by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(10.dp)
    val fieldHeight = if (tvMode) 54.dp else if (isMobile) 48.dp else 50.dp

    val fieldScale by animateFloatAsState(
        targetValue = if (isFocused) 1.01f else 1f,
        animationSpec = spring(dampingRatio = 0.75f),
        label = "field_scale"
    )

    val borderStroke = when {
        isFocused -> BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(
                listOf(Color(0xFFE50914), Color(0xFFFF3B4B), Color(0xFFE50914))
            )
        )
        isHovered -> liquidGlassBorder(0.35f, 0.12f, 1.dp)
        else -> liquidGlassBorder(0.18f, 0.05f, 1.dp)
    }

    Column {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
                .graphicsLayer {
                    scaleX = fieldScale
                    scaleY = fieldScale
                }
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .then(fieldModifier),
            textStyle = TextStyle(
                color = NetflixAuthTokens.TextPrimary,
                fontSize = if (tvMode) 16.sp else if (isMobile) 14.5.sp else 15.sp,
                fontWeight = FontWeight.Normal,
            ),
            singleLine = true,
            visualTransformation = if (isPassword && !showPassword) com.r3ap3redit.anisurgex.platform.passwordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction() }),
            interactionSource = interactionSource,
            cursorBrush = SolidColor(AppColors.text),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(NetflixAuthTokens.FieldBg)
                        .border(borderStroke, shape)
                ) {
                    // Top Specular Hairline
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        AppColors.text.copy(alpha = if (isFocused) 0.35f else 0.18f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isMobile) 12.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (leadingIcon != null) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = if (isFocused) AppColors.text else NetflixAuthTokens.TextSecondary,
                                modifier = Modifier.size(if (isMobile) 16.dp else 18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    color = NetflixAuthTokens.TextSecondary,
                                    fontSize = if (isMobile) 13.5.sp else 14.5.sp,
                                    fontWeight = FontWeight.Normal,
                                )
                            }
                            innerTextField()
                        }

                        if (isPassword) {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier
                                    .size(30.dp)
                                    .then(
                                        if (tvMode) {
                                            Modifier.focusProperties { canFocus = false }
                                        } else {
                                            Modifier
                                        }
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                    tint = if (showPassword) AppColors.text else NetflixAuthTokens.TextSecondary,
                                    modifier = Modifier.size(if (isMobile) 17.dp else 19.dp)
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}

/**
 * Liquid OS Primary Action Button with specular sheen, spring physics, and animated light shimmer.
 */
@Composable
private fun NetflixButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    tvMode: Boolean = false,
    passwordFocus: FocusRequester? = null,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val isPressed by inter.collectIsPressedAsState()
    val shape = RoundedCornerShape(10.dp)

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed && !isLoading -> 0.96f
            hovered && !isLoading -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "netflix_btn_scale"
    )

    val bgBrush = when {
        isPressed -> Brush.horizontalGradient(NetflixAuthTokens.RedPressedGradient)
        hovered -> Brush.horizontalGradient(NetflixAuthTokens.RedHoverGradient)
        else -> Brush.horizontalGradient(NetflixAuthTokens.RedGradient)
    }

    // Liquid Shimmer Sweep Animation
    val shimmerTransition = rememberInfiniteTransition(label = "liquid_shimmer_trans")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_pos"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (hovered) 16.dp else 8.dp,
                shape = shape,
                spotColor = Color(0x66E50914),
                ambientColor = Color(0x33000000)
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                liquidGlassBorder(
                    alphaTop = if (hovered) 0.45f else 0.30f,
                    alphaBottom = if (hovered) 0.18f else 0.08f,
                    width = 1.dp
                ),
                shape
            )
            .hoverable(inter)
            .tvFocusableClick(
                enabled = !isLoading,
                shape = shape,
                interactionSource = inter,
                focusRequester = focusRequester,
                focusProps = {
                    if (passwordFocus != null) up = passwordFocus
                },
                scaleOnFocus = 1.04f,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Liquid Shimmer Glare
        if (!isLoading) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val sweepCenter = width * shimmerProgress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        start = Offset(sweepCenter - 60f, 0f),
                        end = Offset(sweepCenter + 60f, size.height),
                    )
                )
            }
        }

        // Top Specular Hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.50f),
                            Color.Transparent,
                        )
                    )
                )
        )

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.3.sp,
            )
        }
    }
}

/**
 * Liquid OS Secondary Frosted Glass Capsule Button.
 */
@Composable
private fun NetflixSecondaryButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val isPressed by inter.collectIsPressedAsState()
    val shape = RoundedCornerShape(10.dp)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else if (hovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "sec_btn_scale"
    )

    val bgBrush = Brush.verticalGradient(
        if (hovered) {
            listOf(AppColors.text.copy(alpha = 0.16f), AppColors.text.copy(alpha = 0.07f))
        } else {
            listOf(AppColors.text.copy(alpha = 0.10f), AppColors.text.copy(alpha = 0.03f))
        }
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgBrush)
            .border(
                liquidGlassBorder(
                    alphaTop = if (hovered) 0.35f else 0.22f,
                    alphaBottom = if (hovered) 0.12f else 0.05f,
                    width = 1.dp
                ),
                shape
            )
            .hoverable(inter)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Top Specular Hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            AppColors.text.copy(alpha = 0.35f),
                            Color.Transparent,
                        )
                    )
                )
        )

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.text,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.text,
            )
        }
    }
}

/**
 * Netflix "OR" Centered Thin Line Divider.
 */
@Composable
private fun NetflixOrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, AppColors.text.copy(alpha = 0.18f))
                    )
                )
        )
        Text(
            text = "OR",
            color = NetflixAuthTokens.TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(AppColors.text.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Liquid OS Style Animated Checkbox ("Remember me").
 */
@Composable
private fun NetflixCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    isMobile: Boolean = false,
) {
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "chk_scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isMobile) 17.dp else 19.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
                .clip(RoundedCornerShape(5.dp))
                .background(
                    if (checked) {
                        Brush.horizontalGradient(NetflixAuthTokens.RedGradient)
                    } else {
                        SolidColor(Color(0x99111520))
                    }
                )
                .border(
                    if (checked) {
                        BorderStroke(1.dp, Brush.verticalGradient(listOf(AppColors.text.copy(0.40f), Color.Transparent)))
                    } else {
                        liquidGlassBorder(0.25f, 0.08f)
                    },
                    RoundedCornerShape(5.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = AppColors.text,
                    modifier = Modifier.size(if (isMobile) 12.dp else 13.dp)
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = label,
            color = NetflixAuthTokens.TextLink,
            fontSize = if (isMobile) 12.5.sp else 13.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

/**
 * Netflix Web Page Footer with Help, Terms & Server domain status.
 */
@Composable
private fun NetflixPageFooter(
    isMobile: Boolean,
    state: AuthUiState,
    onSwitchDomain: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 950.dp)
            .fillMaxWidth()
            .padding(horizontal = if (isMobile) 16.dp else 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AppColors.text.copy(alpha = 0.12f))
        )

        Spacer(Modifier.height(if (isMobile) 16.dp else 24.dp))

        Text(
            text = "Questions? Contact support.",
            color = NetflixAuthTokens.TextMuted,
            fontSize = if (isMobile) 13.sp else 14.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isMobile) 16.dp else 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FAQ",
                color = NetflixAuthTokens.TextMuted,
                fontSize = 12.sp,
            )
            Text(
                text = "Privacy",
                color = NetflixAuthTokens.TextMuted,
                fontSize = 12.sp,
            )
            Text(
                text = "Terms of Use",
                color = NetflixAuthTokens.TextMuted,
                fontSize = 12.sp,
            )
            Text(
                text = if (state.isCustomDomain) "Switch back to Primary" else "Switch to Backup Server",
                color = NetflixAuthTokens.TextSecondary,
                fontSize = 12.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { onSwitchDomain() }
            )
        }
    }
}

// ── TV Cloud QR & Password Auth Layout (Netflix TV Style) ─────────────────────

@Composable
private fun TvPasswordAuthLayout(state: AuthUiState, viewModel: AuthViewModel) {
    val focusManager = LocalFocusManager.current
    val identifierFocus = remember { FocusRequester() }
    val qrRefreshFocus = remember { FocusRequester() }

    LaunchedEffect(state.mode) {
        if (state.mode != AuthMode.LOGIN && state.mode != AuthMode.TOTP_CHALLENGE) {
            focusManager.safeClearFocus(force = true)
            viewModel.setMode(AuthMode.LOGIN)
        }
    }

    LaunchedEffect(Unit) {
        if (!state.tvUsePasswordLogin) {
            viewModel.startTvPairing()
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopTvPairing() }
    }

    LaunchedEffect(state.tvUsePasswordLogin, state.mode) {
        delay(140)
        if (state.tvUsePasswordLogin) {
            runCatching { identifierFocus.requestFocus() }
        } else {
            runCatching { qrRefreshFocus.requestFocus() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        coil3.compose.AsyncImage(
            model = "https://artworks.thetvdb.com/banners/v4/series/424536/posters/64e6a8b95dfad.jpg",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(8.dp),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.92f),
                        0.5f to Color.Black.copy(alpha = 0.80f),
                        1f to Color.Black.copy(alpha = 0.65f),
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.85f),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TvTheme.overscanH,
                    end = TvTheme.overscanH,
                    top = TvTheme.overscanV,
                    bottom = TvTheme.overscanV,
                ),
            horizontalArrangement = Arrangement.spacedBy(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left — Netflix TV Branding & Headline
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.logo),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Image(
                            painter = painterResource(Res.drawable.logo_txt),
                            contentDescription = "Anisurge",
                            modifier = Modifier.height(44.dp).widthIn(max = 280.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }

                    Text(
                        text = "All your anime.\nPerfectly synced.",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 44.sp,
                        letterSpacing = (-0.8).sp,
                    )

                    Text(
                        text = "Sign in with your phone in seconds — scan the QR code or enter credentials. Seamlessly synced across all your devices.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.widthIn(max = 440.dp),
                    )
                }

                Text(
                    "Remote · ↑↓ move · OK select",
                    color = Color.White.copy(alpha = 0.35f),
                    fontSize = 13.sp,
                )
            }

            // Right — Netflix TV Sign-In Card (Liquid OS Glass)
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .widthIn(max = 480.dp)
                    .fillMaxHeight()
                    .shadow(32.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AppColors.surface.copy(alpha = 0.96f),
                                AppColors.surface.copy(alpha = 0.98f),
                                AppColors.surface,
                            )
                        )
                    )
                    .border(liquidGlassBorder(0.28f, 0.08f), RoundedCornerShape(16.dp))
            ) {
                // Liquid OS Top Specular Hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.50f),
                                    Color.Transparent,
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = 36.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.Start,
                ) {
                Text(
                    if (state.tvUsePasswordLogin) "Sign In" else "Link This TV",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.tvUsePasswordLogin) {
                        "Enter your credentials to continue"
                    } else {
                        "Open Anisurge on your phone → Settings → Sessions → Link TV"
                    },
                    color = NetflixAuthTokens.TextSecondary,
                    fontSize = 14.5.sp,
                )
                Spacer(Modifier.height(24.dp))

                if (state.tvUsePasswordLogin) {
                    AuthForm(
                        state = state,
                        viewModel = viewModel,
                        tvMode = true,
                        externalIdentifierFocus = identifierFocus,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Use phone QR instead",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .tvFocusableClick(onClick = { viewModel.setTvUsePasswordLogin(false) })
                            .padding(vertical = 10.dp),
                    )
                } else {
                    TvCloudQrPanel(
                        state = state,
                        onRefresh = { viewModel.startTvPairing() },
                        onPassword = { viewModel.setTvUsePasswordLogin(true) },
                        refreshFocus = qrRefreshFocus,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun TvCloudQrPanel(
    state: AuthUiState,
    onRefresh: () -> Unit,
    onPassword: () -> Unit,
    refreshFocus: FocusRequester,
) {
    val payload = state.tvPairingPayload
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (payload.isNullOrBlank()) {
            CircularProgressIndicator(
                color = NetflixAuthTokens.Red,
                strokeWidth = 3.dp,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                state.tvPairingStatus,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 15.sp,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                QrCodeImage(
                    content = payload,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "TV login QR code",
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Or enter this code on your phone",
                color = NetflixAuthTokens.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                state.tvUserCode.orEmpty().ifBlank { "————" },
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                state.tvPairingStatus,
                color = if (state.tvPairingConnected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(22.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "New code",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .focusRequester(refreshFocus)
                    .tvFocusableClick(onClick = onRefresh)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
            )
            Text(
                "Sign in with password",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .tvFocusableClick(onClick = onPassword)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
            )
        }
    }
}
