package com.r3ap3redit.anisurgex.utils

/**
 * Bounds for in-memory body loads. Full-segment / full-file buffering caused OOMs on
 * 512MB-heap devices (SM-G950F, SM-A065F, etc.).
 */
object CappedByteRead {
    /** Max HLS segment / disguised TS buffer in LocalStreamProxy. */
    const val MAX_PROXY_SEGMENT_BYTES: Int = 6 * 1024 * 1024

    /** Max shop/chat APNG compressed payload kept in memory or accepted from network. */
    const val MAX_ANIMATED_FRAME_BYTES: Int = 1024 * 1024

    /** Max chat image / picker media read into RAM. */
    const val MAX_CHAT_MEDIA_BYTES: Int = 10 * 1024 * 1024

    /** Max error body from upstream (HTML error pages). */
    const val MAX_ERROR_BODY_BYTES: Int = 64 * 1024
}
