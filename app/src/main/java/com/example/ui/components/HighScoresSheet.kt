package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.competition.FriendsUiState
import com.example.competition.FriendsViewModel
import com.example.competition.GlobalLeaderboardViewModel
import com.example.competition.PubLeagueViewModel
import com.example.game.CompletedRunEntry
import com.example.game.HighScoreRecords
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.practice.RecordedCircuitAttempt
import com.example.profile.PlayerProfileViewModel
import com.example.ui.theme.AppPalette
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

enum class RecordsScope {
    GLOBAL,
    PUBS,
    FRIENDS,
    PERSONAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HighScoresSheet(
    records: HighScoreRecords,
    initialRing: TargetRing,
    selectedCharacter: ThrowCharacter,
    activeElapsedSeconds: Long,
    activeHitStreak: Int,
    activeRunInProgress: Boolean,
    leaderboardViewModel: GlobalLeaderboardViewModel?,
    pubLeagueViewModel: PubLeagueViewModel? = null,
    friendsViewModel: FriendsViewModel? = null,
    profileViewModel: PlayerProfileViewModel? = null,
    savedPubName: String = "",
    palette: AppPalette = AppPalette.CLASSIC_BRASS,
    lastRecordedAttempt: RecordedCircuitAttempt? = null,
    onOpenMyProfile: () -> Unit = {},
    onOpenPubTeamPack: () -> Unit = {},
    onOpenLiveCamera: () -> Unit = {},
    onSignOutCompetition: () -> Unit,
    onClearAllRecords: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedScope by remember { mutableStateOf(RecordsScope.GLOBAL) }
    var selectedRing by remember(initialRing) { mutableStateOf(initialRing) }
    var confirmResetArmed by remember { mutableStateOf(false) }

    val friendsUiState = friendsViewModel?.friendsState?.collectAsStateWithLifecycle()?.value
    val friendCount = (friendsUiState as? FriendsUiState.Ready)?.friends?.size ?: 0
    val modeRecords = records.forRing(selectedRing)
    val hasAnySavedRecords = records.doubles.gamesCompleted > 0 ||
        records.doubles.bestHitStreak > 0 ||
        records.trebles.gamesCompleted > 0 ||
        records.trebles.bestHitStreak > 0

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
                .testTag("high_scores_sheet"),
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
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.records_sheet_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.records_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_high_scores_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            // Global | Pubs | Friends | Local Switcher
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    RecordsScopeTab(
                        icon = Icons.Rounded.Public,
                        label = stringResource(R.string.records_scope_global),
                        selected = selectedScope == RecordsScope.GLOBAL,
                        testTag = "records_scope_global_tab",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedScope = RecordsScope.GLOBAL }
                    )
                    RecordsScopeTab(
                        icon = Icons.Rounded.LocalBar,
                        label = stringResource(R.string.records_scope_pubs),
                        selected = selectedScope == RecordsScope.PUBS,
                        testTag = "records_scope_pubs_tab",
                        modifier = Modifier.weight(0.95f),
                        onClick = { selectedScope = RecordsScope.PUBS }
                    )
                    RecordsScopeTab(
                        icon = Icons.Rounded.Group,
                        label = if (friendCount > 0) {
                            "${stringResource(R.string.records_scope_friends)} $friendCount"
                        } else {
                            stringResource(R.string.records_scope_friends)
                        },
                        selected = selectedScope == RecordsScope.FRIENDS,
                        testTag = "records_scope_friends_tab",
                        modifier = Modifier.weight(1.1f),
                        onClick = { selectedScope = RecordsScope.FRIENDS }
                    )
                    RecordsScopeTab(
                        icon = Icons.Rounded.Person,
                        label = stringResource(R.string.records_scope_personal),
                        selected = selectedScope == RecordsScope.PERSONAL,
                        testTag = "records_scope_personal_tab",
                        modifier = Modifier.weight(0.95f),
                        onClick = { selectedScope = RecordsScope.PERSONAL }
                    )
                }
            }

            // Doubles | Trebles Switcher
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecordsModeTab(
                        label = stringResource(R.string.ring_doubles),
                        selected = selectedRing == TargetRing.DOUBLES,
                        testTag = "records_tab_doubles",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedRing = TargetRing.DOUBLES }
                    )
                    RecordsModeTab(
                        label = stringResource(R.string.ring_trebles),
                        selected = selectedRing == TargetRing.TREBLES,
                        testTag = "records_tab_trebles",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedRing = TargetRing.TREBLES }
                    )
                }
            }

            if (selectedScope == RecordsScope.GLOBAL || selectedScope == RecordsScope.PUBS || selectedScope == RecordsScope.FRIENDS) {
                if (leaderboardViewModel != null) {
                    GlobalCompetitionLeaderboard(
                        leaderboardViewModel = leaderboardViewModel,
                        pubLeagueViewModel = pubLeagueViewModel,
                        friendsViewModel = friendsViewModel,
                        profileViewModel = profileViewModel,
                        selectedRing = selectedRing,
                        isFriendsScope = selectedScope == RecordsScope.FRIENDS,
                        isPubLeagueScope = selectedScope == RecordsScope.PUBS,
                        localRecords = records,
                        selectedCharacter = selectedCharacter,
                        savedPubName = savedPubName,
                        palette = palette,
                        lastRecordedAttempt = lastRecordedAttempt,
                        onOpenMyProfile = onOpenMyProfile,
                        onOpenPubTeamPack = {
                            onDismiss()
                            onOpenPubTeamPack()
                        },
                        onOpenLiveCamera = {
                            onDismiss()
                            onOpenLiveCamera()
                        },
                        onSignOut = onSignOutCompetition
                    )
                } else {
                    GlobalCompetitionSignInCard()
                }
            } else {
            // Live run callout strip if currently mid-game
            if (activeRunInProgress) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = BrassGoldDim.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.records_current_run_strip,
                                HighScoreRepository.formatDuration(activeElapsedSeconds),
                                activeHitStreak
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGoldBright
                        )
                        Text(
                            text = stringResource(R.string.records_games_completed, modeRecords.gamesCompleted),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkIvory.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // 2x2 Hero Record Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RecordKpiCard(
                        icon = Icons.Rounded.Timer,
                        label = stringResource(R.string.records_fastest_time),
                        value = modeRecords.bestTimeSeconds?.let { HighScoreRepository.formatDuration(it) } ?: "—",
                        accent = BrassGoldBright,
                        modifier = Modifier.weight(1f)
                    )
                    RecordKpiCard(
                        icon = Icons.Rounded.MyLocation,
                        label = stringResource(R.string.records_fewest_darts),
                        value = modeRecords.bestDarts?.let { "$it" } ?: "—",
                        accent = EmeraldHit,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RecordKpiCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = stringResource(R.string.records_best_hit_streak),
                        value = if (modeRecords.bestHitStreak > 0) "${modeRecords.bestHitStreak}" else "—",
                        accent = Color(0xFFFB923C),
                        modifier = Modifier.weight(1f)
                    )
                    RecordKpiCard(
                        icon = Icons.Rounded.Bolt,
                        label = stringResource(R.string.records_best_clean_streak),
                        value = if (modeRecords.bestCleanLineStreak > 0) "${modeRecords.bestCleanLineStreak}" else "—",
                        accent = ChalkIvory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Top 5 Completed Runs List (or Friendly Empty State)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.records_top_runs_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = BrassGoldBright
                    )
                    Text(
                        text = stringResource(R.string.records_games_completed, modeRecords.gamesCompleted),
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterMuted
                    )
                }

                if (modeRecords.topRuns.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = OcheSurface,
                        border = BorderStroke(1.dp, OcheBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = PewterMuted.copy(alpha = 0.65f),
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = stringResource(R.string.records_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkIvory
                            )
                            Text(
                                text = stringResource(R.string.records_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    modeRecords.topRuns.forEachIndexed { index, run ->
                        TopRunRow(rank = index + 1, run = run)
                    }
                }
            }

            if (hasAnySavedRecords) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = {
                            if (confirmResetArmed) {
                                confirmResetArmed = false
                                onClearAllRecords()
                            } else {
                                confirmResetArmed = true
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_records_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (confirmResetArmed) CrimsonMiss else PewterMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                if (confirmResetArmed) R.string.records_reset_confirm else R.string.records_reset_button
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (confirmResetArmed) CrimsonMiss else PewterMuted
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun RecordsScopeTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) EmeraldHit else OcheSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) OcheObsidian else PewterMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) OcheObsidian else ChalkIvory,
            maxLines = 1
        )
    }
}

@Composable
private fun RecordsModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) BrassGold else OcheSurface)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OcheObsidian else ChalkIvory
        )
    }
}

@Composable
private fun RecordKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, OcheBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = PewterMuted
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = accent
            )
        }
    }
}

@Composable
private fun TopRunRow(
    rank: Int,
    run: CompletedRunEntry
) {
    val isFirst = rank == 1
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isFirst) EmeraldHitDeep.copy(alpha = 0.45f) else OcheSurface,
        border = BorderStroke(1.dp, if (isFirst) EmeraldHit.copy(alpha = 0.75f) else OcheBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isFirst) BrassGold else OcheElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isFirst) OcheObsidian else ChalkIvory
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.records_run_row_darts, run.totalDarts),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isFirst) EmeraldHit else ChalkIvory
                )
                Text(
                    text = stringResource(
                        R.string.records_run_row_meta,
                        HighScoreRepository.formatDuration(run.completionTimeSeconds),
                        run.bestHitStreak,
                        run.accuracyPercent
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            }
            Text(
                text = HighScoreRepository.formatDuration(run.completionTimeSeconds),
                style = MaterialTheme.typography.labelLarge,
                color = BrassGoldBright
            )
        }
    }
}
