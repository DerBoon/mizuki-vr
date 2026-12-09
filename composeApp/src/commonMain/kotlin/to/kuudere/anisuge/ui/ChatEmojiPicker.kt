package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.ChatEmojiCatalog
import com.r3ap3redit.anisurgex.data.models.EmojiCategory
import com.r3ap3redit.anisurgex.data.models.EmojiItem
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlinx.coroutines.launch

private val PickerSheetBg get() = AppColors.surface.copy(alpha = 0.95f)
private val PickerElevatedBg get() = AppColors.surfaceVariant.copy(alpha = 0.90f)
private val PickerBorderColor get() = AppColors.text.copy(alpha = 0.16f)
private val AccentGold = Color(0xFFFFB000)
private val PickerCyan = Color(0xFF54D7FF)

enum class ChatMediaPickerTab(val label: String) {
    EMOJIS("Emojis"),
    STICKERS("Stickers"),
}

/**
 * Unified Chat Media & Custom Emoji Picker Dialog.
 * Supports searching all emojis, categorized browsing, favorites customization,
 * quick reactions configuration, and animated stickers.
 */
@Composable
fun ChatMediaPickerDialog(
    initialTab: ChatMediaPickerTab = ChatMediaPickerTab.EMOJIS,
    isReactionPicker: Boolean = false,
    stickers: List<Sticker> = emptyList(),
    isLoadingStickers: Boolean = false,
    stickerError: String? = null,
    coins: Int = 0,
    isPremium: Boolean = false,
    purchasingStickerId: String? = null,
    onRefreshStickers: () -> Unit = {},
    onDismiss: () -> Unit,
    onPurchaseSticker: (Sticker) -> Unit = {},
    onSelectSticker: (Sticker) -> Unit = {},
    onSelectEmoji: (String) -> Unit,
) {
    val settingsStore = AppComponent.settingsStore
    val scope = rememberCoroutineScope()

    val favoriteEmojis by settingsStore.chatFavoriteEmojisFlow.collectAsState(initial = emptyList())
    val recentEmojis by settingsStore.chatRecentEmojisFlow.collectAsState(initial = emptyList())
    val customReactions by settingsStore.chatCustomReactionsFlow.collectAsState(initial = emptyList())

    var activeTab by remember { mutableStateOf(initialTab) }
    var selectedCategory by remember { mutableStateOf<EmojiCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var customReactInput by remember { mutableStateOf("") }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp() < 600.dp
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(
                        start = 0.dp,
                        end = 0.dp,
                        top = 16.dp,
                        bottom = 0.dp,
                    )
                    .clip(sheetShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(AppColors.surfaceVariant.copy(alpha = 0.95f), PickerSheetBg, AppColors.background),
                        ),
                    )
                    .border(0.75.dp, PickerBorderColor, sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = if (compact) 14.dp else 22.dp, vertical = 14.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp)
                        .clip(CircleShape).background(AppColors.text.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(10.dp))
                // ── Header: Tab Switcher (Emojis | Stickers) + Close ──────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (isReactionPicker) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "React with Emoji",
                                    color = AppColors.text,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                )
                            }
                            Text(
                                "Pick, search, or type any custom emoji/symbol",
                                color = AppColors.text.copy(alpha = 0.50f),
                                fontSize = 11.5.sp,
                            )
                        }
                    } else {
                        Column {
                            Text(
                                "Media & Attachments",
                                color = AppColors.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                "Emoji and sticker library",
                                color = AppColors.text.copy(alpha = 0.50f),
                                fontSize = 11.5.sp,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (activeTab == ChatMediaPickerTab.EMOJIS || isReactionPicker) {
                            IconButton(
                                onClick = { showCustomizeSheet = true },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.text.copy(alpha = 0.08f)),
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Customize Emojis",
                                    tint = AccentGold,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }

                        if (activeTab == ChatMediaPickerTab.STICKERS && !isReactionPicker) {
                            IconButton(
                                onClick = onRefreshStickers,
                                enabled = !isLoadingStickers,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.text.copy(alpha = 0.06f)),
                            ) {
                                if (isLoadingStickers) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = AppColors.accent,
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh Stickers",
                                        tint = AppColors.text.copy(alpha = 0.75f),
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.08f)),
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = AppColors.text.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (!isReactionPicker) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ChatMediaPickerTab.values().forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) AccentGold else AppColors.text.copy(alpha = 0.06f))
                                    .border(
                                        0.5.dp,
                                        if (selected) Color(0xFFFBBF24) else PickerBorderColor,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (tab == ChatMediaPickerTab.EMOJIS) "😊 Emojis" else "🌸 Stickers",
                                    color = if (selected) Color.Black else AppColors.text.copy(alpha = 0.68f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // ── Direct Custom Emoji / Kaomoji Instant Input ───────────────
                if (isReactionPicker || activeTab == ChatMediaPickerTab.EMOJIS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppColors.surfaceVariant)
                            .border(0.5.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicTextField(
                            value = customReactInput,
                            onValueChange = { customReactInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = AppColors.text,
                                fontSize = 13.5.sp,
                            ),
                            cursorBrush = SolidColor(AppColors.accent),
                            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            decorationBox = { innerTextField ->
                                if (customReactInput.isEmpty()) {
                                    Text(
                                        if (isReactionPicker) "Type or paste custom emoji / symbol / kaomoji…"
                                        else "Type or paste custom emoji to insert…",
                                        color = AppColors.text.copy(alpha = 0.35f),
                                        fontSize = 12.sp,
                                    )
                                }
                                innerTextField()
                            },
                        )
                        if (customReactInput.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(AppColors.text, Color(0xFFE6E8EC)))
                                    )
                                    .clickable {
                                        val trimmed = customReactInput.trim()
                                        if (trimmed.isNotEmpty()) {
                                            scope.launch { settingsStore.addChatRecentEmoji(trimmed) }
                                            onSelectEmoji(trimmed)
                                            customReactInput = ""
                                            if (isReactionPicker) onDismiss()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (isReactionPicker) "⚡ React" else "+ Insert",
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }

                // ── Tab Content ───────────────────────────────────────────────
                if (activeTab == ChatMediaPickerTab.EMOJIS || isReactionPicker) {
                    EmojiPickerTabContent(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        favoriteEmojis = favoriteEmojis,
                        recentEmojis = recentEmojis,
                        customReactions = customReactions,
                        onSelectEmoji = { emoji ->
                            scope.launch { settingsStore.addChatRecentEmoji(emoji) }
                            onSelectEmoji(emoji)
                            if (isReactionPicker) onDismiss()
                        },
                        onOpenCustomize = { showCustomizeSheet = true },
                    )
                } else {
                    StickerPickerTabContent(
                        stickers = stickers,
                        isLoading = isLoadingStickers,
                        error = stickerError,
                        coins = coins,
                        isPremium = isPremium,
                        purchasingStickerId = purchasingStickerId,
                        onPurchase = onPurchaseSticker,
                        onSelect = { sticker ->
                            onSelectSticker(sticker)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }

    if (showCustomizeSheet) {
        CustomizeEmojisDialog(
            customReactions = customReactions,
            favoriteEmojis = favoriteEmojis,
            onDismiss = { showCustomizeSheet = false },
            onSaveReactions = { emojis ->
                scope.launch { settingsStore.setChatCustomReactions(emojis) }
            },
            onSaveFavorites = { emojis ->
                scope.launch { settingsStore.setChatFavoriteEmojis(emojis) }
            },
            onResetReactions = {
                scope.launch { settingsStore.resetChatCustomReactions() }
            },
        )
    }
}

/**
 * Emojis Browsing and Searching Tab Content
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmojiPickerTabContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: EmojiCategory?,
    onSelectCategory: (EmojiCategory?) -> Unit,
    favoriteEmojis: List<String>,
    recentEmojis: List<String>,
    customReactions: List<String>,
    onSelectEmoji: (String) -> Unit,
    onOpenCustomize: () -> Unit,
) {
    val settingsStore = AppComponent.settingsStore

    val scope = rememberCoroutineScope()

    // ── Search Bar ────────────────────────────────────────────────────────────
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.text.copy(alpha = 0.05f))
            .border(0.5.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = AppColors.text.copy(alpha = 0.45f),
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
                Text(
                    "Search emojis (e.g. smile, anime, fire, heart, kaomoji)…",
                    color = AppColors.text.copy(alpha = 0.35f),
                    fontSize = 13.sp,
                )
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = AppColors.text,
                    fontSize = 13.sp,
                ),
                cursorBrush = SolidColor(AppColors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (searchQuery.isNotEmpty()) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Clear",
                tint = AppColors.text.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onSearchQueryChange("") },
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    // ── Quick Favorites Ribbon ────────────────────────────────────────────────
    if (searchQuery.isBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("⭐", fontSize = 12.sp)
                Text(
                    "Favorites & Quick",
                    color = AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                "⚙️ Customize Slots",
                color = AppColors.accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenCustomize() }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        Spacer(Modifier.height(6.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(favoriteEmojis.take(16)) { emoji ->
                val interactionSource = remember { MutableInteractionSource() }
                val hovered by interactionSource.collectIsHoveredAsState()
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .widthIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (hovered) AppColors.text.copy(alpha = 0.15f)
                            else AppColors.text.copy(alpha = 0.06f),
                        )
                        .border(
                            0.5.dp,
                            if (hovered) AccentGold.copy(alpha = 0.5f) else AppColors.text.copy(alpha = 0.08f),
                            RoundedCornerShape(10.dp),
                        )
                        .hoverable(interactionSource)
                        .clickable { onSelectEmoji(emoji) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = if (emoji.length > 2) 14.sp else 20.sp)
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.text.copy(alpha = 0.05f))
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .clickable { onOpenCustomize() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add custom emoji",
                        tint = AppColors.text.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── Category Selector Pills ───────────────────────────────────────────
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                val isAll = selectedCategory == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isAll) SolidColor(AppColors.text) else SolidColor(AppColors.text.copy(alpha = 0.05f)),
                        )
                        .border(
                            0.5.dp,
                            if (isAll) AppColors.text else AppColors.text.copy(alpha = 0.10f),
                            RoundedCornerShape(999.dp),
                        )
                        .clickable { onSelectCategory(null) }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "✨ All",
                        color = if (isAll) Color.Black else AppColors.text.copy(alpha = 0.70f),
                        fontSize = 12.sp,
                        fontWeight = if (isAll) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }

            if (recentEmojis.isNotEmpty()) {
                item {
                    val isRecent = selectedCategory == EmojiCategory.RECENT
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isRecent) SolidColor(AppColors.text) else SolidColor(AppColors.text.copy(alpha = 0.05f)),
                            )
                            .border(
                                0.5.dp,
                                if (isRecent) AppColors.text else AppColors.text.copy(alpha = 0.10f),
                                RoundedCornerShape(999.dp),
                            )
                            .clickable { onSelectCategory(EmojiCategory.RECENT) }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "🕒 Recent",
                            color = if (isRecent) Color.Black else AppColors.text.copy(alpha = 0.70f),
                            fontSize = 12.sp,
                            fontWeight = if (isRecent) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            items(EmojiCategory.values().filter { it != EmojiCategory.RECENT && it != EmojiCategory.FAVORITES }) { category ->
                val isSelected = selectedCategory == category
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) SolidColor(AppColors.text) else SolidColor(AppColors.text.copy(alpha = 0.05f)),
                        )
                        .border(
                            0.5.dp,
                            if (isSelected) AppColors.text else AppColors.text.copy(alpha = 0.10f),
                            RoundedCornerShape(999.dp),
                        )
                        .clickable { onSelectCategory(category) }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${category.iconEmoji} ${category.label}",
                        color = if (isSelected) Color.Black else AppColors.text.copy(alpha = 0.70f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }

    // ── Main Emojis Grid ──────────────────────────────────────────────────────
    val displayedEmojis: List<EmojiItem> = remember(searchQuery, selectedCategory, recentEmojis, favoriteEmojis) {
        when {
            searchQuery.isNotBlank() -> ChatEmojiCatalog.search(searchQuery)
            selectedCategory == EmojiCategory.RECENT -> recentEmojis.map {
                EmojiItem(it, "recent", EmojiCategory.RECENT)
            }
            selectedCategory == EmojiCategory.FAVORITES -> favoriteEmojis.map {
                EmojiItem(it, "favorite", EmojiCategory.FAVORITES)
            }
            selectedCategory != null -> ChatEmojiCatalog.getByCategory(selectedCategory)
            else -> ChatEmojiCatalog.EMOJI_LIST
        }
    }

    if (displayedEmojis.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (searchQuery.isNotBlank()) "No emojis found for \"$searchQuery\"" else "No emojis in this category.",
                color = AppColors.text.copy(alpha = 0.45f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        val isKaomojiCategory = selectedCategory == EmojiCategory.KAOMOJI
        if (isKaomojiCategory) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(displayedEmojis, key = { "${it.emoji}_${it.category}" }) { item ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val interactionSource = remember { MutableInteractionSource() }
                    val hovered by interactionSource.collectIsHoveredAsState()
                    val isFav = favoriteEmojis.contains(item.emoji)

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (hovered) AppColors.text.copy(alpha = 0.14f)
                                else AppColors.text.copy(alpha = 0.05f),
                            )
                            .border(
                                0.5.dp,
                                if (hovered) AppColors.accent.copy(alpha = 0.45f) else AppColors.text.copy(alpha = 0.08f),
                                RoundedCornerShape(12.dp),
                            )
                            .hoverable(interactionSource)
                            .combinedClickable(
                                onClick = { onSelectEmoji(item.emoji) },
                                onLongClick = { menuExpanded = true },
                            )
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.emoji,
                            color = AppColors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier
                                .background(PickerElevatedBg)
                                .border(0.5.dp, AppColors.text.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isFav) "Remove from Favorites" else "⭐ Add to Favorites",
                                        color = if (isFav) Color(0xFFFF8A80) else AccentGold,
                                        fontSize = 13.sp,
                                    )
                                },
                                onClick = {
                                    scope.launch { settingsStore.toggleChatFavoriteEmoji(item.emoji) }
                                    menuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("⚡ Add to Quick Reactions", color = AppColors.text, fontSize = 13.sp)
                                },
                                onClick = {
                                    val updated = (listOf(item.emoji) + (customReactions - item.emoji)).take(8)
                                    scope.launch { settingsStore.setChatCustomReactions(updated) }
                                    menuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("📋 Copy Emoji", color = AppColors.text.copy(alpha = 0.85f), fontSize = 13.sp)
                                },
                                onClick = {
                                    com.r3ap3redit.anisurgex.platform.copyToClipboard(item.emoji)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(44.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(displayedEmojis, key = { "${it.emoji}_${it.category}" }) { item ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val interactionSource = remember { MutableInteractionSource() }
                    val hovered by interactionSource.collectIsHoveredAsState()
                    val isFav = favoriteEmojis.contains(item.emoji)

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (hovered) AppColors.text.copy(alpha = 0.14f)
                                else AppColors.text.copy(alpha = 0.04f),
                            )
                            .border(
                                0.5.dp,
                                if (hovered) AppColors.accent.copy(alpha = 0.40f) else Color.Transparent,
                                RoundedCornerShape(10.dp),
                            )
                            .hoverable(interactionSource)
                            .combinedClickable(
                                onClick = { onSelectEmoji(item.emoji) },
                                onLongClick = { menuExpanded = true },
                            )
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.emoji,
                            fontSize = if (item.emoji.length > 2) 13.sp else 22.sp,
                            maxLines = 1,
                        )

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier
                                .background(PickerElevatedBg)
                                .border(0.5.dp, AppColors.text.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isFav) "Remove from Favorites" else "⭐ Add to Favorites",
                                        color = if (isFav) Color(0xFFFF8A80) else AccentGold,
                                        fontSize = 13.sp,
                                    )
                                },
                                onClick = {
                                    scope.launch { settingsStore.toggleChatFavoriteEmoji(item.emoji) }
                                    menuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("⚡ Add to Quick Reactions", color = AppColors.text, fontSize = 13.sp)
                                },
                                onClick = {
                                    val updated = (listOf(item.emoji) + (customReactions - item.emoji)).take(8)
                                    scope.launch { settingsStore.setChatCustomReactions(updated) }
                                    menuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("📋 Copy Emoji", color = AppColors.text.copy(alpha = 0.85f), fontSize = 13.sp)
                                },
                                onClick = {
                                    com.r3ap3redit.anisurgex.platform.copyToClipboard(item.emoji)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sticker Tab Picker Content
 */
@Composable
private fun StickerPickerTabContent(
    stickers: List<Sticker>,
    isLoading: Boolean,
    error: String?,
    coins: Int,
    isPremium: Boolean,
    purchasingStickerId: String?,
    onPurchase: (Sticker) -> Unit,
    onSelect: (Sticker) -> Unit,
) {
    var filter by remember { mutableStateOf(StickerPickerFilter.FREE) }
    val filteredStickers = remember(stickers, filter) {
        stickers.filter { it.matchesPickerFilter(filter) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StickerPickerFilterRow(
            selected = filter,
            onSelect = { filter = it },
        )

        Spacer(Modifier.height(10.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && stickers.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
                    }
                }
                stickers.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            error ?: "No stickers yet.",
                            color = AppColors.text.copy(alpha = 0.45f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                filteredStickers.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            when (filter) {
                                StickerPickerFilter.FREE -> "No free stickers"
                                StickerPickerFilter.PAID -> "No paid stickers"
                                StickerPickerFilter.PRO -> "No Pro stickers"
                            },
                            color = AppColors.text.copy(alpha = 0.45f),
                            fontSize = 13.sp,
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(92.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredStickers, key = { it.id }) { sticker ->
                            StickerPickerTile(
                                sticker = sticker,
                                isPremium = isPremium,
                                coins = coins,
                                isPurchasing = purchasingStickerId == sticker.id,
                                purchaseBusy = purchasingStickerId != null,
                                onSelect = onSelect,
                                onPurchase = onPurchase,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Balance Footer
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.text.copy(alpha = 0.05f))
                .border(0.5.dp, AccentGold.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Berries Balance",
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
            Text(
                "฿ $coins",
                color = AccentGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Customize Emojis Dialog (Reactions + Pinned Favorites + Kaomojis)
 */
@Composable
fun CustomizeEmojisDialog(
    customReactions: List<String>,
    favoriteEmojis: List<String>,
    onDismiss: () -> Unit,
    onSaveReactions: (List<String>) -> Unit,
    onSaveFavorites: (List<String>) -> Unit,
    onResetReactions: () -> Unit,
) {
    var editableReactions by remember(customReactions) { mutableStateOf(customReactions) }
    var editableFavorites by remember(favoriteEmojis) { mutableStateOf(favoriteEmojis) }
    var customInput by remember { mutableStateOf("") }
    var activeSubtab by remember { mutableStateOf(0) } // 0 = Reactions, 1 = Favorites, 2 = Kaomojis

    val suggestions = listOf("👍", "❤️", "😂", "😮", "😢", "🔥", "👏", "🎉", "💀", "😭", "✨", "🌸", "💖", "🫡", "💯", "🥺", "🍙", "🍜", "⚡", "👑", "💎")

    val popularKaomojis = listOf(
        "(◕‿◕✿)", "(｡♥‿♥｡)", "ʕ•ᴥ•ʔ", "(づ｡◕‿‿◕｡)づ",
        "٩(ˊᗜˋ*)و", "(ง'̀-'́)ง", "¯\\_(ツ)_/¯", "(˵ •̀ ᴗ - ˵ ) ✧",
        "(=^･ω･^=)", "(*/ω＼*)", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧",
        "＼(＾▽＾)／", "⊂(・ヮ・⊂)", "(•̀o•́)ง", "(╥﹏╥)",
    )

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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(PickerSheetBg)
                    .border(
                        0.75.dp,
                        AppColors.text.copy(alpha = 0.14f),
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp)
                        .clip(CircleShape).background(AppColors.text.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(10.dp))
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            "Customize Chat Emojis",
                            color = AppColors.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Configure your quick reactions and favorite library",
                            color = AppColors.text.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.08f)),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = AppColors.text.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Mode Tabs (Reactions | Favorites | Kaomojis)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.surface)
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(3.dp),
                ) {
                    val tabs = listOf(
                        "⚡ Reactions (${editableReactions.size}/8)",
                        "⭐ Favorites (${editableFavorites.size})",
                        "ʕ•ᴥ•ʔ Kaomoji",
                    )
                    tabs.forEachIndexed { index, label ->
                        val isSelected = activeSubtab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Brush.horizontalGradient(
                                        listOf(AppColors.text, Color(0xFFE6E8EC))
                                    ) else SolidColor(Color.Transparent)
                                )
                                .clickable { activeSubtab = index }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = if (isSelected) Color.Black else AppColors.text.copy(alpha = 0.65f),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Custom Emoji / Kaomoji Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.surface)
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = AppColors.text,
                            fontSize = 13.5.sp,
                        ),
                        cursorBrush = SolidColor(AppColors.accent),
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                        decorationBox = { innerTextField ->
                            if (customInput.isEmpty()) {
                                Text(
                                    "Type or paste any custom emoji / symbol…",
                                    color = AppColors.text.copy(alpha = 0.35f),
                                    fontSize = 12.sp,
                                )
                            }
                            innerTextField()
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (customInput.isNotBlank()) Brush.horizontalGradient(
                                    listOf(AppColors.text, Color(0xFFE6E8EC))
                                ) else SolidColor(AppColors.text.copy(alpha = 0.08f))
                            )
                            .clickable(enabled = customInput.isNotBlank()) {
                                val trimmed = customInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    if (activeSubtab == 0) {
                                        if (!editableReactions.contains(trimmed) && editableReactions.size < 8) {
                                            editableReactions = editableReactions + trimmed
                                            onSaveReactions(editableReactions)
                                        }
                                    } else {
                                        if (!editableFavorites.contains(trimmed)) {
                                            editableFavorites = editableFavorites + trimmed
                                            onSaveFavorites(editableFavorites)
                                        }
                                    }
                                    customInput = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (activeSubtab == 0) "+ Add to Reacts" else "+ Add to Favs",
                            color = if (customInput.isNotBlank()) Color.Black else AppColors.text.copy(alpha = 0.40f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                when (activeSubtab) {
                    0 -> {
                        // ── Tab 0: Reactions 8-slot Grid ──────────────────────────
                        Text(
                            "These 8 emojis appear in quick reaction strips on messages:",
                            color = AppColors.text.copy(alpha = 0.60f),
                            fontSize = 11.sp,
                        )

                        Spacer(Modifier.height(8.dp))

                        // Current Reactions 8-slot Grid (4x2)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxWidth().height(116.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(8) { index ->
                                val emoji = editableReactions.getOrNull(index)
                                if (emoji != null) {
                                    Box(
                                        modifier = Modifier
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF202032))
                                            .border(0.5.dp, PickerCyan.copy(alpha = 0.50f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(emoji, fontSize = if (emoji.length > 2) 13.sp else 22.sp)
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(17.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE53935))
                                                .clickable {
                                                    if (editableReactions.size > 1) {
                                                        editableReactions = editableReactions - emoji
                                                        onSaveReactions(editableReactions)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove",
                                                tint = AppColors.text,
                                                modifier = Modifier.size(10.dp),
                                            )
                                        }
                                        Text(
                                            "${index + 1}",
                                            color = AppColors.text.copy(alpha = 0.35f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                                        )
                                    }
                                } else {
                                    // Empty Slot
                                    Box(
                                        modifier = Modifier
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(AppColors.text.copy(alpha = 0.03f))
                                            .border(0.5.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "+ Slot ${index + 1}",
                                            color = AppColors.text.copy(alpha = 0.30f),
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Quick add from popular recommendations
                        Text(
                            "Tap to quickly add to reactions:",
                            color = AppColors.text.copy(alpha = 0.50f),
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(suggestions) { sugg ->
                                val alreadyIn = editableReactions.contains(sugg)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (alreadyIn) PickerCyan.copy(alpha = 0.20f) else AppColors.text.copy(alpha = 0.06f))
                                        .border(0.5.dp, if (alreadyIn) PickerCyan else AppColors.text.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (!alreadyIn && editableReactions.size < 8) {
                                                editableReactions = editableReactions + sugg
                                                onSaveReactions(editableReactions)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(sugg, fontSize = 18.sp)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Reset to Default Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.text.copy(alpha = 0.05f))
                                .clickable {
                                    onResetReactions()
                                    editableReactions = com.r3ap3redit.anisurgex.data.models.DEFAULT_CHAT_REACTIONS
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = AppColors.text.copy(alpha = 0.70f),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Reset Reactions to Default",
                                color = AppColors.text.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                    1 -> {
                        // ── Tab 1: Pinned Favorites List ──────────────────────────
                        Text(
                            "Pinned favorite emojis for quick one-tap insertion in chat:",
                            color = AppColors.text.copy(alpha = 0.60f),
                            fontSize = 11.sp,
                        )

                        Spacer(Modifier.height(8.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(46.dp),
                            modifier = Modifier.fillMaxWidth().height(170.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(editableFavorites) { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF202030))
                                        .border(0.5.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, fontSize = if (emoji.length > 2) 13.sp else 20.sp)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE53935))
                                            .clickable {
                                                editableFavorites = editableFavorites - emoji
                                                onSaveFavorites(editableFavorites)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = AppColors.text,
                                            modifier = Modifier.size(9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        // ── Tab 2: Kaomojis Library ───────────────────────────────
                        Text(
                            "Tap any Japanese Kaomoji to add to quick reactions or favorites:",
                            color = AppColors.text.copy(alpha = 0.60f),
                            fontSize = 11.sp,
                        )

                        Spacer(Modifier.height(8.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(110.dp),
                            modifier = Modifier.fillMaxWidth().height(170.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(popularKaomojis) { kaomoji ->
                                val inReactions = editableReactions.contains(kaomoji)
                                val inFavs = editableFavorites.contains(kaomoji)
                                Box(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (inReactions) PickerCyan.copy(alpha = 0.20f)
                                            else Color(0xFF202030)
                                        )
                                        .border(
                                            0.5.dp,
                                            if (inReactions) PickerCyan else AppColors.text.copy(alpha = 0.10f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (!inReactions && editableReactions.size < 8) {
                                                editableReactions = editableReactions + kaomoji
                                                onSaveReactions(editableReactions)
                                            } else if (!inFavs) {
                                                editableFavorites = editableFavorites + kaomoji
                                                onSaveFavorites(editableFavorites)
                                            }
                                        }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        kaomoji,
                                        color = AppColors.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Done Button (Vibrant Gradient, explicit background and text)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(AppColors.text, Color(0xFFE6E8EC))
                            )
                        )
                        .clickable { onDismiss() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Done",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
