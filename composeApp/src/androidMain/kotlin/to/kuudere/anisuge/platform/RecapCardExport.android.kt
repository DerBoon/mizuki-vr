package com.r3ap3redit.anisurgex.platform

import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.dialogs.toAndroidUri
import java.io.ByteArrayOutputStream
import java.io.IOException

actual suspend fun saveRecapCardImage(
    bitmap: ImageBitmap,
    fileName: String,
    isAuthorized: () -> Boolean,
): RecapCardExportResult = exportRecapCardPng(
    isAuthorized = isAuthorized,
    encodePng = {
        ByteArrayOutputStream().use { output ->
            check(bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "PNG encoding failed"
            }
            output.toByteArray()
        }
    },
    chooseDestination = {
        // FileKit uses ACTION_CREATE_DOCUMENT on all supported Android versions.
        // The user chooses the public destination; no storage permission, app-private
        // fallback, MediaStore pending row, or automatic upload is involved.
        FileKit.openFileSaver(
            suggestedName = recapCardExportBaseName(fileName),
            extension = "png",
        )?.toAndroidUri()
    },
    writePng = { destination, bytes, checkCanExport ->
        val resolver = androidAppContext.contentResolver
        checkCanExport() // Before opening/truncating even the empty document.
        val output = resolver.openOutputStream(destination, "wt")
            ?: throw IOException("Could not open the selected recap document")
        output.use {
            // Opening a document can block while its provider initializes. Check the
            // live authorization again afterwards, immediately before any PNG bytes.
            checkCanExport()
            it.write(bytes)
        }
        checkCanExport()
    },
    discardDestination = ::discardRecapDocument,
)

private fun discardRecapDocument(uri: Uri) {
    // CreateDocument creates a new document (it does not overwrite an existing name).
    // Delete incomplete/empty output on write failure, revocation or cancellation.
    val resolver = androidAppContext.contentResolver
    if (!DocumentsContract.deleteDocument(resolver, uri)) {
        throw IOException("Could not remove the incomplete recap document")
    }
}
