package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val GOLD = Color(0xFFFFD54F)
private val GOLD_LIGHT = Color(0xFFFFF176)
private val GOLD_BRIGHT = Color(0xFFFFECB3)
private val PURPLE = Color(0xFFBF80FF)
private val CYAN = Color(0xFF4DD0E1)
private val PINK = Color(0xFFFF6B9D)
private val ORANGE = Color(0xFFFF8A65)
private val WHITE = Color.White

// ── Confetti particle with physics ───────────────────────────────────────────────
private data class Confetti(
    val x: Float, // initial normalized x (0..1)
    val y: Float, // initial normalized y (0..1)
    val vx: Float, // horizontal velocity
    val vy: Float, // initial vertical velocity (upward burst)
    val size: Float,
    val color: Color,
    val rotation: Float, // initial rotation
    val rotationSpeed: Float,
    val shape: Int, // 0=rect, 1=circle, 2=triangle
    val life: Float, // 0.6..1.0 fraction of total duration
    val delay: Float, // 0..0.3 stagger start
)

// ── Sparkle particle ─────────────────────────────────────────────────────────────
private data class Sparkle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val life: Float,
)

@Composable
fun LevelUpOverlay(
    newLevel: Int,
    onDismiss: () -> Unit,
) {
    val FLASH_WHITE = remember { Animatable(0f) }
    val BACKDROP = remember { Animatable(0f) }
    val BADGE_SCALE = remember { Animatable(0.15f) }
    val BADGE_ALPHA = remember { Animatable(0f) }
    val TITLE_ALPHA = remember { Animatable(0f) }
    val TITLE_Y = remember { Animatable(60f) }
    val SUB_ALPHA = remember { Animatable(0f) }
    val CONFETTI_PROGRESS = remember { Animatable(0f) }
    val SPARKLE_PROGRESS = remember { Animatable(0f) }
    val RING_ALPHA = remember { Animatable(0f) }
    val RING_SCALE = remember { Animatable(0.2f) }

    // Emit confetti from top of screen, falling down with gravity
    val confetti = remember {
        val rng = Random(123)
        val colors = listOf(GOLD, GOLD_LIGHT, PURPLE, CYAN, PINK, ORANGE, WHITE)
        (0..120).map {
            Confetti(
                x = rng.nextFloat(),
                y = -0.05f, // start above screen
                vx = (rng.nextFloat() - 0.5f) * 80f, // horizontal drift
                vy = -(80f + rng.nextFloat() * 120f), // initial upward burst
                size = 6f + rng.nextFloat() * 10f,
                color = colors.random(rng),
                rotation = rng.nextFloat() * 360f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 720f,
                shape = rng.nextInt(3),
                life = 0.5f + rng.nextFloat() * 0.5f,
                delay = rng.nextFloat() * 0.25f,
            )
        }
    }

    // Center sparkle burst
    val sparkles = remember {
        val rng = Random(77)
        val colors = listOf(GOLD_LIGHT, PURPLE, CYAN, WHITE)
        (0..40).map {
            Sparkle(
                angle = rng.nextFloat() * 360f,
                speed = 0.3f + rng.nextFloat() * 0.7f,
                size = 3f + rng.nextFloat() * 5f,
                color = colors.random(rng),
                life = 0.4f + rng.nextFloat() * 0.6f,
            )
        }
    }

    // ── TIMELINE (total ~5 seconds) ─────────────────────────────────────
    LaunchedEffect(Unit) {
        // Phase 1: Screen flash + backdrop
        launch { FLASH_WHITE.animateTo(1f, tween(60)); FLASH_WHITE.animateTo(0f, tween(350)) }
        launch { BACKDROP.animateTo(1f, tween(200)) }

        // Phase 2: Badge spring in
        launch {
            delay(80)
            BADGE_ALPHA.animateTo(1f, tween(150))
            BADGE_SCALE.animateTo(1.15f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
            BADGE_SCALE.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }

        // Phase 3: Ring expand + sparkles
        launch {
            delay(120)
            RING_ALPHA.animateTo(1f, tween(180))
            RING_SCALE.animateTo(4f, tween(durationMillis = 1400, easing = FastOutSlowInEasing))
            RING_ALPHA.animateTo(0f, tween(500))
        }
        launch {
            delay(150)
            SPARKLE_PROGRESS.animateTo(1f, tween(durationMillis = 1600, easing = FastOutSlowInEasing))
        }

        // Phase 4: Confetti falls (long-duration, gravity-driven)
        launch {
            delay(80)
            CONFETTI_PROGRESS.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))
        }

        // Phase 5: Title slides up
        launch {
            delay(200)
            TITLE_ALPHA.animateTo(1f, tween(250))
            TITLE_Y.animateTo(0f, tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }

        // Phase 6: Subtitle
        launch {
            delay(550)
            SUB_ALPHA.animateTo(1f, tween(300))
        }

        // Phase 7: Dismiss after long hold
        delay(4200)
        launch { BACKDROP.animateTo(0f, tween(400)) }
        launch { TITLE_ALPHA.animateTo(0f, tween(250)) }
        launch { SUB_ALPHA.animateTo(0f, tween(200)) }
        launch { BADGE_ALPHA.animateTo(0f, tween(250)) }
        delay(450)
        onDismiss()
    }

    val screenW = 1080f // approximate; we use fillMaxSize
    val screenH = 2400f

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = BACKDROP.value * 0.8f)),
        contentAlignment = Alignment.Center,
    ) {
        // Flash overlay
        Box(Modifier.fillMaxSize().alpha(FLASH_WHITE.value * 0.5f).background(WHITE))

        // ─── Confetti canvas ─────────────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dt = CONFETTI_PROGRESS.value
            val w = size.width
            val h = size.height
            val gravity = h * 1.6f // gravity pulls confetti down
            val airResistance = 0.7f

            for (c in confetti) {
                val localT = ((dt - c.delay) / c.life).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) continue

                val t = localT
                val px = c.x * w + c.vx * t * w * 0.15f
                val py = c.y * h + c.vy * t * h * 0.008f + 0.5f * gravity * t * t
                val rotDeg = c.rotation + c.rotationSpeed * t
                val alpha = (1f - t) * 0.85f

                // Skip if off screen
                if (py > h + 40f || px < -40f || px > w + 40f) continue

                withTransform({
                    rotate(rotDeg, Offset(px, py))
                }) {
                    when (c.shape) {
                        0 -> { // Rectangle
                            val rw = c.size * 1.4f
                            val rh = c.size * 0.6f
                            drawRect(
                                color = c.color.copy(alpha = alpha),
                                topLeft = Offset(px - rw / 2, py - rh / 2),
                                size = Size(rw, rh),
                            )
                        }

                        1 -> { // Circle
                            drawCircle(
                                color = c.color.copy(alpha = alpha),
                                radius = c.size * 0.6f,
                                center = Offset(px, py),
                            )
                        }

                        2 -> { // Triangle
                            val s = c.size * 0.7f
                            val path = Path().apply {
                                moveTo(px, py - s)
                                lineTo(px + s * 0.87f, py + s * 0.5f)
                                lineTo(px - s * 0.87f, py + s * 0.5f)
                                close()
                            }
                            drawPath(path, c.color.copy(alpha = alpha))
                        }
                    }
                }
            }
        }

        // ─── Sparkle burst canvas ────────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dt = SPARKLE_PROGRESS.value
            val cx = center.x
            val cy = center.y
            val maxR = size.minDimension * 0.5f

            for (s in sparkles) {
                val localT = (dt / s.life).coerceIn(0f, 1f)
                if (localT >= 1f) continue

                val r = maxR * s.speed * localT
                val rad = Math.toRadians(s.angle.toDouble())
                val px = cx + r * cos(rad).toFloat()
                val py = cy + r * sin(rad).toFloat()
                val alpha = (1f - localT) * 1.2f // overshoot alpha

                drawCircle(
                    color = s.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = s.size * (0.5f + 0.5f * (1f - localT)),
                    center = Offset(px, py),
                )
            }
        }

        // ─── Expanding glow rings ────────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize().alpha(RING_ALPHA.value)) {
            val r = size.minDimension * 0.08f * RING_SCALE.value
            drawCircle(GOLD_LIGHT, r, center, style = Stroke(3f))
            drawCircle(PURPLE, r * 1.15f, center, style = Stroke(1.5f))
        }

        // ─── Central glow ────────────────────────────────────────────────
        Box(
            Modifier.size(160.dp).alpha(RING_ALPHA.value * 0.5f).clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            GOLD.copy(alpha = 0.4f),
                            PURPLE.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    )
                )
        )

        // ─── Level badge ──────────────────────────────────────────────────
        Box(
            Modifier.size(88.dp).scale(BADGE_SCALE.value).alpha(BADGE_ALPHA.value).clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(GOLD_BRIGHT, GOLD, Color(0xFFC48B00), Color(0xFF7A5500)),
                        center = Offset(88f * 0.35f, 88f * 0.3f),
                        radius = 88f
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$newLevel",
                color = Color(0xFF2A1A00),
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.offset(1.dp, 1.dp)
            )
            Text("$newLevel", color = WHITE, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        }

        // ─── Title ───────────────────────────────────────────────────────
        Column(
            Modifier.offset(y = (88 + 12 + TITLE_Y.value).dp).alpha(TITLE_ALPHA.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("LEVEL UP!", color = GOLD, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "You reached Level $newLevel!",
                color = WHITE.copy(alpha = SUB_ALPHA.value * 0.8f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(10.dp))
            com.r3ap3redit.anisurgex.ui.LevelRankTag(
                level = newLevel,
                rankTier = com.r3ap3redit.anisurgex.ui.RankTier.fromLevel(newLevel),
                showTitle = true,
                compact = false,
                fontSize = 12.sp,
            )
        }
    }
}
