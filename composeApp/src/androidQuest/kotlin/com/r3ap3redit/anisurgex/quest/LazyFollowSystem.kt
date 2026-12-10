package com.r3ap3redit.anisurgex.quest

import com.meta.spatial.core.Entity
import com.meta.spatial.core.Pose
import com.meta.spatial.core.Quaternion
import com.meta.spatial.core.SystemBase
import com.meta.spatial.core.Vector3
import com.meta.spatial.toolkit.PlayerBodyAttachmentSystem
import com.meta.spatial.toolkit.Transform
import kotlin.math.acos
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Keeps [target] in front of the user without hard head-locking it.
 *
 * - Only yaw (turning left/right) is followed. Looking down at your hands or up does not
 *   drag the panel; it stays at eye height minus [dropMeters].
 * - Inside a dead zone of [yawDeadZoneDeg] / [moveDeadZoneMeters] the panel stays put, so small
 *   head movements don't make it wobble.
 * - Outside the dead zone it glides back smoothly ([smoothing] per second) until it is centered.
 */
class LazyFollowSystem(
    var distanceMeters: Float = 1.1f,
    var dropMeters: Float = 0.12f,
    /** Horizontal offset, metres (positive = right). */
    var sideMeters: Float = 0f,
    var yawDeadZoneDeg: Float = 25f,
    var moveDeadZoneMeters: Float = 0.35f,
    var smoothing: Float = 4f,
) : SystemBase() {

    /** Panel entity to move. Set to null to stop following. */
    var target: Entity? = null

    /** When false the panel stays where it is (pinned in the room). */
    var enabled: Boolean = true

    private var placed = false
    private var catchingUp = false
    private var lastFrameNanos = 0L

    /** Snap the panel in front of the user on the next frame. */
    fun recenter() {
        placed = false
    }

    /** Glide to the (changed) target position even if it is inside the dead zone. */
    fun nudge() {
        catchingUp = true
    }

    override fun execute() {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastFrameNanos = now

        val entity = target ?: return
        val headPose = headPose() ?: return

        // Yaw-only forward direction of the head.
        val fwd = headPose.forward()
        val flat = Vector3(fwd.x, 0f, fwd.z)
        val flatLen = sqrt(flat.x * flat.x + flat.z * flat.z)
        if (flatLen < 1e-3f) return
        val dir = Vector3(flat.x / flatLen, 0f, flat.z / flatLen)

        // Right-hand vector of the yaw direction (Forward = +Z, Right = +X).
        val right = Vector3(dir.z, 0f, -dir.x)
        val desired = Vector3(
            headPose.t.x + dir.x * distanceMeters + right.x * sideMeters,
            headPose.t.y - dropMeters,
            headPose.t.z + dir.z * distanceMeters + right.z * sideMeters,
        )

        if (!placed) {
            entity.setComponent(Transform(poseFacingHead(desired, headPose.t)))
            placed = true
            catchingUp = false
            return
        }
        if (!enabled) return

        val current = entity.tryGetComponent<Transform>()?.transform ?: return

        // Angle between "head -> panel" and "head -> desired spot".
        val toDesired = Vector3(desired.x - headPose.t.x, 0f, desired.z - headPose.t.z)
        val toDesiredLen = sqrt(toDesired.x * toDesired.x + toDesired.z * toDesired.z)
        val aim = if (toDesiredLen < 1e-3f) dir else Vector3(toDesired.x / toDesiredLen, 0f, toDesired.z / toDesiredLen)
        val toPanel = Vector3(current.t.x - headPose.t.x, 0f, current.t.z - headPose.t.z)
        val toPanelLen = sqrt(toPanel.x * toPanel.x + toPanel.z * toPanel.z)
        val yawOffDeg = if (toPanelLen < 1e-3f) 180f else {
            val cos = ((toPanel.x * aim.x + toPanel.z * aim.z) / toPanelLen).coerceIn(-1f, 1f)
            Math.toDegrees(acos(cos).toDouble()).toFloat()
        }
        val dx = desired.x - current.t.x
        val dy = desired.y - current.t.y
        val dz = desired.z - current.t.z
        val off = sqrt(dx * dx + dy * dy + dz * dz)

        if (!catchingUp && (yawOffDeg > yawDeadZoneDeg || off > moveDeadZoneMeters)) {
            catchingUp = true
        }
        if (!catchingUp) return

        // Frame-rate independent exponential smoothing.
        val k = 1f - exp(-smoothing * dt)
        val next = Vector3(current.t.x + dx * k, current.t.y + dy * k, current.t.z + dz * k)
        entity.setComponent(Transform(poseFacingHead(next, headPose.t)))

        if (off < 0.02f) catchingUp = false
    }

    private fun poseFacingHead(position: Vector3, head: Vector3): Pose {
        val lookDir = Vector3(position.x - head.x, 0f, position.z - head.z)
        return Pose(position, Quaternion.lookRotationAroundY(lookDir))
    }

    /**
     * World-space head pose. Uses the scene's viewer pose (same space as panel transforms);
     * the avatar head entity's transform turned out to be offset (panel ended up far too low).
     */
    private fun headPose(): Pose? {
        val pose = runCatching { getScene().getViewerPose() }.getOrNull()
            ?: systemManager.tryFindSystem<PlayerBodyAttachmentSystem>()
                ?.tryGetLocalPlayerAvatarBody()?.head
                ?.tryGetComponent<Transform>()?.transform
            ?: return null
        if (pose == Pose()) return null
        return pose
    }
}
