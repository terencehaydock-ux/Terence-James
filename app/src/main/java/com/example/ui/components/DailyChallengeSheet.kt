package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DailyChallengeEngine
import com.example.game.DailyChallengeSpec
import com.example.game.DailyPracticeProgress
import com.example.game.HighScoreRepository
import com.example.ui.theme.AppPalette
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

private val StreakOrange = Color(0xFFFB923C)
private val StreakOrangeDeep = Color(0xFF431E09)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyChallengeSheet(
    challenge: DailyChallengeSpec,
    progress: DailyPracticeProgress,
    isDailyChallengeActive: Boolean,
    palette: AppPalette,
    onStartDailyChallenge: () -> Unit,
    onFilmDailyChallenge: () -> Unit,
    onExitDailyMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayEpoch = remember(challenge.dayEpoch) { challenge.dayEpoch }
    val activeStreak = progress.effectiveCurrentStreak(todayEpoch)
    val clearedToday = progress.isTodayChallengeCleared(todayEpoch)
    val practicedToday = progress.isTodayPracticed(todayEpoch)
    val resetCountdown = remember { DailyChallengeEngine.formatTimeUntilReset() }
    val todayBestTime = progress.todayBestTimeOrNull(todayEpoch)
    val todayBestDarts = progress.todayBestDartsOrNull(todayEpoch)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OcheSlate,
        contentColor = ChalkIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("daily_challenge_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = StreakOrange,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.daily_sheet_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.daily_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_daily_challenge_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            // Practice Streak Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_practice_streak_card"),
                shape = MaterialTheme.shapes.large,
                color = if (activeStreak > 0) StreakOrangeDeep.copy(alpha = 0.65f) else OcheSurface,
                border = BorderStroke(
                    1.25.dp,
                    if (activeStreak > 0) StreakOrange.copy(alpha = 0.85f) else OcheBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (activeStreak > 0) StreakOrange else OcheSlate),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (activeStreak > 0) OcheObsidian else PewterMuted,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.daily_streak_headline, activeStreak),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = if (activeStreak > 0) StreakOrange else ChalkIvory
                                )
                                Text(
                                    text = if (practicedToday) {
                                        stringResource(R.string.daily_streak_practiced_today)
                                    } else {
                                        stringResource(R.string.daily_streak_keep_alive_prompt)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChalkIvory.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DailyMiniStatTile(
                            label = stringResource(R.string.daily_stat_best_streak),
                            value = "${progress.bestPracticeStreak}d",
                            accent = BrassGoldBright,
                            modifier = Modifier.weight(1f)
                        )
                        DailyMiniStatTile(
                            label = stringResource(R.string.daily_stat_practice_days),
                            value = "${progress.totalPracticeDays}",
                            accent = ChalkIvory,
                            modifier = Modifier.weight(1f)
                        )
                        DailyMiniStatTile(
                            label = stringResource(R.string.daily_stat_dailies_won),
                            value = "${progress.dailyChallengesCompleted}",
                            accent = EmeraldHit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Today's Daily Challenge Hero Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_challenge_hero_card"),
                shape = MaterialTheme.shapes.large,
                color = if (clearedToday) EmeraldHitDeep.copy(alpha = 0.4f) else OcheSurface,
                border = BorderStroke(
                    1.5.dp,
                    if (clearedToday) EmeraldHit else BrassGold.copy(alpha = 0.85f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Date + Reset Timer + Cleared Tag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = challenge.dateLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = BrassGoldBright
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = PewterMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_resets_in, resetCountdown),
                                style = MaterialTheme.typography.labelSmall,
                                color = PewterMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = challenge.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = ChalkIvory,
                            modifier = Modifier.weight(1f)
                        )
                        if (clearedToday) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldHit
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = OcheObsidian,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.daily_cleared_tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = OcheObsidian
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = challenge.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )

                    // Rule Twist Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        challenge.ruleTags().forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrassGoldDim.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Par Benchmark & Today's Result
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = OcheObsidian.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, OcheBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.daily_par_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PewterMuted
                                )
                                Text(
                                    text = "${HighScoreRepository.formatDuration(challenge.parTimeSeconds)} • ${challenge.parDarts} darts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGoldBright
                                )
                            }
                            if (todayBestTime != null && todayBestDarts != null) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(R.string.daily_your_best_today_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldHit
                                    )
                                    Text(
                                        text = "${HighScoreRepository.formatDuration(todayBestTime)} • ${todayBestDarts}d",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = EmeraldHit
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.daily_open_to_claim),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ChalkIvory
                                    )
                                }
                            }
                        }
                    }

                    // Primary Action: Play Today's Challenge
                    Button(
                        onClick = onStartDailyChallenge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_daily_challenge_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = OcheObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (clearedToday) R.string.daily_replay_cta else R.string.daily_play_cta
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Secondary Action: Film Live Real-Board Daily Challenge with CameraX
                    OutlinedButton(
                        onClick = onFilmDailyChallenge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("film_daily_challenge_button"),
                        border = BorderStroke(1.dp, palette.primaryAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.daily_film_live_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ChalkIvory
                        )
                    }

                    if (isDailyChallengeActive) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = {
                                    onExitDailyMode()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("exit_daily_challenge_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.daily_exit_mode_cta),
                                    color = PewterMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMiniStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = OcheObsidian.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, OcheBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PewterMuted,
                maxLines = 1
            )
        }
    }
}
