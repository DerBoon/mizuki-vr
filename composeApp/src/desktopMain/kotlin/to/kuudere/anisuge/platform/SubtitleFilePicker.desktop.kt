package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import java.io.File

@Composable
actual fun rememberSubtitleFilePicker(
    onPicked: (path: String, displayName: String) -> Unit,
): () -> Unit {
    val launcher = rememberFilePickerLauncher(
        type = FileKitType.File(
            extensions = listOf("ass", "ssa", "srt", "vtt"),
        ),
    ) { file ->
        if (file == null) return@rememberFilePickerLauncher
        val path = file.absolutePath()
        val name = File(path).name
        onPicked(path, name)
    }
    return remember(launcher) { { launcher.launch() } }
}
