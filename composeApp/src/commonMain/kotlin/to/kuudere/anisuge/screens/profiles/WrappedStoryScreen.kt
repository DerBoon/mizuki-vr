package com.r3ap3redit.anisurgex.screens.profiles

import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo_txt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.r3ap3redit.anisurgex.data.models.ViewingInsights
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.RecapCardExportResult
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.SafeRequestFocusEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

private val StoryInk = Color.White
private val StoryMuted = Color(0xFFA0A0B2)
private val StoryBackground = Color(0xFF07070A)
private val StorySurface = Color(0xFF131219)
private val StoryBorder = Color(0xFF242330)

@Composable
internal fun WrappedStoryDialog(
    data: ViewingInsights,
    profileName: String,
    onDismiss: () -> Unit,
    onSaveCard: suspend (ImageBitmap) -> RecapCardExportResult,
    isAuthorized: () -> Boolean,
    terms: String = "",
    reportingPeriod: String? = null,
) {
    val strings = LocalAppStrings.current.viewing
    var showTerms by remember { mutableStateOf(false) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    PlatformBackHandler(enabled = true, onBack = { if (showTerms) showTerms = false else onDismiss() })
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        WrappedStoryContent(
            data = data,
            profileName = profileName,
            onDismiss = onDismiss,
            onSaveCard = onSaveCard,
            isAuthorized = isAuthorized,
            playbackActive = lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !showTerms,
            reduceMotion = motionScale == 0f,
            onAbout = if (terms.isBlank()) null else ({ if (isAuthorized()) showTerms = true }),
        )
        if (showTerms && isAuthorized()) {
            AlertDialog(
                onDismissRequest = { showTerms = false },
                title = { Text(strings.insightsTermsTitle, fontWeight = FontWeight.Bold) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        reportingPeriod?.let { Text(it) }
                        Text(terms)
                        Text(strings.insightsDescription)
                        Text(strings.utcReporting)
                        Text(strings.recapPrivacy)
                    }
                },
                confirmButton = { TextButton(onClick = { showTerms = false }) { Text(strings.close) } },
            )
        }
    }
}

@Composable
internal fun WrappedStoryContent(
    data: ViewingInsights,
    profileName: String,
    onDismiss: () -> Unit,
    onSaveCard: suspend (ImageBitmap) -> RecapCardExportResult,
    isAuthorized: () -> Boolean,
    playbackActive: Boolean = true,
    reduceMotion: Boolean = false,
    initialSlide: Int = 0,
    slideDurationMs: Int? = null,
    onAbout: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current.viewing
    val slides = remember(data) { wrappedSlides(data) }
    var index by remember(data, profileName) { mutableIntStateOf(initialSlide.coerceIn(slides.indices)) }
    var paused by remember(data, profileName) { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var invalidated by remember { mutableStateOf(false) }
    val authorization by rememberUpdatedState(isAuthorized)
    val close by rememberUpdatedState(onDismiss)
    val rootFocus = remember { FocusRequester() }
    val progress = remember(data, profileName) { Animatable(0f) }
    var progressIndex by remember(data, profileName) { mutableIntStateOf(-1) }
    val slide = slides[index]
    val canAdvance = index < slides.lastIndex
    val manual = paused || reduceMotion
    val accent = AppColors.accent

    fun allowed(): Boolean {
        if (invalidated) return false
        if (!authorization()) {
            invalidated = true
            close()
            return false
        }
        return true
    }
    fun move(delta: Int) {
        if (!saving && allowed()) index = wrappedNextIndex(index, delta, slides.size)
    }
    fun restart() {
        if (!saving && allowed()) { index = 0; paused = false }
    }
    fun togglePause() {
        if (!saving && allowed()) paused = !paused
    }

    SafeRequestFocusEffect(data, requester = rootFocus)
    LaunchedEffect(index, manual, holding, playbackActive, saving, slideDurationMs) {
        if (progressIndex != index) {
            progress.snapTo(0f)
            progressIndex = index
        }
        val duration = slide.durationMillis ?: return@LaunchedEffect
        if (manual || holding || !playbackActive || saving || !hasWrappedPlayback(data) || !allowed()) return@LaunchedEffect
        val remaining = ((slideDurationMs ?: duration).coerceAtLeast(1) * (1f - progress.value)).toInt().coerceAtLeast(1)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        if (allowed() && index < slides.lastIndex) index++
    }
    if (invalidated) return

    BoxWithConstraints(
        Modifier.fillMaxSize().background(StoryBackground)
            .testTag("wrapped-story")
            .focusRequester(rootFocus)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyUp || event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) false
                else when (event.key) {
                    Key.DirectionLeft -> { move(-1); true }
                    Key.DirectionRight -> { move(1); true }
                    Key.Spacebar -> { togglePause(); true }
                    else -> false
                }
            }.focusable(),
    ) {
        val compact = maxWidth < 600.dp
        val storyContainerWidth = if (compact) maxWidth else minOf(480.dp, maxWidth - 32.dp)
        WrappedStoryBackground(slide, accent, reduceMotion)

        Column(
            modifier = Modifier
                .width(storyContainerWidth)
                .fillMaxHeight()
                .safeDrawingPadding()
                .align(Alignment.Center),
        ) {
            // Header Bar
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(Res.drawable.logo_txt),
                    contentDescription = "Mizuki",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(20.dp).widthIn(max = 110.dp),
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                ) {
                    Text(
                        data.year.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                if (onAbout != null) StoryIconButton(strings.insightsTermsTitle, Icons.Outlined.Info, onAbout, enabled = !saving, tag = "story-about")
                if (slide.durationMillis != null && hasWrappedPlayback(data) && !reduceMotion) {
                    StoryIconButton(
                        if (manual) strings.wrappedResume else strings.wrappedPause,
                        if (manual) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        { togglePause() }, enabled = !saving, tag = "story-pause",
                    )
                }
                StoryIconButton(strings.close, Icons.Outlined.Close, { close() }, tag = "story-close")
            }

            // Progress Indicators
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                    .semantics { contentDescription = strings.wrappedStep(index + 1, slides.size) },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                slides.forEachIndexed { i, _ ->
                    Box(Modifier.weight(1f).height(2.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                        val fraction = when {
                            i < index -> 1f
                            i == index && slide == WrappedSlide.Outro -> 1f
                            i == index -> progress.value
                            else -> 0f
                        }
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color.White))
                    }
                }
            }

            // Slide Content
            AnimatedContent(
                targetState = index,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (reduceMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else (fadeIn(tween(220)) + slideInVertically(tween(300)) { it / 24 }) togetherWith fadeOut(tween(160))
                },
                label = "wrapped-slide",
            ) { page ->
                Box(
                    Modifier.fillMaxSize().testTag("story-tap")
                        .pointerInput(page) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                holding = true
                                try {
                                    val up = waitForUpOrCancellation()
                                    if (up != null) {
                                        up.consume()
                                        val dx = up.position.x - down.position.x
                                        val swipeThreshold = 40.dp.toPx()
                                        if (dx < -swipeThreshold) {
                                            move(1)
                                        } else if (dx > swipeThreshold) {
                                            move(-1)
                                        } else if (up.uptimeMillis - down.uptimeMillis < 250L) {
                                            if (up.position.x < size.width / 3f) move(-1) else move(1)
                                        }
                                    }
                                } finally {
                                    holding = false
                                }
                            }
                        },
                ) {
                    if (slides[page] == WrappedSlide.Outro) {
                        StoryOutro(data, profileName, onSaveCard, ::allowed, saving, { saving = it }, ::restart)
                    } else {
                        StorySlideBody(slides[page], data, profileName, compact, reduceMotion, accent)
                    }
                }
            }

            // Footer Navigation
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StoryIconButton(strings.wrappedPrevious, Icons.AutoMirrored.Outlined.ArrowBack, { move(-1) }, enabled = index > 0 && !saving, tag = "story-previous")
                Text(
                    if (slide == WrappedSlide.Outro) strings.wrappedMeasured else strings.wrappedTapHint,
                    Modifier.weight(1f).padding(horizontal = 8.dp),
                    color = StoryMuted, fontSize = 11.sp, textAlign = TextAlign.Center,
                )
                StoryIconButton(strings.wrappedNext, Icons.AutoMirrored.Outlined.ArrowForward, { move(1) }, enabled = canAdvance && !saving, tag = "story-next")
            }
        }
    }
}

@Composable
internal fun WrappedAvailabilityDialog(
    loading: Boolean,
    error: String?,
    coverageStartedAt: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    deliveryStatus: String? = null,
) {
    val strings = LocalAppStrings.current.viewing
    PlatformBackHandler(enabled = true, onBack = onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(StoryBackground).testTag("wrapped-availability")) {
            val compact = maxWidth < 600.dp
            WrappedStoryBackground(WrappedSlide.Intro, AppColors.accent, reduceMotion = false)
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(Res.drawable.logo_txt), contentDescription = "Mizuki", contentScale = ContentScale.Fit, modifier = Modifier.height(20.dp))
                    Spacer(Modifier.weight(1f))
                    StoryIconButton(strings.close, Icons.Outlined.Close, onDismiss)
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp)
                        .testTag(if (loading) "wrapped-loading" else if (error != null) "wrapped-error" else "wrapped-empty"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    StoryLabel(strings.wrappedTitle)
                    Spacer(Modifier.height(20.dp))
                    StoryTitle(
                        if (loading) strings.wrappedPreparing else if (error != null) strings.wrappedUnavailableHeadline else strings.wrappedEmptyHeadline,
                        if (compact) 28.sp else 38.sp,
                    )
                    Spacer(Modifier.height(20.dp))
                    if (loading) {
                        CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                    } else {
                        StoryCaption(error ?: strings.wrappedEmptyDescription)
                        if (error == null) {
                            Spacer(Modifier.height(16.dp))
                            StoryCaption(strings.wrappedRecordingHint, 13f)
                            coverageStartedAt?.let {
                                Spacer(Modifier.height(12.dp))
                                StoryCaption(strings.coverageSince(it.take(10)), 12f)
                            }
                        }
                        deliveryStatus?.let {
                            Spacer(Modifier.height(18.dp))
                            Text(it, Modifier.widthIn(max = 600.dp).testTag("wrapped-upload-status"), color = StoryMuted, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(26.dp))
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.heightIn(min = 44.dp).testTag("wrapped-retry"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                        ) { Text(strings.retry, fontWeight = FontWeight.SemiBold) }
                    }
                }
                Text(strings.wrappedMeasured, Modifier.fillMaxWidth().padding(24.dp), color = StoryMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun StoryEyebrow(
    label: String,
    accent: Color = AppColors.accent,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.padding(bottom = 14.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Text(
                text = label.uppercase(),
                color = Color(0xFFE2E1EC),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
        }
    }
}

@Composable
private fun WrappedStoryBackground(slide: WrappedSlide, accent: Color, reduceMotion: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "wrapped-ambient")
    val pulse by if (reduceMotion) remember { mutableStateOf(1f) } else infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(4200, easing = EaseInOutQuad), RepeatMode.Reverse),
        label = "ambient-pulse",
    )

    Canvas(Modifier.fillMaxSize()) {
        // Pure deep dark OLED base
        drawRect(StoryBackground)

        // Subtle, elegant ambient auras per slide (minimal soft diffused glow)
        val (primaryAura, secondaryAura) = when (slide) {
            WrappedSlide.Intro -> Color(0xFF4F46E5) to Color(0xFF7C3AED)
            WrappedSlide.Time -> Color(0xFFD97706) to Color(0xFF7C3AED)
            WrappedSlide.Completed -> Color(0xFF059669) to Color(0xFF0D9488)
            WrappedSlide.Titles -> Color(0xFF0284C7) to Color(0xFF4F46E5)
            WrappedSlide.Months -> Color(0xFF059669) to Color(0xFF0284C7)
            WrappedSlide.Genres -> Color(0xFF7C3AED) to Color(0xFFDB2777)
            WrappedSlide.Top -> Color(0xFFD97706) to Color(0xFFE11D48)
            WrappedSlide.Outro -> Color(0xFF6366F1) to Color(0xFFD97706)
        }

        val topAuraCenter = Offset(size.width * 0.75f, size.height * 0.20f)
        val bottomAuraCenter = Offset(size.width * 0.25f, size.height * 0.80f)

        // Soft, diffused top glow
        drawRect(
            Brush.radialGradient(
                listOf(primaryAura.copy(alpha = 0.18f * pulse), Color.Transparent),
                topAuraCenter,
                size.maxDimension * 0.85f,
            ),
        )

        // Soft, diffused bottom glow
        drawRect(
            Brush.radialGradient(
                listOf(secondaryAura.copy(alpha = 0.14f * pulse), Color.Transparent),
                bottomAuraCenter,
                size.maxDimension * 0.75f,
            ),
        )

        // Subtle top & bottom vignette to guarantee text legibility
        drawRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent), 0f, size.height * 0.15f),
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), size.height * 0.85f, size.height),
        )
    }
}

@Composable
private fun StorySlideBody(slide: WrappedSlide, data: ViewingInsights, profileName: String, compact: Boolean, reduceMotion: Boolean, accent: Color) {
    val strings = LocalAppStrings.current.viewing
    var revealed by remember(slide) { mutableStateOf(reduceMotion) }
    LaunchedEffect(slide) { revealed = true }

    val contentAlpha by animateFloatAsState(if (revealed) 1f else 0f, tween(if (reduceMotion) 0 else 350), label = "body-a")
    val contentY by animateFloatAsState(if (revealed) 0f else 24f, tween(if (reduceMotion) 0 else 400, easing = EaseOutCubic), label = "body-y")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = if (compact) 24.dp else 36.dp, vertical = 24.dp)
            .graphicsLayer { alpha = contentAlpha; translationY = contentY }
            .testTag("story-slide-${slide.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (slide) {
            WrappedSlide.Intro -> {
                StoryEyebrow("${data.year} WRAPPED", AppColors.accent)
                StoryTitle(strings.wrappedYourYear(profileName), if (compact) 32.sp else 40.sp)
                Spacer(Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StorySurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                profileName.take(1).uppercase().ifBlank { "M" },
                                color = StoryInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = profileName.ifBlank { "Viewer" },
                                color = StoryInk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Mizuki Streaming Archive · ${data.year}",
                                color = StoryMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                data.coverageStartedAt?.let {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.04f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    ) {
                        Text(
                            strings.coverageSince(it.take(10)),
                            color = StoryMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
                StoryCaption(strings.wrappedSubtitle, 14f)
                if (!hasWrappedPlayback(data)) {
                    Spacer(Modifier.height(18.dp))
                    StoryCaption(strings.noViewingInsights)
                }
            }

            WrappedSlide.Time -> {
                val formattedTime = viewingDuration(data.watchSeconds)
                val daysDouble = data.watchSeconds / 86400.0
                val daysFormatted = if (daysDouble >= 1.0) ((daysDouble * 10).toInt() / 10f).toString() else null

                StoryEyebrow("TOTAL TIME", AppColors.accent)
                StoryTitle(strings.wrappedTimeHeadline, if (compact) 24.sp else 30.sp)
                Spacer(Modifier.height(20.dp))

                // Hero Stat: viewingDuration e.g. "13:30" (checked by tests)
                Text(
                    formattedTime,
                    color = Color.White,
                    fontSize = (if (compact) 72f else 88f).sp,
                    lineHeight = (if (compact) 72f else 88f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.wrappedTimeUnit.uppercase(),
                    color = StoryMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.5.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    strings.wrappedTimeSubline,
                    color = StoryMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                if (daysFormatted != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.05f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    ) {
                        Text(
                            "Roughly $daysFormatted full days of anime",
                            color = StoryInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                StoryCaption(strings.wrappedMeasured, 12f)
                if (data.watchSeconds < 60) {
                    Spacer(Modifier.height(4.dp))
                    StoryCaption(strings.wrappedRecordedSeconds(data.watchSeconds.toInt()), 12f)
                }
            }

            WrappedSlide.Completed -> {
                val animatedCount by animateIntAsState(
                    if (revealed) data.completedSeries else 0,
                    tween(if (reduceMotion) 0 else 800, easing = EaseOutCubic),
                    label = "completed",
                )

                StoryEyebrow("COMPLETED SERIES", AppColors.accent)
                StoryTitle(strings.wrappedCompletedHeadline, if (compact) 24.sp else 30.sp)
                Spacer(Modifier.height(20.dp))

                Text(
                    animatedCount.toString(),
                    color = Color.White,
                    fontSize = (if (compact) 84f else 100f).sp,
                    lineHeight = (if (compact) 84f else 100f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-3).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    strings.wrappedCompletedSubline(data.completedSeries),
                    color = StoryMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                StoryCaption(strings.insightsCompletionNote, 12f)
            }

            WrappedSlide.Titles -> {
                val animatedAnime by animateIntAsState(
                    if (revealed) data.anime else 0,
                    tween(if (reduceMotion) 0 else 800, easing = EaseOutCubic),
                    label = "anime-count",
                )
                val animatedEps by animateIntAsState(
                    if (revealed) data.episodes else 0,
                    tween(if (reduceMotion) 0 else 800, easing = EaseOutCubic),
                    label = "eps-count",
                )

                StoryEyebrow("EXPLORATION", AppColors.accent)
                StoryTitle(strings.wrappedTitlesHeadline, if (compact) 24.sp else 30.sp)
                Spacer(Modifier.height(24.dp))

                Row(
                    Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StorySurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 14.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                animatedAnime.toString(),
                                color = Color.White,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.5).sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "ANIME TITLES",
                                color = StoryMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StorySurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 14.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                animatedEps.toString(),
                                color = Color.White,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.5).sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "EPISODES",
                                color = StoryMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    strings.wrappedTitlesSubline,
                    color = StoryMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                StoryCaption(strings.wrappedDistinctTitlesNote, 12f)
            }

            WrappedSlide.Months -> {
                val months = wrappedMonths(data)
                val peakIdx = months.indexOf(months.maxOrNull())
                val peakMonth = if (peakIdx >= 0 && months[peakIdx] > 0) strings.monthlyViewingLabel(peakIdx + 1) else null
                val peakHours = if (peakIdx >= 0 && months[peakIdx] > 0) viewingDuration(months[peakIdx]) else null

                StoryEyebrow("MONTHLY RHYTHM", AppColors.accent)
                StoryTitle(
                    if (peakMonth != null) strings.wrappedMonthsHeadline(peakMonth) else strings.wrappedMonthsFallback,
                    if (compact) 24.sp else 30.sp,
                )
                Spacer(Modifier.height(20.dp))

                Box(Modifier.fillMaxWidth().widthIn(max = 440.dp)) {
                    StoryMonthBars(data, compact, revealed, reduceMotion, accent)
                }
                Spacer(Modifier.height(18.dp))

                if (peakMonth != null && peakHours != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.05f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                            Text(
                                "Peak: $peakMonth · $peakHours",
                                color = StoryInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            WrappedSlide.Genres -> {
                val genres = wrappedGenres(data)
                val topGenre = genres.firstOrNull()

                StoryEyebrow("TOP GENRES", AppColors.accent)
                StoryTitle(
                    topGenre?.let { strings.wrappedGenresHeadline(it.name) } ?: strings.wrappedGenresFallback,
                    if (compact) 24.sp else 30.sp,
                )
                Spacer(Modifier.height(20.dp))

                if (topGenre != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StorySurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("01", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp))
                                Text(topGenre.name, color = StoryInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.08f),
                                ) {
                                    Text(
                                        viewingDuration(topGenre.watchSeconds),
                                        color = StoryInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (genres.size > 1) {
                                Spacer(Modifier.height(16.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                                Spacer(Modifier.height(12.dp))
                                genres.drop(1).forEachIndexed { i, genre ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("0${i + 2}", color = StoryMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.width(10.dp))
                                        Text(genre.name, color = StoryInk.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                        Text(viewingDuration(genre.watchSeconds), color = StoryMuted, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                StoryCaption(strings.wrappedGenreOverlap, 12f)
            }

            WrappedSlide.Top -> {
                val titles = wrappedAnime(data)
                val topAnime = titles.firstOrNull()

                StoryEyebrow("TOP ANIME", AppColors.accent)
                StoryTitle(strings.wrappedTopHeadline, if (compact) 24.sp else 30.sp)
                Spacer(Modifier.height(6.dp))
                Text(strings.wrappedTopSubline, color = StoryMuted, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))

                if (topAnime != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StorySurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    ) {
                        Column(
                            Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("01", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                topAnime.title,
                                color = StoryInk,
                                fontSize = if (compact) 20.sp else 24.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = if (compact) 26.sp else 30.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.08f),
                            ) {
                                Text(
                                    "${viewingDuration(topAnime.watchSeconds)} watched",
                                    color = StoryInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    if (titles.size > 1) {
                        Spacer(Modifier.height(14.dp))
                        titles.drop(1).forEachIndexed { i, title ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StorySurface.copy(alpha = 0.6f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StoryBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).padding(vertical = 3.dp),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("0${i + 2}", color = StoryMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        title.title,
                                        color = StoryInk.copy(alpha = 0.85f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(viewingDuration(title.watchSeconds), color = StoryMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            WrappedSlide.Outro -> Unit
        }
    }
}

@Composable
private fun StoryMonthBars(data: ViewingInsights, compact: Boolean, revealed: Boolean, reduceMotion: Boolean, accent: Color) {
    val strings = LocalAppStrings.current.viewing
    val months = wrappedMonths(data)
    val maximum = months.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val peakIndex = months.indexOf(months.maxOrNull())

    Row(
        Modifier.fillMaxWidth().height(if (compact) 180.dp else 210.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEachIndexed { i, seconds ->
            val fraction by animateFloatAsState(
                if (revealed) (seconds / maximum).toFloat() else 0f,
                tween(if (reduceMotion) 0 else 600, delayMillis = if (reduceMotion) 0 else i * 30),
                label = "month-$i",
            )
            val isPeak = seconds > 0 && i == peakIndex

            Column(
                Modifier.weight(1f).clearAndSetSemantics {
                    contentDescription = "${strings.monthlyViewingLabel(i + 1)} ${data.year}: ${viewingDuration(seconds)} (${strings.wrappedTimeUnit})"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                    )
                    if (seconds > 0) {
                        Box(
                            Modifier.fillMaxWidth()
                                .fillMaxHeight(fraction.coerceAtLeast(0.06f))
                                .clip(CircleShape)
                                .background(if (isPeak) accent else Color.White.copy(alpha = 0.35f)),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (compact) (i + 1).toString() else strings.monthlyViewingLabel(i + 1).take(3),
                    color = if (isPeak) Color.White else StoryMuted,
                    fontSize = 11.sp,
                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryOutro(
    data: ViewingInsights,
    profileName: String,
    onSaveCard: suspend (ImageBitmap) -> RecapCardExportResult,
    isAuthorized: () -> Boolean,
    saving: Boolean,
    onSaving: (Boolean) -> Unit,
    onReplay: () -> Unit,
) {
    val strings = LocalAppStrings.current.viewing

    val scope = rememberCoroutineScope()
    var selectedTheme by remember { mutableStateOf(RecapCardTheme.Sunset) }
    val card = rememberRecapCardBitmap(data, profileName, theme = selectedTheme)
    val latestSave by rememberUpdatedState(onSaveCard)
    val latestGuard by rememberUpdatedState(isAuthorized)
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 600.dp
        val previewWidth = minOf(if (compact) maxWidth - 48.dp else 340.dp, ((maxHeight - 320.dp).coerceAtLeast(180.dp)) * (2f / 3f))

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp).testTag("story-slide-Outro"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StoryEyebrow("RECAP", AppColors.accent)
            StoryTitle(strings.wrappedOutroHeadline, if (compact) 26.sp else 34.sp)
            Spacer(Modifier.height(14.dp))

            // Minimal Theme Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                RecapCardTheme.entries.forEach { theme ->
                    val selected = theme == selectedTheme
                    Surface(
                        onClick = { selectedTheme = theme },
                        shape = CircleShape,
                        color = if (selected) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
                        ),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(theme.primaryAura))
                            Text(
                                theme.displayName,
                                color = if (selected) Color.White else StoryMuted,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            // Card Preview
            Image(
                bitmap = card,
                contentDescription = strings.wrappedCardDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.width(previewWidth).aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
            )

            Spacer(Modifier.height(20.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        if (saving || !latestGuard()) return@Button
                        onSaving(true)
                        message = null
                        error = false
                        scope.launch {
                            try {
                                when (latestSave(card)) {
                                    RecapCardExportResult.Saved -> if (latestGuard()) message = strings.wrappedSaveSucceeded
                                    RecapCardExportResult.Cancelled -> Unit
                                    RecapCardExportResult.Unauthorized -> { error = true; message = strings.wrappedAccessExpired }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                if (latestGuard()) { error = true; message = strings.wrappedSaveFailed }
                            } finally {
                                onSaving(false)
                            }
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 44.dp).testTag("story-save"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.onAccent)
                    else Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.wrappedSaveCard, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = {
                        if (!latestGuard()) return@OutlinedButton
                        runCatching { com.r3ap3redit.anisurgex.platform.copyToClipboard(wrappedRecapText(data, strings)) }
                            .onSuccess { copied = true; message = strings.recapCopied; error = false }
                            .onFailure { error = true; message = strings.insightsCopyFailed }
                    },
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StoryInk),
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                ) {
                    Icon(if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.shareRecap, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            message?.let { Text(it, color = if (error) Color(0xFFFF9696) else Color(0xFF9DE5C2), fontSize = 13.sp, textAlign = TextAlign.Center) }
            StoryCaption(strings.wrappedPreviewHint, 12f)
            TextButton(onClick = onReplay, enabled = !saving, colors = ButtonDefaults.textButtonColors(contentColor = StoryInk)) {
                Icon(Icons.Outlined.Replay, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.wrappedReplay, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun StoryIconButton(label: String, icon: ImageVector, onClick: () -> Unit, enabled: Boolean = true, tag: String = "") {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(42.dp).testTag(tag).mizukiGlass(shape = CircleShape)
            .background(StorySurface.copy(alpha = 0.70f), CircleShape),
    ) {
        Icon(icon, contentDescription = label, tint = StoryInk.copy(alpha = if (enabled) 1f else 0.25f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun StoryTitle(text: String, size: androidx.compose.ui.unit.TextUnit) {
    Text(
        text,
        Modifier.widthIn(max = 600.dp).semantics { heading() },
        color = StoryInk,
        fontSize = size,
        lineHeight = size * 1.15f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StoryCaption(text: String, fontSize: Float = 15f) {
    Text(
        text,
        Modifier.widthIn(max = 560.dp),
        color = StoryMuted,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * 1.45f).sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StoryLabel(text: String) {
    Text(
        text.uppercase(),
        color = StoryMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        textAlign = TextAlign.Center,
    )
}
