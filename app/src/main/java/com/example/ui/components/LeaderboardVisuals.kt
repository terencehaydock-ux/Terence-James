package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.competition.CompetitionSortMetric
import com.example.competition.FriendActionStatus
import com.example.competition.FriendCodeHelper
import com.example.competition.FriendConnection
import com.example.competition.FriendDirectoryCandidate
import com.example.competition.GlobalLeaderboardEntry
import com.example.competition.LeaderboardTimeComparator
import com.example.competition.UserPaceSummary
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.ui.theme.AppPalette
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
import com.example.ui.theme.PewterMuted

private val PodiumSilver = Color(0xFFD6DCE5)
private val PodiumBronze = Color(0xFFD9945B)
private val PodiumStreakAmber = Color(0xFFFB923C)

/**
 * Championship Top-3 Podium highlighting the fastest Crossline circuit finishers
 * (Gold #1 elevated in center, Silver #2 on left, Bronze #3 on right) with time deltas vs #1.
 */
@Composable
fun CircuitTimePodium(
    rankedEntries: List<GlobalLeaderboardEntry>,
    selectedRing: TargetRing,
    sortMetric: CompetitionSortMetric,
    isFriendsScope: Boolean,
    currentUserId: String,
    palette: AppPalette,
    onInspectPlayer: (GlobalLeaderboardEntry) -> Unit
) {
    if (rankedEntries.size < 2) return

    val first = rankedEntries[0]
    val second = rankedEntries.getOrNull(1)
    val third = rankedEntries.getOrNull(2)
    val ringLabel = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    ).uppercase()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isFriendsScope) "friends_circuit_podium" else "global_circuit_podium"),
        shape = MaterialTheme.shapes.large,
        color = OcheSurface,
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.primaryDim.copy(alpha = 0.42f),
                            OcheSurface,
                            OcheObsidian.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isFriendsScope) {
                            R.string.leaderboard_podium_title_friends
                        } else {
                            R.string.leaderboard_podium_title_global
                        },
                        ringLabel
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrassGoldBright
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // #2 Silver (Left)
                if (second != null) {
                    PodiumSlotCard(
                        rank = 2,
                        entry = second,
                        leaderEntry = first,
                        sortMetric = sortMetric,
                        isCurrentUser = second.userId == currentUserId,
                        medalColor = PodiumSilver,
                        elevatedCenter = false,
                        onClick = { onInspectPlayer(second) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // #1 Gold (Elevated Center)
                PodiumSlotCard(
                    rank = 1,
                    entry = first,
                    leaderEntry = first,
                    sortMetric = sortMetric,
                    isCurrentUser = first.userId == currentUserId,
                    medalColor = BrassGoldBright,
                    elevatedCenter = true,
                    onClick = { onInspectPlayer(first) },
                    modifier = Modifier.weight(1.14f)
                )

                // #3 Bronze (Right)
                if (third != null) {
                    PodiumSlotCard(
                        rank = 3,
                        entry = third,
                        leaderEntry = first,
                        sortMetric = sortMetric,
                        isCurrentUser = third.userId == currentUserId,
                        medalColor = PodiumBronze,
                        elevatedCenter = false,
                        onClick = { onInspectPlayer(third) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // Balanced empty third podium slot when exactly 2 competitors exist
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PodiumSlotCard(
    rank: Int,
    entry: GlobalLeaderboardEntry,
    leaderEntry: GlobalLeaderboardEntry,
    sortMetric: CompetitionSortMetric,
    isCurrentUser: Boolean,
    medalColor: Color,
    elevatedCenter: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val character = entry.characterOrDefault()
    val primaryText = when (sortMetric) {
        CompetitionSortMetric.FASTEST_TIME -> HighScoreRepository.formatDuration(entry.bestTimeSeconds)
        CompetitionSortMetric.FEWEST_DARTS -> stringResource(R.string.competition_metric_darts, entry.bestDarts)
        CompetitionSortMetric.BEST_STREAK -> stringResource(R.string.competition_metric_streak, entry.bestHitStreak)
    }
    val secondaryText = when (sortMetric) {
        CompetitionSortMetric.FASTEST_TIME -> "${entry.bestDarts}d"
        CompetitionSortMetric.FEWEST_DARTS -> HighScoreRepository.formatDuration(entry.bestTimeSeconds)
        CompetitionSortMetric.BEST_STREAK -> "${entry.bestCleanLineStreak} clean"
    }
    val deltaBadge = when {
        rank == 1 -> stringResource(R.string.competition_leader_badge)
        sortMetric == CompetitionSortMetric.FASTEST_TIME ->
            LeaderboardTimeComparator.formatDeltaBehindLeader(
                entryTimeSeconds = entry.bestTimeSeconds,
                leaderTimeSeconds = leaderEntry.bestTimeSeconds
            ) ?: "TIED"
        sortMetric == CompetitionSortMetric.FEWEST_DARTS -> {
            val diff = (entry.bestDarts - leaderEntry.bestDarts).coerceAtLeast(0L)
            if (diff == 0L) "TIED" else "+${diff}d"
        }
        else -> null
    }
    val metricColor = when (sortMetric) {
        CompetitionSortMetric.FASTEST_TIME -> if (rank == 1) BrassGoldBright else ChalkIvory
        CompetitionSortMetric.FEWEST_DARTS -> if (rank == 1) EmeraldHit else ChalkIvory
        CompetitionSortMetric.BEST_STREAK -> if (rank == 1) PodiumStreakAmber else ChalkIvory
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("podium_slot_$rank"),
        shape = MaterialTheme.shapes.medium,
        color = when {
            isCurrentUser -> EmeraldHitDeep.copy(alpha = 0.62f)
            elevatedCenter -> BrassGoldDim.copy(alpha = 0.5f)
            else -> OcheElevated.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (elevatedCenter || isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) EmeraldHit else medalColor.copy(alpha = 0.8f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 6.dp,
                    vertical = if (elevatedCenter) 11.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                Image(
                    painter = painterResource(id = character.avatarRes),
                    contentDescription = entry.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (elevatedCenter) 48.dp else 38.dp)
                        .clip(CircleShape)
                        .border(2.dp, medalColor, CircleShape)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = medalColor
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = OcheObsidian,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ChalkIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Text(
                text = primaryText,
                style = if (elevatedCenter) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleSmall
                },
                fontWeight = FontWeight.Black,
                color = metricColor,
                maxLines = 1
            )

            Text(
                text = secondaryText,
                style = MaterialTheme.typography.labelSmall,
                color = PewterMuted,
                maxLines = 1
            )

            if (deltaBadge != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (rank == 1) BrassGold.copy(alpha = 0.22f) else OcheObsidian.copy(alpha = 0.7f),
                    border = BorderStroke(
                        0.75.dp,
                        if (rank == 1) BrassGold else OcheBorder
                    )
                ) {
                    Text(
                        text = deltaBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (rank == 1) BrassGoldBright else PewterMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact pace comparison banner showing the signed-in user's exact circuit time standing
 * relative to #1 or the next rival directly ahead.
 */
@Composable
fun YourPaceComparisonBanner(
    paceSummary: UserPaceSummary?,
    selectedRing: TargetRing,
    sortMetric: CompetitionSortMetric,
    isFriendsScope: Boolean
) {
    val scopeWord = stringResource(
        if (isFriendsScope) R.string.records_scope_friends else R.string.records_scope_global
    ).lowercase()
    val ringWord = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    val headlineText = when {
        paceSummary == null -> stringResource(R.string.leaderboard_pace_unranked, ringWord)
        sortMetric == CompetitionSortMetric.FASTEST_TIME -> {
            val formattedTime = HighScoreRepository.formatDuration(paceSummary.userEntry.bestTimeSeconds)
            if (paceSummary.rank == 1) {
                stringResource(
                    R.string.leaderboard_pace_leading_time,
                    scopeWord,
                    formattedTime,
                    paceSummary.userEntry.bestDarts
                )
            } else {
                val target = paceSummary.rivalAheadEntry ?: paceSummary.leaderEntry
                val delta = LeaderboardTimeComparator.formatDeltaBehindLeader(
                    entryTimeSeconds = paceSummary.userEntry.bestTimeSeconds,
                    leaderTimeSeconds = target.bestTimeSeconds
                ) ?: "+0s"
                stringResource(
                    R.string.leaderboard_pace_chasing_rival,
                    paceSummary.rank,
                    paceSummary.totalRanked,
                    formattedTime,
                    delta,
                    target.displayName
                )
            }
        }
        sortMetric == CompetitionSortMetric.FEWEST_DARTS -> {
            val formattedTime = HighScoreRepository.formatDuration(paceSummary.userEntry.bestTimeSeconds)
            if (paceSummary.rank == 1) {
                stringResource(
                    R.string.leaderboard_pace_leading_darts,
                    scopeWord,
                    paceSummary.userEntry.bestDarts,
                    formattedTime
                )
            } else {
                stringResource(
                    R.string.leaderboard_pace_chasing_darts,
                    paceSummary.rank,
                    paceSummary.totalRanked,
                    paceSummary.userEntry.bestDarts,
                    paceSummary.dartsBehindLeader
                )
            }
        }
        else -> stringResource(
            R.string.competition_rank_badge,
            paceSummary.rank,
            paceSummary.totalRanked
        )
    }

    val isLeading = paceSummary?.rank == 1
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("your_pace_comparison_banner"),
        shape = MaterialTheme.shapes.medium,
        color = if (isLeading) EmeraldHitDeep.copy(alpha = 0.55f) else OcheElevated.copy(alpha = 0.72f),
        border = BorderStroke(
            1.dp,
            if (isLeading) EmeraldHit.copy(alpha = 0.8f) else BrassGold.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isLeading) Icons.Rounded.EmojiEvents else Icons.Rounded.Timer,
                contentDescription = null,
                tint = if (isLeading) EmeraldHit else BrassGoldBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = headlineText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLeading) ChalkIvory else BrassGoldBright,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Friends Hub control card shown on the Friends Leaderboard tab:
 * - Displays the user's deterministic Friend Code (`CL-XXXXXX`) with Copy & Share Invite actions
 * - Lets the user add friends by Friend Code, darts nickname, or home pub
 * - Surfaces instant quick-add suggestions from live Global competitors
 */
@Composable
fun FriendsLeaderboardHubCard(
    myFriendCode: String,
    myDisplayName: String,
    myUserId: String,
    myBestTimeSeconds: Long?,
    friendIds: Set<String>,
    globalCandidates: List<FriendDirectoryCandidate>,
    actionStatus: FriendActionStatus,
    palette: AppPalette,
    onAddFriendByQuery: (String, () -> Unit) -> Unit,
    onQuickAddCandidate: (FriendDirectoryCandidate) -> Unit,
    onClearActionStatus: () -> Unit
) {
    val context = LocalContext.current
    var queryInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    val matchingCandidates = remember(queryInput, globalCandidates, friendIds, myUserId) {
        val eligible = globalCandidates.filter { it.userId != myUserId && it.userId !in friendIds }
        val trimmed = queryInput.trim()
        if (trimmed.isEmpty()) {
            eligible.take(4)
        } else {
            eligible.filter { candidate ->
                FriendCodeHelper.matchesQuery(
                    rawQuery = trimmed,
                    userId = candidate.userId,
                    displayName = candidate.displayName,
                    homePub = candidate.homePub
                )
            }.take(4)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friends_leaderboard_hub_card"),
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = palette.primaryBright,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.friends_hub_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )
                    Text(
                        text = stringResource(R.string.friends_hub_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }
            }

            // Shareable Friend Code Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = BrassGoldDim.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.friends_my_code_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = PewterMuted
                        )
                        Text(
                            text = myFriendCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = BrassGoldBright,
                            modifier = Modifier.testTag("my_friend_code_text")
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Crossline Friend Code", myFriendCode))
                                copiedFeedback = true
                            }
                            .testTag("copy_friend_code_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = OcheSurface,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_friend_code),
                                tint = if (copiedFeedback) EmeraldHit else BrassGoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (copiedFeedback) R.string.friends_code_copied else R.string.friends_copy_code_cta
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (copiedFeedback) EmeraldHit else ChalkIvory
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val shareMessage = FriendCodeHelper.buildFriendInviteMessage(
                                    displayName = myDisplayName,
                                    myUid = myUserId,
                                    bestTimeSeconds = myBestTimeSeconds
                                )
                                runCatching {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, null).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                            .testTag("share_friend_code_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldHit,
                        border = BorderStroke(1.dp, EmeraldHit)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share_friend_code),
                                tint = OcheObsidian,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.friends_share_code_cta),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = OcheObsidian
                            )
                        }
                    }
                }
            }

            // Add Friend by Code or Nickname Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = queryInput,
                    onValueChange = {
                        queryInput = it
                        if (actionStatus !is FriendActionStatus.Idle) onClearActionStatus()
                    },
                    label = { Text(stringResource(R.string.friends_add_input_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.friends_add_input_hint),
                            color = PewterMuted.copy(alpha = 0.7f)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_friend_query_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primaryAccent,
                        unfocusedBorderColor = OcheBorder,
                        focusedLabelColor = palette.primaryBright,
                        unfocusedLabelColor = PewterMuted,
                        focusedTextColor = ChalkIvory,
                        unfocusedTextColor = ChalkIvory,
                        cursorColor = palette.primaryBright
                    )
                )

                Button(
                    onClick = {
                        onAddFriendByQuery(queryInput) {
                            queryInput = ""
                        }
                    },
                    enabled = actionStatus !is FriendActionStatus.Working && queryInput.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("add_friend_submit_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = OcheObsidian
                    )
                ) {
                    if (actionStatus is FriendActionStatus.Working) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = OcheObsidian,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(R.string.cd_add_friend_action),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.friends_add_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Status Banner
            AnimatedVisibility(visible = actionStatus is FriendActionStatus.Success || actionStatus is FriendActionStatus.Error) {
                val isError = actionStatus is FriendActionStatus.Error
                val message = when (actionStatus) {
                    is FriendActionStatus.Success -> actionStatus.message
                    is FriendActionStatus.Error -> actionStatus.message
                    else -> ""
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = if (isError) CrimsonMissDeep.copy(alpha = 0.65f) else EmeraldHitDeep.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (isError) CrimsonMiss else EmeraldHit)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = ChalkIvory,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Quick-Add Suggestions from Global Players
            if (matchingCandidates.isNotEmpty() && (friendIds.isEmpty() || queryInput.isNotBlank())) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.friends_quick_add_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright
                    )
                    matchingCandidates.forEach { candidate ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = OcheElevated.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, OcheBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = candidate.character.avatarRes),
                                    contentDescription = candidate.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, candidate.character.dartFlightPrimary, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ChalkIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val bestSummary = candidate.bestDoublesTimeSeconds
                                        ?.let { "D: ${HighScoreRepository.formatDuration(it)}" }
                                        ?: candidate.bestTreblesTimeSeconds?.let { "T: ${HighScoreRepository.formatDuration(it)}" }
                                        ?: candidate.friendCode
                                    Text(
                                        text = "${candidate.friendCode} • $bestSummary",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PewterMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onQuickAddCandidate(candidate) }
                                        .testTag("quick_add_friend_${candidate.userId}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldHitDeep.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, EmeraldHit)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = stringResource(R.string.cd_add_friend_action),
                                            tint = EmeraldHit,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.friends_add_button),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ChalkIvory
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays added friends who have not yet posted a completed 10-line circuit time in the
 * selected ring (`Doubles` or `Trebles`), with a quick remove control.
 */
@Composable
fun UnrankedFriendsSection(
    unrankedFriends: List<FriendConnection>,
    selectedRing: TargetRing,
    onRemoveFriend: (FriendConnection) -> Unit
) {
    if (unrankedFriends.isEmpty()) return

    val ringLabel = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unranked_friends_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.friends_unranked_section_title, ringLabel),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PewterMuted
        )

        unrankedFriends.forEach { friend ->
            val character = friend.characterOrDefault()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = character.avatarRes),
                        contentDescription = friend.friendDisplayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(1.dp, OcheBorder, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = friend.friendDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.friends_unranked_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                    IconButton(
                        onClick = { onRemoveFriend(friend) },
                        modifier = Modifier.testTag("remove_unranked_friend_${friend.friendUserId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_remove_friend_action),
                            tint = PewterMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
