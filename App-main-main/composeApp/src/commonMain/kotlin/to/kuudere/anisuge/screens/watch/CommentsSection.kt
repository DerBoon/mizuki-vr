package com.r3ap3redit.anisurgex.screens.watch

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalFocusManager
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.r3ap3redit.anisurgex.theme.AppColors
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import com.r3ap3redit.anisurgex.ui.resolveProfileMediaUrl
import com.r3ap3redit.anisurgex.ui.StickerInline
import com.r3ap3redit.anisurgex.ui.StickerPickerDialog
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache
import com.r3ap3redit.anisurgex.data.services.toSticker
import com.r3ap3redit.anisurgex.data.models.Comment
import com.r3ap3redit.anisurgex.data.models.Sticker

// ── Colour palette — theme-driven (see theme/AppColors.kt) ───────────────────
private val BgBlack: Color get() = AppColors.background
private val BgDark: Color get() = AppColors.background
private val BgCard: Color get() = AppColors.surface
private val BgInput: Color get() = AppColors.surface
private val BorderSub: Color get() = AppColors.border
private val BorderLine: Color get() = AppColors.border
private val TextPrimary: Color get() = AppColors.text
private val TextSec: Color get() = AppColors.textMuted
private val TextMuted: Color get() = AppColors.textDim
private val AccentRed: Color get() = AppColors.accent
private val AccentBlue = Color(0xFF3B82F6)

// ── Internal mutable UI model ─────────────────────────────────────────────────

data class CommentUiModel(
    val data: Comment,
    val likes: Int = 0,
    val dislikes: Int = 0,
    val isLiked: Boolean = false,
    val isUnliked: Boolean = false,
    val showReplies: Boolean = false,
    val isReplying: Boolean = false,
    val replyText: String = "",
    val replyIsSpoiler: Boolean = false,
    val isSubmitting: Boolean = false,
    val isLoadingReplies: Boolean = false,
    val replies: List<CommentUiModel> = emptyList(),
    val hasMoreReplies: Boolean = false,
    val repliesPage: Int = 0,
    val showMoreDropdown: Boolean = false,
)

private fun Comment.toUi(): CommentUiModel = CommentUiModel(
    data = this,
    likes = this.likes,
    dislikes = this.dislikes,
    isLiked = this.isLiked,
    isUnliked = this.isDisliked,
    showReplies = this.showReplies,
    replies = this.replies.map { it.toUi() },
    hasMoreReplies = this.hasMoreReplies,
    repliesPage = this.repliesPage,
)

// ── CommentsSection ────────────────────────────────────────────────────────────

@Composable
fun CommentsSection(
    animeId: String,
    episodeNumber: Int,
    userId: String?,
    username: String?,
    userPfp: String?,
    userFrameUrl: String? = null,
    userOuterFrameUrl: String? = null,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val commentService = remember { AppComponent.commentService }
    val stickerService = remember { AppComponent.stickerService }
    val isAuthenticated = userId != null
    val focusManager = LocalFocusManager.current

    DisposableEffect(Unit) {
        onDispose {
            focusManager.safeClearFocus(force = true)
        }
    }

    var comments by remember { mutableStateOf<List<CommentUiModel>>(emptyList()) }
    var totalComments by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("newest") }

    var rootText by remember { mutableStateOf("") }
    var isPostingRoot by remember { mutableStateOf(false) }
    var rootIsSpoiler by remember { mutableStateOf(false) }
    var rootShowPreview by remember { mutableStateOf(false) }
    var rootFocused by remember { mutableStateOf(false) }
    var stickers by remember { mutableStateOf<List<Sticker>>(emptyList()) }
    var stickerCoins by remember { mutableIntStateOf(0) }
    var isPremiumForStickers by remember { mutableStateOf(false) }
    var isLoadingStickers by remember { mutableStateOf(false) }
    var stickerError by remember { mutableStateOf<String?>(null) }
    var purchasingStickerId by remember { mutableStateOf<String?>(null) }
    var rootStickerPickerOpen by remember { mutableStateOf(false) }
    var replyStickerTargetId by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    fun sortParam() = when (sortBy) {
        "oldest" -> "oldest"; "best" -> "best"; else -> "new"
    }

    fun prefetchCommentFrames(items: List<Comment>) {
        val entries = LinkedHashMap<String, Pair<String, String?>>()
        fun collect(list: List<Comment>) {
            for (c in list) {
                // URL only — never key by authorId (equip swaps must re-load new APNG).
                resolveProfileMediaUrl(c.authorFrameUrl)?.let { url ->
                    entries.getOrPut(url) { url to null }
                }
                resolveProfileMediaUrl(c.authorOuterUrl)?.let { url ->
                    entries.getOrPut(url) { url to null }
                }
                if (c.replies.isNotEmpty()) collect(c.replies)
            }
        }
        collect(items)
        if (entries.isEmpty()) return
        scope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                AnimatedFrameBytesCache.prefetchEntries(entries.values.toList(), concurrency = 3)
            }
        }
    }

    fun loadStickers(force: Boolean = false) {
        if (!force && (stickers.isNotEmpty() || isLoadingStickers)) return
        scope.launch {
            isLoadingStickers = true
            stickerError = null
            stickerService.fetchCatalog(catalogLimit = 100).fold(
                onSuccess = { res ->
                    stickers = res.catalog.map { it.toSticker() }
                    stickerCoins = res.coins
                    isPremiumForStickers = res.isPremium
                    isLoadingStickers = false
                },
                onFailure = { e ->
                    stickerError = e.message ?: "Failed to load stickers"
                    isLoadingStickers = false
                }
            )
        }
    }

    fun purchaseSticker(sticker: Sticker) {
        if (sticker.accessMode != "sell" || sticker.owned || purchasingStickerId != null) return
        scope.launch {
            purchasingStickerId = sticker.id
            stickerError = null
            stickerService.purchase(sticker.id).fold(
                onSuccess = { res ->
                    val purchased = res.item.toSticker()
                    stickerCoins = res.coins
                    stickers = stickers.map { if (it.id == purchased.id) purchased else it }
                    purchasingStickerId = null
                },
                onFailure = { e ->
                    stickerError = e.message ?: "Failed to buy sticker"
                    purchasingStickerId = null
                },
            )
        }
    }

    fun findComment(id: String, nodes: List<CommentUiModel> = comments): CommentUiModel? {
        for (node in nodes) {
            if (node.data.id == id) return node
            val nested = findComment(id, node.replies)
            if (nested != null) return nested
        }
        return null
    }

    fun loadComments(page: Int = 1) {
        scope.launch {
            isLoading = true
            val res = commentService.getComments(animeId, episodeNumber, page, sortParam())
            if (res != null) {
                val incoming = res.comments.map { it.toUi() }
                comments = if (page == 1) incoming else {
                    val ids = comments.map { it.data.id }.toSet()
                    comments + incoming.filter { it.data.id !in ids }
                }
                totalComments = res.total_comments
                currentPage = page
                hasMore = res.has_more
                prefetchCommentFrames(res.comments)
            }
            isLoading = false
        }
    }

    LaunchedEffect(animeId, episodeNumber, sortBy) { loadComments(1) }

    // ── Updater helpers ──────────────────────────────────────────────────────
    fun updateCommentInternal(
        nodes: List<CommentUiModel>,
        id: String,
        fn: (CommentUiModel) -> CommentUiModel
    ): List<CommentUiModel> {
        return nodes.map { c ->
            if (c.data.id == id) fn(c) else {
                val newReplies = updateCommentInternal(c.replies, id, fn)
                if (newReplies !== c.replies) c.copy(replies = newReplies) else c
            }
        }
    }

    fun updateComment(id: String, fn: (CommentUiModel) -> CommentUiModel) {
        comments = updateCommentInternal(comments, id, fn)
    }

    fun vote(model: CommentUiModel, type: String) {
        if (!isAuthenticated) return
        val updated = if (type == "like") {
            val was = model.isLiked
            model.copy(
                likes = if (was) model.likes - 1 else model.likes + 1,
                dislikes = if (!was && model.isUnliked) maxOf(0, model.dislikes - 1) else model.dislikes,
                isLiked = !was,
                isUnliked = if (!was) false else model.isUnliked
            )
        } else {
            val was = model.isUnliked
            model.copy(
                dislikes = if (was) maxOf(0, model.dislikes - 1) else model.dislikes + 1,
                likes = if (!was && model.isLiked) maxOf(0, model.likes - 1) else model.likes,
                isUnliked = !was,
                isLiked = if (!was) false else model.isLiked
            )
        }
        updateComment(model.data.id) { updated }
        scope.launch { commentService.toggleLike(model.data.id, type) }
    }

    fun postRoot(sticker: Sticker? = null) {
        println("[CommentsSection] postRoot called: isAuthenticated=$isAuthenticated, rootText.length=${rootText.length}")
        if (!isAuthenticated || (rootText.isBlank() && sticker == null)) return
        scope.launch {
            isPostingRoot = true
            val res = commentService.postComment(
                animeId,
                episodeNumber,
                rootText,
                spoiler = rootIsSpoiler,
                stickerId = sticker?.id,
            )
            println("[CommentsSection] postRoot response: $res")
            if (res?.success == true) {
                val id = res.data?.commentId ?: res.data?.id ?: com.r3ap3redit.anisurgex.utils.currentTimeMillis().toString()
                println("[CommentsSection] postRoot success! Assigning ID: $id")
                comments = listOf(
                    CommentUiModel(
                        data = Comment(
                            id = id, author = username, authorId = userId, authorPfp = userPfp,
                            authorFrameUrl = userFrameUrl, authorOuterUrl = userOuterFrameUrl,
                            content = rootText, sticker = sticker?.toMessage(),
                            isSpoiller = rootIsSpoiler, likes = 0, dislikes = 0
                        )
                    )
                ) + comments
                totalComments++
                rootText = ""; rootIsSpoiler = false; rootFocused = false
            } else {
                println("[CommentsSection] postRoot non-success: message=${res?.message}")
            }
            isPostingRoot = false
        }
    }

    fun loadReplies(model: CommentUiModel) {
        updateComment(model.data.id) { it.copy(isLoadingReplies = true) }
        scope.launch {
            val page = model.repliesPage + 1
            val res = commentService.getReplies(animeId, episodeNumber, model.data.id, page)
            if (res != null) {
                val existingIds = model.replies.map { it.data.id }.toSet()
                updateComment(model.data.id) { c ->
                    c.copy(
                        replies = c.replies + res.comments.map { it.toUi() }.filter { it.data.id !in existingIds },
                        repliesPage = page, hasMoreReplies = res.has_more,
                        showReplies = true, isLoadingReplies = false
                    )
                }
                prefetchCommentFrames(res.comments)
            } else {
                updateComment(model.data.id) { it.copy(isLoadingReplies = false) }
            }
        }
    }

    fun postReply(parent: CommentUiModel, sticker: Sticker? = null) {
        if (!isAuthenticated || (parent.replyText.isBlank() && sticker == null)) return
        updateComment(parent.data.id) { it.copy(isSubmitting = true) }
        scope.launch {
            val res = commentService.postComment(
                animeId,
                episodeNumber,
                parent.replyText,
                parent.data.id,
                spoiler = parent.replyIsSpoiler,
                stickerId = sticker?.id,
            )
            if (res?.success == true) {
                val id = res.data?.commentId ?: res.data?.id ?: com.r3ap3redit.anisurgex.utils.currentTimeMillis().toString()
                updateComment(parent.data.id) { c ->
                    c.copy(
                        replies = c.replies + CommentUiModel(
                            data = Comment(
                                id = id, author = username, authorId = userId, authorPfp = userPfp,
                                authorFrameUrl = userFrameUrl, authorOuterUrl = userOuterFrameUrl,
                                content = parent.replyText, sticker = sticker?.toMessage(),
                                isSpoiller = parent.replyIsSpoiler, likes = 0, dislikes = 0
                            )
                        ),
                        replyText = "",
                        replyIsSpoiler = false,
                        isReplying = false,
                        showReplies = true,
                        isSubmitting = false
                    )
                }
            } else {
                updateComment(parent.data.id) { it.copy(isSubmitting = false) }
            }
        }
    }

    fun deleteComment(id: String) {
        // Optimistically remove locally, then delete on the BFF (Anisurge-owned comments).
        fun filterRecursive(nodes: List<CommentUiModel>): List<CommentUiModel> {
            return nodes.filter { it.data.id != id }.map {
                val newReps = filterRecursive(it.replies)
                if (newReps !== it.replies) it.copy(replies = newReps) else it
            }
        }

        val oldSize = comments.size
        comments = filterRecursive(comments)
        if (comments.size < oldSize) totalComments = maxOf(0, totalComments - 1)
        scope.launch { commentService.deleteComment(id) }
    }

    if (rootStickerPickerOpen || replyStickerTargetId != null) {
        StickerPickerDialog(
            stickers = stickers,
            isLoading = isLoadingStickers,
            error = stickerError,
            coins = stickerCoins,
            isPremium = isPremiumForStickers,
            purchasingStickerId = purchasingStickerId,
            onRefresh = { loadStickers(force = true) },
            onDismiss = {
                rootStickerPickerOpen = false
                replyStickerTargetId = null
            },
            onPurchase = ::purchaseSticker,
            onSelect = { sticker ->
                val targetId = replyStickerTargetId
                rootStickerPickerOpen = false
                replyStickerTargetId = null
                if (targetId != null) {
                    findComment(targetId)?.let { postReply(it, sticker) }
                } else {
                    postRoot(sticker)
                }
            }
        )
    }

    // ── UI ───────────────────────────────────────────────────────────────────
    val sortOptions = listOf("best" to "Best", "newest" to "Newest", "oldest" to "Oldest")

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        // ── Header ───────────────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Comments",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.3).sp,
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AccentRed.copy(alpha = 0.14f))
                        .border(1.dp, AccentRed.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        "$totalComments",
                        color = AccentRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Segmented sort chips
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                sortOptions.forEach { (key, label) ->
                    val active = sortBy == key
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable(enabled = !isLoading || comments.isNotEmpty()) {
                                if (sortBy != key) sortBy = key
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            label,
                            color = if (active) TextPrimary else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }

            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // ── Comment list ─────────────────────────────────────────────────────
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                isLoading && comments.isEmpty() -> {
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = AccentRed,
                                    strokeWidth = 2.dp,
                                    trackColor = AccentRed.copy(alpha = 0.15f),
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(
                                    "Loading comments…",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }

                comments.isEmpty() -> {
                    item {
                        CommentsEmptyState(
                            signedIn = isAuthenticated,
                            onCta = { rootFocused = true },
                        )
                    }
                }

                else -> {
                    items(comments, key = { it.data.id }) { model ->
                        CommentItem(
                            model = model,
                            userId = userId,
                            userPfp = userPfp,
                            depth = 0,
                            onVote = { m, type -> vote(m, type) },
                            onReplyToggle = { replyId ->
                                updateComment(replyId) { c ->
                                    val isOpening = !c.isReplying
                                    if (!isOpening) {
                                        focusManager.safeClearFocus(force = true)
                                    }
                                    val targetAuthor = c.data.author
                                    c.copy(
                                        isReplying = isOpening,
                                        replyText = if (isOpening && c.data.id != model.data.id) {
                                            "@$targetAuthor "
                                        } else {
                                            ""
                                        },
                                        replyIsSpoiler = false,
                                    )
                                }
                            },
                            onReplyTextChange = { replyId, text ->
                                updateComment(replyId) { it.copy(replyText = text) }
                            },
                            onReplySpoilerChange = { replyId, isS ->
                                updateComment(replyId) { it.copy(replyIsSpoiler = isS) }
                            },
                            onSubmitReply = { replyModel -> postReply(replyModel) },
                            onReplyStickerClick = { replyModel ->
                                replyStickerTargetId = replyModel.data.id
                                loadStickers()
                            },
                            onToggleReplies = { m ->
                                if (!m.showReplies && m.replies.isEmpty() && m.data.reply_count > 0) {
                                    loadReplies(m)
                                } else {
                                    updateComment(m.data.id) { it.copy(showReplies = !it.showReplies) }
                                }
                            },
                            onLoadMoreReplies = { m -> loadReplies(m) },
                            onDelete = { id -> deleteComment(id) },
                            onDropdownToggle = { id ->
                                updateComment(id) { it.copy(showMoreDropdown = !it.showMoreDropdown) }
                            },
                        )
                    }

                    if (hasMore) {
                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .clickable(enabled = !isLoading) { loadComments(currentPage + 1) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLoading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            Modifier.size(14.dp),
                                            color = AccentRed,
                                            strokeWidth = 1.5.dp,
                                        )
                                        Text("Loading…", color = TextMuted, fontSize = 12.sp)
                                    }
                                } else {
                                    Text(
                                        "Load more comments",
                                        color = TextSec,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Sticky composer (bottom) ─────────────────────────────────────────
        CommentsComposerBar(
            userPfp = userPfp,
            userFrameUrl = userFrameUrl,
            userOuterFrameUrl = userOuterFrameUrl,
            text = rootText,
            onTextChange = { rootText = it },
            focused = rootFocused,
            onFocused = { rootFocused = true },
            isPosting = isPostingRoot,
            isSpoiler = rootIsSpoiler,
            onSpoilerToggle = { rootIsSpoiler = !rootIsSpoiler },
            showPreview = rootShowPreview,
            onPreviewToggle = { rootShowPreview = !rootShowPreview },
            isAuthenticated = isAuthenticated,
            onCancel = {
                rootFocused = false
                rootText = ""
                rootIsSpoiler = false
                rootShowPreview = false
                focusManager.safeClearFocus(force = true)
            },
            onSend = { postRoot() },
            onSticker = {
                rootStickerPickerOpen = true
                loadStickers()
            },
            onApplyMarkdown = { marker -> rootText = applyMarkdown(rootText, marker) },
        )
    }
}

@Composable
private fun CommentsEmptyState(
    signedIn: Boolean,
    onCta: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(AccentRed.copy(alpha = 0.10f))
                .border(1.dp, AccentRed.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = AccentRed.copy(alpha = 0.9f),
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            "No comments yet",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            if (signedIn) {
                "Start the conversation — spoilers welcome if you mark them."
            } else {
                "Sign in to leave a comment on this episode."
            },
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 18.sp,
        )
        if (signedIn) {
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AccentRed)
                    .clickable(onClick = onCta)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    "Write a comment",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CommentsComposerBar(
    userPfp: String?,
    userFrameUrl: String?,
    userOuterFrameUrl: String?,
    text: String,
    onTextChange: (String) -> Unit,
    focused: Boolean,
    onFocused: () -> Unit,
    isPosting: Boolean,
    isSpoiler: Boolean,
    onSpoilerToggle: () -> Unit,
    showPreview: Boolean,
    onPreviewToggle: () -> Unit,
    isAuthenticated: Boolean,
    onCancel: () -> Unit,
    onSend: () -> Unit,
    onSticker: () -> Unit,
    onApplyMarkdown: (String) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFieldFocused by interaction.collectIsFocusedAsState()
    LaunchedEffect(isFieldFocused) {
        if (isFieldFocused) onFocused()
    }
    val expanded = focused || text.isNotBlank() || isPosting

    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        AppColors.surface.copy(alpha = 0.92f),
                        AppColors.surface,
                    ),
                ),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.06f)),
        )
        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ProfileAvatar(
                url = userPfp,
                frameUrl = userFrameUrl,
                outerFrameUrl = userOuterFrameUrl,
                avatarSize = 34.dp,
                showBundledTestFrame = false,
                playVideo = false,
                animateFrames = false,
            )

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(
                            1.dp,
                            if (expanded) AccentRed.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        enabled = isAuthenticated,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        cursorBrush = SolidColor(AccentRed),
                        interactionSource = interaction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (expanded) 64.dp else 22.dp),
                        decorationBox = { inner ->
                            if (text.isEmpty()) {
                                Text(
                                    if (isAuthenticated) "Share your thoughts…" else "Sign in to comment",
                                    color = TextMuted,
                                    fontSize = 14.sp,
                                )
                            }
                            inner()
                        },
                    )
                }

                AnimatedVisibility(
                    visible = expanded && isAuthenticated,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showPreview && text.isNotBlank()) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.03f))
                                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                            ) {
                                CommentContent(content = text, isSpoiler = isSpoiler)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FormatIconButton(Icons.Default.FormatBold, false, Color.Transparent) {
                                    onApplyMarkdown("**")
                                }
                                FormatIconButton(Icons.Default.FormatItalic, false, Color.Transparent) {
                                    onApplyMarkdown("_")
                                }
                                FormatIconButton(Icons.Default.VisibilityOff, false, Color.Transparent) {
                                    onApplyMarkdown("||")
                                }
                                FormatIconButton(Icons.Default.EmojiEmotions, false, Color.Transparent, onClick = onSticker)
                                FormatIconButton(
                                    icon = if (isSpoiler) Icons.Default.Lock else Icons.Default.LockOpen,
                                    active = isSpoiler,
                                    activeColor = AccentRed,
                                    onClick = onSpoilerToggle,
                                )
                                FormatIconButton(
                                    icon = Icons.Default.Visibility,
                                    active = showPreview,
                                    activeColor = AccentBlue,
                                    onClick = onPreviewToggle,
                                )
                            }
                            Text(
                                "Cancel",
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clickable(onClick = onCancel)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            val canSend = text.isNotBlank() && !isPosting
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (canSend) AccentRed else AccentRed.copy(alpha = 0.35f))
                                    .clickable(enabled = canSend, onClick = onSend),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isPosting) {
                                    CircularProgressIndicator(
                                        Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 1.5.dp,
                                    )
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Comment Item (recursive) ──────────────────────────────────────────────────

@Composable
private fun ThreadConnectionLayout(
    isLast: Boolean,
    curveOffsetY: androidx.compose.ui.unit.Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(start = 24.dp, top = 8.dp, bottom = 8.dp),
    content: @Composable () -> Unit
) {
    Box(
        Modifier.drawBehind {
            val strokeWidth = 1.dp.toPx()
            val curveY = curveOffsetY.toPx()
            val r = 12.dp.toPx()
            val endY = if (isLast) curveY else size.height + 1f

            drawLine(
                color = BorderLine.copy(alpha = 0.8f),
                start = Offset(0f, 0f),
                end = Offset(0f, endY),
                strokeWidth = strokeWidth
            )

            val path = Path().apply {
                moveTo(0f, curveY - r)
                quadraticTo(0f, curveY, r, curveY)
                lineTo(24.dp.toPx(), curveY)
            }
            drawPath(path, color = BorderLine.copy(alpha = 0.8f), style = Stroke(strokeWidth))
        }
    ) {
        Box(Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
private fun CommentItem(
    model: CommentUiModel,
    userId: String?,
    userPfp: String?,
    depth: Int,
    onVote: (CommentUiModel, String) -> Unit,
    onReplyToggle: (String) -> Unit,
    onReplyTextChange: (String, String) -> Unit,
    onReplySpoilerChange: (String, Boolean) -> Unit,
    onSubmitReply: (CommentUiModel) -> Unit,
    onReplyStickerClick: (CommentUiModel) -> Unit,
    onToggleReplies: (CommentUiModel) -> Unit,
    onLoadMoreReplies: (CommentUiModel) -> Unit,
    onDelete: (String) -> Unit,
    onDropdownToggle: (String) -> Unit
) {
    val c = model.data
    val hasThread = model.isReplying || model.replies.isNotEmpty() || c.reply_count > 0
    val isOwnComment = userId != null && (c.authorId == userId)
    val avatarSize = if (depth == 0) 32.dp else 24.dp
    val threadOffset = avatarSize / 2

    val cardShape = RoundedCornerShape(if (depth == 0) 16.dp else 14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (depth == 0) {
                    Modifier
                        .clip(cardShape)
                        .background(
                            if (c.highlight) Color(0xFF2A2410) else Color.White.copy(alpha = 0.035f),
                        )
                        .border(
                            1.dp,
                            if (c.highlight) Color(0xFFFFD54F).copy(alpha = 0.28f)
                            else Color.White.copy(alpha = 0.06f),
                            cardShape,
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                } else {
                    Modifier
                        .padding(start = 8.dp)
                        .background(if (c.highlight) Color(0xFF1C1A00) else Color.Transparent)
                },
            ),
    ) {
        // ── Parent Comment Content ──
        Row(Modifier.fillMaxWidth().drawBehind {
            if (hasThread) {
                val strokeWidth = 1.dp.toPx()
                val lineX = (avatarSize / 2).toPx()
                val startY = avatarSize.toPx()
                drawLine(
                    color = BorderLine.copy(alpha = 0.55f),
                    start = Offset(lineX, startY),
                    end = Offset(lineX, size.height + 1f),
                    strokeWidth = strokeWidth
                )
            }
        }.padding(bottom = 4.dp)) {
            // Left column (Avatar + Thread line)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(avatarSize)) {
                ProfileAvatar(
                    url = c.authorPfp,
                    frameUrl = resolveProfileMediaUrl(c.authorFrameUrl),
                    outerFrameUrl = resolveProfileMediaUrl(c.authorOuterUrl),
                    // URL-keyed cache only — not authorId (equip swaps must not reuse old APNG).
                    frameCacheKey = null,
                    outerFrameCacheKey = null,
                    avatarSize = avatarSize,
                    modifier = Modifier.size(avatarSize),
                    showBundledTestFrame = false,
                    // Comment lists: poster only — N video players crash desktop mpv / kill scroll.
                    playVideo = false,
                )
            }

            Spacer(Modifier.width(10.dp))

            // Right column (Body)
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        c.author ?: "Anonymous",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (depth == 0) 13.sp else 12.sp,
                        modifier = Modifier.clickable { })

                    if (c.authorVerified) {
                        Icon(Icons.Filled.CheckCircle, null, tint = AccentBlue, modifier = Modifier.size(12.dp))
                    }
                    if (c.authorLabels.contains("admin")) {
                        Icon(AdminCrownIcon, "Admin", tint = Color(0xFFFFD700), modifier = Modifier.size(13.dp))
                    } else if (c.authorLabels.contains("mod")) {
                        Icon(ModShieldIcon, "Moderator", tint = Color(0xFF4CAF50), modifier = Modifier.size(13.dp))
                    }

                    if (c.created_at != null) Text(
                        formatRelTime(c.created_at),
                        color = TextMuted,
                        fontSize = if (depth == 0) 11.sp else 10.sp
                    )
                }

                Spacer(Modifier.height(6.dp))
                if (c.content.isNotBlank()) {
                    CommentContent(c.content, c.isSpoiller)
                }
                c.sticker?.let { sticker ->
                    Spacer(Modifier.height(4.dp))
                    StickerInline(sticker = sticker)
                }
                Spacer(Modifier.height(8.dp))

                Row(
                    Modifier.padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Like
                    val likeScale by animateFloatAsState(if (model.isLiked) 1.15f else 1f, label = "likeScale")
                    Row(
                        Modifier
                            .scale(likeScale)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (model.isLiked) AccentRed.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onVote(model, "like") }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ThumbUp,
                            null,
                            tint = if (model.isLiked) AccentRed else TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        if (model.likes > 0) Text(
                            model.likes.toString(),
                            color = if (model.isLiked) AccentRed else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Dislike
                    val dislikeScale by animateFloatAsState(if (model.isUnliked) 1.15f else 1f, label = "dislikeScale")
                    Row(
                        Modifier
                            .scale(dislikeScale)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (model.isUnliked) AccentBlue.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onVote(model, "dislike") }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ThumbDown,
                            null,
                            tint = if (model.isUnliked) AccentBlue else TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        if (model.dislikes > 0) Text(
                            model.dislikes.toString(),
                            color = if (model.isUnliked) AccentBlue else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onReplyToggle(model.data.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Reply, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                        Text("Reply", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.weight(1f))

                    Box {
                        Icon(
                            Icons.Default.MoreHoriz,
                            contentDescription = "More",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { onDropdownToggle(model.data.id) }
                                .padding(2.dp),
                        )
                        DropdownMenu(
                            expanded = model.showMoreDropdown,
                            onDismissRequest = { onDropdownToggle(model.data.id) },
                            modifier = Modifier.background(BgDark)
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        ) {
                            if (isOwnComment) {
                                DropdownMenuItem(text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            null,
                                            tint = AccentRed,
                                            modifier = Modifier.size(13.dp)
                                        ); Text(
                                        "Delete Comment",
                                        color = AccentRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    }
                                }, onClick = { onDropdownToggle(model.data.id); onDelete(model.data.id) })
                            } else {
                                DropdownMenuItem(text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Flag,
                                            null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(13.dp)
                                        ); Text(
                                        "Report",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    }
                                }, onClick = { onDropdownToggle(model.data.id) })
                            }
                        }
                    }
                }
            }
        }

        if (hasThread) {
            Column(
                Modifier.fillMaxWidth().padding(start = threadOffset).animateContentSize(animationSpec = tween(300))
            ) {

                val hasViewRepliesBtn = c.reply_count > 0 && !model.showReplies
                val hasExpandedReplies = model.showReplies && model.replies.isNotEmpty()

                // 1. Reply Editor
                AnimatedVisibility(
                    visible = model.isReplying,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(tween(300))
                ) {
                    val isLastForEditor = !hasViewRepliesBtn && !hasExpandedReplies
                    ThreadConnectionLayout(isLast = isLastForEditor) {
                        ReplyEditor(
                            userPfp = userPfp,
                            text = model.replyText,
                            isSubmitting = model.isSubmitting,
                            isSpoiler = model.replyIsSpoiler,
                            onTextChange = { onReplyTextChange(model.data.id, it) },
                            onSpoilerChange = { onReplySpoilerChange(model.data.id, it) },
                            onSubmit = { onSubmitReply(model) },
                            onSticker = { onReplyStickerClick(model) },
                            onCancel = { onReplyToggle(model.data.id) }
                        )
                    }
                }

                // 2. Collapsed "View Replies" Block
                AnimatedVisibility(
                    visible = hasViewRepliesBtn,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(tween(300))
                ) {
                    ThreadConnectionLayout(
                        isLast = true,
                        curveOffsetY = 14.dp,
                        contentPadding = PaddingValues(start = 24.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            Modifier.height(20.dp).clickable { onToggleReplies(model) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.width(10.dp).height(1.dp).background(TextMuted.copy(alpha = 0.6f)))
                            if (model.isLoadingReplies) CircularProgressIndicator(
                                Modifier.size(10.dp),
                                color = Color.White,
                                strokeWidth = 1.5.dp
                            )
                            else Icon(
                                Icons.Default.KeyboardArrowDown,
                                null,
                                tint = TextSec,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "View ${if (c.reply_count == 1) "1 reply" else "${c.reply_count} replies"}",
                                color = TextSec,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 3. Expanded Replies Block
                AnimatedVisibility(
                    visible = hasExpandedReplies,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(tween(300))
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        model.replies.forEach { reply ->
                            ThreadConnectionLayout(isLast = false) {
                                CommentItem(
                                    model = reply,
                                    userId = userId,
                                    userPfp = userPfp,
                                    depth = depth + 1,
                                    onVote = onVote,
                                    onReplyToggle = onReplyToggle,
                                    onReplyTextChange = onReplyTextChange,
                                    onReplySpoilerChange = onReplySpoilerChange,
                                    onSubmitReply = onSubmitReply,
                                    onReplyStickerClick = onReplyStickerClick,
                                    onToggleReplies = onToggleReplies,
                                    onLoadMoreReplies = onLoadMoreReplies,
                                    onDelete = onDelete,
                                    onDropdownToggle = onDropdownToggle
                                )
                            }
                        }

                        // Hide replies / Load more area
                        // Hide replies / Load more area
                        if (c.reply_count > 0) {
                            ThreadConnectionLayout(
                                isLast = true,
                                curveOffsetY = 14.dp,
                                contentPadding = PaddingValues(start = 24.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(10.dp).height(1.dp).background(TextMuted.copy(alpha = 0.6f)))
                                    Spacer(Modifier.width(6.dp))

                                    if (model.hasMoreReplies) {
                                        Row(
                                            Modifier.clickable { onLoadMoreReplies(model) },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (model.isLoadingReplies) CircularProgressIndicator(
                                                Modifier.size(10.dp),
                                                color = Color.White,
                                                strokeWidth = 1.5.dp
                                            )
                                            else Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                null,
                                                tint = TextSec,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                "Show more replies",
                                                color = TextSec,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    } else {
                                        Row(
                                            Modifier.clickable { onToggleReplies(model) },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowUp,
                                                null,
                                                tint = TextSec,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                "Hide replies",
                                                color = TextSec,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Comment Content — spoiler blur ────────────────────────────────────────────

@Composable
private fun CommentContent(content: String, isSpoiler: Boolean) {
    var revealed by remember { mutableStateOf(false) }
    val text = content.replace("\\n", "\n")

    if (isSpoiler && !revealed) {
        Box(
            Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(BgCard)
                .clickable { revealed = true }
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(text, color = Color.Transparent, fontSize = 13.sp, lineHeight = 18.sp)
            Text("Spoiler — tap to reveal", color = TextMuted, fontSize = 12.sp)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val imageRegex = """!\[.*?\]\((.*?)\)""".toRegex()
            val parts = mutableListOf<@Composable () -> Unit>()
            var lastIndex = 0

            for (match in imageRegex.findAll(text)) {
                val textPart = text.substring(lastIndex, match.range.start).trim()
                if (textPart.isNotEmpty()) {
                    parts.add { StyledCommentText(textPart) }
                }
                val url = match.groupValues[1]
                parts.add {
                    AsyncImage(
                        model = url,
                        contentDescription = "User image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BorderSub.copy(alpha = 0.1f))
                    )
                }
                lastIndex = match.range.endInclusive + 1
            }
            val remaining = text.substring(lastIndex).trim()
            if (remaining.isNotEmpty()) {
                parts.add { StyledCommentText(remaining) }
            }

            for (part in parts) {
                part()
            }
        }
    }
}

@Composable
private fun StyledCommentText(text: String) {
    var inlineSpoilersRevealed by remember { mutableStateOf(false) }
    val annotatedTokenRegex = """(\*\*[^*]+\*\*|__[^_]+__|\|\|[^|]+\|\||_[^_]+_)""".toRegex()

    val annotatedString = buildAnnotatedString {
        var lastIndex = 0
        for (match in annotatedTokenRegex.findAll(text)) {
            append(text.substring(lastIndex, match.range.start))
            val token = match.value
            when {
                token.startsWith("**") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(token.drop(2).dropLast(2))
                    }
                }

                token.startsWith("__") -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(token.drop(2).dropLast(2))
                    }
                }

                token.startsWith("_") -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(token.drop(1).dropLast(1))
                    }
                }

                token.startsWith("||") -> {
                    val content = token.drop(2).dropLast(2)
                    withStyle(
                        SpanStyle(
                            background = BgCard,
                            // If revealed, show text color, otherwise blend with background
                            color = if (inlineSpoilersRevealed) TextPrimary else Color.Transparent
                        )
                    ) {
                        append(content)
                    }
                }

                else -> append(token)
            }
            lastIndex = match.range.endInclusive + 1
        }
        append(text.substring(lastIndex))
    }

    Text(
        text = annotatedString,
        color = TextPrimary.copy(alpha = 0.9f),
        fontSize = 13.sp,
        lineHeight = 19.sp,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            inlineSpoilersRevealed = !inlineSpoilersRevealed
        }
    )
}

// ── Reply Editor ──────────────────────────────────────────────────────────────

@Composable
private fun ReplyEditor(
    userPfp: String?,
    text: String,
    isSubmitting: Boolean,
    isSpoiler: Boolean,
    onTextChange: (String) -> Unit,
    onSpoilerChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onSticker: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        ProfileAvatar(
            url = userPfp,
            modifier = Modifier.size(24.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var showPreview by remember { mutableStateOf(false) }

            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, BorderSub.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .background(BgInput.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(AccentRed),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 70.dp),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text("Write your reply...", color = TextMuted, fontSize = 13.sp)
                        inner()
                    }
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormatIconButton(Icons.Default.FormatBold, false, Color.Transparent) {
                        onTextChange(applyMarkdown(text, "**"))
                    }
                    FormatIconButton(Icons.Default.FormatItalic, false, Color.Transparent) {
                        onTextChange(applyMarkdown(text, "_"))
                    }
                    FormatIconButton(Icons.Default.VisibilityOff, false, Color.Transparent) {
                        onTextChange(applyMarkdown(text, "||"))
                    }
                    FormatIconButton(Icons.Default.EmojiEmotions, false, Color.Transparent) {
                        onSticker()
                    }
                    FormatIconButton(
                        icon = if (isSpoiler) Icons.Default.Lock else Icons.Default.LockOpen,
                        active = isSpoiler, activeColor = AccentRed
                    ) { onSpoilerChange(!isSpoiler) }
                    FormatIconButton(
                        icon = Icons.Default.Visibility,
                        active = showPreview, activeColor = AccentBlue
                    ) { showPreview = !showPreview }
                }

                Spacer(Modifier.width(8.dp))
                Text(
                    "Cancel",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.clickable { onCancel() }.padding(horizontal = 6.dp, vertical = 4.dp)
                )
                Box(
                    Modifier.clip(RoundedCornerShape(6.dp))
                        .background(if (text.isBlank() || isSubmitting) AccentRed.copy(alpha = 0.4f) else AccentRed)
                        .clickable(enabled = text.isNotBlank() && !isSubmitting) { onSubmit() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(Modifier.size(13.dp), color = Color.White, strokeWidth = 1.5.dp)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Reply",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            if (showPreview && text.isNotBlank()) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .border(1.dp, BorderSub.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .background(BgInput.copy(alpha = 0.3f))
                        .padding(12.dp)
                ) {
                    CommentContent(content = text, isSpoiler = false)
                }
            }
        }
    }
}

// ── Format toolbar buttons ────────────────────────────────────────────────────

@Composable
private fun FormatButton(label: String, italic: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, color = TextMuted, fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal
        )
    }
}

@Composable
private fun FormatIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor.copy(alpha = 0.1f) else Color.Transparent)
            .clickable { onClick() }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) activeColor else TextMuted, modifier = Modifier.size(13.dp))
    }
}


// ── Markdown apply helper ─────────────────────────────────────────────────────

/** Wraps the current text with the given marker (appended at end since we don't have cursor pos). */
private fun applyMarkdown(text: String, marker: String): String {
    // If text is empty just insert the markers so user types between them
    if (text.isEmpty()) return "$marker$marker"
    // Otherwise append markers around the whole text or at end
    return "$text$marker$marker"
}

// ── Relative timestamp ────────────────────────────────────────────────────────

fun formatRelTime(isoDate: String): String = try {
    val clean = isoDate.substringBefore(".").replace("Z", "")
    val parts = clean.split("T")
    val dateParts = parts[0].split("-").map { it.toInt() }
    val timeParts = parts.getOrNull(1)?.split(":")?.map { it.toInt() } ?: listOf(0, 0, 0)
    val year = dateParts[0];
    val month = dateParts[1];
    val day = dateParts[2]
    val hour = timeParts.getOrElse(0) { 0 }
    val minute = timeParts.getOrElse(1) { 0 }
    val second = timeParts.getOrElse(2) { 0 }
    // Approximate epoch seconds (good enough for relative time)
    val daysSinceEpoch = (year - 1970) * 365 + (month - 1) * 30 + (day - 1)
    val epochSec = daysSinceEpoch * 86400L + hour * 3600L + minute * 60L + second
    val nowSec = kotlinx.datetime.Clock.System.now().epochSeconds
    val s = (nowSec - epochSec).coerceAtLeast(0)
    when {
        s < 60 -> "${s}s ago"
        s < 3600 -> "${s / 60}m ago"
        s < 86400 -> "${s / 3600}h ago"
        s < 2592000 -> "${s / 86400}d ago"
        else -> "${s / 2592000}mo ago"
    }
} catch (e: Exception) {
    ""
}

// ── Custom SVG Badges ────────────────────────────────────────────────────────

val AdminCrownIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = "AdminCrown",
        defaultWidth = 20.dp,
        defaultHeight = 20.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.addPathNodes("M 200 800.0v-80h560v80H 200Zm0-140-51-321q-2 0-4.5.5t-4.5.5q-25 0-42.5-17.5T 80 280.0q0-25 17.5-42.5T 140 220.0q25 0 42.5 17.5T 200 280.0q0 7-1.5 13t-3.5 11l125 56 125-171q-11-8-18-21t-7-28q0-25 17.5-42.5T 480 80.0q25 0 42.5 17.5T 540 140.0q0 15-7 28t-18 21l125 171 125-56q-2-5-3.5-11t-1.5-13q0-25 17.5 42.5T 820 220.0q25 0 42.5 17.5T 880 280.0q0 25-17.5 42.5T 820 340.0q-2 0-4.5-.5t-4.5-.5l-51 321H 200Zm68-80h424l26-167-105 46-133-183-133 183-105-46 26 167Zm212 0Z"),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.White)
        )
    }.build()

val ModShieldIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = "ModShield",
        defaultWidth = 20.dp,
        defaultHeight = 20.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.addPathNodes("M 480 880.0q-139-35-229.5-159.5T 160 444.0v-244l320-120 320 120v244q0 152-90.5 276.5T 480 880.0Zm0-84q104-33 172-132t68-220v-189l-240-90-240 90v189q0 121 68 220t172 132Zm0-212q-57 0-97.5-40.5T 342 446.0q0-57 40.5-97.5T 480 308.0q57 0 97.5 40.5T 618 446.0q0 57-40.5 97.5T 480 584.0Z"),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.White)
        )
    }.build()
