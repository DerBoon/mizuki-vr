package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.models.BffShopItem
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar

@Composable
fun ProfileFramePickerSection(
    user: UserProfile,
    ownedFrames: List<BffShopItem>,
    selectedItemId: String?,
    isSaving: Boolean,
    isLoadingOwned: Boolean = false,
    /** When false, only the chip row (parent SettingCard supplies title/chrome). */
    showChrome: Boolean = true,
    onSelectFrame: (BffShopItem?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (showChrome) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.surface)
                        .border(0.5.dp, AppColors.border, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                } else {
                    Modifier
                },
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showChrome) {
            Text(
                "Animated frames",
                color = AppColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
            Text(
                "Tap a frame to equip — saves instantly for profile and chat.",
                color = AppColors.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }

        if (isLoadingOwned && ownedFrames.isEmpty()) {
            CircularProgressIndicator(
                color = AppColors.accent,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.CenterHorizontally),
                strokeWidth = 2.dp,
            )
            return@Column
        }

        if (ownedFrames.isEmpty()) {
            Text(
                "No frames yet — buy some in the Store.",
                color = AppColors.textMuted,
                fontSize = 12.sp,
            )
            return@Column
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            item(key = "none") {
                FramePickChip(
                    label = "None",
                    selected = selectedItemId == null && user.equippedFrameUrl.isNullOrBlank(),
                    isSaving = isSaving,
                    onClick = { onSelectFrame(null) },
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AppColors.surfaceVariant),
                    )
                }
            }
            items(ownedFrames, key = { it.id }) { item ->
                val selected = selectedItemId == item.id ||
                    user.equippedFrameItemId == item.id
                FramePickChip(
                    label = item.name,
                    selected = selected,
                    isSaving = isSaving,
                    onClick = { onSelectFrame(item) },
                ) {
                    ProfileAvatar(
                        url = user.effectiveAvatar,
                        avatarSize = 40.dp,
                        frameUrl = item.assetUrl,
                        frameCacheKey = item.id,
                        showBundledTestFrame = false,
                        playVideo = false,
                    )
                }
            }
        }

        if (isSaving) {
            CircularProgressIndicator(
                color = AppColors.accent,
                modifier = Modifier.size(20.dp).align(Alignment.CenterHorizontally),
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun FramePickChip(
    label: String,
    selected: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 2.dp else 0.5.dp,
                color = if (selected) AppColors.accent else AppColors.border,
                shape = RoundedCornerShape(12.dp),
            )
            .background(AppColors.surfaceVariant.copy(alpha = if (AppColors.isDark) 0.55f else 0.4f))
            .clickable(enabled = !isSaving, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        preview()
        Text(
            label,
            color = if (selected) AppColors.text else AppColors.textMuted,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
