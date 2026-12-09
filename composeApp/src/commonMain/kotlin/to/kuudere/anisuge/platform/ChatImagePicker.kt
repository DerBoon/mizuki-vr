package com.r3ap3redit.anisurgex.platform

/** Picked chat image within the 2.5 MB limit enforced before upload. */
data class ChatImagePick(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String,
    val sizeBytes: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChatImagePick) return false
        return sizeBytes == other.sizeBytes && mimeType == other.mimeType &&
            fileName == other.fileName && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + sizeBytes.hashCode()
        return result
    }
}

/** Final payload size allowed by BFF `POST /v1/chat/upload`. */
const val CHAT_IMAGE_MAX_BYTES: Long = (2.5 * 1024 * 1024).toLong()

/**
 * Max size of a raw gallery/camera pick before WebP conversion.
 * Large phone photos (~8–20 MB) are accepted then compressed client-side.
 */
const val CHAT_IMAGE_RAW_MAX_BYTES: Long = (40 * 1024 * 1024).toLong()

const val PROFILE_VIDEO_MAX_BYTES: Long = (3 * 1024 * 1024).toLong()
/** Community chat clips. Profile pictures stay on [PROFILE_VIDEO_MAX_BYTES]. */
const val CHAT_VIDEO_MAX_BYTES: Long = (15 * 1024 * 1024).toLong()
/** MP4 or WebM at or above this size is recompressed. Smaller files upload as picked. */
const val CHAT_VIDEO_COMPRESS_BYTES: Long = (10 * 1024 * 1024).toLong()
const val CHAT_VIDEO_MIN_LEVEL: Int = 30
const val PROFILE_VIDEO_RAW_MAX_BYTES: Long = (100 * 1024 * 1024).toLong()
/** Premium video PFP max length after client trim (matches BFF). Longer sources are cropped to this. */
const val PROFILE_VIDEO_MAX_SECONDS: Int = 10

fun isProfileVideoMime(mime: String): Boolean {
    val lower = mime.lowercase().trim()
    return lower == "video/webm" || lower == "video/mp4"
}

private val CHAT_WEBP_MAX_DIMS = intArrayOf(1920, 1440, 1080, 720, 540, 360)
private val CHAT_WEBP_QUALITIES = intArrayOf(82, 72, 62, 52, 42, 32, 22)

/**
 * @param onError selected a file but prepare/convert failed
 * @param onResult success pick, or `null` when the user cancels (trailing lambda)
 */
@androidx.compose.runtime.Composable
expect fun rememberChatImagePicker(
    allowVideo: Boolean = false,
    onError: (String) -> Unit = {},
    onResult: (ChatImagePick?) -> Unit,
): () -> Unit


/**
 * Decode + re-encode chat images as WebP (with downscale/quality ladder) so they fit under
 * [CHAT_IMAGE_MAX_BYTES]. Animated GIFs under the limit are kept as-is; oversized GIFs become a
 * single WebP frame. Videos are not converted here.
 */
fun prepareChatImageForUpload(
    rawBytes: ByteArray,
    mimeType: String,
    fileName: String,
): ChatImagePick? {
    if (rawBytes.isEmpty()) return null
    val mime = mimeType.lowercase().trim().ifBlank { "image/jpeg" }
    if (isProfileVideoMime(mime)) {
        if (rawBytes.size.toLong() > PROFILE_VIDEO_RAW_MAX_BYTES) return null
        return ChatImagePick(rawBytes, mime, fileName, rawBytes.size.toLong())
    }

    // Preserve small animated GIFs (re-encode would flatten to one frame).
    if (mime == "image/gif" && rawBytes.size.toLong() <= CHAT_IMAGE_MAX_BYTES) {
        return ChatImagePick(rawBytes, mime, fileName.ifBlank { "image.gif" }, rawBytes.size.toLong())
    }

    // Already WebP and under limit — keep.
    if (mime == "image/webp" && rawBytes.size.toLong() <= CHAT_IMAGE_MAX_BYTES) {
        val name = ensureWebpFileName(fileName)
        return ChatImagePick(rawBytes, "image/webp", name, rawBytes.size.toLong())
    }

    if (rawBytes.size.toLong() > CHAT_IMAGE_RAW_MAX_BYTES) return null

    val decoded = decodeImageBitmap(rawBytes) ?: return null
    val baseName = fileName
        .substringBeforeLast('.')
        .ifBlank { "chat-image" }
        .take(80)

    var best: ByteArray? = null
    for (maxDim in CHAT_WEBP_MAX_DIMS) {
        val scaled = scaleImageBitmapToMaxDim(decoded, maxDim)
        for (quality in CHAT_WEBP_QUALITIES) {
            val webp = encodeWebP(scaled, quality) ?: continue
            if (webp.isEmpty()) continue
            if (webp.size.toLong() <= CHAT_IMAGE_MAX_BYTES) {
                return ChatImagePick(
                    bytes = webp,
                    mimeType = "image/webp",
                    fileName = "$baseName.webp",
                    sizeBytes = webp.size.toLong(),
                )
            }
            if (best == null || webp.size < best.size) {
                best = webp
            }
        }
    }

    // WebP unavailable or still huge — fall back to JPEG ladder.
    for (maxDim in CHAT_WEBP_MAX_DIMS) {
        val scaled = scaleImageBitmapToMaxDim(decoded, maxDim)
        for (quality in CHAT_WEBP_QUALITIES) {
            val jpeg = encodeJpeg(scaled, quality) ?: continue
            if (jpeg.isEmpty()) continue
            if (jpeg.size.toLong() <= CHAT_IMAGE_MAX_BYTES) {
                return ChatImagePick(
                    bytes = jpeg,
                    mimeType = "image/jpeg",
                    fileName = "$baseName.jpg",
                    sizeBytes = jpeg.size.toLong(),
                )
            }
            if (best == null || jpeg.size < best.size) {
                best = jpeg
            }
        }
    }

    return null
}

private fun ensureWebpFileName(fileName: String): String {
    val base = fileName.substringBeforeLast('.').ifBlank { "chat-image" }
    return if (fileName.lowercase().endsWith(".webp")) fileName else "$base.webp"
}
