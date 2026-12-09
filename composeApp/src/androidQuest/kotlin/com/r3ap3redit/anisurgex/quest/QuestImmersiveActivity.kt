package com.r3ap3redit.anisurgex.quest

import android.os.Bundle
import com.meta.spatial.core.Entity
import com.meta.spatial.core.SpatialFeature
import com.meta.spatial.runtime.ReferenceSpace
import com.meta.spatial.toolkit.ActivityPanelRegistration
import com.meta.spatial.toolkit.AppSystemActivity
import com.meta.spatial.toolkit.DpDisplayOptions
import com.meta.spatial.toolkit.Panel
import com.meta.spatial.toolkit.PanelRegistration
import com.meta.spatial.toolkit.QuadShapeOptions
import com.meta.spatial.toolkit.Transform
import com.meta.spatial.toolkit.UIPanelSettings
import com.meta.spatial.vr.VRFeature
import com.r3ap3redit.anisurgex.MainActivity

/**
 * Quest entry point: an immersive passthrough scene with the regular Mizuki UI
 * ([MainActivity]) embedded as a panel that lazily follows the user's head.
 */
class QuestImmersiveActivity : AppSystemActivity() {

    private val followSystem = LazyFollowSystem()
    private var mizukiPanel: Entity? = null

    override fun registerFeatures(): List<SpatialFeature> = listOf(VRFeature(this))

    override fun onCreate(savedInstanceState: Bundle?) {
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
    }

    override fun onRecenter(isUserInitiated: Boolean) {
        super.onRecenter(isUserInitiated)
        followSystem.recenter()
    }

    companion object {
        // Any app-unique int works as registration id; avoids a quest-only resource set.
        private const val MIZUKI_PANEL_ID = 0x4D495A01

        // 16:10 panel, ~Quest-recommended 1024x640dp logical size.
        private const val PANEL_WIDTH_DP = 1024f
        private const val PANEL_HEIGHT_DP = 640f
        private const val PANEL_WIDTH_M = 0.96f
        private const val PANEL_HEIGHT_M = 0.6f
    }
}
