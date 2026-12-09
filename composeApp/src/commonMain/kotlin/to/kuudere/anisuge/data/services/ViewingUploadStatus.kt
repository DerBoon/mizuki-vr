package com.r3ap3redit.anisurgex.data.services

/** Process-local delivery status, never watch history or authorization. */
data class ViewingUploadStatus(
    val uploading: Boolean = false,
    val acceptedEvents: Int? = null,
    val lastAcceptedAt: String? = null,
    val failureCode: String? = null,
    val httpStatus: Int? = null,
)

internal fun retryableViewingUpload(error: Exception): Boolean = when (error) {
    is ViewingFeaturesException -> error.status in setOf(502, 503, 504)
    is java.io.IOException -> true
    else -> false
}

internal fun viewingUploadFailureCode(error: Exception): String = when (error) {
    is ViewingFeaturesException -> error.code.takeIf { it.matches(Regex("[A-Z][A-Z0-9_]{0,79}")) } ?: "UPLOAD_REJECTED"
    else -> "UPLOAD_FAILED"
}
