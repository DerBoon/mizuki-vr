package com.r3ap3redit.anisurgex.platform

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/** Placement of the Mizuki panel in the Quest passthrough scene. */
data class QuestPanelConfig(
    /** true = panel lazily follows the head, false = anchored in the room. */
    val followEnabled: Boolean = true,
    /** Panel size multiplier (1.0 = 0.96 m × 0.6 m). */
    val scale: Float = 1f,
    /** Distance in front of the user, metres. */
    val distance: Float = 1.1f,
    /** Vertical offset relative to eye height, metres (negative = lower). */
    val heightOffset: Float = -0.12f,
    /** Horizontal offset, metres (positive = right). */
    val sideOffset: Float = 0f,
    /** Panel opacity, 1.0 = solid. */
    val opacity: Float = 1f,
) {
    fun sanitized() = copy(
        scale = scale.coerceIn(SCALE_MIN, SCALE_MAX),
        distance = distance.coerceIn(DISTANCE_MIN, DISTANCE_MAX),
        heightOffset = heightOffset.coerceIn(HEIGHT_MIN, HEIGHT_MAX),
        sideOffset = sideOffset.coerceIn(SIDE_MIN, SIDE_MAX),
        opacity = opacity.coerceIn(OPACITY_MIN, 1f),
    )

    companion object {
        const val SCALE_MIN = 0.5f
        const val SCALE_MAX = 1.8f
        const val DISTANCE_MIN = 0.6f
        const val DISTANCE_MAX = 2.5f
        const val HEIGHT_MIN = -0.6f
        const val HEIGHT_MAX = 0.4f
        const val SIDE_MIN = -0.8f
        const val SIDE_MAX = 0.8f
        const val OPACITY_MIN = 0.25f
    }
}

/**
 * Shared between the Mizuki UI (settings, player button) and the Quest immersive activity,
 * which run in the same process. The Quest activity loads/persists it; elsewhere it is unused.
 */
object QuestPanelSettings {
    private val _config = MutableStateFlow(QuestPanelConfig())
    val config: StateFlow<QuestPanelConfig> = _config.asStateFlow()

    /** Set by the Quest activity to persist changes. */
    var onChanged: ((QuestPanelConfig) -> Unit)? = null

    fun load(config: QuestPanelConfig) {
        _config.value = config.sanitized()
    }

    fun update(transform: QuestPanelConfig.() -> QuestPanelConfig) {
        val next = _config.value.transform().sanitized()
        if (next == _config.value) return
        _config.value = next
        onChanged?.invoke(next)
    }

    fun toggleFollow() = update { copy(followEnabled = !followEnabled) }
}

/** Settings block for the Quest build ("VR panel"). Renders nothing on other builds. */
@Composable
fun QuestPanelSettingsSection(modifier: Modifier = Modifier) {
    if (!isQuestBuild) return
    val config by QuestPanelSettings.config.collectAsState()
    val text = AppColors.text
    val muted = AppColors.textMuted
    val accent = AppColors.accent
    val sliderColors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)

    Column(modifier.fillMaxWidth()) {
        Text("VR panel", color = text, fontSize = 16.sp)
        Text(
            "Size, position and transparency of the Mizuki window in passthrough.",
            color = muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Follow me", color = text, fontSize = 14.sp)
                Text(
                    if (config.followEnabled) "Window follows when you turn around"
                    else "Window is anchored in the room",
                    color = muted, fontSize = 12.sp,
                )
            }
            Switch(
                checked = config.followEnabled,
                onCheckedChange = { on -> QuestPanelSettings.update { copy(followEnabled = on) } },
                colors = SwitchDefaults.colors(checkedTrackColor = accent),
            )
        }

        LabeledSlider(
            label = "Size", value = config.scale, valueText = "${(config.scale * 100).roundToInt()} %",
            range = QuestPanelConfig.SCALE_MIN..QuestPanelConfig.SCALE_MAX, colors = sliderColors,
        ) { v -> QuestPanelSettings.update { copy(scale = v) } }
        LabeledSlider(
            label = "Distance", value = config.distance, valueText = "${(config.distance * 100).roundToInt()} cm",
            range = QuestPanelConfig.DISTANCE_MIN..QuestPanelConfig.DISTANCE_MAX, colors = sliderColors,
        ) { v -> QuestPanelSettings.update { copy(distance = v) } }
        LabeledSlider(
            label = "Height", value = config.heightOffset, valueText = "${(config.heightOffset * 100).roundToInt()} cm",
            range = QuestPanelConfig.HEIGHT_MIN..QuestPanelConfig.HEIGHT_MAX, colors = sliderColors,
        ) { v -> QuestPanelSettings.update { copy(heightOffset = v) } }
        LabeledSlider(
            label = "Sideways", value = config.sideOffset, valueText = "${(config.sideOffset * 100).roundToInt()} cm",
            range = QuestPanelConfig.SIDE_MIN..QuestPanelConfig.SIDE_MAX, colors = sliderColors,
        ) { v -> QuestPanelSettings.update { copy(sideOffset = v) } }
        LabeledSlider(
            label = "Opacity", value = config.opacity, valueText = "${(config.opacity * 100).roundToInt()} %",
            range = QuestPanelConfig.OPACITY_MIN..1f, colors = sliderColors,
        ) { v -> QuestPanelSettings.update { copy(opacity = v) } }

        TextButton(onClick = { QuestPanelSettings.update { QuestPanelConfig(followEnabled = followEnabled) } }) {
            Text("Reset to defaults", color = accent)
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    colors: androidx.compose.material3.SliderColors,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, color = AppColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = AppColors.textMuted, fontSize = 13.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, colors = colors)
    }
}
