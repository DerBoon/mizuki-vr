package com.r3ap3redit.anisurgex.ui

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * AndroidView removal while a child still holds focus causes:
 * `removeViewInLayout` → `rootViewRequestFocus` → Compose focus owner
 * → "pending composition has not been applied" (Compose Runtime crash).
 *
 * Crash reports (0.18.0): vivo 1920 / CPH2447 / SM-A546B — same stack.
 * Never let interop views (SurfaceView, WebView, PlayerView, …) take focus.
 */
fun View.disableFocusForComposeInterop() {
    isFocusable = false
    isFocusableInTouchMode = false
    if (this is ViewGroup) {
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }
}

/**
 * Host that refuses all focus search / request so disposing the AndroidView cannot
 * re-enter a mid-apply composition via Android focus recovery.
 */
fun wrapNonFocusableForCompose(context: Context, child: View): FrameLayout {
    child.disableFocusForComposeInterop()
    return object : FrameLayout(context) {
        init {
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = FOCUS_BLOCK_DESCENDANTS
            // Don't steal clicks from child; child still gets touch when clickable/listeners set.
            isClickable = false
            addView(
                child,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
            )
        }

        override fun onRequestFocusInDescendants(
            direction: Int,
            previouslyFocusedRect: Rect?,
        ): Boolean = false

        override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean = false

        override fun focusSearch(direction: Int): View? = null

        override fun focusSearch(focused: View?, direction: Int): View? = null
    }
}

/** Safe clear before AndroidView release (no-op if already unfocused). */
fun clearFocusQuietly(view: View) {
    runCatching {
        if (view.hasFocus() || view.isFocused) {
            view.clearFocus()
        }
        if (view is ViewGroup) {
            view.focusedChild?.clearFocus()
        }
    }
}
