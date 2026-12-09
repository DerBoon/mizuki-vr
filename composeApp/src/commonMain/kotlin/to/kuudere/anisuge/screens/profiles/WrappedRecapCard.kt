package com.r3ap3redit.anisurgex.screens.profiles

import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo_txt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.models.ViewingInsights
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.i18n.ViewingStrings
import com.r3ap3redit.anisurgex.theme.PlusJakartaSansFamily
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import kotlin.math.min

internal const val RecapCardWidth = 1080
internal const val RecapCardHeight = 1620

private val CardDensity = Density(density = 1f, fontScale = 1f)
private val CardAmber = Color(0xFFF59E0B)
private val CardIndigo = Color(0xFF6366F1)
private val CardText = Color(0xFFFFF8EB)
private val CardMuted = Color(0xFFB9B7C9)
private val CardInk = Color(0xFF19131C)
private val CardContent = Rect(64f, 48f, 1016f, 1592f)
private val TimePanel = Rect(48f, 398f, 1032f, 588f)
private val MonthPlot = Rect(64f, 834f, 1016f, 976f)

/** Measured content, not drawing cursors: every item owns a bounded, non-overlapping region. */
internal data class RecapCardText(
    val id: String,
    val layout: TextLayoutResult,
    val bounds: Rect,
    val region: Rect,
)

internal data class RecapCardMonth(
    val month: Int,
    val watchSeconds: Double,
    val bounds: Rect,
    val isPeak: Boolean,
)

/** Also exposed to tests so clipping/column collisions can be checked without pixel heuristics. */
internal data class RecapCardLayout(
    val texts: List<RecapCardText>,
    val months: List<RecapCardMonth>,
    val logoBounds: Rect,
    val animeRows: List<Rect>,
    val genreCards: List<Rect>,
)

internal enum class RecapCardTheme(
    val id: String,
    val displayName: String,
    val primaryAura: Color,
    val secondaryAura: Color,
    val panelGradient: List<Color>,
    val accentBorder: Color,
    val barPeakGradient: List<Color>,
    val barNormalGradient: List<Color>,
) {
    Sunset(
        id = "sunset",
        displayName = "Solar Sunset",
        primaryAura = CardAmber,
        secondaryAura = Color(0xFFEC4899),
        panelGradient = listOf(Color(0xFFFFDF7D), CardAmber, Color(0xFFF97316)),
        accentBorder = Color(0xFFFFF7DB),
        barPeakGradient = listOf(Color(0xFFFFF0B8), Color(0xFFF59E0B), Color(0xFFD97706)),
        barNormalGradient = listOf(Color(0xFFA78BFA), Color(0xFF6366F1), Color(0xFF4338CA)),
    ),
    Cyberpunk(
        id = "cyberpunk",
        displayName = "Cyber Violet",
        primaryAura = Color(0xFF8B5CF6),
        secondaryAura = Color(0xFF06B6D4),
        panelGradient = listOf(Color(0xFFA78BFA), Color(0xFF7C3AED), Color(0xFF06B6D4)),
        accentBorder = Color(0xFFE0E7FF),
        barPeakGradient = listOf(Color(0xFFA5F3FC), Color(0xFF06B6D4), Color(0xFF0891B2)),
        barNormalGradient = listOf(Color(0xFFC4B5FD), Color(0xFF8B5CF6), Color(0xFF6D28D9)),
    ),
    Sakura(
        id = "sakura",
        displayName = "Sakura Bloom",
        primaryAura = Color(0xFFEC4899),
        secondaryAura = Color(0xFFF43F5E),
        panelGradient = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899), Color(0xFFBE185D)),
        accentBorder = Color(0xFFFFF1F2),
        barPeakGradient = listOf(Color(0xFFFFE4E6), Color(0xFFFB7185), Color(0xFFE11D48)),
        barNormalGradient = listOf(Color(0xFFF472B6), Color(0xFFDB2777), Color(0xFF9D174D)),
    ),
}

/**
 * One final-size bitmap (about 6.7 MiB), shared by preview and export. Device density, font scale,
 * and the surrounding light/dark theme cannot change the exported layout or resource metrics.
 */
@Composable
internal fun rememberRecapCardBitmap(
    data: ViewingInsights,
    profileName: String,
    theme: RecapCardTheme = RecapCardTheme.Sunset,
): ImageBitmap {
    val strings = LocalAppStrings.current.viewing
    val direction = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 0)
    val logoPainter = painterResource(Res.drawable.logo_txt)
    val fontFamily = PlusJakartaSansFamily()
    return remember(data, profileName, theme, textMeasurer, logoPainter, strings, fontFamily, direction) {
        drawRecapCardBitmap(textMeasurer, data, profileName, logoPainter, strings, fontFamily, direction, theme = theme)
    }
}

/** Explicit assets/resolver allow desktop tests to exercise exactly the production renderer. */
internal fun drawRecapCardBitmap(
    textMeasurer: TextMeasurer,
    data: ViewingInsights,
    profileName: String,
    logoPainter: Painter,
    strings: ViewingStrings,
    fontFamily: FontFamily,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    theme: RecapCardTheme = RecapCardTheme.Sunset,
    onLayout: ((RecapCardLayout) -> Unit)? = null,
): ImageBitmap {
    val layout = measureRecapCardLayout(textMeasurer, data, profileName, logoPainter, strings, fontFamily, layoutDirection)
    onLayout?.invoke(layout)
    val bitmap = ImageBitmap(RecapCardWidth, RecapCardHeight)
    CanvasDrawScope().draw(
        CardDensity, layoutDirection, Canvas(bitmap),
        Size(RecapCardWidth.toFloat(), RecapCardHeight.toFloat()),
    ) {
        drawRecapBackground(theme)
        drawRecapPanels(layout, theme)
        translate(layout.logoBounds.left, layout.logoBounds.top) {
            // Keep the bundled wordmark's original colors and aspect ratio. Never replace it with text.
            with(logoPainter) { draw(layout.logoBounds.size) }
        }
        layout.texts.forEach { drawText(it.layout, topLeft = it.bounds.topLeft) }
    }
    return bitmap
}

/** Layout measurement allocates no bitmaps and does not depend on the host screen's dimensions. */
internal fun measureRecapCardLayout(
    textMeasurer: TextMeasurer,
    data: ViewingInsights,
    profileName: String,
    logoPainter: Painter,
    strings: ViewingStrings,
    fontFamily: FontFamily,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): RecapCardLayout {
    val text = RecapTextLayout(textMeasurer, fontFamily, layoutDirection)
    val logoSlot = Rect(64f, 56f, 294f, 120f)
    val intrinsic = logoPainter.intrinsicSize
    require(intrinsic.width.isFinite() && intrinsic.height.isFinite() && intrinsic.width > 0f && intrinsic.height > 0f) {
        "The recap requires a loaded logo_txt painter with a finite intrinsic size."
    }
    val logoScale = min(logoSlot.width / intrinsic.width, logoSlot.height / intrinsic.height)
    val logoSize = Size(intrinsic.width * logoScale, intrinsic.height * logoScale)
    val logoBounds = Rect(Offset(logoSlot.left, logoSlot.center.y - logoSize.height / 2f), logoSize)

    text.add("wrapped", strings.wrappedLabel, Rect(508f, 61f, 1016f, 121f), 44f,
        weight = FontWeight.ExtraBold, align = TextAlign.Right, minSize = 24f)
    text.add("year", data.year.toString(), Rect(64f, 133f, 752f, 315f), 168f,
        weight = FontWeight.ExtraBold, minSize = 72f, numeric = true, tracking = -6f)
    text.add("profile", profileName.ifBlank { strings.wrappedRecordedViewing }, Rect(64f, 325f, 1016f, 374f), 31f,
        weight = FontWeight.Medium, minSize = 29f)

    text.add("time-label", strings.watchedTime, Rect(80f, 416f, 1000f, 452f), 25f,
        weight = FontWeight.Bold, color = CardInk, minSize = 18f)
    text.add("time", recapCardDuration(data.watchSeconds), Rect(76f, 452f, 1000f, 578f), 108f,
        weight = FontWeight.ExtraBold, color = CardInk, minSize = 36f, numeric = true, tracking = -2f)

    val stats = listOf(
        Triple("completed", data.completedSeries, strings.completedSeries),
        Triple("episodes", data.episodes, strings.episodesWatched),
        Triple("anime", data.anime, strings.animeWatched),
    )
    val columnWidth = (CardContent.width - 48f) / 3f
    stats.forEachIndexed { index, (id, count, label) ->
        val left = CardContent.left + index * (columnWidth + 24f)
        text.add("$id-count", if (count >= 0) count.toString() else "—", Rect(left, 614f, left + columnWidth, 683f), 54f,
            weight = FontWeight.ExtraBold, minSize = 30f, numeric = true)
        text.add("$id-label", label, Rect(left, 686f, left + columnWidth, 741f), 23f,
            color = CardMuted, maxLines = 2, minSize = 18f)
    }

    val reportedMonths = data.months.filter { it.month in 1..12 }.associate { it.month to it.watchSeconds }
    val monthSeconds = (1..12).map { reportedMonths[it]?.takeIf { seconds -> seconds.isFinite() && seconds > 0.0 } ?: 0.0 }
    val peak = monthSeconds.maxOrNull() ?: 0.0
    text.add("months-heading", strings.monthlyViewing, Rect(64f, 770f, 690f, 814f), 28f,
        weight = FontWeight.ExtraBold, minSize = 20f)
    text.add("months-scale", "${recapCardDuration(peak)} ${strings.wrappedTimeUnit}", Rect(708f, 776f, 1016f, 811f), 21f,
        color = CardMuted, align = TextAlign.Right, minSize = 14f, numeric = true)
    val slotWidth = MonthPlot.width / 12f
    val months = monthSeconds.mapIndexed { index, seconds ->
        val left = MonthPlot.left + index * slotWidth
        val barHeight = if (seconds > 0.0 && peak > 0.0) (seconds / peak * MonthPlot.height).toFloat() else 0f
        text.add("month-${index + 1}", strings.monthlyViewingLabel(index + 1), Rect(left, 985f, left + slotWidth, 1020f), 20f,
            color = CardMuted, align = TextAlign.Center, minSize = 14f)
        RecapCardMonth(index + 1, seconds,
            Rect(left + 12f, MonthPlot.bottom - barHeight, left + slotWidth - 12f, MonthPlot.bottom),
            isPeak = seconds > 0.0 && seconds == peak)
    }
    if (data.watchSeconds == 0.0 && peak == 0.0) {
        text.add("empty", strings.noViewingInsights, Rect(96f, 876f, 984f, 934f), 25f,
            color = CardMuted, align = TextAlign.Center, maxLines = 2, minSize = 20f)
    }

    val topAnime = data.topAnime
        .filter { it.watchSeconds.isFinite() && it.watchSeconds > 0.0 && it.title.isNotBlank() }
        .sortedByDescending { it.watchSeconds }.take(3)
    val animeRows = mutableListOf<Rect>()
    if (topAnime.isNotEmpty()) {
        text.add("anime-heading", strings.topAnime, Rect(64f, 1051f, 858f, 1094f), 28f,
            weight = FontWeight.ExtraBold, minSize = 20f)
        text.add("anime-unit", strings.wrappedTimeUnit, Rect(880f, 1058f, 1016f, 1094f), 20f,
            color = CardMuted, align = TextAlign.Right, minSize = 16f)
        // Reserve the same measured time column for every row, BEFORE laying out any title.
        val timeWidth = topAnime.maxOf { text.width(recapCardDuration(it.watchSeconds), 26f) }.coerceIn(120f, 344f)
        topAnime.forEachIndexed { index, anime ->
            val top = 1108f + index * 70f
            animeRows += Rect(64f, top, 1016f, top + 64f)
            text.add("rank-$index", (index + 1).toString().padStart(2, '0'), Rect(80f, top + 9f, 134f, top + 55f), 29f,
                weight = FontWeight.ExtraBold, color = CardAmber, numeric = true)
            text.add("anime-$index-title", anime.title, Rect(154f, top + 1f, 976f - timeWidth, top + 63f), 26f,
                weight = FontWeight.SemiBold, maxLines = 2)
            text.add("anime-$index-time", recapCardDuration(anime.watchSeconds), Rect(1000f - timeWidth, top + 12f, 1000f, top + 52f), 26f,
                weight = FontWeight.Medium, align = TextAlign.Right, minSize = 20f, numeric = true)
        }
    }

    val genres = data.genres.filter { it.watchSeconds.isFinite() && it.watchSeconds > 0.0 && it.name.isNotBlank() }
        .sortedByDescending { it.watchSeconds }.take(3)
    val genreCards = mutableListOf<Rect>()
    if (genres.isNotEmpty()) {
        text.add("genres-heading", strings.favoriteGenres, Rect(64f, 1338f, 552f, 1374f), 25f,
            weight = FontWeight.ExtraBold, minSize = 18f)
        text.add("genres-overlap", strings.wrappedGenreOverlap, Rect(576f, 1341f, 1016f, 1374f), 18f,
            color = CardMuted, align = TextAlign.Right, minSize = 14f)
        val width = (CardContent.width - 24f) / 3f
        genres.forEachIndexed { index, genre ->
            val left = 64f + index * (width + 12f)
            genreCards += Rect(left, 1384f, left + width, 1472f)
            text.add("genre-$index-name", genre.name, Rect(left + 14f, 1391f, left + width - 14f, 1431f), 21f,
                weight = FontWeight.SemiBold, maxLines = 1)
            text.add("genre-$index-time", "${recapCardDuration(genre.watchSeconds)} ${strings.wrappedTimeUnit}",
                Rect(left + 14f, 1435f, left + width - 14f, 1465f), 20f,
                color = CardMuted, minSize = 12f, numeric = true)
        }
    }

    // A coverage timestamp is not evidence that an entire year was recorded. Never make that claim.
    val coverage = recapCoverageDate(data.coverageStartedAt)?.let(strings.coverageSince) ?: strings.wrappedCoverageUnknown
    text.add("coverage", "${strings.wrappedMeasured} · $coverage", Rect(64f, 1504f, 1016f, 1537f), 19f,
        color = CardMuted, minSize = 14f)
    text.add("utc", strings.utcReporting, Rect(64f, 1542f, 1016f, 1589f), 19f,
        color = CardMuted, maxLines = 2, minSize = 16f)
    return RecapCardLayout(text.items.toList(), months, logoBounds, animeRows, genreCards)
}

/** No rounding up, hours/minutes confusion, Int overflow, or invented zero for an invalid total. */
internal fun recapCardDuration(seconds: Double): String {
    val minutes = seconds / 60.0
    if (!seconds.isFinite() || seconds < 0.0 || minutes >= Long.MAX_VALUE.toDouble()) return "—"
    val totalMinutes = minutes.toLong()
    return "${totalMinutes / 60}:${(totalMinutes % 60).toString().padStart(2, '0')}"
}

private fun recapCoverageDate(value: String?): String? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value).toLocalDateTime(TimeZone.UTC).date.toString() }.getOrNull()
        ?: runCatching { LocalDate.parse(value).toString() }.getOrNull()
}

private class RecapTextLayout(
    private val measurer: TextMeasurer,
    private val fontFamily: FontFamily,
    private val direction: LayoutDirection,
) {
    val items = mutableListOf<RecapCardText>()

    fun width(value: String, size: Float): Float = measurer.measure(
        value, style(size, FontWeight.Medium, CardText, TextAlign.Left, true, 0f),
        maxLines = 1, constraints = Constraints(maxWidth = RecapCardWidth), density = CardDensity,
        layoutDirection = LayoutDirection.Ltr,
    ).size.width.toFloat()

    fun add(
        id: String,
        value: String,
        region: Rect,
        size: Float,
        weight: FontWeight = FontWeight.Normal,
        color: Color = CardText,
        align: TextAlign = TextAlign.Left,
        maxLines: Int = 1,
        minSize: Float = size,
        numeric: Boolean = false,
        tracking: Float = 0f,
    ) {
        // Metadata can contain newlines/tabs. Treat it as a title, not as layout instructions.
        val content = value.replace(Regex("\\s+"), " ").trim()
        var fontSize = size
        fun measure() = measurer.measure(
            content, style(fontSize, weight, color, align, numeric, tracking),
            overflow = TextOverflow.Ellipsis, softWrap = maxLines > 1, maxLines = maxLines,
            constraints = Constraints(maxWidth = region.width.toInt(), maxHeight = region.height.toInt()),
            density = CardDensity, layoutDirection = if (numeric) LayoutDirection.Ltr else direction,
        )
        var result = measure()
        while (fontSize > minSize && (result.hasVisualOverflow || (0 until result.lineCount).any { result.isLineEllipsized(it) })) {
            fontSize = (fontSize - 2f).coerceAtLeast(minSize)
            result = measure()
        }
        val x = when (align) {
            TextAlign.Right, TextAlign.End -> region.right - result.size.width
            TextAlign.Center -> region.center.x - result.size.width / 2f
            else -> region.left
        }
        val y = region.center.y - result.size.height / 2f
        items += RecapCardText(id, result, Rect(Offset(x, y), Size(result.size.width.toFloat(), result.size.height.toFloat())), region)
    }

    private fun style(size: Float, weight: FontWeight, color: Color, align: TextAlign, numeric: Boolean, tracking: Float) = TextStyle(
        fontFamily = fontFamily, fontSize = size.sp, lineHeight = (size * 1.15f).sp,
        fontWeight = weight, color = color, textAlign = align, letterSpacing = tracking.sp,
        textDirection = if (numeric) TextDirection.Ltr else TextDirection.Content,
        fontFeatureSettings = if (numeric) "tnum" else null,
    )
}

private fun DrawScope.drawRecapBackground(theme: RecapCardTheme = RecapCardTheme.Sunset) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF090712), Color(0xFF040308))))
    // Cinematic atmospheric color blooms
    drawRect(Brush.radialGradient(listOf(theme.primaryAura.copy(alpha = 0.24f), Color.Transparent), Offset(980f, 130f), 720f))
    drawRect(Brush.radialGradient(listOf(theme.secondaryAura.copy(alpha = 0.16f), Color.Transparent), Offset(860f, 300f), 540f))
    drawRect(Brush.radialGradient(listOf(CardIndigo.copy(alpha = 0.26f), Color.Transparent), Offset(50f, 1120f), 800f))
    drawRect(Brush.radialGradient(listOf(Color(0xFF06B6D4).copy(alpha = 0.14f), Color.Transparent), Offset(940f, 1380f), 620f))

    // Anamorphic horizontal flare streak across the canvas
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, theme.primaryAura.copy(alpha = 0.14f), Color.Transparent), 0f, size.width),
        Offset(0f, 493f), Offset(size.width, 493f), strokeWidth = 2f,
    )

    // Authentic anime studio keyframe layout registration marks
    val crosshairColor = Color.White.copy(alpha = 0.16f)
    val crosshairSize = 12f
    val margin = 36f
    listOf(
        Offset(margin, margin),
        Offset(size.width - margin, margin),
        Offset(margin, size.height - margin),
        Offset(size.width - margin, size.height - margin),
    ).forEach { center ->
        drawLine(crosshairColor, Offset(center.x - crosshairSize, center.y), Offset(center.x + crosshairSize, center.y), 1.5f)
        drawLine(crosshairColor, Offset(center.x, center.y - crosshairSize), Offset(center.x, center.y + crosshairSize), 1.5f)
    }

    // A compact celestial orbital motif, drawn directly on the final canvas
    val pivot = Offset(873f, 226f)
    rotate(-32f, pivot) {
        drawOval(Brush.linearGradient(listOf(CardIndigo, Color(0xFFA5A7FF))), Offset(775f, 177f), Size(196f, 98f), style = Stroke(19f))
        drawOval(Brush.linearGradient(listOf(Color(0xFFFCD58D), CardAmber)), Offset(816f, 136f), Size(114f, 180f), style = Stroke(16f))
    }
    drawCircle(CardText, 5f, Offset(973f, 157f))
    drawCircle(CardAmber, 4f, Offset(773f, 287f))
}

private fun DrawScope.drawRecapPanels(layout: RecapCardLayout, theme: RecapCardTheme = RecapCardTheme.Sunset) {
    // Liquid Electric TimePanel with subtle glowing border
    drawRoundRect(
        Brush.linearGradient(theme.panelGradient, TimePanel.topLeft, TimePanel.bottomRight),
        TimePanel.topLeft, TimePanel.size, CornerRadius(30f),
    )
    drawRoundRect(
        theme.accentBorder.copy(alpha = 0.45f),
        TimePanel.topLeft, TimePanel.size, CornerRadius(30f),
        style = Stroke(1.5f),
    )

    val columnWidth = (CardContent.width - 48f) / 3f
    repeat(2) { index ->
        val x = CardContent.left + (index + 1) * (columnWidth + 24f) - 12f
        drawLine(
            Brush.verticalGradient(listOf(Color.Transparent, CardText.copy(alpha = 0.20f), Color.Transparent), 624f, 731f),
            Offset(x, 624f), Offset(x, 731f), 1f,
        )
    }
    listOf(760f, 1037f, 1489f).forEach { y ->
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, CardText.copy(alpha = 0.16f), CardText.copy(alpha = 0.16f), Color.Transparent), 64f, 1016f),
            Offset(64f, y), Offset(1016f, y), 1f,
        )
    }
    listOf(MonthPlot.top, MonthPlot.center.y, MonthPlot.bottom).forEach { y ->
        drawLine(CardText.copy(alpha = if (y == MonthPlot.bottom) 0.30f else 0.08f), Offset(MonthPlot.left, y), Offset(MonthPlot.right, y), 1f)
    }
    layout.months.forEach { month ->
        // In particular: no minimum bar height and no filled tracks masquerading as zero values.
        if (month.watchSeconds > 0.0 && month.bounds.height > 0f) {
            val barBrush = if (month.isPeak) {
                Brush.verticalGradient(theme.barPeakGradient)
            } else {
                Brush.verticalGradient(theme.barNormalGradient)
            }
            drawRoundRect(
                barBrush,
                month.bounds.topLeft, month.bounds.size,
                CornerRadius(min(8f, month.bounds.height / 2f)),
            )
            if (month.isPeak) {
                drawCircle(theme.barPeakGradient.first(), 3.5f, Offset(month.bounds.center.x, month.bounds.top - 6f))
            }
        }
    }
    layout.animeRows.forEachIndexed { index, row ->
        if (index == 0) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.22f), Color(0xFFF59E0B).copy(alpha = 0.10f))),
                row.topLeft, row.size, CornerRadius(14f),
            )
            drawRoundRect(Color(0xFFA78BFA).copy(alpha = 0.42f), row.topLeft, row.size, CornerRadius(14f), style = Stroke(1.5f))
        } else {
            drawRoundRect(CardText.copy(alpha = 0.04f), row.topLeft, row.size, CornerRadius(13f))
            drawRoundRect(CardText.copy(alpha = 0.09f), row.topLeft, row.size, CornerRadius(13f), style = Stroke(1f))
        }
    }
    layout.genreCards.forEach { card ->
        drawRoundRect(
            Brush.verticalGradient(listOf(CardText.copy(alpha = 0.06f), Color(0xFF8B5CF6).copy(alpha = 0.03f))),
            card.topLeft, card.size, CornerRadius(16f),
        )
        drawRoundRect(Color(0xFFA78BFA).copy(alpha = 0.22f), card.topLeft, card.size, CornerRadius(16f), style = Stroke(1.2f))
    }
}
