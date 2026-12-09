package com.r3ap3redit.anisurgex.platform

import android.Manifest
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.r3ap3redit.anisurgex.platform.androidAppContext

@Composable
actual fun rememberChatImagePicker(
    allowVideo: Boolean,
    onError: (String) -> Unit,
    onResult: (ChatImagePick?) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    var showGallery by remember { mutableStateOf(false) }
    if (showGallery) {
        DeviceMediaGallery(
            allowVideo = allowVideo,
            onDismiss = {
                showGallery = false
                onResult(null)
            },
            onPick = { uri ->
                showGallery = false
                scope.launch {
                    val pick = withContext(Dispatchers.IO) { readChatImage(uri, allowVideo) }
                    if (pick != null) onResult(pick)
                    else onError("Could not prepare that file (convert failed or file too large)")
                }
            },
            onError = onError,
        )
    }
    return { showGallery = true }
}

private data class GalleryMedia(val uri: Uri, val isVideo: Boolean, val added: Long)

@Composable
private fun DeviceMediaGallery(
    allowVideo: Boolean,
    onDismiss: () -> Unit,
    onPick: (Uri) -> Unit,
    onError: (String) -> Unit,
) {
    val permissions = if (Build.VERSION.SDK_INT >= 33) {
        buildList {
            add(Manifest.permission.READ_MEDIA_IMAGES)
            if (Build.VERSION.SDK_INT >= 34) add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            if (allowVideo) add(Manifest.permission.READ_MEDIA_VIDEO)
        }.toTypedArray()
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    var granted by remember { mutableStateOf(false) }
    var galleryGeneration by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle, allowVideo) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                granted = hasGalleryMediaAccess(false) || (allowVideo && hasGalleryMediaAccess(true))
                galleryGeneration++
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var items by remember { mutableStateOf<List<GalleryMedia>>(emptyList()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        granted = result.values.any { it }
        if (!granted) onError("Allow photo access to pick an image or video")
    }
    LaunchedEffect(allowVideo) {
        // Partial access can display selected items, but reopening must allow reselection.
        val already = hasGalleryMediaAccess(false, selectedAccessAllowed = false) &&
            (!allowVideo || hasGalleryMediaAccess(true, selectedAccessAllowed = false))
        if (already) granted = true else permissionLauncher.launch(permissions)
    }
    LaunchedEffect(granted, allowVideo, galleryGeneration) {
        if (!granted) {
            items = emptyList()
            return@LaunchedEffect
        }
        items = withContext(Dispatchers.IO) {
            try { loadDeviceMedia(allowVideo) } catch (_: SecurityException) { emptyList() }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0F))) {
            Text(
                if (allowVideo) "Photos and videos" else "Photos",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 20.dp, top = 22.dp),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
            if (items.isEmpty()) {
                Text(
                    if (granted) "Nothing in the gallery yet" else "Waiting for photo access",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().padding(top = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(items, key = { it.uri.toString() }) { item ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clickable { onPick(item.uri) },
                        ) {
                            if (item.isVideo) {
                                VideoGalleryThumb(item.uri, Modifier.fillMaxSize())
                            } else {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = "Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (item.isVideo) {
                                Box(
                                    Modifier
                                        .align(Alignment.Center)
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Video", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoGalleryThumb(uri: Uri, modifier: Modifier) {
    var frame by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        frame = withContext(Dispatchers.IO) { loadVideoFrame(uri) }
    }
    val bitmap = frame
    if (bitmap != null) {
        Image(bitmap, contentDescription = "Video", contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Color(0xFF1A1A1F)))
    }
}

private fun loadVideoFrame(uri: Uri): ImageBitmap? = runCatching {
    val bitmap = if (Build.VERSION.SDK_INT >= 29) {
        androidAppContext.contentResolver.loadThumbnail(uri, android.util.Size(320, 320), null)
    } else {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            retriever.setDataSource(androidAppContext, uri)
            retriever.getFrameAtTime(1_000_000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            retriever.release()
        }
    }
    bitmap?.asImageBitmap()
}.getOrNull()

private fun hasGalleryMediaAccess(video: Boolean, selectedAccessAllowed: Boolean = true): Boolean {
    fun has(permission: String) = androidAppContext.checkSelfPermission(permission) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    return galleryMediaPermissionGranted(Build.VERSION.SDK_INT, video, selectedAccessAllowed, ::has)
}

@android.annotation.SuppressLint("InlinedApi") // Permission-name strings are safe on old Android; the supplied SDK selects which to check.
internal fun galleryMediaPermissionGranted(sdk: Int, video: Boolean, selectedAccessAllowed: Boolean = true, has: (String) -> Boolean): Boolean =
    if (sdk >= 33) {
        has(if (video) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_MEDIA_IMAGES) ||
            (sdk >= 34 && selectedAccessAllowed && has(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
    } else has(Manifest.permission.READ_EXTERNAL_STORAGE)

private fun loadDeviceMedia(allowVideo: Boolean): List<GalleryMedia> {
    val resolver = androidAppContext.contentResolver
    val out = ArrayList<GalleryMedia>(400)
    fun scan(base: Uri, video: Boolean) {
        resolver.query(
            base,
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED),
            null,
            null,
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            var count = 0
            while (cursor.moveToNext() && count < 240) {
                val uri = ContentUris.withAppendedId(base, cursor.getLong(idCol))
                out += GalleryMedia(uri, video, cursor.getLong(dateCol))
                count++
            }
        }
    }
    if (hasGalleryMediaAccess(false)) scan(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false)
    if (allowVideo && hasGalleryMediaAccess(true)) scan(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true)
    return out.sortedByDescending { it.added }
}

private fun readChatImage(uri: Uri, allowVideo: Boolean): ChatImagePick? {
    val resolver = androidAppContext.contentResolver
    val mime = resolver.getType(uri)?.lowercase() ?: "image/jpeg"
    val allowedImages = setOf("image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp", "image/heic", "image/heif")
    val allowedVideo = allowVideo && isProfileVideoMime(mime)
    if (mime !in allowedImages && !allowedVideo) {
        // Some pickers return application/octet-stream; fall back on extension for video.
        val nameHint = queryDisplayName(uri)?.lowercase().orEmpty()
        val extVideo = allowVideo && (
            nameHint.endsWith(".mp4") || nameHint.endsWith(".webm") || nameHint.endsWith(".m4v")
        )
        if (!extVideo) return null
    }

    var name = queryDisplayName(uri) ?: "image.jpg"
    val resolvedMime = when {
        isProfileVideoMime(mime) -> mime
        name.lowercase().endsWith(".webm") && allowVideo -> "video/webm"
        (name.lowercase().endsWith(".mp4") || name.lowercase().endsWith(".m4v")) && allowVideo -> "video/mp4"
        else -> mime
    }

    // Cap full-file buffering — unlimited readBytes() OOM'd 512MB heaps on large gallery picks.
    val maxRead = if (isProfileVideoMime(resolvedMime)) {
        PROFILE_VIDEO_RAW_MAX_BYTES.toInt()
    } else {
        com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_CHAT_MEDIA_BYTES
    }
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream(minOf(maxRead, 256 * 1024))
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (total < maxRead) {
            val r = input.read(buf, 0, minOf(buf.size, maxRead - total))
            if (r < 0) break
            out.write(buf, 0, r)
            total += r
        }
        // Truncated by cap — reject rather than upload partial corrupt media.
        if (input.read() != -1) null else out.toByteArray()
    } ?: return null
    if (bytes.isEmpty()) return null

    if (isProfileVideoMime(resolvedMime)) {
        if (bytes.size.toLong() > PROFILE_VIDEO_RAW_MAX_BYTES) return null
        return ChatImagePick(bytes, resolvedMime, name, bytes.size.toLong())
    }

    // Convert to WebP (or keep small GIF) so ~2–20 MB photos still upload under the BFF cap.
    return prepareChatImageForUpload(bytes, resolvedMime, name)
}

private fun queryDisplayName(uri: Uri): String? {
    val resolver = androidAppContext.contentResolver
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return null
}
