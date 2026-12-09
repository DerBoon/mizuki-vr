package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.isServerVisibleInSettings
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.safeClearFocus

/**
 * Clean, minimalist Apple iOS-style liquid frosted glass server priority list.
 * Uncluttered, elegant, and focused on usability.
 */
@Composable
fun ServersSettingsTab(
    uiState: SettingsUiState,
    onReorder: (List<String>) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onServerVisibilityChange: (String, Boolean) -> Unit,
    onRename: (String, String) -> Unit,
    onDefaultServerMode: (String) -> Unit = {},
    isMobile: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val serverList = remember(uiState.availableServers, uiState.serverPriority) {
        ServerRepository.sortServersForSettingsDisplay(uiState.availableServers, uiState.serverPriority)
    }

    var localServerList by remember(serverList) { mutableStateOf(serverList) }
    LaunchedEffect(uiState.serverPriority, uiState.availableServers) {
        localServerList = serverList
    }

    val autoSaveReorder = { newList: List<ServerInfo> ->
        localServerList = newList
        onReorder(newList.map { it.id })
        onSave()
    }

    var draggingItemIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    val density = LocalDensity.current.density
    val rowHeights = remember { mutableMapOf<String, Int>() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Clean Header with contextual reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!isMobile) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Stream Sources",
                        color = AppColors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Text(
                        text = "Drag to arrange playback priority. Sources at the top are queried first.",
                        color = AppColors.textMuted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            } else {
                Text(
                    text = "Playback Priority",
                    color = AppColors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                )
            }

            val resetInter = remember { MutableInteractionSource() }
            val resetHovered by resetInter.collectIsHoveredAsState()
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (resetHovered) AppColors.text.copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.08f))
                    .border(0.75.dp, if (resetHovered) AppColors.text.copy(alpha = 0.30f) else AppColors.text.copy(alpha = 0.14f), CircleShape)
                    .clickable(
                        interactionSource = resetInter,
                        indication = null,
                        onClick = onReset,
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset to Default",
                    tint = AppColors.textMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Reset",
                    color = AppColors.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Start-playback mode: Auto (probe + failover) vs the user's saved priority order.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(DockFrostCardBrush)
                .border(1.dp, DockFrostBorderBrush, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Start playback with",
                    color = AppColors.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (uiState.defaultServerMode == "priority")
                        "Top of your priority list, with failover to the next one"
                    else
                        "Auto — probes all servers and picks the fastest",
                    color = AppColors.textMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AppColors.text.copy(alpha = 0.08f))
                    .border(0.75.dp, AppColors.text.copy(alpha = 0.14f), CircleShape)
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DefaultModeOption("Auto", uiState.defaultServerMode != "priority") { onDefaultServerMode("auto") }
                DefaultModeOption("My order", uiState.defaultServerMode == "priority") { onDefaultServerMode("priority") }
            }
        }

        // Main Inset-Grouped Frosted Glass Card
        when {
            uiState.isLoadingServers -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(DockFrostCardBrush)
                        .border(1.dp, DockFrostBorderBrush, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = AppColors.text.copy(alpha = 0.85f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            localServerList.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(DockFrostCardBrush)
                        .border(1.dp, DockFrostBorderBrush, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No servers available",
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DockFrostCardBrush)
                        .border(1.dp, DockFrostBorderBrush, RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        localServerList.forEachIndexed { index, server ->
                            val isDragging = draggingItemIndex == index
                            val visualOffset = if (isDragging) (dragOffset / density).dp else 0.dp

                            ServerListRow(
                                server = server,
                                modifier = Modifier.onSizeChanged { rowHeights[server.id] = it.height },
                                priority = index + 1,
                                visible = uiState.hiddenServerIds.isServerVisibleInSettings(server),
                                serverLabelOverrides = uiState.serverLabelOverrides,
                                health = uiState.serverHealth[server.id.lowercase()],
                                isDragging = isDragging,
                                offsetY = visualOffset,
                                showDivider = index < localServerList.size - 1,
                                onVisibilityChange = { checked ->
                                    onServerVisibilityChange(server.id, checked)
                                },
                                onDragStart = { draggingItemIndex = index },
                                onDrag = { delta ->
                                    dragOffset += delta
                                    if (draggingItemIndex != null) {
                                        val currentDragIndex = draggingItemIndex!!
                                        val itemHeightPx = (rowHeights[server.id] ?: (96 * density).toInt()).coerceAtLeast(1).toFloat()
                                        val dragItems = (dragOffset / itemHeightPx).toInt()
                                        val targetIndex = (currentDragIndex + dragItems).coerceIn(0, localServerList.size - 1)
                                        if (targetIndex != currentDragIndex) {
                                            val newList = localServerList.toMutableList()
                                            val item = newList.removeAt(currentDragIndex)
                                            newList.add(targetIndex, item)
                                            localServerList = newList
                                            draggingItemIndex = targetIndex
                                            dragOffset -= (dragItems * itemHeightPx)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingItemIndex = null
                                    dragOffset = 0f
                                    autoSaveReorder(localServerList)
                                },
                                onMoveUp = {
                                    if (index > 0) {
                                        val newList = localServerList.toMutableList()
                                        val item = newList.removeAt(index)
                                        newList.add(index - 1, item)
                                        autoSaveReorder(newList)
                                    }
                                },
                                onMoveDown = {
                                    if (index < localServerList.size - 1) {
                                        val newList = localServerList.toMutableList()
                                        val item = newList.removeAt(index)
                                        newList.add(index + 1, item)
                                        autoSaveReorder(newList)
                                    }
                                },
                                onRename = onRename,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Refined, calm single row for a stream source within the frosted panel.
 */
@Composable
private fun ServerListRow(
    server: ServerInfo,
    priority: Int,
    visible: Boolean,
    serverLabelOverrides: Map<String, String>,
    health: com.r3ap3redit.anisurgex.data.models.StreamingServerStatusItem? = null,
    isDragging: Boolean,
    offsetY: androidx.compose.ui.unit.Dp,
    showDivider: Boolean,
    onVisibilityChange: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRename: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val isHovered by inter.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.015f else 1f,
        animationSpec = tween(120),
        label = "server_row_scale",
    )

    val rowBg = when {
        isDragging -> AppColors.text.copy(alpha = 0.12f)
        isHovered -> AppColors.text.copy(alpha = 0.05f)
        else -> Color.Transparent
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    if (showRenameDialog) {
        ServerRenameDialog(
            currentLabel = serverLabelOverrides[server.id] ?: server.label,
            originalLabel = server.label,
            hasCustomLabel = server.id in serverLabelOverrides,
            onConfirm = { newLabel ->
                onRename(server.id, newLabel)
                showRenameDialog = false
            },
            onReset = {
                onRename(server.id, "")
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false },
        )
    }

    @Composable
    fun ServerControls() {
                // Action Controls: Rename & Reorder Arrows
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Rename button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .clickable { showRenameDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            tint = AppColors.text.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Move Up
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .clickable(onClick = onMoveUp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Move Up",
                            tint = AppColors.text.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Move Down
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .clickable(onClick = onMoveDown),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Move Down",
                            tint = AppColors.text.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Minimal iOS-style toggle switch
                    Switch(
                        checked = visible,
                        onCheckedChange = onVisibilityChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.text,
                            checkedTrackColor = Color(0xFF10B981),
                            uncheckedThumbColor = AppColors.text.copy(alpha = 0.50f),
                            uncheckedTrackColor = AppColors.text.copy(alpha = 0.12f),
                            uncheckedBorderColor = AppColors.text.copy(alpha = 0.20f),
                        ),
                        modifier = Modifier.scale(0.80f),
                    )
                }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = offsetY)
            .scale(scale)
            .zIndex(if (isDragging) 10f else 0f)
            .background(rowBg),
    ) {
        val compact = maxWidth < 520.dp
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isHovered) AppColors.text.copy(alpha = 0.08f) else Color.Transparent)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { _, dragAmount -> onDrag(dragAmount.y) },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder",
                        tint = if (isHovered || isDragging) AppColors.text.copy(alpha = 0.75f) else AppColors.text.copy(alpha = 0.35f),
                        modifier = Modifier.size(17.dp),
                    )
                }

                // Priority Rank number
                Text(
                    text = "$priority",
                    color = if (priority == 1) Color(0xFFFBBF24) else AppColors.text.copy(alpha = 0.40f),
                    fontSize = 12.sp,
                    fontWeight = if (priority == 1) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.widthIn(min = 18.dp),
                )

                // Let status occupy its own line instead of squeezing it beside the name.
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = server.displayName,
                        color = if (visible) AppColors.text else AppColors.text.copy(alpha = 0.40f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Minimal tags
                    if (server.id in serverLabelOverrides) {
                        Text(
                            text = "(renamed)",
                            color = Color(0xFFFBBF24).copy(alpha = 0.75f),
                            fontSize = 10.5.sp,
                        )
                    }

                    if (server.isExtensionServer) {
                        Text(
                            text = "EXT",
                            color = Color(0xFFA855F7).copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFA855F7).copy(alpha = 0.12f))
                                .border(0.5.dp, Color(0xFFA855F7).copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    } else if (server.supportsDub && !server.supportsSub) {
                        Text(
                            text = "DUB",
                            color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.12f))
                                .border(0.5.dp, Color(0xFFF59E0B).copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }

                    // Live Health & Latency Status
                    if (health != null && !server.isExtensionServer) {
                        if (health.isUp) {
                            val latency = health.responseTimeMs ?: 0L
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.12f))
                                    .border(0.5.dp, Color(0xFF10B981).copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981)),
                                )
                                Text(
                                    text = "${latency}ms",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color(0xFF10B981),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else if (health.failStreak > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                    .border(0.5.dp, Color(0xFFEF4444).copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444)),
                                )
                                Text(
                                    text = "Offline",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color(0xFFEF4444),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (!compact) ServerControls()

            }

            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 54.dp, end = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) { ServerControls() }
            }

            // Inset Divider between rows
            if (showDivider) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 54.dp, end = 16.dp)
                        .height(0.75.dp)
                        .background(AppColors.text.copy(alpha = 0.07f)),
                )
            }
        }
    }
}

/**
 * Segmented option pill for the "Start playback with" selector.
 */
@Composable
private fun DefaultModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val inter = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) AppColors.text.copy(alpha = 0.85f)
                else Color.Transparent
            )
            .clickable(interactionSource = inter, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) AppColors.surface else AppColors.textMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Minimalist Frosted Rename Modal
 */
@Composable
private fun ServerRenameDialog(
    currentLabel: String,
    originalLabel: String,
    hasCustomLabel: Boolean,
    onConfirm: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember { mutableStateOf(currentLabel) }
    var isError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        containerColor = AppColors.surface,
        modifier = Modifier
            .widthIn(max = 400.dp)
            .shadow(20.dp, RoundedCornerShape(18.dp))
            .border(1.dp, DockFrostBorderBrush, RoundedCornerShape(18.dp)),
        title = {
            Text("Rename Source", color = AppColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        isError = false
                    },
                    label = { Text("Display Name", color = AppColors.textMuted, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                        focusedBorderColor = AppColors.text.copy(alpha = 0.60f),
                        unfocusedBorderColor = AppColors.text.copy(alpha = 0.20f),
                        cursorColor = AppColors.text,
                    ),
                    isError = isError,
                    supportingText = if (isError) {
                        { Text("Name cannot be empty", color = Color(0xFFF87171), fontSize = 11.sp) }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (hasCustomLabel) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text("Reset to default (\"$originalLabel\")", color = AppColors.textMuted, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = label.trim()
                    if (trimmed.isEmpty()) {
                        isError = true
                    } else {
                        focusManager.safeClearFocus(force = true)
                        onConfirm(trimmed)
                    }
                },
            ) {
                Text("Save", color = AppColors.text, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    focusManager.safeClearFocus(force = true)
                    onDismiss()
                },
            ) {
                Text("Cancel", color = AppColors.textMuted)
            }
        },
    )
}
