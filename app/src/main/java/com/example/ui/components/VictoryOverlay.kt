package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassDisabled
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GameUiState
import com.example.game.HighScoreRepository
import com.example.ui.theme.AppPalette
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun VictoryOverlay(
    state: GameUiState,
    isSignedInForCompetition: Boolean = false,
    versusBannerState: com.example.multiplayer.VersusBannerState? = null,
    onPlayAgain: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenCosmetics: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = state.settings.appPalette
    val bestStage = state.completedStages.minByOrNull { it.dartsTaken }
    val maxDartsInLine = (state.completedStages.maxOfOrNull { it.dartsTaken } ?: 3).coerceAtLeast(3)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val accentEdge = if (state.isTimeExpired) palette.missColor else palette.primaryBright
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("victory_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = Color.Transparent,
            border = BorderStroke(
                1.6.dp,
                Brush.verticalGradient(
                    colors = listOf(
                        accentEdge,
                        if (state.isTimeExpired) palette.missColor.copy(alpha = 0.45f) else palette.primaryAccent.copy(alpha = 0.6f),
                        palette.border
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
                                palette.surfaceElevated.copy(alpha = 0.98f),
                                palette.bgTop.copy(alpha = 0.98f),
                                palette.bgBottom
                            )
                        )
                    )
            ) {
                if (!state.isTimeExpired) {
                    VictoryCelebrationBackdrop(
                        palette = palette,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (state.isTimeExpired) palette.missDeep else palette.primaryDim,
                    border = BorderStroke(1.dp, if (state.isTimeExpired) palette.missColor else palette.primaryAccent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.isTimeExpired) Icons.Rounded.HourglassDisabled else Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (state.isTimeExpired) palette.missColor else palette.primaryBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                state.isTimeExpired -> stringResource(R.string.victory_timed_out_badge)
                                state.settings.isTimedMode -> stringResource(R.string.victory_timed_win_badge)
                                state.isNewSessionBest -> stringResource(R.string.victory_new_best)
                                else -> stringResource(R.string.victory_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isTimeExpired) palette.missColor else palette.primaryBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (state.isTimeExpired) {
                        stringResource(R.string.victory_timed_out_title)
                    } else {
                        stringResource(R.string.victory_title)
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = if (state.isTimeExpired) palette.missColor else palette.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (state.isTimeExpired) {
                    Text(
                        text = stringResource(
                            R.string.victory_timed_out_desc,
                            HighScoreRepository.formatDuration(state.settings.timeLimitSeconds),
                            state.completedStages.size
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center
                    )
                } else if (state.settings.isTimedMode) {
                    Text(
                        text = stringResource(
                            R.string.victory_timed_win_desc,
                            HighScoreRepository.formatDuration(state.remainingTimeSeconds)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.hitColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                } else {
                    // Oche Mastery Grade & Clean 3-Dart Lines Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.hitDeep.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, palette.hitColor)
                        ) {
                            Text(
                                text = state.masteryGrade.badgeTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.hitColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.victory_clean_lines_summary,
                                state.cleanThreeDartLinesCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primaryBright
                        )
                    }
                }

                if (!state.isTimeExpired) {
                    val activeStreak = state.dailyProgress.effectiveCurrentStreak(state.dailyChallenge.dayEpoch)
                    if (state.justClearedDailyChallenge || activeStreak > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (state.justClearedDailyChallenge) palette.hitDeep.copy(alpha = 0.8f) else palette.primaryDim.copy(alpha = 0.7f),
                            border = BorderStroke(
                                1.dp,
                                if (state.justClearedDailyChallenge) palette.hitColor else palette.primaryBright
                            ),
                            modifier = Modifier.testTag("victory_daily_streak_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (state.justClearedDailyChallenge) palette.hitColor else palette.primaryBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (state.justClearedDailyChallenge) {
                                        stringResource(R.string.victory_daily_cleared_badge, activeStreak.coerceAtLeast(1))
                                    } else {
                                        stringResource(R.string.victory_practice_streak_badge, activeStreak)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = if (state.justClearedDailyChallenge) palette.hitColor else palette.primaryBright
                                )
                            }
                        }
                    }
                }

                if (state.newlyUnlockedMilestones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenCosmetics()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = palette.primaryDim.copy(alpha = 0.75f),
                        border = BorderStroke(1.25.dp, palette.primaryBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("victory_milestone_unlocked_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.victory_milestone_unlocked_title),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryBright
                            )
                            Text(
                                text = state.newlyUnlockedMilestones.joinToString(" • "),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (versusBannerState != null && !versusBannerState.isWaitingForOpponent) {
                    val localWon = versusBannerState.didLocalPlayerWin != false
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (localWon) palette.hitDeep else palette.missDeep,
                        border = BorderStroke(
                            1.dp,
                            if (localWon) palette.hitColor else palette.missColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (localWon) {
                                    stringResource(
                                        R.string.victory_versus_won_title,
                                        versusBannerState.opponentName
                                    )
                                } else {
                                    stringResource(
                                        R.string.victory_versus_lost_title,
                                        versusBannerState.opponentName,
                                        versusBannerState.opponentTotalDarts
                                    )
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (localWon) palette.hitColor else palette.missColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.victory_versus_summary,
                                    state.totalDartsThrown,
                                    versusBannerState.opponentName,
                                    versusBannerState.opponentTotalDarts,
                                    versusBannerState.opponentCompletedLines
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }

                if (isSignedInForCompetition) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = palette.hitColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.victory_global_synced),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.hitColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2x2 KPI Summary Cards (Darts, Time, Best Streak, Hit Rate)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VictoryStatTile(
                            label = stringResource(R.string.victory_total_darts),
                            value = "${state.totalDartsThrown}",
                            accentColor = palette.primaryBright,
                            palette = palette,
                            badgeText = if (state.newRecordFlags.isNewBestDarts) {
                                stringResource(R.string.victory_new_best_darts)
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VictoryStatTile(
                            label = if (state.settings.isTimedMode && state.isTimeExpired) stringResource(R.string.stat_time_limit_label) else stringResource(R.string.victory_time),
                            value = HighScoreRepository.formatDuration(state.elapsedSeconds),
                            accentColor = if (state.isTimeExpired) palette.missColor else palette.textPrimary,
                            palette = palette,
                            badgeText = if (state.settings.isTimedMode && !state.isTimeExpired) {
                                "+${HighScoreRepository.formatDuration(state.remainingTimeSeconds)} left"
                            } else if (state.newRecordFlags.isNewBestTime) {
                                stringResource(R.string.victory_new_best_time)
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VictoryStatTile(
                            label = stringResource(R.string.victory_best_streak),
                            value = "${state.bestRunHitStreak}",
                            accentColor = palette.hitColor,
                            palette = palette,
                            badgeText = if (state.newRecordFlags.isNewBestStreak) {
                                stringResource(R.string.victory_new_best_streak)
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VictoryStatTile(
                            label = stringResource(R.string.victory_accuracy),
                            value = "${state.accuracyPercent}%",
                            accentColor = palette.textPrimary,
                            palette = palette,
                            badgeText = bestStage?.let { "${stringResource(R.string.victory_best_line)}: ${it.dartsTaken}d" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (state.totalDroppedDarts > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.victory_dropped_summary, state.totalDroppedDarts),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.missColor
                    )
                }

                if (state.totalRobinHoods > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.victory_robin_hood_summary, state.totalRobinHoods),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryBright
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Per-Line Darts Breakdown Chart
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(palette.surface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.victory_breakdown_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    state.completedStages.forEach { record ->
                        val ratio = (record.dartsTaken.toFloat() / maxDartsInLine.toFloat())
                            .coerceIn(0.12f, 1f)
                        val isThreeDartClear = record.dartsTaken == 3
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = record.stage.compactPairLabel(state.settings.targetRing),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.width(62.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.surfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = if (isThreeDartClear) {
                                                    listOf(palette.hitColor.copy(alpha = 0.72f), palette.hitColor)
                                                } else {
                                                    listOf(palette.primaryAccent.copy(alpha = 0.72f), palette.primaryBright)
                                                }
                                            )
                                        )
                                )
                            }
                            Text(
                                text = "${record.dartsTaken}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isThreeDartClear) palette.hitColor else palette.primaryBright,
                                modifier = Modifier.width(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // One-Tap Share Scorecard & Challenge a Pub / Friend
                val context = androidx.compose.ui.platform.LocalContext.current
                OutlinedButton(
                    onClick = {
                        val scorecard = state.buildShareableScorecardText()
                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, "Crossline Darts Scorecard")
                            putExtra(android.content.Intent.EXTRA_TEXT, scorecard)
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, null))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("victory_share_scorecard_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, palette.hitColor.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.hitColor)
                ) {
                    Text(
                        text = stringResource(R.string.victory_share_scorecard_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenRecords()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("victory_records_button"),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.primaryBright)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(
                                if (isSignedInForCompetition) R.string.victory_view_records else R.string.victory_global_cta
                            ),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("victory_play_again_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryAccent,
                            contentColor = palette.bgBottom
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (state.isTimeExpired) R.string.action_try_again else R.string.victory_play_again),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
        }
    }
}

private data class VictoryConfettiSpec(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val phase: Float,
    val widthDp: Float,
    val heightDp: Float,
    val colorSlot: Int
)

@Composable
private fun VictoryCelebrationBackdrop(
    palette: AppPalette,
    modifier: Modifier = Modifier
) {
    val confetti = remember {
        val rng = java.util.Random(9180L)
        List(28) { idx ->
            VictoryConfettiSpec(
                xFrac = 0.04f + rng.nextFloat() * 0.92f,
                yOffset = rng.nextFloat(),
                speed = 0.45f + rng.nextFloat() * 0.75f,
                swayAmp = 0.02f + rng.nextFloat() * 0.04f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                widthDp = 4f + rng.nextFloat() * 5f,
                heightDp = 7f + rng.nextFloat() * 7f,
                colorSlot = idx % 3
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "victory_celebration")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Soft championship trophy spotlight bloom at top of victory card
        val burstCenter = Offset(w * 0.5f, h * 0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryBright.copy(alpha = 0.24f),
                    palette.primaryAccent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = burstCenter,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = burstCenter
        )

        // Subtle slowly rotating championship sunburst rays behind the trophy header
        val rayCount = 12
        val baseAngle = animPhase * 360f * 0.25f
        for (i in 0 until rayCount) {
            rotate(degrees = baseAngle + i * (360f / rayCount), pivot = burstCenter) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.primaryBright.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = burstCenter.y,
                        endY = burstCenter.y + w * 0.55f
                    ),
                    start = burstCenter,
                    end = Offset(burstCenter.x, burstCenter.y + w * 0.55f),
                    strokeWidth = w * 0.045f
                )
            }
        }

        // Gently drifting metallic gold, emerald, and ivory confetti ribbons
        confetti.forEach { piece ->
            val yFrac = (piece.yOffset + animPhase * piece.speed) % 1f
            val xFrac = piece.xFrac + sin(animPhase * 4f * PI.toFloat() + piece.phase) * piece.swayAmp
            val alpha = ((1f - yFrac) * 0.65f).coerceIn(0f, 0.55f)
            val color = when (piece.colorSlot) {
                0 -> palette.primaryBright
                1 -> palette.hitColor
                else -> palette.textPrimary
            }.copy(alpha = alpha)
            val px = xFrac * w
            val py = yFrac * h * 0.65f
            val rot = animPhase * 360f * (if (piece.colorSlot % 2 == 0) 1f else -1f) + piece.phase * 57f
            rotate(degrees = rot, pivot = Offset(px, py)) {
                drawRect(
                    color = color,
                    topLeft = Offset(px - piece.widthDp / 2f, py - piece.heightDp / 2f),
                    size = Size(piece.widthDp, piece.heightDp)
                )
            }
        }
    }
}

@Composable
private fun VictoryStatTile(
    label: String,
    value: String,
    accentColor: Color,
    palette: AppPalette,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.45f),
                    palette.border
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
                            palette.surfaceElevated.copy(alpha = 0.90f),
                            palette.surface.copy(alpha = 0.92f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accentColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryBright
                    )
                }
            }
        }
    }
}
