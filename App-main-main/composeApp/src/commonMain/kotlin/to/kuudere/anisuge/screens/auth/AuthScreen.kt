package com.r3ap3redit.anisurgex.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
import anisurge.composeapp.generated.resources.logo_txt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import com.r3ap3redit.anisurgex.platform.TvPairingQrCode
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.theme.Border
import com.r3ap3redit.anisurgex.theme.Muted
import com.r3ap3redit.anisurgex.ui.SafeRequestFocusEffect
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.ui.safeRequestFocus
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    // Clear focus before navigating away so Android does not requestFocus during
    // removeView while a BasicTextField is still focused (pending composition crash).
    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            focusManager.safeClearFocus(force = true)
            delay(32)
            onLoginSuccess()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearInfo()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints {
            val isDesktop = maxWidth > 800.dp

            if (isAndroidTvPlatform) {
                TvPasswordAuthLayout(state = state, viewModel = viewModel)
            } else if (isDesktop) {
                // Desktop background — Frieren poster image
                coil3.compose.AsyncImage(
                    model = "https://artworks.thetvdb.com/banners/v4/series/424536/posters/64e6a8b95dfad.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.7f),
                                    Color.Black.copy(alpha = 0.7f),
                                    Color.Black.copy(alpha = 0.9f),
                                )
                            )
                        )
                )
                DesktopAuthLayout(state, viewModel)
            } else {
                // Mobile background - Video with dark overlay
                Box(modifier = Modifier.fillMaxSize()) {
                    // Video background (Android only)
                    VideoBackground(
                        videoUrl = "https://cdn.anisurge.lol/auth-bg.mp4",
                        modifier = Modifier.fillMaxSize()
                    )
                    // Dark overlay for readability
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.5f),
                                        Color.Black.copy(alpha = 0.7f),
                                    )
                                )
                            )
                    )
                }
                MobileAuthLayout(state, viewModel)
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = AppColors.accent,
                contentColor = AppColors.onAccent,
                shape = RoundedCornerShape(8.dp),
            )
        }
    }
}

@Composable
private fun TvPasswordAuthLayout(state: AuthUiState, viewModel: AuthViewModel) {
    val focusManager = LocalFocusManager.current
    val identifierFocus = remember { FocusRequester() }
    val qrRefreshFocus = remember { FocusRequester() }

    LaunchedEffect(state.mode) {
        // TV: stay on login (or TOTP when password path needs it).
        if (state.mode != AuthMode.LOGIN && state.mode != AuthMode.TOTP_CHALLENGE) {
            focusManager.safeClearFocus(force = true)
            viewModel.setMode(AuthMode.LOGIN)
        }
    }

    // Cloud QR pairing by default (no same-Wi‑Fi).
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
        // Same cinematic poster backdrop as desktop auth
        coil3.compose.AsyncImage(
            model = "https://artworks.thetvdb.com/banners/v4/series/424536/posters/64e6a8b95dfad.jpg",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.88f),
                        0.5f to Color.Black.copy(alpha = 0.72f),
                        1f to Color.Black.copy(alpha = 0.55f),
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.75f),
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
            horizontalArrangement = Arrangement.spacedBy(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left — branding (desktop parity): logo, tagline, poster strip
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    // Mark + wordmark — logo_txt alone often crops poorly at 10-foot size.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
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
                            contentDescription = "Mizuki",
                            modifier = Modifier.height(44.dp).widthIn(max = 280.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Text(
                        text = "Stream, Discover &\nWatch Together",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 44.sp,
                        letterSpacing = (-1).sp,
                    )
                    Text(
                        text = "Sign in with your phone — scan the QR or enter the code. Works on any network.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        modifier = Modifier.widthIn(max = 440.dp),
                    )
                }

                // Horizontal poster brand strip (same art as desktop carousel)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "FEATURED",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        userScrollEnabled = false,
                    ) {
                        items(animeList.size) { index ->
                            coil3.compose.AsyncImage(
                                model = animeList[index],
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(12.dp),
                                    ),
                                error = painterResource(Res.drawable.logo),
                            )
                        }
                    }
                    Text(
                        "Remote · ↑↓ move · OK select",
                        color = Color.White.copy(alpha = 0.35f),
                        fontSize = 13.sp,
                    )
                }
            }

            // Right — glass sign-in card (QR cloud login, password fallback)
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .widthIn(max = 480.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 36.dp, vertical = 32.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    if (state.tvUsePasswordLogin) "Sign in" else "Link this TV",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.tvUsePasswordLogin) {
                        "Welcome back to Anisurge"
                    } else {
                        "Open Anisurge on your phone → Settings → Sessions → Link TV"
                    },
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(24.dp))

                if (state.tvUsePasswordLogin) {
                    AuthForm(
                        state = state,
                        viewModel = viewModel,
                        centered = false,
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
                color = Color.White,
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                TvPairingQrCode(
                    payload = payload,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Or enter this code on your phone",
                color = Color.White.copy(alpha = 0.5f),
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

// ── Shared Desktop Layout ──────────────────────────────────────────────────
@Composable
private fun DesktopAuthLayout(state: AuthUiState, viewModel: AuthViewModel) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left side — promo content + carousel
        Row(
            modifier = Modifier.weight(3f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 60.dp, vertical = 40.dp)
            ) {
                Image(
                    painter = painterResource(Res.drawable.logo_txt),
                    contentDescription = "Anisuge Logo",
                    modifier = Modifier.height(60.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.height(40.dp))
                Text(
                    text = "Stream, Discover &\nDownload",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.text,
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.5).sp
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Find and download torrents, watch trailers, manage your list, search, browse and discover anime, watch together with friends and more, all in the same interface.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.textMuted,
                    fontSize = 16.sp,
                    lineHeight = 25.sp,
                )
            }
            Spacer(Modifier.width(60.dp))
            AnimeCarousel()
        }

        // Right side — angled dark form
        Box(
            modifier = Modifier
                .weight(2f)
                .fillMaxHeight()
                // custom shape for slanted edge using the exact math from flutter
                .graphicsLayer {
                    shadowElevation = 10f
                    clip = true
                    shape = object : Shape {
                        override fun createOutline(
                            size: Size,
                            layoutDirection: LayoutDirection,
                            density: Density
                        ): Outline {
                            val angle = 0.12f
                            val tanAngle = tan(angle)
                            val slantWidth = (size.height * tanAngle)
                            val path = Path().apply {
                                moveTo(slantWidth, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                            return Outline.Generic(path)
                        }
                    }
                }
                .background(AppColors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .padding(horizontal = 50.dp, vertical = 32.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuthForm(state = state, viewModel = viewModel, centered = true)
            }
        }
    }
}

// ── Mobile layout ────────────────────────────────────────────────────────────
@Composable
private fun MobileAuthLayout(state: AuthUiState, viewModel: AuthViewModel) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Image(
                painter = painterResource(Res.drawable.logo_txt),
                contentDescription = "AnisugeLogo",
                modifier = Modifier.height(76.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.height(32.dp))
            AuthForm(state = state, viewModel = viewModel, centered = false)
        }
    }
}

// ── Form Content ─────────────────────────────────────────────────────────────
@Composable
private fun AuthForm(
    state: AuthUiState,
    viewModel: AuthViewModel,
    centered: Boolean,
    tvMode: Boolean = false,
    externalIdentifierFocus: FocusRequester? = null,
) {
    val localIdFocus = remember { FocusRequester() }
    val identifierFocus = externalIdentifierFocus ?: localIdFocus
    val passwordFocus = remember { FocusRequester() }
    val otpFocus = remember { FocusRequester() }
    val submitFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Drop focus when switching modes so removed fields do not keep Android focus.
    LaunchedEffect(state.mode) {
        if (!tvMode) focusManager.safeClearFocus(force = true)
    }

    if (!tvMode) {
        Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                label = "auth_title",
            ) { mode ->
                Text(
                    text = when (mode) {
                        AuthMode.LOGIN -> "Welcome back"
                        AuthMode.REGISTER -> "Create account"
                        AuthMode.FORGOT_PASSWORD -> "Forgot password"
                        AuthMode.RESET_PASSWORD -> "Reset password"
                        AuthMode.TOTP_CHALLENGE -> "Two-factor authentication"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppColors.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.W700,
                    letterSpacing = (-0.5).sp
                )
            }
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                label = "auth_subtitle",
            ) { mode ->
                Text(
                    text = when (mode) {
                        AuthMode.LOGIN -> "Sign in to continue watching"
                        AuthMode.REGISTER -> "Create your Anisurge account"
                        AuthMode.FORGOT_PASSWORD -> "We'll email a secure reset code to your account"
                        AuthMode.RESET_PASSWORD -> "Enter the code from your email and choose a new password"
                        AuthMode.TOTP_CHALLENGE -> "Enter the code from your authenticator app"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.textMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W400,
                )
            }
        }
        Spacer(Modifier.height(28.dp))
    }

    // Domain switcher and sign-up toggle are noisy on TV remote — hide when tvMode.
    // (Fields + Sign in stay.)

    // Register: username
    if (state.mode == AuthMode.REGISTER) {
        AnisugTextField(
            value = state.displayName,
            onValueChange = viewModel::onDisplayNameChange,
            label = "Username",
            placeholder = "3–15 letters or numbers",
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(16.dp))
        AnisugTextField(
            value = state.identifier,
            onValueChange = viewModel::onIdentifierChange,
            label = "Email",
            placeholder = "Enter your email address",
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            onImeAction = { passwordFocus.safeRequestFocus() },
        )
        Spacer(Modifier.height(16.dp))
    }

    // Identifier field (email or username) — shown in LOGIN and FORGOT_PASSWORD
    if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.FORGOT_PASSWORD) {
        AnisugTextField(
            value = state.identifier,
            onValueChange = viewModel::onIdentifierChange,
            label = if (state.mode == AuthMode.LOGIN) "Email or Username" else "Email",
            placeholder = if (state.mode == AuthMode.LOGIN) "Enter your email or username" else "Enter your email address",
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
        )
        Spacer(Modifier.height(if (tvMode) 18.dp else 16.dp))
    }

    // RESET_PASSWORD / TOTP_CHALLENGE — OTP field
    if (state.mode == AuthMode.RESET_PASSWORD || state.mode == AuthMode.TOTP_CHALLENGE) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.surface)
                .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
                .padding(14.dp),
        ) {
            Column {
                Text(
                    if (state.mode == AuthMode.TOTP_CHALLENGE) "Authenticator" else "Code sent",
                    color = AppColors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W700,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (state.mode == AuthMode.TOTP_CHALLENGE) {
                        "Open your authenticator app (or use a backup code) for ${state.identifier.ifBlank { "your account" }}."
                    } else {
                        "Check ${state.identifier.ifBlank { "your email" }} for a 6-digit Anisurge reset code."
                    },
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        AnisugTextField(
            value = state.otp,
            onValueChange = viewModel::onOtpChange,
            label = "Verification Code",
            placeholder = if (state.mode == AuthMode.TOTP_CHALLENGE) {
                "6-digit code or backup code"
            } else {
                "6-digit email code"
            },
            keyboardType = if (state.mode == AuthMode.TOTP_CHALLENGE) KeyboardType.Text else KeyboardType.Number,
            imeAction = if (state.mode == AuthMode.TOTP_CHALLENGE) ImeAction.Done else ImeAction.Next,
            onImeAction = {
                if (state.mode == AuthMode.TOTP_CHALLENGE) viewModel.submit()
                else passwordFocus.safeRequestFocus()
            },
            focusRequester = otpFocus,
        )
        // Only after the field (and FocusRequester) is in the tree.
        SafeRequestFocusEffect(
            key = state.mode,
            enabled = true,
            delayMs = 100,
            requester = otpFocus,
        )
        Spacer(Modifier.height(16.dp))
    }

    // Password field
    if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.REGISTER || state.mode == AuthMode.RESET_PASSWORD) {
        AnisugTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = if (state.mode == AuthMode.RESET_PASSWORD) "New Password" else "Password",
            placeholder = "Enter your password",
            isPassword = true,
            keyboardType = KeyboardType.Password,
            imeAction = when (state.mode) {
                AuthMode.RESET_PASSWORD, AuthMode.REGISTER -> ImeAction.Next
                else -> ImeAction.Done
            },
            onImeAction = {
                when (state.mode) {
                    AuthMode.LOGIN -> viewModel.submit()
                    AuthMode.REGISTER -> { /* confirm field */ }
                    else -> { /* focus confirm */ }
                }
            },
            focusRequester = passwordFocus,
            fieldModifier = if (state.mode == AuthMode.LOGIN) {
                Modifier.focusProperties { up = identifierFocus; down = submitFocus; next = submitFocus }
            } else Modifier,
            tvMode = tvMode,
        )
        Spacer(Modifier.height(if (tvMode) 18.dp else 16.dp))
    }

    // Confirm Password field
    if (state.mode == AuthMode.REGISTER || state.mode == AuthMode.RESET_PASSWORD) {
        AnisugTextField(
            value = state.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChange,
            label = "Confirm Password",
            placeholder = if (state.mode == AuthMode.REGISTER) "Confirm your password" else "Confirm your new password",
            isPassword = true,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            onImeAction = { viewModel.submit() },
        )
        Spacer(Modifier.height(16.dp))
    }

    // Forgot password link
    if (state.mode == AuthMode.LOGIN) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(
                    onClick = {
                        focusManager.safeClearFocus()
                        viewModel.setMode(AuthMode.FORGOT_PASSWORD)
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Forgot password?",
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.W500,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    Spacer(Modifier.height(if (tvMode) 12.dp else 8.dp))

    if (tvMode) {
        val submitShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(submitShape)
                .background(if (state.isLoading) Color.White.copy(alpha = 0.55f) else Color.White)
                .tvFocusableClick(
                    enabled = !state.isLoading,
                    shape = submitShape,
                    focusRequester = submitFocus,
                    focusProps = {
                        if (state.mode == AuthMode.LOGIN) up = passwordFocus
                    },
                    scaleOnFocus = 1.04f,
                    onClick = { viewModel.submit() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.Black,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = when (state.mode) {
                        AuthMode.LOGIN -> "Sign in"
                        AuthMode.REGISTER -> "Create account"
                        AuthMode.FORGOT_PASSWORD -> "Send Reset Code"
                        AuthMode.RESET_PASSWORD -> "Reset Password"
                        AuthMode.TOTP_CHALLENGE -> "Verify"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                )
            }
        }
    } else {
        Button(
            onClick = { viewModel.submit() },
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .focusRequester(submitFocus)
                .then(
                    if (state.mode == AuthMode.LOGIN) Modifier.focusProperties { up = passwordFocus }
                    else Modifier
                ),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.accent,
                contentColor = AppColors.onAccent,
                disabledContainerColor = AppColors.accent.copy(alpha = 0.6f),
                disabledContentColor = AppColors.onAccent,
            ),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AppColors.onAccent, strokeWidth = 2.dp)
            } else {
                Text(
                    text = when (state.mode) {
                        AuthMode.LOGIN -> "Sign in"
                        AuthMode.REGISTER -> "Create account"
                        AuthMode.FORGOT_PASSWORD -> "Send Reset Code"
                        AuthMode.RESET_PASSWORD -> "Reset Password"
                        AuthMode.TOTP_CHALLENGE -> "Verify"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 0.5.sp,
                )
            }
        }
    }

    if (!tvMode) {
        Spacer(Modifier.height(8.dp))
        DomainSwitchRow(state = state, viewModel = viewModel)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val text = when (state.mode) {
                AuthMode.LOGIN -> "Don't have an account? "
                AuthMode.REGISTER -> "Already have an account? "
                else -> ""
            }
            val actionText = when (state.mode) {
                AuthMode.LOGIN -> "Sign up"
                AuthMode.REGISTER -> "Sign in"
                else -> "Back to sign in"
            }

            if (text.isNotEmpty()) {
                Text(
                    text = text,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                )
            }
            TextButton(
                onClick = {
                    focusManager.safeClearFocus()
                    if (state.mode == AuthMode.LOGIN || state.mode == AuthMode.REGISTER) viewModel.toggleMode()
                    else viewModel.setMode(AuthMode.LOGIN)
                },
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(
                    text = actionText,
                    fontWeight = FontWeight.W600,
                    fontSize = 13.sp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun AnisugTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    fieldModifier: Modifier = Modifier,
    tvMode: Boolean = false,
) {
    var showPassword by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val fieldShape = RoundedCornerShape(if (tvMode) 14.dp else 6.dp)
    val fieldHeight = if (tvMode) 56.dp else 48.dp

    Column {
        Text(
            text = label,
            fontSize = if (tvMode) 15.sp else 14.sp,
            fontWeight = FontWeight.W600,
            letterSpacing = 0.2.sp,
            color = AppColors.text,
            modifier = Modifier.padding(bottom = if (tvMode) 10.dp else 8.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .then(fieldModifier),
            textStyle = TextStyle(
                color = AppColors.text,
                fontSize = if (tvMode) 17.sp else 15.sp,
                fontWeight = FontWeight.W400,
            ),
            singleLine = true,
            visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction() }),
            interactionSource = interactionSource,
            cursorBrush = SolidColor(if (tvMode) Color.White else AppColors.text),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (tvMode) Color.White.copy(alpha = 0.08f) else AppColors.surface,
                            fieldShape,
                        )
                        .border(
                            width = when {
                                isFocused && tvMode -> TvTheme.focusBorder
                                isFocused -> 1.5.dp
                                else -> 1.dp
                            },
                            color = when {
                                isFocused && tvMode -> TvTheme.focusRingColor()
                                isFocused -> AppColors.accent
                                tvMode -> Color.White.copy(alpha = 0.12f)
                                else -> AppColors.border
                            },
                            shape = fieldShape,
                        )
                        .padding(horizontal = if (tvMode) 18.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = AppColors.textMuted,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.W400,
                            )
                        }
                        innerTextField()
                    }
                    if (isPassword) {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            // TV remotes: never park D-pad on the eye toggle — fields + Sign in only.
                            modifier = Modifier
                                .size(24.dp)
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
                                tint = if (isFocused) AppColors.text else AppColors.textDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        )
    }
}

// ── Carousel ────────────────────────────────────────────────────────────────
private val animeList = listOf(
    "https://artworks.thetvdb.com/banners/v4/series/424536/posters/68d6d5b36aa2f.jpg",
    "https://artworks.thetvdb.com/banners/v4/series/377543/posters/655f6f3591801.jpg",
    "https://artworks.thetvdb.com/banners/v4/series/355480/posters/68aa38e36a087.jpg",
    "https://artworks.thetvdb.com/banners/v4/series/421069/posters/67026a480c6d1.jpg",
    "https://artworks.thetvdb.com/banners/v4/series/414221/posters/639d9b966b354.jpg",
)

@Composable
private fun AnimeCarousel() {
    val listState = rememberLazyListState()
    
    // Auto-scroll loop
    LaunchedEffect(Unit) {
        while (true) {
            if (listState.layoutInfo.totalItemsCount > 0) {
                // smooth continuous scrolling, very slow
                listState.animateScrollBy(
                    value = 300000f,
                    animationSpec = tween(durationMillis = 10000000, easing = LinearEasing)
                )
            } else {
                kotlinx.coroutines.delay(100)
            }
        }
    }

    Box(
        modifier = Modifier
            .width(150.dp)
            .fillMaxHeight()
            .graphicsLayer {
                rotationZ = kotlin.math.atan(0.12).toFloat()
            }
    ) {
        // large number of elements to simulate infinite scrolling
        LazyColumn(
            state = listState,
            userScrollEnabled = false,
        ) {
            items(count = 1000) { index ->
                val url = animeList[index % animeList.size]
                Box(
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    coil3.compose.AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                        error = painterResource(Res.drawable.logo_txt) // fallback missing icon easily
                    )
                }
            }
        }
    }
}

// ── Dripping background ──────────────────────────────────────────────────────
@Composable
private fun DrippingBackground() {
    val transition = rememberInfiniteTransition()
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val v = value
        
        val paintColor = Color.White.copy(alpha = 0.9f)
        val path = Path().apply {
            moveTo(0f, 0f)
            for (xi in 0..width.toInt()) {
                val x = xi.toFloat()
                val y = 40f +
                    (sin((x / width * 4 * PI) + (v * 2 * PI)) * 20f).toFloat() +
                    (sin((x / width * 8 * PI) + (v * 4 * PI)) * 10f).toFloat() +
                    max(0.0, sin((x / width * 10 * PI) + (v * 2 * PI)) * 60.0).toFloat()
                lineTo(x, y)
            }
            lineTo(width, 0f)
            close()
        }
        drawPath(path, paintColor)

        // Detached drops
        for (i in 0 until 5) {
            val dropX = width * (0.2f + i * 0.15f)
            val dropProgress = ((v * 2f + i * 0.3f) % 1.0f)
            val dropY = 60f + dropProgress * 200f

            if (dropY > 80f) {
                val dropSize = 4f + 4f * dropProgress
                drawOval(
                    color = Color.White.copy(alpha = 0.8f),
                    topLeft = Offset(dropX - dropSize, dropY - dropSize * 2),
                    size = Size(dropSize * 2, dropSize * 4)
                )
            }
        }
    }
}

// ── BoxWithConstraints shim ──────────────────────────────────────────────────
@Composable
private fun BoxWithConstraints(content: @Composable androidx.compose.foundation.layout.BoxWithConstraintsScope.() -> Unit) = 
    androidx.compose.foundation.layout.BoxWithConstraints(content = content)

@Composable
private fun DomainSwitchRow(state: AuthUiState, viewModel: AuthViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.isCustomDomain) {
            Text(
                "Using: ${state.customDomainLabel.removePrefix("https://")}",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { viewModel.switchDomain() },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text("Switch back", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            }
        } else {
            TextButton(
                onClick = { viewModel.switchDomain() },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text("Switch to backup domain", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}
