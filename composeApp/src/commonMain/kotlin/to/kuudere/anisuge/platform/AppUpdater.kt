package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow

data class UpdateArtifact(val url: String, val size: Long? = null, val sha256: String? = null, val version: String = "")
enum class UpdatePhase { Idle, Downloading, Verifying, Ready, PermissionRequired, InstallerOpened, Error }
data class AppUpdateProgress(
    val phase: UpdatePhase = UpdatePhase.Idle,
    val downloaded: Long = 0,
    val total: Long? = null,
    val error: String? = null,
) {
    val busy: Boolean get() = phase == UpdatePhase.Downloading || phase == UpdatePhase.Verifying
    val fraction: Float? get() = total?.takeIf { it > 0 }?.let { (downloaded.toDouble() / it).coerceIn(0.0, 1.0).toFloat() }
}
interface AppUpdater {
    val state: StateFlow<AppUpdateProgress>
    fun download(artifact: UpdateArtifact)
    fun cancel()
    fun install()
    fun dispose()
}
expect fun createAppUpdater(): AppUpdater
/** Bind only while the update route is visible. */
@Composable expect fun BindAppUpdater(updater: AppUpdater)
