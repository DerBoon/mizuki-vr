package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.r3ap3redit.anisurgex.ui.ProfileImageCropSheet
import com.r3ap3redit.anisurgex.ui.ProfileVideoCropSheet

/** Pick gallery media; images are manually cropped, videos are square-cropped and trimmed before upload. */
@Composable
fun rememberProfileImagePicker(
    onResult: (ChatImagePick?) -> Unit,
    uploadVideo: suspend (ChatImagePick) -> Result<Unit>,
): () -> Unit {
    var pendingCrop by remember { mutableStateOf<ChatImagePick?>(null) }
    var pendingVideo by remember { mutableStateOf<ChatImagePick?>(null) }
    val launchGallery = rememberChatImagePicker(allowVideo = true) { pick ->
        if (pick != null && isProfileVideoMime(pick.mimeType)) {
            pendingVideo = pick
        } else {
            pendingCrop = pick
        }
    }

    pendingCrop?.let { source ->
        ProfileImageCropSheet(
            sourcePick = source,
            onConfirm = { cropped ->
                pendingCrop = null
                onResult(cropped)
            },
            onCancel = { pendingCrop = null },
        )
    }

    pendingVideo?.let { source ->
        ProfileVideoCropSheet(
            sourcePick = source,
            onUpload = uploadVideo,
            onUploaded = { pendingVideo = null },
            onCancel = { pendingVideo = null },
        )
    }

    return launchGallery
}
