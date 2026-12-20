package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CompletedStageRecord
import com.example.game.CrosslineStage
import com.example.game.TargetRing
import com.example.game.TargetSlot
import com.example.ui.theme.AppPalette

/**
 * Prominent horizontal target sequence strip displayed in the top scoreboard area.
 * Shows all 10 opposite-double (or opposite-treble) + bullseye crosslines in rotation order,
 * auto-centering on the active stage with 3 large status pips (First Ring • Bull • Second Ring).
 */
@Composable
fun TargetSequenceStrip(
    stages: List<CrosslineStage>,
    currentStageIndex: Int,
    clearedSlotsOnCurrentStage: Set<TargetSlot>,
    completedStages: List<CompletedStageRecord>,
    targetRing: TargetRing,
    isGameComplete: Boolean,
    onStageStripClick: () -> Unit,
    modifier: Modifier = Modifier,
    palette: AppPalette = AppPalette.CLASSIC_BRASS,
    compact: Boolean = false
) {
    val listState = rememberLazyListState()

    LaunchedEffect(currentStageIndex, isGameComplete) {
        val targetIndex = if (isGameComplete) {
            (stages.lastIndex).coerceAtLeast(0)
        } else {
            (currentStageIndex - 1).coerceAtLeast(0)
        }
        listState.animateScrollToItem(index = targetIndex)
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .testTag("target_sequence_strip"),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        itemsIndexed(
            items = stages,
            key = { _, stage -> stage.index }
        ) { index, stage ->
            val completedRecord = completedStages.getOrNull(index)
            val isCompleted = completedRecord != null
            val isActive = !isGameComplete && index == currentStageIndex

            TargetSequenceChip(
                stageNumber = index + 1,
                stage = stage,
                targetRing = targetRing,
                isActive = isActive,
                isCompleted = isCompleted,
                dartsTaken = completedRecord?.dartsTaken,
                clearedSlots = if (isActive) clearedSlotsOnCurrentStage else emptySet(),
                palette = palette,
                compact = compact,
                onClick = onStageStripClick
            )
        }
    }
}

@Composable
private fun TargetSequenceChip(
    stageNumber: Int,
    stage: CrosslineStage,
    targetRing: TargetRing,
    isActive: Boolean,
    isCompleted: Boolean,
    dartsTaken: Int?,
    clearedSlots: Set<TargetSlot>,
    palette: AppPalette,
    compact: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isActive -> palette.primaryDim.copy(alpha = 0.92f)
            isCompleted -> palette.hitDeep.copy(alpha = 0.72f)
            else -> palette.surfaceElevated.copy(alpha = 0.78f)
        },
        animationSpec = tween(220),
        label = "seq_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> palette.primaryBright
            isCompleted -> palette.hitColor.copy(alpha = 0.85f)
            else -> palette.border.copy(alpha = 0.8f)
        },
        animationSpec = tween(220),
        label = "seq_chip_border"
    )

    Surface(
        modifier = Modifier
            .heightIn(min = if (compact) 30.dp else 42.dp)
            .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp))
            .clickable(onClick = onClick)
            .testTag("sequence_chip_$stageNumber"),
        shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            containerColor,
                            palette.bgBottom.copy(alpha = if (isActive) 0.84f else 0.90f)
                        )
                    )
                )
                .padding(
                    horizontal = if (compact) 8.dp else 12.dp,
                    vertical = if (compact) 4.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
        ) {
            // Stage Index Badge or Completed Check
            Box(
                modifier = Modifier
                    .size(if (compact) 18.dp else 24.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isActive -> palette.primaryBright
                            isCompleted -> palette.hitColor
                            else -> palette.bgBottom.copy(alpha = 0.75f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.bgBottom,
                        modifier = Modifier.size(if (compact) 12.dp else 15.dp)
                    )
                } else {
                    Text(
                        text = "$stageNumber",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 10.sp else 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) palette.bgBottom else palette.textMuted
                    )
                }
            }

            // Target Sequence Text
            Text(
                text = if (isActive && !compact) {
                    stage.shortSummary(targetRing)
                } else {
                    "${stage.firstTargetLabel(targetRing)}•◎•${stage.secondTargetLabel(targetRing)}"
                },
                style = if (isActive) {
                    MaterialTheme.typography.titleSmall.copy(fontSize = if (compact) 12.sp else 15.sp)
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontSize = if (compact) 11.sp else 13.sp)
                },
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = when {
                    isActive -> palette.textPrimary
                    isCompleted -> palette.hitColor
                    else -> palette.textMuted
                },
                maxLines = 1
            )

            // Live 3-target progress pips on the active crossline, or darts taken on completed lines
            if (isActive) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TargetPipDot(hit = TargetSlot.FIRST_RING in clearedSlots, palette = palette, compact = compact)
                    TargetPipDot(hit = TargetSlot.BULL in clearedSlots, palette = palette, isBull = true, compact = compact)
                    TargetPipDot(hit = TargetSlot.SECOND_RING in clearedSlots, palette = palette, compact = compact)
                }
            } else if (isCompleted && dartsTaken != null) {
                Text(
                    text = "${dartsTaken}d",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.5.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = palette.hitColor.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
private fun TargetPipDot(
    hit: Boolean,
    palette: AppPalette,
    isBull: Boolean = false,
    compact: Boolean = false
) {
    val dotSize = when {
        compact && isBull -> 8.dp
        compact -> 7.dp
        isBull -> 11.dp
        else -> 9.dp
    }
    Box(
        modifier = Modifier
            .size(dotSize)
            .clip(CircleShape)
            .background(
                when {
                    hit -> palette.hitColor
                    isBull -> palette.primaryBright
                    else -> palette.textMuted.copy(alpha = 0.55f)
                }
            )
            .border(
                width = 1.dp,
                color = if (hit) palette.textPrimary.copy(alpha = 0.75f) else palette.bgBottom.copy(alpha = 0.65f),
                shape = CircleShape
            )
    )
}
