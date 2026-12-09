package com.r3ap3redit.anisurgex.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.FileTime
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageOutputStream

actual suspend fun saveRecapCardImage(
    bitmap: ImageBitmap,
    fileName: String,
    isAuthorized: () -> Boolean,
): RecapCardExportResult = exportRecapCardPng(
    isAuthorized = isAuthorized,
    encodePng = {
        ByteArrayOutputStream().use { output ->
            // The OutputStream overload may create an ImageIO disk cache before the
            // picker/guard. Keep encoding strictly in memory instead.
            MemoryCacheImageOutputStream(output).use { imageOutput ->
                check(ImageIO.write(bitmap.toAwtImage(), "png", imageOutput)) { "PNG encoding failed" }
            }
            output.toByteArray()
        }
    },
    chooseDestination = {
        // FileKit opens the platform's Save dialog, including its replace confirmation.
        // Keep the exact confirmed path: adding .png afterwards could overwrite a file
        // the user was never asked about. The suggestion already includes the extension.
        FileKit.openFileSaver(
            suggestedName = recapCardExportBaseName(fileName),
            extension = "png",
        )?.file?.toPath()
    },
    writePng = ::writeRecapPngFile,
)

/** Called on IO. A failed/revoked export never truncates an existing user file. */
internal fun writeRecapPngFile(
    destination: Path,
    bytes: ByteArray,
    checkCanExport: () -> Unit,
) {
    val target = destination.toAbsolutePath()
    if (!target.fileName.toString().endsWith(".png", ignoreCase = true)) {
        throw IOException("The selected recap filename must end in .png")
    }
    checkCanExport()
    val original = recapDestinationIdentity(target)
    checkCanExport()
    // A sibling, not an app cache, permits an atomic publish on the selected filesystem.
    // Files.createTempFile uses restrictive permissions where the filesystem supports it.
    val staging = Files.createTempFile(target.parent, ".mizuki-wrapped-", ".tmp")
    var failure: Throwable? = null
    try {
        checkCanExport()
        Files.newOutputStream(staging, WRITE, TRUNCATE_EXISTING).use { output ->
            checkCanExport()
            output.write(bytes)
        }
        // Don't replace a file that appeared/changed while writing the staged PNG.
        if (recapDestinationIdentity(target) != original) {
            throw IOException("The selected recap destination changed; choose it again")
        }
        checkCanExport() // Last authorization/cancellation check before public replacement.
        // Deliberately no truncating/non-atomic fallback if the provider cannot do this.
        Files.move(staging, target, ATOMIC_MOVE, REPLACE_EXISTING)
    } catch (error: Throwable) {
        failure = error
        throw error
    } finally {
        try {
            Files.deleteIfExists(staging)
        } catch (cleanupError: Throwable) {
            val originalError = failure
            if (originalError != null) originalError.addSuppressed(cleanupError) else throw cleanupError
        }
    }
}

private data class RecapDestinationIdentity(val fileKey: Any?, val size: Long, val modified: FileTime)

private fun recapDestinationIdentity(path: Path): RecapDestinationIdentity? {
    val attributes = try {
        Files.readAttributes(path, BasicFileAttributes::class.java, NOFOLLOW_LINKS)
    } catch (_: NoSuchFileException) {
        return null
    }
    if (!attributes.isRegularFile) {
        throw IOException("The selected recap destination is not a regular file")
    }
    return RecapDestinationIdentity(attributes.fileKey(), attributes.size(), attributes.lastModifiedTime())
}
