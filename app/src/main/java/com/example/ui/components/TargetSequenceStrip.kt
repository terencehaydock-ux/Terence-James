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
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.PewterDim
import com.example.ui.theme.PewterMuted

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
    modifier: Modifier = Modifier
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isActive -> BrassGoldDim.copy(alpha = 0.92f)
            isCompleted -> EmeraldHitDeep.copy(alpha = 0.72f)
            else -> OcheElevated.copy(alpha = 0.78f)
        },
        animationSpec = tween(220),
        label = "seq_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> BrassGoldBright
            isCompleted -> EmeraldHit.copy(alpha = 0.85f)
            else -> OcheBorder.copy(alpha = 0.8f)
        },
        animationSpec = tween(220),
        label = "seq_chip_border"
    )

    Surface(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("sequence_chip_$stageNumber"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isActive) 1.75.dp else 1.1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Larger Stage Index Badge or Completed Check
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isActive -> BrassGoldBright
                            isCompleted -> EmeraldHit
                            else -> OcheObsidian.copy(alpha = 0.7f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = OcheObsidian,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Text(
                        text = "$stageNumber",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) OcheObsidian else PewterMuted
                    )
                }
            }

            // Target Sequence Text: e.g. D11 • BULL • D6 (active) or D14•◎•D10 (compact)
            Text(
                text = if (isActive) {
                    stage.shortSummary(targetRing)
                } else {
                    "${stage.firstTargetLabel(targetRing)}•◎•${stage.secondTargetLabel(targetRing)}"
                },
                style = if (isActive) {
                    MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp)
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = when {
                    isActive -> ChalkIvory
                    isCompleted -> EmeraldHit
                    else -> PewterMuted
                }
            )

            // Live 3-target progress pips on the active crossline, or darts taken on completed lines
            if (isActive) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TargetPipDot(hit = TargetSlot.FIRST_RING in clearedSlots)
                    TargetPipDot(hit = TargetSlot.BULL in clearedSlots, isBull = true)
                    TargetPipDot(hit = TargetSlot.SECOND_RING in clearedSlots)
                }
            } else if (isCompleted && dartsTaken != null) {
                Text(
                    text = "${dartsTaken}d",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldHit.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
private fun TargetPipDot(
    hit: Boolean,
    isBull: Boolean = false
) {
    val dotSize = if (isBull) 11.dp else 9.dp
    Box(
        modifier = Modifier
            .size(dotSize)
            .clip(CircleShape)
            .background(
                when {
                    hit -> EmeraldHit
                    isBull -> BrassGoldBright
                    else -> PewterDim.copy(alpha = 0.85f)
                }
            )
            .border(
                width = 1.dp,
                color = if (hit) ChalkIvory.copy(alpha = 0.7f) else OcheObsidian.copy(alpha = 0.6f),
                shape = CircleShape
            )
    )
}
