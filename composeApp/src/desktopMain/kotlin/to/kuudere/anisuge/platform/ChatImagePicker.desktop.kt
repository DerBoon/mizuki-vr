package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
actual fun rememberChatImagePicker(
    allowVideo: Boolean,
    onError: (String) -> Unit,
    onResult: (ChatImagePick?) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberFilePickerLauncher(
        type = FileKitType.File(),
    ) { platformFile ->
        if (platformFile == null) {
            onResult(null)
            return@rememberFilePickerLauncher
        }
        scope.launch {
            val pick = withContext(Dispatchers.IO) {
                readChatImageFile(File(platformFile.absolutePath()), allowVideo)
            }
            if (pick != null) {
                onResult(pick)
            } else {
                onError("Could not prepare that image (convert failed or file too large)")
            }
        }
    }
    return { launcher.launch() }
}

private fun readChatImageFile(file: File, allowVideo: Boolean): ChatImagePick? {
    if (!file.exists() || !file.isFile) return null
    val size = file.length()
    if (size <= 0L) return null
    val mime = when (file.extension.lowercase()) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "jpg", "jpeg" -> "image/jpeg"
        "bmp" -> "image/bmp"
        "mp4", "m4v" -> if (allowVideo) "video/mp4" else return null
        "webm" -> if (allowVideo) "video/webm" else return null
        else -> return null
    }
    if (isProfileVideoMime(mime)) {
        if (size > PROFILE_VIDEO_RAW_MAX_BYTES) return null
        val bytes = file.readBytes()
        return ChatImagePick(bytes, mime, file.name, bytes.size.toLong())
    }
    if (size > CHAT_IMAGE_RAW_MAX_BYTES) return null
    val raw = file.readBytes()
    // WebP re-encode (with quality/size ladder) so large stills fit the 2.5 MB chat limit.
    return prepareChatImageForUpload(raw, mime, file.name)
}
