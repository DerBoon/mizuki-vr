package com.r3ap3redit.anisurgex.player

import kotlinx.serialization.Serializable

@Serializable
data class PlayerUtilitySettings(
    val subtitleDelaySeconds: Double = 0.0,
    val audioDelaySeconds: Double = 0.0,
    val doubleTapSeekSeconds: Int = 10,
    val playbackBufferMb: Int = 0,
    val subtitleFont: String = "sans-serif",
    val subtitleColor: String = "#FFFFFF",
    val subtitleOutlineColor: String = "#000000",
    val subtitleOutlineWidth: Int = 3,
    val subtitleBackgroundColor: String = "#000000",
    val subtitleBackgroundOpacity: Int = 0,
    val subtitleOpacity: Int = 100,
    val subtitleBottomMargin: Int = 5,
    val subtitleHorizontalAlignment: String = SUBTITLE_ALIGNMENT_CENTER,
    val subtitleBold: Boolean = false,
    val subtitleLineSpacing: Int = 0,
    val subtitleMaxWidthPercent: Int = 100,
    val subtitleBackgroundMode: String = SUBTITLE_BACKGROUND_OUTLINE,
    val subtitleShadow: String = SUBTITLE_SHADOW_OFF,
    val preferredSubtitleLanguage: String = "eng",
) {
    fun sanitized(): PlayerUtilitySettings = copy(
        preferredSubtitleLanguage = preferredSubtitleLanguage.trim().lowercase().takeIf { it.isNotEmpty() } ?: "eng",
        subtitleDelaySeconds = subtitleDelaySeconds.coerceIn(-30.0, 30.0),
        audioDelaySeconds = audioDelaySeconds.coerceIn(-30.0, 30.0),
        doubleTapSeekSeconds = doubleTapSeekSeconds.takeIf { it in seekDurations } ?: 10,
        playbackBufferMb = playbackBufferMb.takeIf { it in bufferSizesMb } ?: 0,
        subtitleFont = subtitleFont.takeIf { it in fonts } ?: "sans-serif",
        subtitleColor = subtitleColor.normalizedColor("#FFFFFF"),
        subtitleOutlineColor = subtitleOutlineColor.normalizedColor("#000000"),
        subtitleOutlineWidth = subtitleOutlineWidth.coerceIn(0, 10),
        subtitleBackgroundColor = subtitleBackgroundColor.normalizedColor("#000000"),
        subtitleBackgroundOpacity = subtitleBackgroundOpacity.coerceIn(0, 100),
        subtitleOpacity = subtitleOpacity.coerceIn(10, 100),
        subtitleBottomMargin = subtitleBottomMargin.coerceIn(0, 25),
        subtitleHorizontalAlignment = subtitleHorizontalAlignment
            .takeIf { it in subtitleHorizontalAlignments } ?: SUBTITLE_ALIGNMENT_CENTER,
        subtitleLineSpacing = subtitleLineSpacing.coerceIn(0, 20),
        subtitleMaxWidthPercent = subtitleMaxWidthPercent.coerceIn(50, 100),
        subtitleBackgroundMode = subtitleBackgroundMode
            .takeIf { it in subtitleBackgroundModes } ?: SUBTITLE_BACKGROUND_OUTLINE,
        subtitleShadow = subtitleShadow
            .takeIf { it in subtitleShadows } ?: SUBTITLE_SHADOW_OFF,
    )

    fun usesCustomSubtitleStyle(): Boolean = sanitized().let {
        it.subtitleFont != DEFAULT.subtitleFont ||
            it.subtitleColor != DEFAULT.subtitleColor ||
            it.subtitleOutlineColor != DEFAULT.subtitleOutlineColor ||
            it.subtitleOutlineWidth != DEFAULT.subtitleOutlineWidth ||
            it.subtitleBackgroundColor != DEFAULT.subtitleBackgroundColor ||
            it.subtitleBackgroundOpacity != DEFAULT.subtitleBackgroundOpacity ||
            it.subtitleOpacity != DEFAULT.subtitleOpacity ||
            it.subtitleBottomMargin != DEFAULT.subtitleBottomMargin ||
            it.subtitleHorizontalAlignment != DEFAULT.subtitleHorizontalAlignment ||
            it.subtitleBold != DEFAULT.subtitleBold ||
            it.subtitleLineSpacing != DEFAULT.subtitleLineSpacing ||
            it.subtitleMaxWidthPercent != DEFAULT.subtitleMaxWidthPercent ||
            it.subtitleBackgroundMode != DEFAULT.subtitleBackgroundMode ||
            it.subtitleShadow != DEFAULT.subtitleShadow
    }

    fun resetSubtitleAppearance(): PlayerUtilitySettings = copy(
        subtitleFont = DEFAULT.subtitleFont,
        subtitleColor = DEFAULT.subtitleColor,
        subtitleOutlineColor = DEFAULT.subtitleOutlineColor,
        subtitleOutlineWidth = DEFAULT.subtitleOutlineWidth,
        subtitleBackgroundColor = DEFAULT.subtitleBackgroundColor,
        subtitleBackgroundOpacity = DEFAULT.subtitleBackgroundOpacity,
        subtitleOpacity = DEFAULT.subtitleOpacity,
        subtitleBottomMargin = DEFAULT.subtitleBottomMargin,
        subtitleHorizontalAlignment = DEFAULT.subtitleHorizontalAlignment,
        subtitleBold = DEFAULT.subtitleBold,
        subtitleLineSpacing = DEFAULT.subtitleLineSpacing,
        subtitleMaxWidthPercent = DEFAULT.subtitleMaxWidthPercent,
        subtitleBackgroundMode = DEFAULT.subtitleBackgroundMode,
        subtitleShadow = DEFAULT.subtitleShadow,
    )

    companion object {
        const val SUBTITLE_ALIGNMENT_LEFT = "left"
        const val SUBTITLE_ALIGNMENT_CENTER = "center"
        const val SUBTITLE_ALIGNMENT_RIGHT = "right"
        const val SUBTITLE_BACKGROUND_NONE = "none"
        const val SUBTITLE_BACKGROUND_OUTLINE = "outline"
        const val SUBTITLE_BACKGROUND_BOX = "box"
        const val SUBTITLE_SHADOW_OFF = "off"
        const val SUBTITLE_SHADOW_SOFT = "soft"
        const val SUBTITLE_SHADOW_STRONG = "strong"

        val DEFAULT = PlayerUtilitySettings()
        val seekDurations = listOf(5, 10, 15, 20, 30)
        val bufferSizesMb = listOf(0, 64, 128, 256, 512)
        val subtitleHorizontalAlignments = listOf(
            SUBTITLE_ALIGNMENT_LEFT,
            SUBTITLE_ALIGNMENT_CENTER,
            SUBTITLE_ALIGNMENT_RIGHT,
        )
        val subtitleBackgroundModes = listOf(
            SUBTITLE_BACKGROUND_NONE,
            SUBTITLE_BACKGROUND_OUTLINE,
            SUBTITLE_BACKGROUND_BOX,
        )
        val subtitleShadows = listOf(
            SUBTITLE_SHADOW_OFF,
            SUBTITLE_SHADOW_SOFT,
            SUBTITLE_SHADOW_STRONG,
        )
        fun bufferLabel(value: Int): String =
            if (value == 0) "Automatic" else "$value MB"
        val fonts = listOf("sans-serif", "Roboto", "Noto Sans", "Arial")
        val colors = listOf(
            "#FFFFFF" to "White",
            "#FFF176" to "Yellow",
            "#80DEEA" to "Cyan",
            "#FFAB91" to "Peach",
            "#CE93D8" to "Lavender",
            "#000000" to "Black",
        )
    }
}

private fun String.normalizedColor(fallback: String): String {
    val value = uppercase()
    return if (Regex("^#[0-9A-F]{6}$").matches(value)) value else fallback
}

private fun opacityHex(opacity: Int): String =
    ((opacity.coerceIn(0, 100) * 255) / 100).toString(16).padStart(2, '0').uppercase()

fun PlayerUtilitySettings.mpvProperties(defaultBufferMb: Int): Map<String, String> {
    val safe = sanitized()
    val bufferMb = safe.playbackBufferMb.takeIf { it > 0 }
        ?: defaultBufferMb.coerceAtLeast(64)
    val backgroundColor =
        "#${opacityHex(safe.subtitleBackgroundOpacity)}${safe.subtitleBackgroundColor.removePrefix("#")}"
    val borderStyle = when (safe.subtitleBackgroundMode) {
        PlayerUtilitySettings.SUBTITLE_BACKGROUND_BOX -> "background-box"
        else -> "outline-and-shadow"
    }
    val borderSize = when (safe.subtitleBackgroundMode) {
        PlayerUtilitySettings.SUBTITLE_BACKGROUND_NONE -> 0
        else -> safe.subtitleOutlineWidth
    }
    val shadowOffset = when (safe.subtitleShadow) {
        PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT -> 1f
        PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG -> 3f
        else -> 0f
    }
    val shadowOpacity = when (safe.subtitleShadow) {
        PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT -> 50
        PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG -> 80
        else -> 0
    }
    val shadowColor =
        "#${opacityHex(shadowOpacity)}${safe.subtitleBackgroundColor.removePrefix("#")}"
    val horizontalMargin = ((100 - safe.subtitleMaxWidthPercent) * 1280 / 200)
    return linkedMapOf(
        "slang" to listOf(safe.preferredSubtitleLanguage, "eng").distinct().joinToString(","),
        "sub-delay" to safe.subtitleDelaySeconds.toString(),
        "audio-delay" to safe.audioDelaySeconds.toString(),
        "sub-font" to safe.subtitleFont,
        "sub-color" to "#${opacityHex(safe.subtitleOpacity)}${safe.subtitleColor.removePrefix("#")}",
        "sub-border-color" to safe.subtitleOutlineColor,
        "sub-border-size" to borderSize.toString(),
        "sub-border-style" to borderStyle,
        "sub-back-color" to backgroundColor,
        "sub-shadow-color" to shadowColor,
        "sub-shadow-offset" to shadowOffset.toString(),
        "sub-align-x" to safe.subtitleHorizontalAlignment,
        "sub-bold" to if (safe.subtitleBold) "yes" else "no",
        "sub-line-spacing" to safe.subtitleLineSpacing.toString(),
        "sub-margin-x" to horizontalMargin.toString(),
        "sub-pos" to (100 - safe.subtitleBottomMargin).coerceIn(50, 100).toString(),
        "sub-ass-override" to if (safe.usesCustomSubtitleStyle()) "force" else "scale",
        "demuxer-max-bytes" to "${bufferMb}M",
        "demuxer-max-back-bytes" to "${(bufferMb / 2).coerceAtLeast(32)}M",
    )
}

fun screenshotFileName(
    animeTitle: String,
    episodeNumber: Int,
    playbackSeconds: Double,
): String {
    val safeTitle = animeTitle
        .trim()
        .replace(Regex("[\\\\/:*?\"<>|]+"), "-")
        .replace(Regex("\\s+"), "-")
        .replace(Regex("-+"), "-")
        .trim('-', '.')
        .take(80)
        .ifBlank { "Anime" }
    val totalSeconds = playbackSeconds.toLong().coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val position = "${hours.toString().padStart(2, '0')}h" +
        "${minutes.toString().padStart(2, '0')}m" +
        "${seconds.toString().padStart(2, '0')}s"
    return "$safeTitle-EP${episodeNumber.coerceAtLeast(1)}-$position.png"
}
