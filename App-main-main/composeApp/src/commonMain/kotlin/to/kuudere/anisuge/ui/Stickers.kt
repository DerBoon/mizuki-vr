package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.models.StickerMessage
import com.r3ap3redit.anisurgex.theme.AppColors

private enum class StickerPickerFilter(val label: String) {
    FREE("Free"),
    PAID("Paid"),
    PRO("Pro"),
}

private fun Sticker.matchesPickerFilter(filter: StickerPickerFilter): Boolean = when (filter) {
    StickerPickerFilter.FREE -> accessMode.equals("free", ignoreCase = true)
    StickerPickerFilter.PAID -> accessMode.equals("sell", ignoreCase = true)
    StickerPickerFilter.PRO -> accessMode.equals("pro", ignoreCase = true)
}

private val PickerSheet = Color(0xF014141A)
private val PickerElevated = Color(0xFF1E1E26)
private val PickerBorder = Color.White.copy(alpha = 0.1f)
private val BerryGold = Color(0xFFFFD54F)

@Composable
fun StickerMedia(
    sticker: StickerMessage,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    playAnimation: Boolean = true,
) {
    val assetUrl = resolveProfileMediaUrl(sticker.assetUrl)
    val previewUrl = resolveProfileMediaUrl(sticker.thumbnailUrl) ?: assetUrl
    val resolved = if (sticker.mediaType == "webm" && playAnimation) assetUrl else previewUrl

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            resolved.isNullOrBlank() -> {
                Text(
                    sticker.name.ifBlank { "Sticker" },
                    color = AppColors.textMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(8.dp),
                )
            }
            sticker.mediaType == "webm" && playAnimation -> {
                ProfileVideoAvatar(
                    url = resolved,
                    modifier = Modifier.matchParentSize(),
                    contentDescription = sticker.name,
                )
            }
            else -> {
                AsyncImage(
                    model = resolved,
                    contentDescription = sticker.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.matchParentSize().padding(6.dp),
                )
            }
        }
    }
}

@Composable
fun StickerInline(
    sticker: StickerMessage,
    modifier: Modifier = Modifier,
    playAnimation: Boolean = true,
) {
    StickerMedia(
        sticker = sticker,
        modifier = modifier.widthIn(max = 180.dp),
        size = 150.dp,
        playAnimation = playAnimation,
    )
}

@Composable
fun StickerPickerDialog(
    stickers: List<Sticker>,
    isLoading: Boolean,
    error: String?,
    coins: Int = 0,
    isPremium: Boolean = false,
    purchasingStickerId: String? = null,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    onPurchase: (Sticker) -> Unit = {},
    onSelect: (Sticker) -> Unit,
) {
    var filter by remember { mutableStateOf(StickerPickerFilter.FREE) }
    val filteredStickers = remember(stickers, filter) {
        stickers.filter { it.matchesPickerFilter(filter) }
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
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A1A22), Color(0xFF121218)),
                        ),
                    )
                    .border(0.5.dp, PickerBorder, RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(18.dp)
                    .height(460.dp),
            ) {
                // Header
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Stickers",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = AppColors.accent,
                            )
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(6.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                StickerPickerFilterRow(
                    selected = filter,
                    onSelect = { filter = it },
                )

                Spacer(Modifier.height(12.dp))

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
                                    color = Color.White.copy(alpha = 0.45f),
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
                                    color = Color.White.copy(alpha = 0.45f),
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

                Spacer(Modifier.height(12.dp))

                // Footer balance
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(0.5.dp, BerryGold.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Balance",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                    )
                    Text(
                        "฿ $coins",
                        color = BerryGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StickerPickerTile(
    sticker: Sticker,
    isPremium: Boolean,
    coins: Int,
    isPurchasing: Boolean,
    purchaseBusy: Boolean,
    onSelect: (Sticker) -> Unit,
    onPurchase: (Sticker) -> Unit,
) {
    val canUse = sticker.canUseSticker(isPremium)
    val canBuy = sticker.accessMode.equals("sell", ignoreCase = true) && !sticker.owned
    val lockLabel = when {
        canUse -> null
        sticker.accessMode.equals("pro", ignoreCase = true) -> "PRO"
        canBuy -> "฿${sticker.priceCoins}"
        else -> "LOCKED"
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PickerElevated)
            .border(0.5.dp, PickerBorder, RoundedCornerShape(16.dp))
            .then(
                if (canUse) Modifier.clickable { onSelect(sticker) }
                else Modifier,
            )
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            StickerMedia(sticker.toMessage(), size = 72.dp)
            lockLabel?.let {
                Text(
                    it,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .background(
                            if (it == "PRO") Color(0xFFFFB300).copy(alpha = 0.85f)
                            else Color.Black.copy(alpha = 0.72f),
                        )
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    maxLines = 1,
                )
            }
        }
        Text(
            sticker.name,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        if (canBuy) {
            Button(
                onClick = { onPurchase(sticker) },
                enabled = !purchaseBusy && coins >= sticker.priceCoins,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                    disabledContentColor = Color.White.copy(alpha = 0.35f),
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            ) {
                Text(
                    when {
                        isPurchasing -> "…"
                        coins < sticker.priceCoins -> "Need ฿"
                        else -> "Buy"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StickerPickerFilterRow(
    selected: StickerPickerFilter,
    onSelect: (StickerPickerFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, PickerBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
    ) {
        StickerPickerFilter.entries.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(9.dp))
                    .then(
                        if (isSelected) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(
                                        AppColors.accent.copy(alpha = 0.95f),
                                        AppColors.accent.copy(alpha = 0.75f),
                                    ),
                                ),
                                RoundedCornerShape(9.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    color = if (isSelected) AppColors.onAccent else Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

fun Sticker.canUseSticker(isPremium: Boolean): Boolean = when (accessMode) {
    "free" -> true
    "pro" -> isPremium
    "sell" -> owned
    else -> owned
}
