package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import kotlinx.coroutines.delay

data class WatchlistOption(
    val label: String,
    val icon: ImageVector,
    val display: String = label.lowercase().replaceFirstChar { it.uppercase() },
)

val WATCHLIST_OPTIONS = listOf(
    WatchlistOption("WATCHING", Icons.Default.PlayArrow, "Watching"),
    WatchlistOption("PLANNING", Icons.Default.Schedule, "Planning"),
    WatchlistOption("COMPLETED", Icons.Default.CheckCircle, "Completed"),
    WatchlistOption("PAUSED", Icons.Default.Pause, "Paused"),
    WatchlistOption("DROPPED", Icons.Default.Close, "Dropped"),
    WatchlistOption("Remove", Icons.Default.Delete, "Remove from list"),
)

/**
 * Centered “Add to list” dialog for TV + phone.
 * Fixed width card, clear rows, no crushed layout / broken hint wrapping.
 */
@Composable
fun WatchlistBottomSheet(
    currentFolder: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    val isTv = isAndroidTvPlatform

    LaunchedEffect(Unit) {
        delay(if (isTv) 140 else 60)
        runCatching { firstFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(if (isTv) 480.dp else 360.dp)
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF16161C))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(horizontal = 24.dp, vertical = 24.dp),
            ) {
                Text(
                    "Add to list",
                    color = Color.White,
                    fontSize = if (isTv) 24.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isTv) "Move with remote  ·  OK to confirm"
                    else "Choose a status for this anime",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(18.dp))

                WATCHLIST_OPTIONS.forEachIndexed { index, option ->
                    val isSelected = option.label.equals(currentFolder, ignoreCase = true)
                    val isRemove = option.label == "Remove"
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isTv) 56.dp else 50.dp)
                            .padding(vertical = 3.dp)
                            .clip(shape)
                            .background(
                                if (isSelected) Color.White.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .then(
                                if (isTv) {
                                    Modifier.tvFocusableClick(
                                        shape = shape,
                                        focusRequester = if (index == 0) firstFocus else null,
                                        scaleOnFocus = 1.03f,
                                        onClick = { onSelect(option.label) },
                                    )
                                } else {
                                    Modifier.clickable { onSelect(option.label) }
                                }
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isRemove) Color(0xFFFF6B6B).copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.10f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                option.icon,
                                contentDescription = null,
                                tint = if (isRemove) Color(0xFFFF8A8A) else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            option.display,
                            color = if (isRemove) Color(0xFFFF8A8A) else Color.White,
                            fontSize = if (isTv) 16.sp else 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioLangPickerDialog(
    episodeLabel: String? = null,
    onSelectSub: () -> Unit,
    onSelectDub: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isTv = isAndroidTvPlatform
    val subFocus = remember { FocusRequester() }
    val dubFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(if (isTv) 140 else 60)
        runCatching { subFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(if (isTv) 560.dp else 380.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF16161C))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Watch now",
                    color = Color.White,
                    fontSize = if (isTv) 26.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    episodeLabel?.let { "Episode $it  ·  pick audio" } ?: "Pick Sub or Dub",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AudioLangCard(
                        title = "Sub",
                        subtitle = "Japanese + captions",
                        accent = Color(0xFFFFD60A),
                        focusRequester = subFocus,
                        focusProps = { right = dubFocus },
                        isTv = isTv,
                        onClick = onSelectSub,
                        modifier = Modifier.weight(1f).height(if (isTv) 140.dp else 120.dp),
                    )
                    AudioLangCard(
                        title = "Dub",
                        subtitle = "English audio",
                        accent = Color(0xFF64D2FF),
                        focusRequester = dubFocus,
                        focusProps = { left = subFocus },
                        isTv = isTv,
                        onClick = onSelectDub,
                        modifier = Modifier.weight(1f).height(if (isTv) 140.dp else 120.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioLangCard(
    title: String,
    subtitle: String,
    accent: Color,
    focusRequester: FocusRequester,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)?,
    isTv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, accent.copy(alpha = 0.4f), shape)
            .then(
                if (isTv) {
                    Modifier.tvFocusableClick(
                        shape = shape,
                        focusRequester = focusRequester,
                        focusProps = focusProps,
                        scaleOnFocus = 1.04f,
                        focusColor = accent,
                        onClick = onClick,
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTv) 24.sp else 20.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}
