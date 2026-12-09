package com.r3ap3redit.anisurgex.ui

import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.r3ap3redit.anisurgex.platform.androidAppContext

actual fun prefetchProfileImage(url: String) {
    val resolved = resolveProfileMediaUrl(url) ?: return
    if (isProfileVideoUrl(resolved)) return
    val ctx = androidAppContext
    val loader = SingletonImageLoader.get(ctx)
    loader.enqueue(
        ImageRequest.Builder(ctx)
            .data(resolved)
            .memoryCacheKey(resolved)
            .diskCacheKey(resolved)
            .build(),
    )
}
