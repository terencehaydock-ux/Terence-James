package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BullRule
import com.example.game.DartBed
import com.example.game.GameUiState
import com.example.game.PlayMode
import com.example.game.TargetSlot
import com.example.game.ThrownDart
import com.example.ui.theme.AppPalette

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
    modifier: Modifier = Modifier,
    palette: AppPalette = state.settings.appPalette,
    compact: Boolean = false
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

    // Unified, framed Lower Oche Control Console with brushed-metal glass depth & top catch-light
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.15.dp,
            Brush.verticalGradient(
                colors = listOf(
                    palette.primaryBright.copy(alpha = 0.45f),
                    palette.border.copy(alpha = 0.9f),
                    palette.bgBottom.copy(alpha = 0.95f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.surfaceElevated.copy(alpha = 0.94f),
                            palette.surface.copy(alpha = 0.94f),
                            palette.bgBottom.copy(alpha = 0.96f)
                        )
                    )
                )
        ) {
            // Subtle brass/specular catch-light rim across top console lip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.primaryBright.copy(alpha = 0.6f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 6.dp else 9.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
            // 1. Clean 3-Dart Visit Tracker & Momentum Pill
            VisitStripRow(
                visitNumber = state.visitNumber,
                visitDarts = state.currentVisitDarts,
                remainingCount = state.remainingSlots.size,
                isGameComplete = state.isGameComplete,
                palette = palette,
                compact = compact
            )

            // 2. Three Connected Crossline Target Cards (2-line crisp layout: Target + Status)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Subtle glowing crossline connector behind the 3 target tiles
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(2.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    palette.primaryAccent.copy(alpha = 0.15f),
                                    palette.primaryBright.copy(alpha = 0.8f),
                                    palette.primaryAccent.copy(alpha = 0.15f)
                                )
                            )
                        )
                )

                val targetRing = state.settings.targetRing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TargetTile(
                        label = stage.firstTargetLabel(targetRing),
                        isCleared = TargetSlot.FIRST_RING in state.clearedSlotsOnCurrentStage,
                        isRequiredNow = requiredSlot == TargetSlot.FIRST_RING,
                        isWaitingTurn = requiredSlot != null && requiredSlot != TargetSlot.FIRST_RING,
                        interactive = playMode == PlayMode.SCORER && !state.isGameComplete &&
                            (requiredSlot == null || requiredSlot == TargetSlot.FIRST_RING),
                        palette = palette,
                        testTag = "target_first_ring",
                        onClick = { onTargetTapped(TargetSlot.FIRST_RING) },
                        compact = compact,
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
                        palette = palette,
                        testTag = "target_bull",
                        onClick = { onTargetTapped(TargetSlot.BULL) },
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                    TargetTile(
                        label = stage.secondTargetLabel(targetRing),
                        isCleared = TargetSlot.SECOND_RING in state.clearedSlotsOnCurrentStage,
                        isRequiredNow = requiredSlot == TargetSlot.SECOND_RING,
                        isWaitingTurn = requiredSlot != null && requiredSlot != TargetSlot.SECOND_RING,
                        interactive = playMode == PlayMode.SCORER && !state.isGameComplete &&
                            (requiredSlot == null || requiredSlot == TargetSlot.SECOND_RING),
                        palette = palette,
                        testTag = "target_second_ring",
                        onClick = { onTargetTapped(TargetSlot.SECOND_RING) },
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Tactile Bottom Action Bar (44dp accessible controls)
            if (state.isGameComplete) {
                Button(
                    onClick = onShowVictoryTapped,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("view_summary_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isTimeExpired) palette.missColor else palette.hitColor,
                        contentColor = palette.bgBottom
                    ),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (state.isTimeExpired) R.string.victory_timed_out_title else R.string.victory_title
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (playMode == PlayMode.SCORER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Undo Button
                    OutlinedButton(
                        onClick = onUndoTapped,
                        enabled = state.canUndo,
                        modifier = Modifier
                            .heightIn(min = if (compact) 40.dp else 44.dp)
                            .testTag("undo_button"),
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 9.dp else 12.dp,
                            vertical = if (compact) 4.dp else 6.dp
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.canUndo) palette.border else palette.border.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surfaceElevated.copy(alpha = 0.5f),
                            contentColor = palette.textPrimary,
                            disabledContentColor = palette.textMuted.copy(alpha = 0.4f)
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Prominent MISS Button
                    Button(
                        onClick = onMissTapped,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (compact) 40.dp else 44.dp)
                            .testTag("miss_button"),
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 9.dp else 12.dp,
                            vertical = if (compact) 4.dp else 6.dp
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.missDeep,
                            contentColor = palette.missColor
                        ),
                        border = BorderStroke(1.2.dp, palette.missColor.copy(alpha = 0.65f))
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
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Pull Darts / Next Visit Button
                    if (state.currentVisitDarts.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onPullDartsTapped,
                            modifier = Modifier
                                .heightIn(min = if (compact) 40.dp else 44.dp)
                                .testTag("pull_darts_button"),
                            contentPadding = PaddingValues(
                                horizontal = if (compact) 9.dp else 11.dp,
                                vertical = if (compact) 4.dp else 6.dp
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.primaryDim.copy(alpha = 0.45f),
                                contentColor = palette.primaryBright
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_next_visit),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_next_visit),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Throw Arcade: Undo + Visual Aim Stability Meter + Touch-Friendly Steady Lock Toggle
                val steadyActive = isSteadyAim || isSteadyAimLocked
                val stabilityFraction by animateFloatAsState(
                    targetValue = (steadinessPercent.coerceIn(0, 100) / 100f),
                    animationSpec = tween(180),
                    label = "stability_fill"
                )
                val gaugeAccent = when {
                    steadyActive -> palette.hitColor
                    isAiming -> palette.primaryBright
                    else -> palette.primaryAccent
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Labeled Undo Button
                    OutlinedButton(
                        onClick = onUndoTapped,
                        enabled = state.canUndo,
                        modifier = Modifier
                            .heightIn(min = if (compact) 40.dp else 44.dp)
                            .testTag("undo_button"),
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 9.dp else 11.dp,
                            vertical = if (compact) 4.dp else 6.dp
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.canUndo) palette.border else palette.border.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surfaceElevated.copy(alpha = 0.5f),
                            contentColor = palette.textPrimary,
                            disabledContentColor = palette.textMuted.copy(alpha = 0.4f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo_button),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.action_undo),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Live Visual Aim Stability Meter
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (compact) 40.dp else 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgBottom.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (isAiming || steadyActive) gaugeAccent.copy(alpha = 0.85f) else palette.border.copy(alpha = 0.8f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (compact) 8.dp else 10.dp,
                                    vertical = if (compact) 5.dp else 6.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        isAiming && steadyActive -> stringResource(R.string.throw_hint_steady_aiming, steadinessPercent)
                                        isAiming -> stringResource(R.string.throw_hint_aiming, steadinessPercent)
                                        else -> stringResource(R.string.throw_hint_ready_steadiness, steadinessPercent)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAiming || steadyActive) gaugeAccent else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Visual bar gauge
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.surfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(stabilityFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    gaugeAccent.copy(alpha = 0.7f),
                                                    gaugeAccent
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // Touch-Friendly Steady Lock Toggle Button
                    OutlinedButton(
                        onClick = onToggleSteadyAimLock,
                        modifier = Modifier
                            .heightIn(min = if (compact) 40.dp else 44.dp)
                            .testTag("steady_aim_toggle_button"),
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 9.dp else 11.dp,
                            vertical = if (compact) 4.dp else 6.dp
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (steadyActive) palette.hitColor else palette.border
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (steadyActive) palette.hitDeep.copy(alpha = 0.9f) else palette.surfaceElevated.copy(alpha = 0.5f),
                            contentColor = if (steadyActive) palette.hitColor else palette.textPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (steadyActive) {
                                stringResource(R.string.throw_steady_chip_on)
                            } else {
                                stringResource(R.string.throw_steady_chip_off)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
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
    palette: AppPalette,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCenterBull: Boolean = false,
    compact: Boolean = false
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isCleared -> palette.hitDeep.copy(alpha = 0.92f)
            isRequiredNow -> palette.primaryDim.copy(alpha = 0.95f)
            isWaitingTurn -> palette.bgBottom.copy(alpha = 0.55f)
            isCenterBull -> palette.primaryDim.copy(alpha = 0.8f)
            else -> palette.surfaceElevated.copy(alpha = 0.85f)
        },
        animationSpec = tween(220),
        label = "tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCleared -> palette.hitColor
            isRequiredNow -> palette.primaryBright
            isWaitingTurn -> palette.border.copy(alpha = 0.65f)
            else -> palette.primaryAccent
        },
        animationSpec = tween(220),
        label = "tile_border"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isCleared -> palette.hitColor
            isRequiredNow -> palette.primaryBright
            isWaitingTurn -> palette.textMuted
            else -> palette.textPrimary
        },
        animationSpec = tween(220),
        label = "tile_text"
    )

    val canTap = interactive && !isCleared

    val tileShape = RoundedCornerShape(if (compact) 10.dp else 12.dp)
    val topHighlightColor = when {
        isCleared -> palette.hitColor.copy(alpha = 0.34f)
        isRequiredNow -> palette.primaryBright.copy(alpha = 0.42f)
        isWaitingTurn -> Color.Transparent
        else -> palette.primaryAccent.copy(alpha = 0.24f)
    }

    Surface(
        modifier = modifier
            .heightIn(min = if (compact) 48.dp else 54.dp)
            .clip(tileShape)
            .then(
                if (canTap) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .testTag(testTag),
        shape = tileShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = when {
                isRequiredNow -> 1.8.dp
                isCleared -> 1.35.dp
                else -> 1.dp
            },
            brush = Brush.verticalGradient(
                colors = listOf(
                    borderColor,
                    borderColor.copy(alpha = 0.55f)
                )
            )
        ),
        tonalElevation = if (isCleared || isWaitingTurn) 0.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            containerColor,
                            containerColor.copy(alpha = 0.86f),
                            palette.bgBottom.copy(alpha = if (isCleared) 0.82f else 0.90f)
                        )
                    )
                )
        ) {
            if (topHighlightColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    topHighlightColor,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 4.dp else 6.dp,
                        vertical = if (compact) 4.dp else 6.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
            ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = if (compact) 15.sp else 16.sp),
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = when {
                        isCleared -> Icons.Rounded.CheckCircle
                        isRequiredNow -> Icons.Rounded.GpsFixed
                        else -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = when {
                        isCleared -> palette.hitColor
                        isRequiredNow -> palette.primaryBright
                        isWaitingTurn -> palette.textMuted
                        else -> palette.primaryBright
                    },
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = stringResource(
                        when {
                            isCleared -> R.string.target_status_hit
                            isRequiredNow -> R.string.target_status_aim_now
                            isWaitingTurn -> R.string.target_status_wait_turn
                            else -> R.string.target_status_needed
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isCleared -> palette.hitColor
                        isRequiredNow -> palette.primaryBright
                        isWaitingTurn -> palette.textMuted
                        else -> palette.primaryBright
                    },
                    maxLines = 1
                )
            }
        }
        }
    }
}

@Composable
private fun VisitStripRow(
    visitNumber: Int,
    visitDarts: List<ThrownDart>,
    remainingCount: Int,
    isGameComplete: Boolean,
    palette: AppPalette,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            Text(
                text = stringResource(R.string.visit_label, visitNumber),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp
                ),
                fontWeight = FontWeight.Bold,
                color = palette.textMuted,
                maxLines = 1
            )
            for (slotIndex in 0 until 3) {
                val dart = visitDarts.getOrNull(slotIndex)
                DartVisitPill(dart = dart, palette = palette, compact = compact)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        val visitHits = visitDarts.count { it.matchedSlot != null }
        val visitStatusText = when {
            isGameComplete -> stringResource(R.string.all_targets_cleared)
            visitDarts.isEmpty() -> stringResource(R.string.visit_status_three_in_hand)
            visitHits == 3 -> stringResource(R.string.visit_status_clean_line)
            visitHits == 1 -> stringResource(R.string.visit_status_hits_one)
            visitHits > 1 -> stringResource(R.string.visit_status_hits_multi, visitHits)
            remainingCount == 1 -> stringResource(R.string.visit_status_one_to_rotate)
            else -> stringResource(R.string.targets_remaining_count, remainingCount)
        }
        val statusColor = when {
            isGameComplete || visitHits == 3 -> palette.hitColor
            visitHits > 0 -> palette.primaryBright
            else -> palette.textMuted
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.bgBottom.copy(alpha = 0.65f),
            border = BorderStroke(0.75.dp, statusColor.copy(alpha = 0.55f))
        ) {
            Text(
                text = visitStatusText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.5.sp else 10.5.sp
                ),
                color = statusColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 9.dp,
                    vertical = if (compact) 2.dp else 3.dp
                )
            )
        }
    }
}

@Composable
private fun DartVisitPill(
    dart: ThrownDart?,
    palette: AppPalette,
    compact: Boolean = false
) {
    val bgColor: Color
    val fgColor: Color
    val borderColor: Color
    val text: String

    if (dart == null) {
        bgColor = palette.bgBottom.copy(alpha = 0.65f)
        fgColor = palette.textMuted.copy(alpha = 0.65f)
        borderColor = palette.border.copy(alpha = 0.6f)
        text = "•"
    } else if (dart.bed is DartBed.Dropped) {
        bgColor = palette.missDeep
        fgColor = palette.missColor
        borderColor = palette.missColor.copy(alpha = 0.85f)
        text = dart.bed.shortLabel
    } else if (dart.bed is DartBed.RobinHood) {
        bgColor = palette.primaryDim
        fgColor = palette.primaryBright
        borderColor = palette.primaryBright
        text = dart.bed.shortLabel
    } else if (dart.matchedSlot != null) {
        bgColor = palette.hitDeep
        fgColor = palette.hitColor
        borderColor = palette.hitColor.copy(alpha = 0.75f)
        text = dart.bed.shortLabel
    } else if (dart.wasAlreadyCleared) {
        bgColor = palette.primaryDim
        fgColor = palette.primaryBright
        borderColor = palette.primaryAccent.copy(alpha = 0.65f)
        text = dart.bed.shortLabel
    } else {
        bgColor = palette.surfaceElevated
        fgColor = palette.textMuted
        borderColor = palette.border
        text = dart.bed.shortLabel
    }

    Box(
        modifier = Modifier
            .height(if (compact) 20.dp else 22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = if (compact) 5.dp else 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp
            ),
            fontWeight = FontWeight.Bold,
            color = fgColor,
            maxLines = 1
        )
    }
}
