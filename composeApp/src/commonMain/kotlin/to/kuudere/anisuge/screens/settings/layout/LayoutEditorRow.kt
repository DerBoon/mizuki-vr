package com.r3ap3redit.anisurgex.screens.settings.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.border
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.models.LayoutRow
import com.r3ap3redit.anisurgex.data.models.RowId
import com.r3ap3redit.anisurgex.i18n.AppStrings
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.screens.settings.SkeuoSwitch

@Composable
fun LayoutEditorRow(
    row: LayoutRow,
    index: Int,
    total: Int,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val title = strings.layoutRowTitle(row.id)
    val visibility = if (row.visible) strings.visibleLabel else strings.hiddenLabel
    var dragY by remember { mutableStateOf(0f) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.surfaceVariant,
                        AppColors.surfaceVariant,
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.03f),
                    ),
                ),
                RoundedCornerShape(14.dp),
            )
            .semantics {
                stateDescription = "$title, ${index + 1} of $total, ${if (row.visible) strings.shownLabel else strings.hiddenLabel}"
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Rounded.DragIndicator,
            contentDescription = null,
            tint = AppColors.textMuted,
            modifier = Modifier
                .size(20.dp)
                .pointerInput(row.id, index) {
                    detectDragGestures(
                        onDrag = { _, amount -> dragY += amount.y },
                        onDragEnd = {
                            onDragEnd(dragY)
                            dragY = 0f
                        },
                        onDragCancel = { dragY = 0f },
                    )
                },
        )
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = AppColors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(visibility, color = AppColors.textMuted, fontSize = 12.sp)
        }
        SkeuoSwitch(
            checked = row.visible,
            onCheckedChange = onToggle,
            activeColor = AppColors.accent,
        )
        IconButton(
            onClick = onMoveUp,
            enabled = index > 0,
            modifier = Modifier
                .size(32.dp)
                .semantics { if (index == 0) disabled() },
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = strings.moveUp, tint = AppColors.text, modifier = Modifier.size(18.dp))
        }
        IconButton(
            onClick = onMoveDown,
            enabled = index < total - 1,
            modifier = Modifier
                .size(32.dp)
                .semantics { if (index == total - 1) disabled() },
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = strings.moveDown, tint = AppColors.text, modifier = Modifier.size(18.dp))
        }
    }
}

fun AppStrings.layoutRowTitle(id: RowId): String = when (id) {
    RowId.CONTINUE_WATCHING -> continueWatchingTitle
    RowId.LATEST_EPISODES -> latestEpisodesTitle
    RowId.TRENDING_WEEK -> trendingWeekTitle
    RowId.NEW_SEASONS -> newSeasonsTitle
    RowId.NEW_ON_APP -> newOnAppTitle
    RowId.RECOMMENDED -> recommendedTitle
    RowId.UPCOMING -> upcomingTitle
    RowId.HIDDEN_GEMS -> hiddenGemsTitle
} ?: id.storageId
