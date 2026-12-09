package com.r3ap3redit.anisurgex.platform

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

/**
 * When true, [DesktopTitleBar] or [DesktopFixedWindowChrome] is active.
 * Per-screen non-flat [WindowManagementButtons] no-op so −□× are not duplicated.
 */
val LocalDesktopFixedChromeActive = compositionLocalOf { false }

/**
 * Global top titlebar for Desktop platforms.
 * Provides a dedicated, full-width top chrome (height = 34.dp) with draggable area,
 * branding, and window controls (− □ ×) so page elements never collide or overlap.
 */
@Composable
fun DesktopTitleBar(
    onClose: () -> Unit,
    visible: Boolean = true,
    title: String = "Mizuki",
    modifier: Modifier = Modifier,
) {
    // Native OS titlebar draws − □ × — the in-app bar would duplicate it.
    if (!isDesktopPlatform || usesNativeWindowDecorations || !visible) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF0F0F16))
            .border(0.5.dp, Color.White.copy(alpha = 0.08f))
            .zIndex(3000f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left & Middle: Draggable window space (double click to toggle maximize)
            DraggableWindowArea(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.logo),
                        contentDescription = "Logo",
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = title,
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                    )
                }
            }

            // Right: Window controls (outside draggable area so clicks & hovers are instant)
            WindowManagementButtons(
                onClose = onClose,
                force = true,
            )
        }
    }
}

/**
 * Global top-end window chrome for standalone overlay usage.
 */
@Composable
fun BoxScope.DesktopFixedWindowChrome(
    onClose: () -> Unit,
    visible: Boolean = true,
) {
    if (!isDesktopPlatform || usesNativeWindowDecorations || !visible) return
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .zIndex(3000f),
    ) {
        WindowManagementButtons(
            onClose = onClose,
            force = true,
        )
    }
}
