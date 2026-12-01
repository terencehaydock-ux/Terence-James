package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GameUiState
import com.example.game.HighScoreRepository
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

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
    val bestStage = state.completedStages.minByOrNull { it.dartsTaken }
    val maxDartsInLine = (state.completedStages.maxOfOrNull { it.dartsTaken } ?: 3).coerceAtLeast(3)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("victory_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = OcheSlate,
            border = BorderStroke(1.5.dp, BrassGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrassGoldDim,
                    border = BorderStroke(1.dp, BrassGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isNewSessionBest) {
                                stringResource(R.string.victory_new_best)
                            } else {
                                stringResource(R.string.victory_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.victory_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = ChalkIvory
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Oche Mastery Grade & Clean 3-Dart Lines Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = EmeraldHitDeep.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, EmeraldHit)
                    ) {
                        Text(
                            text = state.masteryGrade.badgeTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldHit,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.victory_clean_lines_summary,
                            state.cleanThreeDartLinesCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright
                    )
                }

                if (state.newlyUnlockedMilestones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenCosmetics()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = BrassGoldDim.copy(alpha = 0.75f),
                        border = BorderStroke(1.25.dp, BrassGoldBright),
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
                                color = BrassGoldBright
                            )
                            Text(
                                text = state.newlyUnlockedMilestones.joinToString(" • "),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkIvory,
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
                        color = if (localWon) EmeraldHitDeep else com.example.ui.theme.CrimsonMissDeep,
                        border = BorderStroke(
                            1.dp,
                            if (localWon) EmeraldHit else com.example.ui.theme.CrimsonMiss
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
                                color = if (localWon) EmeraldHit else com.example.ui.theme.CrimsonMiss,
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
                                color = ChalkIvory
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
                            tint = EmeraldHit,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.victory_global_synced),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldHit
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
                            accentColor = BrassGoldBright,
                            badgeText = if (state.newRecordFlags.isNewBestDarts) {
                                stringResource(R.string.victory_new_best_darts)
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VictoryStatTile(
                            label = stringResource(R.string.victory_time),
                            value = HighScoreRepository.formatDuration(state.elapsedSeconds),
                            accentColor = ChalkIvory,
                            badgeText = if (state.newRecordFlags.isNewBestTime) {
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
                            accentColor = EmeraldHit,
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
                            accentColor = ChalkIvory,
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
                        color = com.example.ui.theme.CrimsonMiss
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Per-Line Darts Breakdown Chart
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(OcheSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.victory_breakdown_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = PewterMuted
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
                                color = ChalkIvory,
                                modifier = Modifier.width(62.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(OcheElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isThreeDartClear) EmeraldHit else BrassGold)
                                )
                            }
                            Text(
                                text = "${record.dartsTaken}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isThreeDartClear) EmeraldHit else BrassGoldBright,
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
                    border = BorderStroke(1.dp, EmeraldHit.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldHit)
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
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassGoldBright)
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
                            containerColor = BrassGold,
                            contentColor = OcheObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.victory_play_again),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryStatTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, OcheBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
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
                color = PewterMuted
            )
            if (badgeText != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright
                )
            }
        }
    }
}
