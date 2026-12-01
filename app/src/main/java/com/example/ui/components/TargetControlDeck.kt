package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BullRule
import com.example.game.DartBed
import com.example.game.GameUiState
import com.example.game.PlayMode
import com.example.game.TargetSlot
import com.example.game.ThrownDart
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.CrimsonMissDeep
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterDim
import com.example.ui.theme.PewterMuted

@Composable
fun TargetControlDeck(
    state: GameUiState,
    isAiming: Boolean,
    isSteadyAim: Boolean = false,
    steadinessPercent: Int = 72,
    isSteadyAimLocked: Boolean = false,
    onToggleSteadyAimLock: () -> Unit = {},
    onTargetTapped: (TargetSlot) -> Unit,
    onMissTapped: () -> Unit,
    onUndoTapped: () -> Unit,
    onPullDartsTapped: () -> Unit,
    onShowVictoryTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stage = state.activeStage
    val playMode = state.settings.playMode
    val requiredSlot = state.activeRequiredSlot
    val requiredLabel = requiredSlot?.let { state.labelForSlot(it) }
    val nextSlotIfMissed = state.nextRequiredSlotIfMissed()
    val nextLabelIfMissed = nextSlotIfMissed?.let { state.labelForSlot(it) }
    val bullLabel = if (state.settings.bullRule == BullRule.INNER_BULL_ONLY) {
        stringResource(R.string.target_red_bull_label)
    } else {
        stringResource(R.string.target_bull_label)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Compact 3-Dart Visit Strip
        VisitStripRow(
            visitNumber = state.visitNumber,
            visitDarts = state.currentVisitDarts,
            currentArrowInVisit = state.currentArrowInVisit,
            requiredTargetLabel = requiredLabel,
            remainingCount = state.remainingSlots.size,
            isGameComplete = state.isGameComplete
        )

        // Compact 3 Connected Crossline Target Cards (e.g., D11 — BULL — D6)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(1.5.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                BrassGold.copy(alpha = 0.2f),
                                BrassGold.copy(alpha = 0.75f),
                                BrassGold.copy(alpha = 0.2f)
                            )
                        )
                    )
            )

            val targetRing = state.settings.targetRing
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TargetTile(
                    label = stage.firstTargetLabel(targetRing),
                    isCleared = TargetSlot.FIRST_RING in state.clearedSlotsOnCurrentStage,
                    isRequiredNow = requiredSlot == TargetSlot.FIRST_RING,
                    isWaitingTurn = requiredSlot != null && requiredSlot != TargetSlot.FIRST_RING,
                    interactive = playMode == PlayMode.SCORER && !state.isGameComplete &&
                        (requiredSlot == null || requiredSlot == TargetSlot.FIRST_RING),
                    testTag = "target_first_ring",
                    onClick = { onTargetTapped(TargetSlot.FIRST_RING) },
                    modifier = Modifier.weight(1f)
                )
                TargetTile(
                    label = bullLabel,
                    isCleared = TargetSlot.BULL in state.clearedSlotsOnCurrentStage,
                    isRequiredNow = requiredSlot == TargetSlot.BULL,
                    isWaitingTurn = requiredSlot != null && requiredSlot != TargetSlot.BULL,
                    interactive = playMode == PlayMode.SCORER && !state.isGameComplete &&
                        (requiredSlot == null || requiredSlot == TargetSlot.BULL),
                    isCenterBull = true,
                    testTag = "target_bull",
                    onClick = { onTargetTapped(TargetSlot.BULL) },
                    modifier = Modifier.weight(1f)
                )
                TargetTile(
                    label = stage.secondTargetLabel(targetRing),
                    isCleared = TargetSlot.SECOND_RING in state.clearedSlotsOnCurrentStage,
                    isRequiredNow = requiredSlot == TargetSlot.SECOND_RING,
                    isWaitingTurn = requiredSlot != null && requiredSlot != TargetSlot.SECOND_RING,
                    interactive = playMode == PlayMode.SCORER && !state.isGameComplete &&
                        (requiredSlot == null || requiredSlot == TargetSlot.SECOND_RING),
                    testTag = "target_second_ring",
                    onClick = { onTargetTapped(TargetSlot.SECOND_RING) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact Action Bar (Scorer buttons OR Throw Arcade instruction + Undo/Pull Darts)
        if (state.isGameComplete) {
            Button(
                onClick = onShowVictoryTapped,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .testTag("view_summary_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldHit,
                    contentColor = OcheObsidian
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = stringResource(R.string.victory_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (playMode == PlayMode.SCORER) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact Undo Button
                OutlinedButton(
                    onClick = onUndoTapped,
                    enabled = state.canUndo,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("undo_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (state.canUndo) OcheBorder else OcheBorder.copy(alpha = 0.4f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ChalkIvory,
                        disabledContentColor = PewterDim
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo_button),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_undo),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                // Compact MISS Button
                Button(
                    onClick = onMissTapped,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("miss_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonMissDeep,
                        contentColor = CrimsonMiss
                    ),
                    border = BorderStroke(1.dp, CrimsonMiss.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (requiredLabel != null && nextLabelIfMissed != null) {
                            stringResource(
                                R.string.action_miss_target,
                                requiredLabel,
                                nextLabelIfMissed
                            )
                        } else {
                            stringResource(R.string.action_miss)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact Pull Darts button
                if (state.currentVisitDarts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onPullDartsTapped,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("pull_darts_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, OcheBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PewterMuted)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else {
            // Compact Throw Arcade Guidance + RMB Steady Aim Lock + Undo
            val steadyActive = isSteadyAim || isSteadyAimLocked
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onUndoTapped,
                    enabled = state.canUndo,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("undo_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (state.canUndo) OcheBorder else OcheBorder.copy(alpha = 0.4f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ChalkIvory,
                        disabledContentColor = PewterDim
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo_button),
                        modifier = Modifier.size(15.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp),
                    shape = MaterialTheme.shapes.small,
                    color = when {
                        isAiming && steadyActive -> EmeraldHitDeep
                        isAiming -> BrassGoldDim
                        else -> OcheSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isAiming && steadyActive -> EmeraldHit
                            isAiming -> BrassGold
                            else -> OcheBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isAiming || steadyActive) Icons.Rounded.GpsFixed else Icons.Rounded.SwipeUp,
                            contentDescription = null,
                            tint = when {
                                isAiming && steadyActive -> EmeraldHit
                                isAiming -> BrassGoldBright
                                steadyActive -> EmeraldHit
                                else -> PewterMuted
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isAiming && steadyActive -> stringResource(
                                    R.string.throw_hint_steady_aiming,
                                    steadinessPercent
                                )
                                isAiming -> stringResource(
                                    R.string.throw_hint_aiming,
                                    steadinessPercent
                                )
                                requiredLabel != null -> stringResource(
                                    R.string.throw_hint_ready_ordered,
                                    state.currentArrowInVisit,
                                    requiredLabel
                                )
                                else -> stringResource(R.string.throw_hint_ready)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isAiming && steadyActive -> EmeraldHit
                                isAiming -> BrassGoldBright
                                else -> ChalkIvory
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact RMB Steady Aim toggle button
                OutlinedButton(
                    onClick = onToggleSteadyAimLock,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("steady_aim_toggle_button"),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (steadyActive) EmeraldHit else OcheBorder
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (steadyActive) EmeraldHitDeep.copy(alpha = 0.85f) else Color.Transparent,
                        contentColor = if (steadyActive) EmeraldHit else PewterMuted
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (steadyActive) {
                            stringResource(R.string.throw_steady_chip_on)
                        } else {
                            stringResource(R.string.throw_steady_chip_off)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetTile(
    label: String,
    isCleared: Boolean,
    isRequiredNow: Boolean,
    isWaitingTurn: Boolean,
    interactive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCenterBull: Boolean = false
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isCleared -> EmeraldHitDeep
            isRequiredNow -> BrassGoldDim.copy(alpha = 0.92f)
            isWaitingTurn -> OcheSurface.copy(alpha = 0.55f)
            isCenterBull -> BrassGoldDim.copy(alpha = 0.85f)
            else -> OcheSurface
        },
        animationSpec = tween(220),
        label = "tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCleared -> EmeraldHit
            isRequiredNow -> BrassGoldBright
            isWaitingTurn -> OcheBorder
            else -> BrassGold
        },
        animationSpec = tween(220),
        label = "tile_border"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isCleared -> EmeraldHit
            isRequiredNow -> BrassGoldBright
            isWaitingTurn -> PewterMuted
            else -> ChalkIvory
        },
        animationSpec = tween(220),
        label = "tile_text"
    )

    val canTap = interactive && !isCleared

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(MaterialTheme.shapes.small)
            .then(
                if (canTap) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(
            width = when {
                isRequiredNow -> 1.75.dp
                isCleared -> 1.25.dp
                else -> 1.dp
            },
            color = borderColor.copy(alpha = if (isWaitingTurn) 0.55f else 0.95f)
        ),
        tonalElevation = if (isCleared || isWaitingTurn) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = when {
                    isCleared -> Icons.Rounded.CheckCircle
                    isRequiredNow -> Icons.Rounded.GpsFixed
                    else -> Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = when {
                    isCleared -> EmeraldHit
                    isRequiredNow -> BrassGoldBright
                    isWaitingTurn -> PewterMuted
                    else -> BrassGoldBright
                },
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = stringResource(
                    when {
                        isCleared -> R.string.target_status_hit
                        isRequiredNow -> R.string.target_status_aim_now
                        isWaitingTurn -> R.string.target_status_wait_turn
                        else -> R.string.target_status_needed
                    }
                ),
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    isCleared -> EmeraldHit
                    isRequiredNow -> BrassGoldBright
                    isWaitingTurn -> PewterMuted
                    else -> BrassGoldBright
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VisitStripRow(
    visitNumber: Int,
    visitDarts: List<ThrownDart>,
    currentArrowInVisit: Int,
    requiredTargetLabel: String?,
    remainingCount: Int,
    isGameComplete: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = stringResource(R.string.visit_label, visitNumber),
                style = MaterialTheme.typography.labelSmall,
                color = PewterMuted
            )
            for (slotIndex in 0 until 3) {
                val dart = visitDarts.getOrNull(slotIndex)
                DartVisitPill(dart = dart)
            }
        }

        if (!isGameComplete && requiredTargetLabel != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = BrassGoldDim.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, BrassGold)
            ) {
                Text(
                    text = stringResource(
                        R.string.visit_target_arrow_badge,
                        currentArrowInVisit,
                        requiredTargetLabel
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        } else {
            Text(
                text = if (isGameComplete) {
                    stringResource(R.string.all_targets_cleared)
                } else {
                    stringResource(R.string.targets_remaining_count, remainingCount)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isGameComplete) EmeraldHit else BrassGoldBright
            )
        }
    }
}

@Composable
private fun DartVisitPill(dart: ThrownDart?) {
    val bgColor: Color
    val fgColor: Color
    val borderColor: Color
    val text: String

    if (dart == null) {
        bgColor = OcheSurface
        fgColor = PewterDim
        borderColor = OcheBorder.copy(alpha = 0.6f)
        text = "•"
    } else if (dart.bed is DartBed.Dropped) {
        bgColor = CrimsonMissDeep
        fgColor = CrimsonMiss
        borderColor = CrimsonMiss.copy(alpha = 0.85f)
        text = dart.bed.shortLabel
    } else if (dart.matchedSlot != null) {
        bgColor = EmeraldHitDeep
        fgColor = EmeraldHit
        borderColor = EmeraldHit.copy(alpha = 0.7f)
        text = dart.bed.shortLabel
    } else if (dart.wasAlreadyCleared) {
        bgColor = BrassGoldDim
        fgColor = BrassGoldBright
        borderColor = BrassGold.copy(alpha = 0.6f)
        text = dart.bed.shortLabel
    } else {
        bgColor = OcheElevated
        fgColor = PewterMuted
        borderColor = OcheBorder
        text = dart.bed.shortLabel
    }

    Box(
        modifier = Modifier
            .height(19.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor
        )
    }
}
