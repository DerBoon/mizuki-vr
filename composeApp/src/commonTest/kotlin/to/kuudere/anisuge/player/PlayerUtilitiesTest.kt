package com.r3ap3redit.anisurgex.player

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerUtilitiesTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun oldJsonDeserializationUsesSubtitleDefaults() {
        val settings = json.decodeFromString<PlayerUtilitySettings>(
            """{"subtitleDelaySeconds":1.25,"unknownFutureField":true}""",
        )

        assertEquals(1.25, settings.subtitleDelaySeconds)
        assertEquals(PlayerUtilitySettings.SUBTITLE_ALIGNMENT_CENTER, settings.subtitleHorizontalAlignment)
        assertFalse(settings.subtitleBold)
        assertEquals(0, settings.subtitleLineSpacing)
        assertEquals(100, settings.subtitleMaxWidthPercent)
        assertEquals(PlayerUtilitySettings.SUBTITLE_BACKGROUND_OUTLINE, settings.subtitleBackgroundMode)
        assertEquals(PlayerUtilitySettings.SUBTITLE_SHADOW_OFF, settings.subtitleShadow)
        assertTrue(json.encodeToString(settings).contains("\"subtitleMaxWidthPercent\":100"))
    }

    @Test
    fun sanitizationBoundsAndRepairsSubtitleSettings() {
        val safe = PlayerUtilitySettings(
            subtitleHorizontalAlignment = "invalid",
            subtitleLineSpacing = 50,
            subtitleMaxWidthPercent = 10,
            subtitleBackgroundMode = "invalid",
            subtitleShadow = "invalid",
        ).sanitized()

        assertEquals(PlayerUtilitySettings.SUBTITLE_ALIGNMENT_CENTER, safe.subtitleHorizontalAlignment)
        assertEquals(20, safe.subtitleLineSpacing)
        assertEquals(50, safe.subtitleMaxWidthPercent)
        assertEquals(PlayerUtilitySettings.SUBTITLE_BACKGROUND_OUTLINE, safe.subtitleBackgroundMode)
        assertEquals(PlayerUtilitySettings.SUBTITLE_SHADOW_OFF, safe.subtitleShadow)

        val lower = PlayerUtilitySettings(
            subtitleLineSpacing = -50,
            subtitleMaxWidthPercent = 101,
        ).sanitized()
        assertEquals(0, lower.subtitleLineSpacing)
        assertEquals(100, lower.subtitleMaxWidthPercent)
    }

    @Test
    fun mapsEverySubtitlePresetToMpvProperties() {
        val alignments = mapOf(
            PlayerUtilitySettings.SUBTITLE_ALIGNMENT_LEFT to "left",
            PlayerUtilitySettings.SUBTITLE_ALIGNMENT_CENTER to "center",
            PlayerUtilitySettings.SUBTITLE_ALIGNMENT_RIGHT to "right",
        )
        alignments.forEach { (preset, expected) ->
            assertEquals(expected, PlayerUtilitySettings(subtitleHorizontalAlignment = preset).mpvProperties(64)["sub-align-x"])
        }

        val backgrounds = mapOf(
            PlayerUtilitySettings.SUBTITLE_BACKGROUND_NONE to ("outline-and-shadow" to "0"),
            PlayerUtilitySettings.SUBTITLE_BACKGROUND_OUTLINE to ("outline-and-shadow" to "3"),
            PlayerUtilitySettings.SUBTITLE_BACKGROUND_BOX to ("background-box" to "3"),
        )
        backgrounds.forEach { (preset, expected) ->
            val properties = PlayerUtilitySettings(subtitleBackgroundMode = preset).mpvProperties(64)
            assertEquals(expected.first, properties["sub-border-style"])
            assertEquals(expected.second, properties["sub-border-size"])
        }

        val shadows = mapOf(
            PlayerUtilitySettings.SUBTITLE_SHADOW_OFF to "0.0",
            PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT to "1.0",
            PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG to "3.0",
        )
        shadows.forEach { (preset, expected) ->
            val properties = PlayerUtilitySettings(subtitleShadow = preset).mpvProperties(64)
            assertEquals(expected, properties["sub-shadow-offset"])
            val expectedColor = when (preset) {
                PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT -> "#7F000000"
                PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG -> "#CC000000"
                else -> "#00000000"
            }
            assertEquals(expectedColor, properties["sub-shadow-color"])
        }
    }

    @Test
    fun mapsTypographyWidthAndBufferSettings() {
        val properties = PlayerUtilitySettings(
            subtitleBold = true,
            subtitleLineSpacing = 6,
            subtitleMaxWidthPercent = 75,
        ).mpvProperties(defaultBufferMb = 96)

        assertEquals("yes", properties["sub-bold"])
        assertEquals("6", properties["sub-line-spacing"])
        assertEquals("160", properties["sub-margin-x"])
        assertEquals("96M", properties["demuxer-max-bytes"])
        assertEquals("48M", properties["demuxer-max-back-bytes"])
    }

    @Test
    fun preservesAuthoredAssUntilSubtitleAppearanceIsCustomized() {
        assertFalse(PlayerUtilitySettings.DEFAULT.usesCustomSubtitleStyle())
        assertEquals("scale", PlayerUtilitySettings.DEFAULT.mpvProperties(64)["sub-ass-override"])

        val customizations = listOf(
            PlayerUtilitySettings(subtitleHorizontalAlignment = PlayerUtilitySettings.SUBTITLE_ALIGNMENT_LEFT),
            PlayerUtilitySettings(subtitleBold = true),
            PlayerUtilitySettings(subtitleLineSpacing = 1),
            PlayerUtilitySettings(subtitleMaxWidthPercent = 80),
            PlayerUtilitySettings(subtitleBackgroundMode = PlayerUtilitySettings.SUBTITLE_BACKGROUND_BOX),
            PlayerUtilitySettings(subtitleShadow = PlayerUtilitySettings.SUBTITLE_SHADOW_SOFT),
        )
        customizations.forEach { settings ->
            assertTrue(settings.usesCustomSubtitleStyle())
            assertEquals("force", settings.mpvProperties(64)["sub-ass-override"])
        }
    }

    @Test
    fun subtitleAppearanceResetPreservesPlaybackUtilities() {
        val settings = PlayerUtilitySettings(
            subtitleDelaySeconds = 2.5,
            audioDelaySeconds = -1.25,
            doubleTapSeekSeconds = 20,
            playbackBufferMb = 256,
            subtitleFont = "Roboto",
            subtitleBold = true,
            subtitleMaxWidthPercent = 70,
            subtitleShadow = PlayerUtilitySettings.SUBTITLE_SHADOW_STRONG,
        )

        val reset = settings.resetSubtitleAppearance()

        assertEquals(2.5, reset.subtitleDelaySeconds)
        assertEquals(-1.25, reset.audioDelaySeconds)
        assertEquals(20, reset.doubleTapSeekSeconds)
        assertEquals(256, reset.playbackBufferMb)
        assertFalse(reset.usesCustomSubtitleStyle())
    }
}
