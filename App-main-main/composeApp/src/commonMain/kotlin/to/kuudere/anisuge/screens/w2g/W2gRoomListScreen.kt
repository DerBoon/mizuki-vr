package com.r3ap3redit.anisurgex.screens.w2g

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.data.models.W2gRoomSummary
import com.r3ap3redit.anisurgex.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun W2gRoomListScreen(
    viewModel: W2gViewModel,
    onRoomClick: (String, Boolean) -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    var showCreateSheet by remember { mutableStateOf(false) }
    var protectedRoom by remember { mutableStateOf<W2gRoomSummary?>(null) }
    var joinPassword by remember { mutableStateOf("") }
    var joinError by remember { mutableStateOf<String?>(null) }
    var isJoiningRoom by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }

    fun joinAndNavigate(room: W2gRoomSummary, password: String? = null) {
        if (isJoiningRoom) return
        isJoiningRoom = true
        joinError = null
        scope.launch {
            val result = viewModel.joinRoom(room.inviteCode, password)
            isJoiningRoom = false
            result
                .onSuccess {
                    protectedRoom = null
                    joinPassword = ""
                    onRoomClick(room.inviteCode, false)
                }
                .onFailure {
                    joinError = it.message ?: "Failed to join room"
                }
        }
    }

    fun joinByCode() {
        val code = inviteCodeInput.trim()
        if (code.isBlank() || isJoiningRoom) return
        isJoiningRoom = true
        joinError = null
        scope.launch {
            val result = viewModel.joinRoom(code, null)
            isJoiningRoom = false
            result
                .onSuccess {
                    inviteCodeInput = ""
                    onRoomClick(code, false)
                }
                .onFailure {
                    joinError = it.message ?: "Could not join that room"
                }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.startRoomAutoRefresh()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopRoomAutoRefresh() }
    }

    if (showCreateSheet) {
        W2gCreateRoomSheet(
            viewModel = viewModel,
            onRoomCreated = { code ->
                showCreateSheet = false
                onRoomClick(code, false)
            },
            onDismiss = { showCreateSheet = false },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Surge2Gether",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = AppColors.text,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = AppColors.text)
                    }
                },
                actions = {
                    TextButton(onClick = { showCreateSheet = true }) {
                        Text("Create", color = AppColors.accent, fontWeight = FontWeight.SemiBold)
                    }
                    if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                        com.r3ap3redit.anisurgex.platform.WindowManagementButtons(onClose = onExit)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = AppColors.text,
                ),
            )
        },
        containerColor = AppColors.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) 40.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Search bar matching HomeScreen / Watchlist
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text("Search rooms", color = AppColors.textDim) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, null, tint = AppColors.textDim, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Outlined.Clear, "Clear", tint = AppColors.textDim)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(top = 4.dp, bottom = 10.dp),
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AppColors.text,
                    unfocusedTextColor = AppColors.text,
                    focusedBorderColor = AppColors.accent.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = AppColors.accent,
                    focusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.6f),
                    unfocusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.4f),
                ),
            )

            JoinByCodeRow(
                value = inviteCodeInput,
                onValueChange = { inviteCodeInput = it; joinError = null },
                onJoin = { joinByCode() },
                isJoining = isJoiningRoom,
                error = joinError?.takeIf { state.filteredRooms.isEmpty() || inviteCodeInput.isNotBlank() },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(bottom = 16.dp),
            )

            if (!state.isLoadingRooms && state.filteredRooms.isNotEmpty()) {
                RoomListSummary(
                    roomCount = state.filteredRooms.size,
                    isFiltered = state.searchQuery.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(bottom = 10.dp),
                )
            }

            when {
                state.isLoadingRooms -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
                    }
                }
                state.filteredRooms.isEmpty() -> {
                    EmptyRoomsState(
                        isSearching = state.searchQuery.isNotBlank(),
                        query = state.searchQuery,
                        onCreateRoom = { showCreateSheet = true },
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.filteredRooms, key = { it.inviteCode }) { room ->
                            Box(Modifier.animateItem()) {
                                RoomCard(
                                    room = room,
                                    onClick = {
                                        if (room.hasPassword) {
                                            protectedRoom = room
                                            joinPassword = ""
                                            joinError = null
                                        } else {
                                            joinAndNavigate(room)
                                        }
                                    },
                                )
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    protectedRoom?.let { room ->
        AlertDialog(
            onDismissRequest = {
                if (!isJoiningRoom) {
                    protectedRoom = null
                    joinPassword = ""
                    joinError = null
                }
            },
            title = { Text("Enter room password", color = AppColors.text, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(
                        room.roomName,
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = joinPassword,
                        onValueChange = {
                            joinPassword = it
                            joinError = null
                        },
                        placeholder = { Text("Password", color = AppColors.textDim) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = AppColors.text,
                            unfocusedTextColor = AppColors.text,
                            focusedBorderColor = AppColors.accent,
                            unfocusedBorderColor = AppColors.border,
                            cursorColor = AppColors.accent,
                            focusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.5f),
                            unfocusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.3f),
                        ),
                    )
                    joinError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = AppColors.error, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (joinPassword.isBlank()) {
                            joinError = "Password required"
                        } else {
                            joinAndNavigate(room, joinPassword)
                        }
                    },
                    enabled = !isJoiningRoom,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                ) {
                    Text(if (isJoiningRoom) "Joining…" else "Join", fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        protectedRoom = null
                        joinPassword = ""
                        joinError = null
                    },
                    enabled = !isJoiningRoom,
                ) {
                    Text("Cancel", color = AppColors.textMuted)
                }
            },
            containerColor = AppColors.surface,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun JoinByCodeRow(
    value: String,
    onValueChange: (String) -> Unit,
    onJoin: () -> Unit,
    isJoining: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(AppColors.surfaceVariant.copy(alpha = 0.4f))
                .border(width = 1.dp, color = AppColors.border, shape = RoundedCornerShape(999.dp))
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Link, null, tint = AppColors.textDim, modifier = Modifier.size(18.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.text, fontSize = 14.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(AppColors.accent),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text("Invite code", color = AppColors.textDim, fontSize = 14.sp)
                    }
                    inner()
                },
            )
            Button(
                onClick = onJoin,
                enabled = value.isNotBlank() && !isJoining,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (value.isNotBlank()) AppColors.accent else AppColors.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = if (value.isNotBlank()) AppColors.onAccent else AppColors.textDim,
                    disabledContainerColor = AppColors.surfaceVariant.copy(alpha = 0.3f),
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Text(if (isJoining) "…" else "Join", fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = AppColors.error, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RoomListSummary(
    roomCount: Int,
    isFiltered: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (isFiltered) "Search results" else "Active rooms",
                color = AppColors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "$roomCount ${if (roomCount == 1) "room" else "rooms"} available",
                color = AppColors.textDim,
                fontSize = 12.sp,
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF4CAF50).copy(alpha = 0.12f))
                .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50)),
            )
            Spacer(Modifier.width(6.dp))
            Text("Live", color = Color(0xFF75D37A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyRoomsState(
    isSearching: Boolean,
    query: String,
    onCreateRoom: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(top = if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) 48.dp else 32.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AppColors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Tv, null, tint = AppColors.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                if (isSearching) "No matches" else "No rooms yet",
                color = AppColors.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isSearching) "Nothing for \"$query\". Try another code or create one."
                else "Start a private watch party and invite friends with a code.",
                color = AppColors.textMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onCreateRoom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Create room",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun RoomCard(
    room: W2gRoomSummary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.surfaceVariant.copy(alpha = 0.74f))
            .border(1.dp, AppColors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.surface.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            val poster = room.animePoster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(Icons.Outlined.Group, null, tint = AppColors.textMuted, modifier = Modifier.size(28.dp))
            }
            if (room.hasPassword) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                room.roomName.ifBlank { "Watch room" },
                color = AppColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                listOfNotNull(
                    room.hostUsername?.takeIf { it.isNotBlank() }?.let { "Host · $it" },
                    room.animeTitle?.takeIf { it.isNotBlank() },
                ).joinToString("  ·  ").ifBlank { "Open room" },
                color = AppColors.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetaPill("${room.memberCount} watching")
            }
        }
        Icon(
            Icons.Outlined.PlayArrow,
            null,
            tint = AppColors.accent,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun MetaPill(text: String) {
    Text(
        text,
        color = AppColors.textDim,
        fontSize = 11.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AppColors.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
