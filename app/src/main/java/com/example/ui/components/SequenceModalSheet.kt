package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CrosslineStage
import com.example.game.GameUiState
import com.example.game.TargetSlot
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterDim
import com.example.ui.theme.PewterMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SequenceModalSheet(
    state: GameUiState,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val completedMap = state.completedStages.associateBy { it.stage.index }
    val targetRing = state.settings.targetRing
    val ringTitle = stringResource(
        if (targetRing == com.example.game.TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OcheSlate,
        contentColor = ChalkIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .testTag("sequence_modal_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sequence_sheet_title, ringTitle),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkIvory
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.sequence_sheet_subtitle, targetRing.pluralLower),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_sequence_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.stages, key = { it.index }) { stage ->
                    val completed = completedMap[stage.index]
                    val isActive = !state.isGameComplete && stage.index == state.currentStageIndex
                    SequenceStageRow(
                        stage = stage,
                        targetRing = targetRing,
                        isActive = isActive,
                        dartsTaken = completed?.dartsTaken,
                        clearedSlots = if (isActive) state.clearedSlotsOnCurrentStage else emptySet()
                    )
                }
            }
        }
    }
}

@Composable
private fun SequenceStageRow(
    stage: CrosslineStage,
    targetRing: com.example.game.TargetRing,
    isActive: Boolean,
    dartsTaken: Int?,
    clearedSlots: Set<TargetSlot>
) {
    val isDone = dartsTaken != null
    val bgColor = when {
        isActive -> BrassGoldDim.copy(alpha = 0.7f)
        isDone -> EmeraldHitDeep.copy(alpha = 0.55f)
        else -> OcheSurface
    }
    val borderColor = when {
        isActive -> BrassGold
        isDone -> EmeraldHit.copy(alpha = 0.5f)
        else -> OcheBorder.copy(alpha = 0.65f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> EmeraldHit
                                isActive -> BrassGold
                                else -> OcheElevated
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = OcheSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "${stage.index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) OcheSlate else PewterMuted
                        )
                    }
                }

                Column {
                    Text(
                        text = stage.shortSummary(targetRing),
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            isActive -> BrassGoldBright
                            isDone -> ChalkIvory
                            else -> PewterMuted
                        }
                    )
                    if (isActive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniTargetTag(
                                text = stage.firstTargetLabel(targetRing),
                                hit = TargetSlot.FIRST_RING in clearedSlots
                            )
                            MiniTargetTag(
                                text = "BULL",
                                hit = TargetSlot.BULL in clearedSlots
                            )
                            MiniTargetTag(
                                text = stage.secondTargetLabel(targetRing),
                                hit = TargetSlot.SECOND_RING in clearedSlots
                            )
                        }
                    }
                }
            }

            when {
                isDone -> {
                    Text(
                        text = stringResource(R.string.sequence_status_done, dartsTaken),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldHit
                    )
                }
                isActive -> {
                    Text(
                        text = stringResource(R.string.sequence_status_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.sequence_status_upcoming),
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterDim
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTargetTag(text: String, hit: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = if (hit) EmeraldHitDeep else OcheElevated,
        border = BorderStroke(1.dp, if (hit) EmeraldHit else BrassGold.copy(alpha = 0.5f))
    ) {
        Text(
            text = if (hit) "$text ✓" else text,
            style = MaterialTheme.typography.labelSmall,
            color = if (hit) EmeraldHit else BrassGoldBright,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
