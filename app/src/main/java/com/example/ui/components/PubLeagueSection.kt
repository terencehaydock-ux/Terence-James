package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.competition.GlobalLeaderboardEntry
import com.example.competition.LeaderboardTimeComparator
import com.example.competition.PubLeagueActionStatus
import com.example.competition.PubLeagueRanker
import com.example.competition.PubLeagueRegion
import com.example.competition.PubLeagueStanding
import com.example.competition.PubLeagueSubmission
import com.example.game.HighScoreRepository
import com.example.game.ModeHighScores
import com.example.game.TargetRing
import com.example.practice.RecordedCircuitAttempt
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
import java.util.Locale

private val PubSilver = Color(0xFFD6DCE5)
private val PubBronze = Color(0xFFD9945B)
private val PubVideoRed = Color(0xFFEF4444)

private val FilterableRegions = listOf(
    PubLeagueRegion.NORTH,
    PubLeagueRegion.MIDLANDS,
    PubLeagueRegion.LONDON_SOUTH,
    PubLeagueRegion.SCOTLAND_WALES
)

/**
 * Pub vs. Pub League Board displaying real-time national pub squad rankings streamed live from
 * Firestore `/pub_league_submissions` (merged seamlessly with legacy `IN_A_PUB` leaderboard entries).
 * Full squads (3+ throwers) rank by top-3 average circuit time.
 */
@Composable
fun PubLeagueSection(
    liveSubmissions: List<PubLeagueSubmission> = emptyList(),
    allGlobalEntries: List<GlobalLeaderboardEntry>,
    actionStatus: PubLeagueActionStatus = PubLeagueActionStatus.Idle,
    selectedRing: TargetRing,
    currentUserId: String,
    defaultDisplayName: String = "",
    homePubName: String,
    homeLocation: String = "",
    localModeScores: ModeHighScores = ModeHighScores(),
    lastRecordedAttempt: RecordedCircuitAttempt? = null,
    palette: AppPalette,
    onSubmitPubRun: (
        displayName: String,
        pubName: String,
        town: String,
        region: PubLeagueRegion,
        timeSeconds: Long,
        darts: Long,
        youtubeUrl: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onWithdrawMySubmission: () -> Unit = {},
    onClearActionStatus: () -> Unit = {},
    onInspectPlayer: (GlobalLeaderboardEntry) -> Unit,
    onWatchVideo: (String) -> Unit,
    onOpenMyProfile: () -> Unit,
    onOpenPubTeamPack: () -> Unit,
    onOpenLiveCamera: () -> Unit
) {
    val context = LocalContext.current
    var videoVerifiedOnly by remember { mutableStateOf(false) }
    var selectedRegion by remember { mutableStateOf<PubLeagueRegion?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedPubKey by remember { mutableStateOf<String?>(null) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val modeName = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    val liveUserIds = remember(liveSubmissions) {
        liveSubmissions.mapTo(HashSet()) { it.userId }
    }
    val myLiveSubmission = remember(liveSubmissions, currentUserId) {
        liveSubmissions.firstOrNull { it.userId == currentUserId }
    }

    val allNationalStandings = remember(liveSubmissions, allGlobalEntries, currentUserId, videoVerifiedOnly) {
        PubLeagueRanker.buildPubStandingsFromSources(
            liveSubmissions = liveSubmissions,
            legacyGlobalEntries = allGlobalEntries,
            currentUserId = currentUserId,
            videoVerifiedOnly = videoVerifiedOnly
        )
    }

    val standings = remember(
        liveSubmissions,
        allGlobalEntries,
        currentUserId,
        videoVerifiedOnly,
        selectedRegion,
        searchQuery
    ) {
        PubLeagueRanker.buildPubStandingsFromSources(
            liveSubmissions = liveSubmissions,
            legacyGlobalEntries = allGlobalEntries,
            currentUserId = currentUserId,
            videoVerifiedOnly = videoVerifiedOnly,
            regionFilter = selectedRegion,
            searchQuery = searchQuery
        )
    }

    val myPubStanding = remember(allNationalStandings, currentUserId, homePubName) {
        PubLeagueRanker.findUserPubStanding(
            standings = allNationalStandings,
            currentUserId = currentUserId,
            homePubName = homePubName
        )
    }

    val sharePubInvite: (String, Long?, Int) -> Unit = { pubName, avgSecs, needed ->
        runCatching {
            val msg = PubLeagueRanker.buildPubRecruitInviteMessage(
                pubName = pubName,
                avgTimeSeconds = avgSecs,
                playersNeeded = needed
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Join $pubName on Crossline Darts Pub League")
                putExtra(Intent.EXTRA_TEXT, msg)
            }
            context.startActivity(
                Intent.createChooser(intent, "Invite Pub Darts Mates").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    if (showSubmitDialog) {
        PubSquadSubmissionDialog(
            selectedRing = selectedRing,
            defaultDisplayName = defaultDisplayName,
            defaultPubName = homePubName,
            defaultLocation = homeLocation,
            existingSubmission = myLiveSubmission,
            localModeScores = localModeScores,
            lastRecordedAttempt = lastRecordedAttempt,
            isSubmitting = actionStatus is PubLeagueActionStatus.Submitting,
            serverError = (actionStatus as? PubLeagueActionStatus.Error)?.message,
            onSubmit = { name, pub, town, region, timeSecs, darts, youtubeUrl ->
                onSubmitPubRun(name, pub, town, region, timeSecs, darts, youtubeUrl) {
                    showSubmitDialog = false
                }
            },
            onWithdraw = {
                onWithdrawMySubmission()
                showSubmitDialog = false
            },
            onDismiss = {
                onClearActionStatus()
                showSubmitDialog = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pub_league_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Firestore Sync Status Bar + Direct Submit Pub Run CTA
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pub_league_live_sync_bar"),
            shape = MaterialTheme.shapes.medium,
            color = OcheSurface,
            border = BorderStroke(1.dp, EmeraldHit.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldHit)
                        )
                        Text(
                            text = stringResource(
                                R.string.pub_league_live_sync_badge,
                                allNationalStandings.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = EmeraldHit
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.pub_league_live_submissions_count,
                            liveSubmissions.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }

                Button(
                    onClick = {
                        onClearActionStatus()
                        showSubmitDialog = true
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pub_league_submit_run_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldHit,
                        contentColor = OcheObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (myLiveSubmission != null) {
                                R.string.pub_league_update_run_cta
                            } else {
                                R.string.pub_league_submit_run_cta
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Action Feedback Banner (Success / Error)
        when (actionStatus) {
            is PubLeagueActionStatus.Success -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_league_status_success"),
                    shape = MaterialTheme.shapes.small,
                    color = EmeraldHitDeep.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, EmeraldHit)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldHit,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = actionStatus.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkIvory,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearActionStatus,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_status),
                                tint = PewterMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            is PubLeagueActionStatus.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_league_status_error"),
                    shape = MaterialTheme.shapes.small,
                    color = CrimsonMissDeep.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, CrimsonMiss)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonMiss,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = actionStatus.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkIvory,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearActionStatus,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_status),
                                tint = PewterMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            else -> Unit
        }

        // Your Pub Status Hero Card
        if (myPubStanding != null) {
            val leaderPub = allNationalStandings.firstOrNull()
            val deltaBehind = if (leaderPub != null && myPubStanding.rank > 1) {
                LeaderboardTimeComparator.formatDeltaBehindLeader(
                    entryTimeSeconds = myPubStanding.avgTimeSeconds,
                    leaderTimeSeconds = leaderPub.avgTimeSeconds
                )
            } else {
                null
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("your_pub_standing_banner"),
                shape = MaterialTheme.shapes.medium,
                color = EmeraldHitDeep.copy(alpha = 0.45f),
                border = BorderStroke(1.25.dp, EmeraldHit.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalBar,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = myPubStanding.pubName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ChalkIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SquadStatusPill(
                            isFullSquad = myPubStanding.isFullSquad,
                            scoringCount = myPubStanding.scoringMembers.size
                        )
                    }

                    Text(
                        text = if (myPubStanding.rank == 1 || leaderPub == null || deltaBehind == null) {
                            stringResource(
                                R.string.pub_league_your_rank_leading,
                                modeName,
                                HighScoreRepository.formatDuration(myPubStanding.avgTimeSeconds)
                            )
                        } else {
                            stringResource(
                                R.string.pub_league_your_rank_chasing,
                                myPubStanding.rank,
                                allNationalStandings.size,
                                HighScoreRepository.formatDuration(myPubStanding.avgTimeSeconds),
                                deltaBehind,
                                leaderPub.pubName
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BrassGoldBright
                    )

                    if (!myPubStanding.isFullSquad) {
                        Text(
                            text = stringResource(
                                R.string.pub_league_need_teammates_note,
                                myPubStanding.playersNeededForFullSquad
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkIvory.copy(alpha = 0.85f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                sharePubInvite(
                                    myPubStanding.pubName,
                                    myPubStanding.avgTimeSeconds,
                                    myPubStanding.playersNeededForFullSquad
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pub_league_invite_mates_button"),
                            border = BorderStroke(1.dp, EmeraldHit)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = EmeraldHit,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.pub_league_invite_mates_cta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ChalkIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onOpenPubTeamPack,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pub_league_open_10_pack_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = OcheObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.pub_league_get_10_pack_cta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // Prompt to post a pub run or set Home Pub
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pub_league_register_prompt_card"),
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalBar,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.pub_league_no_pub_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChalkIvory
                        )
                    }
                    Text(
                        text = stringResource(R.string.pub_league_no_pub_desc, modeName),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenMyProfile,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pub_league_set_home_pub_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = OcheObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.pub_league_set_home_pub_cta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenPubTeamPack,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pub_league_pack_cta_button"),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.75f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.pub_league_get_10_pack_cta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // UK Region Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("pub_league_region_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PubFilterPill(
                label = stringResource(R.string.pub_league_region_all),
                selected = selectedRegion == null,
                testTag = "pub_region_all",
                onClick = { selectedRegion = null }
            )
            FilterableRegions.forEach { region ->
                PubFilterPill(
                    label = region.displayName,
                    selected = selectedRegion == region,
                    testTag = "pub_region_${region.name.lowercase()}",
                    onClick = { selectedRegion = if (selectedRegion == region) null else region }
                )
            }
        }

        // Pub / Town Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(50) },
            placeholder = {
                Text(
                    text = stringResource(R.string.pub_league_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = PewterMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.testTag("pub_league_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_pub_search),
                            tint = PewterMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrassGoldBright,
                unfocusedBorderColor = OcheBorder,
                focusedTextColor = ChalkIvory,
                unfocusedTextColor = ChalkIvory,
                cursorColor = BrassGoldBright,
                focusedContainerColor = OcheSurface,
                unfocusedContainerColor = OcheSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pub_league_search_input")
        )

        // Video Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PubFilterPill(
                label = stringResource(R.string.competition_filter_all_runs),
                selected = !videoVerifiedOnly,
                testTag = "pub_league_filter_all",
                modifier = Modifier.weight(1f),
                onClick = { videoVerifiedOnly = false }
            )
            PubFilterPill(
                label = stringResource(R.string.competition_filter_video_only),
                selected = videoVerifiedOnly,
                testTag = "pub_league_filter_video",
                modifier = Modifier.weight(1f),
                onClick = { videoVerifiedOnly = true }
            )
        }

        if (standings.isEmpty()) {
            val isFilteredEmpty = allNationalStandings.isNotEmpty() &&
                (selectedRegion != null || searchQuery.isNotBlank())
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isFilteredEmpty) Icons.Rounded.Search else Icons.Rounded.LocalBar,
                        contentDescription = null,
                        tint = BrassGoldBright.copy(alpha = 0.75f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = if (isFilteredEmpty) {
                            stringResource(R.string.pub_league_no_filter_matches_title)
                        } else {
                            stringResource(R.string.pub_league_empty_title, modeName)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isFilteredEmpty) {
                            stringResource(R.string.pub_league_no_filter_matches_desc)
                        } else {
                            stringResource(R.string.pub_league_empty_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (isFilteredEmpty) {
                        OutlinedButton(
                            onClick = {
                                selectedRegion = null
                                searchQuery = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pub_league_reset_filters_button"),
                            border = BorderStroke(1.dp, BrassGold)
                        ) {
                            Text(
                                text = stringResource(R.string.pub_league_clear_filters_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onClearActionStatus()
                                    showSubmitDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pub_league_empty_submit_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldHit,
                                    contentColor = OcheObsidian
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.pub_league_submit_run_cta),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = onOpenLiveCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pub_league_empty_record_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PubVideoRed,
                                    contentColor = ChalkIvory
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.pub_league_record_pub_run_cta),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Top 3 Pubs Podium (when 2+ pubs match)
            if (standings.size >= 2) {
                PubLeaguePodium(
                    topPubs = standings.take(3),
                    modeName = modeName,
                    myPubKey = myPubStanding?.pubKey,
                    onSelectPub = { pubKey ->
                        expandedPubKey = if (expandedPubKey == pubKey) null else pubKey
                    }
                )
            }

            // Full Expandable Pub Standings List
            val leaderAvgTime = allNationalStandings.firstOrNull()?.avgTimeSeconds
                ?: standings.first().avgTimeSeconds
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pub_league_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = PewterMuted
                )

                standings.forEach { standing ->
                    val isExpanded = expandedPubKey == standing.pubKey
                    val isMyPub = myPubStanding?.pubKey == standing.pubKey
                    val deltaBehind = if (standing.rank > 1) {
                        LeaderboardTimeComparator.formatDeltaBehindLeader(
                            entryTimeSeconds = standing.avgTimeSeconds,
                            leaderTimeSeconds = leaderAvgTime
                        )
                    } else {
                        null
                    }
                    PubStandingRowCard(
                        standing = standing,
                        isMyPub = isMyPub,
                        isExpanded = isExpanded,
                        deltaBehindLeader = deltaBehind,
                        liveUserIds = liveUserIds,
                        onToggleExpand = {
                            expandedPubKey = if (isExpanded) null else standing.pubKey
                        },
                        onInspectPlayer = onInspectPlayer,
                        onWatchVideo = onWatchVideo
                    )
                }
            }
        }
    }
}

@Composable
private fun PubLeaguePodium(
    topPubs: List<PubLeagueStanding>,
    modeName: String,
    myPubKey: String?,
    onSelectPub: (String) -> Unit
) {
    val first = topPubs.getOrNull(0)
    val second = topPubs.getOrNull(1)
    val third = topPubs.getOrNull(2)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pub_league_podium"),
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.pub_league_podium_title, modeName.uppercase(Locale.getDefault())),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = BrassGoldBright
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    PubPodiumSlot(
                        standing = second,
                        medalColor = PubSilver,
                        isMyPub = second.pubKey == myPubKey,
                        elevated = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPub(second.pubKey) }
                    )
                }
                if (first != null) {
                    PubPodiumSlot(
                        standing = first,
                        medalColor = BrassGoldBright,
                        isMyPub = first.pubKey == myPubKey,
                        elevated = true,
                        modifier = Modifier.weight(1.15f),
                        onClick = { onSelectPub(first.pubKey) }
                    )
                }
                if (third != null) {
                    PubPodiumSlot(
                        standing = third,
                        medalColor = PubBronze,
                        isMyPub = third.pubKey == myPubKey,
                        elevated = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPub(third.pubKey) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PubPodiumSlot(
    standing: PubLeagueStanding,
    medalColor: Color,
    isMyPub: Boolean,
    elevated: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (elevated) BrassGoldDim.copy(alpha = 0.45f) else OcheElevated,
        border = BorderStroke(
            width = if (elevated || isMyPub) 1.5.dp else 1.dp,
            color = if (isMyPub) EmeraldHit else medalColor.copy(alpha = 0.75f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (elevated) 12.dp else 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(medalColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${standing.rank}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = OcheObsidian
                )
            }
            Text(
                text = standing.pubName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isMyPub) EmeraldHit else ChalkIvory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = HighScoreRepository.formatDuration(standing.avgTimeSeconds),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = medalColor
            )
            Text(
                text = "${standing.playerCount}p • ${String.format(Locale.US, "%.0fd", standing.avgDarts)}",
                style = MaterialTheme.typography.labelSmall,
                color = PewterMuted
            )
        }
    }
}

@Composable
private fun PubStandingRowCard(
    standing: PubLeagueStanding,
    isMyPub: Boolean,
    isExpanded: Boolean,
    deltaBehindLeader: String?,
    liveUserIds: Set<String>,
    onToggleExpand: () -> Unit,
    onInspectPlayer: (GlobalLeaderboardEntry) -> Unit,
    onWatchVideo: (String) -> Unit
) {
    val rankBg = when (standing.rank) {
        1 -> BrassGold
        2 -> PubSilver
        3 -> PubBronze
        else -> OcheElevated
    }
    val rankTextColor = if (standing.rank <= 3) OcheObsidian else ChalkIvory
    val locationSubtitle = remember(standing.town, standing.region) {
        listOfNotNull(
            standing.town.takeIf { it.isNotBlank() },
            standing.region.shortLabel.takeIf { standing.region != PubLeagueRegion.OTHER }
        ).joinToString(" • ")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pub_league_row_${standing.rank}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isMyPub) EmeraldHitDeep.copy(alpha = 0.4f) else OcheSurface,
        border = BorderStroke(
            width = if (isMyPub || standing.rank == 1) 1.25.dp else 1.dp,
            color = when {
                isMyPub -> EmeraldHit.copy(alpha = 0.85f)
                standing.rank == 1 -> BrassGold.copy(alpha = 0.8f)
                else -> OcheBorder
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(rankBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${standing.rank}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = rankTextColor
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = standing.pubName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMyPub) EmeraldHit else ChalkIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isMyPub) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = EmeraldHit
                            ) {
                                Text(
                                    text = stringResource(R.string.pub_league_your_pub_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = OcheObsidian,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (locationSubtitle.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = PewterMuted,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = locationSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = PewterMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SquadStatusPill(
                            isFullSquad = standing.isFullSquad,
                            scoringCount = standing.scoringMembers.size
                        )
                        Text(
                            text = stringResource(
                                R.string.pub_league_row_meta,
                                standing.playerCount,
                                standing.fastestPlayerName,
                                HighScoreRepository.formatDuration(standing.fastestTimeSeconds)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = PewterMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = HighScoreRepository.formatDuration(standing.avgTimeSeconds),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (standing.rank == 1) BrassGoldBright else ChalkIvory
                    )
                    Text(
                        text = deltaBehindLeader ?: stringResource(R.string.pub_league_avg_time_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (deltaBehindLeader != null) PewterMuted else BrassGoldBright
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.cd_expand_pub_roster),
                    tint = PewterMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Expandable Pub Squad Roster + Top-3 Formula Strip
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OcheObsidian.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = OcheBorder.copy(alpha = 0.6f))

                    if (standing.scoringMembers.isNotEmpty()) {
                        val timesSum = standing.scoringMembers.joinToString(" + ") {
                            HighScoreRepository.formatDuration(it.bestTimeSeconds)
                        }
                        val formulaText = "($timesSum) ÷ ${standing.scoringMembers.size} = ${
                            HighScoreRepository.formatDuration(standing.avgTimeSeconds)
                        }"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = BrassGoldDim.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = stringResource(R.string.pub_league_top3_formula_label, formulaText),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.pub_league_roster_scoring_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterMuted
                    )

                    standing.squadMembers.forEachIndexed { idx, member ->
                        val isScoringMember = idx < PubLeagueRanker.OFFICIAL_SQUAD_SIZE
                        val isLiveSynced = member.userId in liveUserIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onInspectPlayer(member) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = member.characterOrDefault().avatarRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(
                                        1.dp,
                                        if (isScoringMember) BrassGoldBright else OcheBorder,
                                        CircleShape
                                    )
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ChalkIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isScoringMember) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = BrassGoldBright,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    if (isLiveSynced) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = EmeraldHitDeep,
                                            border = BorderStroke(0.75.dp, EmeraldHit)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.pub_league_live_member_tag),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Black,
                                                color = EmeraldHit,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${member.bestDarts} darts • ${member.bestAccuracyPercent}% hit • ${member.gamesCompleted} run(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PewterMuted
                                )
                            }

                            if (member.hasVideoProof()) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onWatchVideo(member.youtubeUrl) },
                                    shape = RoundedCornerShape(50),
                                    color = PubVideoRed.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, PubVideoRed)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = ChalkIvory,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.competition_watch_youtube_cta),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ChalkIvory
                                        )
                                    }
                                }
                            }

                            Text(
                                text = HighScoreRepository.formatDuration(member.bestTimeSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isScoringMember) BrassGoldBright else ChalkIvory
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SquadStatusPill(
    isFullSquad: Boolean,
    scoringCount: Int
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isFullSquad) EmeraldHitDeep else BrassGoldDim.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (isFullSquad) EmeraldHit else BrassGold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = if (isFullSquad) EmeraldHit else BrassGoldBright,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = if (isFullSquad) {
                    stringResource(R.string.pub_league_full_squad_badge)
                } else {
                    stringResource(R.string.pub_league_building_squad_badge, scoringCount)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isFullSquad) EmeraldHit else BrassGoldBright
            )
        }
    }
}

@Composable
private fun PubFilterPill(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = if (selected) BrassGoldDim.copy(alpha = 0.65f) else OcheSurface,
        border = BorderStroke(1.dp, if (selected) BrassGoldBright else OcheBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) BrassGoldBright else PewterMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
