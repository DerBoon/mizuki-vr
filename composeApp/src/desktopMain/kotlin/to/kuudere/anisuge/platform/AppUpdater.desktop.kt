package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.MutableStateFlow

actual fun createAppUpdater(): AppUpdater = object : AppUpdater {
    override val state = MutableStateFlow(AppUpdateProgress())
    override fun download(artifact: UpdateArtifact) { openUrl(artifact.url) }
    override fun cancel() {}
    override fun install() {}
    override fun dispose() {}
}
@Composable actual fun BindAppUpdater(updater: AppUpdater) {}
