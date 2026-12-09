package com.r3ap3redit.anisurgex.quest

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.meta.spatial.core.Entity
import com.meta.spatial.core.SpatialFeature
import com.meta.spatial.core.Vector3
import com.meta.spatial.core.Vector4
import com.meta.spatial.runtime.PanelSceneObject
import com.meta.spatial.runtime.ReferenceSpace
import com.meta.spatial.toolkit.ActivityPanelRegistration
import com.meta.spatial.toolkit.AppSystemActivity
import com.meta.spatial.toolkit.DpDisplayOptions
import com.meta.spatial.toolkit.Panel
import com.meta.spatial.toolkit.PanelRegistration
import com.meta.spatial.toolkit.QuadShapeOptions
import com.meta.spatial.toolkit.Scale
import com.meta.spatial.toolkit.SceneObjectSystem
import com.meta.spatial.toolkit.Transform
import com.meta.spatial.toolkit.UIPanelSettings
import com.meta.spatial.vr.VRFeature
import com.r3ap3redit.anisurgex.MainActivity
import com.r3ap3redit.anisurgex.platform.QuestPanelConfig
import com.r3ap3redit.anisurgex.platform.QuestPanelSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quest entry point: an immersive passthrough scene with the regular Mizuki UI
 * ([MainActivity]) embedded as a panel. Placement (follow/anchor, size, position, opacity)
 * comes from [QuestPanelSettings], which the Mizuki settings screen and player edit.
 */
class QuestImmersiveActivity : AppSystemActivity() {

    private val followSystem = LazyFollowSystem()
    private var mizukiPanel: Entity? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var appliedOpacity = -1f

    override fun registerFeatures(): List<SpatialFeature> = listOf(VRFeature(this))

    override fun onCreate(savedInstanceState: Bundle?) {
        // Load before super.onCreate so the embedded Mizuki UI sees persisted values.
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        QuestPanelSettings.load(readConfig(prefs))
        QuestPanelSettings.onChanged = { writeConfig(prefs, it) }

        super.onCreate(savedInstanceState)
        systemManager.registerSystem(followSystem)
    }

    override fun registerPanels(): List<PanelRegistration> = listOf(
        ActivityPanelRegistration(
            MIZUKI_PANEL_ID,
            classIdCreator = { MainActivity::class.java },
            settingsCreator = {
                UIPanelSettings(
                    shape = QuadShapeOptions(width = PANEL_WIDTH_M, height = PANEL_HEIGHT_M),
                    display = DpDisplayOptions(width = PANEL_WIDTH_DP, height = PANEL_HEIGHT_DP),
                )
            },
        ),
    )

    override fun onSceneReady() {
        super.onSceneReady()
        scene.setReferenceSpace(ReferenceSpace.LOCAL_FLOOR)
        scene.enablePassthrough(true)

        val panel = Entity.create(Panel(MIZUKI_PANEL_ID), Transform())
        mizukiPanel = panel
        followSystem.target = panel
        followSystem.recenter()

        scope.launch {
            QuestPanelSettings.config.collect { apply(it) }
        }
    }

    private fun apply(config: QuestPanelConfig) {
        val panel = mizukiPanel ?: return
        val placementChanged = followSystem.distanceMeters != config.distance ||
            followSystem.dropMeters != -config.heightOffset ||
            followSystem.sideMeters != config.sideOffset
        val followTurnedOn = config.followEnabled && !followSystem.enabled

        followSystem.distanceMeters = config.distance
        followSystem.dropMeters = -config.heightOffset
        followSystem.sideMeters = config.sideOffset
        followSystem.enabled = config.followEnabled
        // Position edits apply right away (also when anchored: move the anchor once).
        if (placementChanged || followTurnedOn) followSystem.nudge()
        if (placementChanged && !config.followEnabled) followSystem.recenter()

        panel.setComponent(Scale(Vector3(config.scale)))
        applyOpacity(panel, config.opacity)
    }

    private fun applyOpacity(panel: Entity, alpha: Float) {
        if (alpha == appliedOpacity) return
        appliedOpacity = alpha
        runCatching {
            systemManager.findSystem<SceneObjectSystem>()
                .getSceneObject(panel)
                ?.thenAccept { sceneObject ->
                    (sceneObject as? PanelSceneObject)?.layer
                        ?.setColorScaleBias(Vector4(1f, 1f, 1f, alpha), Vector4(0f))
                }
        }.onFailure { Log.w(TAG, "Opacity not applied: ${it.message}") }
    }

    override fun onRecenter(isUserInitiated: Boolean) {
        super.onRecenter(isUserInitiated)
        followSystem.recenter()
    }

    override fun onDestroy() {
        scope.cancel()
        QuestPanelSettings.onChanged = null
        super.onDestroy()
    }

    private fun readConfig(p: android.content.SharedPreferences): QuestPanelConfig {
        val d = QuestPanelConfig()
        return QuestPanelConfig(
            followEnabled = p.getBoolean("follow", d.followEnabled),
            scale = p.getFloat("scale", d.scale),
            distance = p.getFloat("distance", d.distance),
            heightOffset = p.getFloat("height", d.heightOffset),
            sideOffset = p.getFloat("side", d.sideOffset),
            opacity = p.getFloat("opacity", d.opacity),
        )
    }

    private fun writeConfig(p: android.content.SharedPreferences, c: QuestPanelConfig) {
        p.edit()
            .putBoolean("follow", c.followEnabled)
            .putFloat("scale", c.scale)
            .putFloat("distance", c.distance)
            .putFloat("height", c.heightOffset)
            .putFloat("side", c.sideOffset)
            .putFloat("opacity", c.opacity)
            .apply()
    }

    companion object {
        private const val TAG = "MizukiQuest"
        private const val PREFS = "quest_panel"

        // Any app-unique int works as registration id; avoids a quest-only resource set.
        private const val MIZUKI_PANEL_ID = 0x4D495A01

        // 16:10 panel, Quest-recommended 1024x640dp logical size.
        private const val PANEL_WIDTH_DP = 1024f
        private const val PANEL_HEIGHT_DP = 640f
        private const val PANEL_WIDTH_M = 0.96f
        private const val PANEL_HEIGHT_M = 0.6f
    }
}
