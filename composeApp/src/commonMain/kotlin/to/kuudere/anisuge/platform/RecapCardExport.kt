package com.r3ap3redit.anisurgex.platform

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** The caller owns localized notices; picker cancellation is not an error. */
enum class RecapCardExportResult { Saved, Cancelled, Unauthorized }

/**
 * Saves a PNG to the destination explicitly chosen by the user. Encoding and file I/O
 * run off the UI thread. Real failures throw; coroutine cancellation is never converted
 * into a result.
 *
 * [isAuthorized] must check the current session/profile, app lock and policy generation
 * that authorized this bitmap, not just a Boolean captured when export started. It is
 * called again after encoding/picking and immediately before writes, including on a
 * worker thread, so it must be synchronous and thread-safe. Do not require a resumed
 * activity: the Android document picker legitimately backgrounds the app.
 */
expect suspend fun saveRecapCardImage(
    bitmap: ImageBitmap,
    fileName: String,
    isAuthorized: () -> Boolean,
): RecapCardExportResult

/** A portable suggested basename only; never rewrite the path returned by a save dialog. */
internal fun recapCardExportBaseName(fileName: String): String {
    var base = fileName.replace('\\', '/').substringAfterLast('/').trim().trimEnd('.')
    while (base.endsWith(".png", ignoreCase = true)) base = base.dropLast(4)
    base = base.replace(Regex("[^A-Za-z0-9_-]+"), "-")
        .trim('-', '_')
        .take(80)
        .trimEnd('-', '_')
        .ifEmpty { "mizuki-wrapped" }
    // Windows device names are reserved even when followed by an extension.
    if (base.uppercase() in setOf("CON", "PRN", "AUX", "NUL") ||
        Regex("(?i)(COM|LPT)[1-9]").matches(base)
    ) {
        base = "mizuki-$base"
    }
    return base
}

private class RecapExportAuthorizationRevoked : Exception()

/**
 * Shared ordering for both platforms, independently testable without a real picker.
 * [writePng] is synchronous on IO and must call its guard before opening/truncating a
 * destination, writing bytes, or publishing a staged file. [discardDestination] only
 * owns a newly created document, never a pre-existing user file.
 */
internal suspend fun <Destination : Any> exportRecapCardPng(
    isAuthorized: () -> Boolean,
    encodePng: () -> ByteArray,
    chooseDestination: suspend () -> Destination?,
    writePng: (Destination, ByteArray, checkCanExport: () -> Unit) -> Unit,
    discardDestination: (Destination) -> Unit = {},
): RecapCardExportResult {
    val callerContext = currentCoroutineContext()
    val checkCanExport = {
        callerContext.ensureActive()
        if (!isAuthorized()) throw RecapExportAuthorizationRevoked()
    }
    var destination: Destination? = null
    var saved = false
    var failure: Throwable? = null
    try {
        checkCanExport()
        // Encode before opening Android's CreateDocument dialog so encoder failure
        // cannot leave a newly created, empty public document behind.
        val bytes = withContext(Dispatchers.Default) {
            checkCanExport()
            encodePng().also { check(it.isNotEmpty()) { "PNG encoding produced no data" } }
        }
        checkCanExport()
        val selected = chooseDestination()
        destination = selected
        callerContext.ensureActive()
        if (selected == null) return RecapCardExportResult.Cancelled
        withContext(Dispatchers.IO) {
            checkCanExport()
            writePng(selected, bytes, checkCanExport)
            // Set this before the cancellable dispatcher hand-off: a complete file
            // must not be deleted just because the caller cancels while resuming.
            saved = true
        }
        return RecapCardExportResult.Saved
    } catch (revoked: RecapExportAuthorizationRevoked) {
        failure = revoked
        return RecapCardExportResult.Unauthorized
    } catch (error: Throwable) {
        failure = error
        throw error
    } finally {
        val abandoned = destination
        if (abandoned != null && !saved) {
            withContext(NonCancellable + Dispatchers.IO) {
                try {
                    discardDestination(abandoned)
                } catch (cleanupError: Throwable) {
                    // Preserve cancellation/the original failure if a document provider
                    // refuses deletion. In particular, never turn a failed save into Saved.
                    val original = failure
                    if (original != null) original.addSuppressed(cleanupError) else throw cleanupError
                }
            }
        }
    }
}
