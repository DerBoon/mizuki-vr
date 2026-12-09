package com.r3ap3redit.anisurgex.platform

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberSubtitleFilePicker(
    onPicked: (path: String, displayName: String) -> Unit,
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            // Persist read access across restarts when possible.
            try {
                androidAppContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Some providers don't support persistable grants — still usable this session.
            }
            val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "subtitle"
            onPicked(uri.toString(), name)
        }
    }
    return remember(launcher) {
        {
            launcher.launch(
                arrayOf(
                    "text/*",
                    "application/x-subrip",
                    "application/octet-stream",
                    "text/vtt",
                    "text/plain",
                ),
            )
        }
    }
}

private fun queryDisplayName(uri: Uri): String? {
    return try {
        androidAppContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { c ->
            if (!c.moveToFirst()) return@use null
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx < 0) null else c.getString(idx)
        }
    } catch (_: Exception) {
        null
    }
}
