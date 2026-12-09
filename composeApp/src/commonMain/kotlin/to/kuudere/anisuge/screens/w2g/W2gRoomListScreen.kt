package com.r3ap3redit.anisurgex.screens.w2g

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.models.W2gRoomSummary
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import kotlinx.coroutines.launch

/*
 * Lobby & Room Discovery — SPECIFICATION.md §1.
 *
 * Top bar with pulsing emerald live counter · 48dp search · 50dp join-by-code
 * capsule with auto-uppercase · horizontally scrolling category pills · rich room
 * cards · frosted circular empty state. Liquid Frosted Obsidian throughout.
 */

private val LobbyFilters = listOf("All Rooms", "Public Only", "Locked", "Most Active")

@Composable
fun W2gRoomListScreen(
    viewModel: W2gViewModel,
    onRoomClick: (String, Boolean) -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var showCreateSheet by remember { mutableStateOf(false) }
    var protectedRoom by remember { mutableStateOf<W2gRoomSummary?>(null) }
    var joinPassword by remember { mutableStateOf("") }
    var joinError by remember { mutableStateOf<String?>(null) }
    var codeError by remember { mutableStateOf<String?>(null) }
    var isJoiningRoom by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LobbyFilters.first()) }

    fun openRoom(room: W2gRoomSummary, password: String? = null) {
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
                .onFailure { joinError = it.message ?: "Couldn't join that room." }
        }
    }

    fun tapRoom(room: W2gRoomSummary) {
        if (room.hasPassword) {
            protectedRoom = room
            joinPassword = ""
            joinError = null
        } else {
            openRoom(room)
        }
    }

    fun joinByCode() {
        val code = inviteCodeInput.trim()
        if (code.isBlank() || isJoiningRoom) return
        focusManager.safeClearFocus()
        isJoiningRoom = true
        codeError = null
        scope.launch {
            val result = viewModel.joinRoom(code, null)
            isJoiningRoom = false
            result
                .onSuccess { inviteCodeInput = ""; onRoomClick(code, false) }
                .onFailure { codeError = it.message ?: "Couldn't join that room." }
        }
    }

    LaunchedEffect(Unit) { viewModel.startRoomAutoRefresh() }
    DisposableEffect(Unit) { onDispose { viewModel.stopRoomAutoRefresh() } }

    if (showCreateSheet) {
        W2gCreateRoomSheet(
            viewModel = viewModel,
            onRoomCreated = { code -> showCreateSheet = false; onRoomClick(code, false) },
            onDismiss = { showCreateSheet = false },
        )
    }

    val rooms = remember(state.filteredRooms, selectedFilter) {
        val filtered = state.filteredRooms.filter { room ->
            when (selectedFilter) {
                "Public Only" -> !room.hasPassword
                "Locked" -> room.hasPassword
                else -> true
            }
        }
        if (selectedFilter == "Most Active") filtered.sortedByDescending { it.memberCount } else filtered
    }

    val gutter = if (isDesktopPlatform) 24.dp else 16.dp

    Column(
        Modifier
            .fillMaxSize()
            .background(W2Oled),
    ) {
        // ── Top bar: live counter + Create ───────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(W2SurfaceDim, W2Oled.copy(alpha = 0.0f)),
                    ),
                )
                .statusBarsPadding()
                .padding(start = 10.dp, end = gutter, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(W2gIcons.Back, "Back", tint = W2Text, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Watch Together",
                    color = W2Text,
                    fontSize = if (isDesktopPlatform) 20.sp else 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                )
                W2gLiveCounter(count = state.rooms.size)
            }
            Spacer(Modifier.width(10.dp))
            // Fluid gradient Create action
            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(W2PillShape)
                    .background(Brush.horizontalGradient(listOf(W2AmberLight, W2Amber)))
                    .clickable { showCreateSheet = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(W2gIcons.Add, null, tint = W2OnBright, modifier = Modifier.size(17.dp))
                Text("Create", color = W2OnBright, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = gutter,
                end = gutter,
                top = 4.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item("controls") {
                Column(
                    Modifier.widthIn(max = W2ContentMax),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    W2gSearchField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = "Search rooms, hosts, shows",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // 50dp join-by-code capsule, auto-uppercase
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .w2gGlass(W2PillShape, fill = W2GlassBase)
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(W2gIcons.Link, null, tint = W2Dim, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            W2gCodeInput(
                                value = inviteCodeInput,
                                onValueChange = {
                                    if (it.length <= 10) {
                                        inviteCodeInput = it.uppercase()
                                        codeError = null
                                    }
                                },
                                onGo = { joinByCode() },
                            )
                        }
                        val ready = inviteCodeInput.isNotBlank() && !isJoiningRoom
                        Row(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(W2PillShape)
                                .background(if (ready) W2Amber else W2GlassCard)
                                .clickable(enabled = ready) { joinByCode() }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (isJoiningRoom) "Joining" else "Join",
                                color = if (ready) W2OnBright else W2Dim,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    codeError?.let {
                        Text(it, color = W2Crimson, fontSize = 12.sp)
                    }

                    // Category filter pills
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LobbyFilters.forEach { filter ->
                            val active = filter == selectedFilter
                            Box(
                                Modifier
                                    .clip(W2PillShape)
                                    .background(if (active) W2GlassActive else W2GlassBase)
                                    .border(
                                        1.dp,
                                        if (active) W2BorderAmber else W2BorderSubtle,
                                        W2PillShape,
                                    )
                                    .clickable { selectedFilter = filter }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    filter,
                                    color = if (active) W2AmberLight else W2Muted,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.isLoadingRooms && state.rooms.isEmpty() -> item("loading") {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = W2Amber,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                rooms.isEmpty() -> item("empty") {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        W2gLobbyEmptyState(
                            isSearching = state.searchQuery.isNotBlank() ||
                                selectedFilter != LobbyFilters.first(),
                            onCreate = { showCreateSheet = true },
                        )
                    }
                }

                else -> items(rooms, key = { it.inviteCode }) { room ->
                    Box(Modifier.widthIn(max = W2ContentMax).animateItem()) {
                        W2gLobbyRoomCard(
                            roomName = room.roomName.ifBlank { "Watch Room" },
                            posterUrl = room.animePoster,
                            animeTitle = room.animeTitle,
                            episodeLabel = null,
                            hostName = room.hostUsername,
                            hostAvatarUrl = null,
                            watching = room.memberCount,
                            isPrivate = room.hasPassword,
                            quality = null,
                            audio = null,
                            onClick = { tapRoom(room) },
                        )
                    }
                }
            }
        }
    }

    // ── Passcode dialog with shake-error ─────────────────────────────────────────
    protectedRoom?.let { room ->
        W2gPasscodeDialog(
            roomName = room.roomName,
            password = joinPassword,
            onPasswordChange = { joinPassword = it; joinError = null },
            error = joinError,
            isJoining = isJoiningRoom,
            onConfirm = {
                if (joinPassword.isBlank()) joinError = "Passcode required."
                else openRoom(room, joinPassword)
            },
            onDismiss = { protectedRoom = null; joinPassword = ""; joinError = null },
        )
    }
}

/** Pulsing emerald live-room counter under the lobby title. */
@Composable
private fun W2gLiveCounter(count: Int) {
    val transition = rememberInfiniteTransition(label = "lobbyLive")
    val dot by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lobbyLiveAlpha",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(W2Emerald.copy(alpha = dot)))
        Text(
            if (count == 0) "No rooms live" else "$count Live",
            color = W2EmeraldLight,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Frosted circular empty state (spec: "empty rooms state with circular frosted container"). */
@Composable
private fun W2gLobbyEmptyState(
    isSearching: Boolean,
    onCreate: () -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(max = 420.dp).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(W2GlassBase)
                .border(1.dp, W2BorderRegular, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(W2gIcons.Tv, null, tint = W2Amber, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text(
            if (isSearching) "No rooms match" else "No watch parties yet",
            color = W2Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (isSearching)
                "Try a different filter, or search by host or show."
            else
                "Create a room, pick an episode, and share the code — everyone stays in sync.",
            color = W2Muted,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(W2PillShape)
                .background(Brush.horizontalGradient(listOf(W2AmberLight, W2Amber)))
                .clickable(onClick = onCreate)
                .padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(W2gIcons.Add, null, tint = W2OnBright, modifier = Modifier.size(19.dp))
            Text("Create a Room", color = W2OnBright, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
