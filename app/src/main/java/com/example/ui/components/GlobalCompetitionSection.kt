package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.competition.ChallengeVenueType
import com.example.competition.CloudSyncStatus
import com.example.competition.CompetitionRanker
import com.example.competition.CompetitionSortMetric
import com.example.competition.FriendActionStatus
import com.example.competition.FriendDirectoryCandidate
import com.example.competition.FriendsUiState
import com.example.competition.FriendsViewModel
import com.example.competition.GlobalLeaderboardEntry
import com.example.competition.GlobalLeaderboardViewModel
import com.example.competition.LeaderboardTimeComparator
import com.example.competition.LeaderboardUiState
import com.example.competition.PubLeagueActionStatus
import com.example.competition.PubLeagueRegion
import com.example.competition.PubLeagueUiState
import com.example.competition.PubLeagueViewModel
import com.example.competition.Top8QuarterFinalMatch
import com.example.competition.YouTubeUrlHelper
import com.example.competition.onGoogleSignInClicked
import com.example.game.HighScoreRecords
import com.example.game.HighScoreRepository
import com.example.game.ModeHighScores
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.practice.RecordedCircuitAttempt
import com.example.profile.PlayerProfileUiState
import com.example.profile.PlayerProfileViewModel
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

private val SilverMedal = Color(0xFFD6DCE5)
private val BronzeMedal = Color(0xFFD9945B)
private val FlameOrange = Color(0xFFFB923C)
private val YouTubeRed = Color(0xFFEF4444)
private val YouTubeRedDeep = Color(0xFF451212)

private enum class CompetitionSubView {
    STANDINGS,
    TOP_8_BRACKET
}

/**
 * Unauthenticated gate for the Global Competition tab.
 * Uses Jetpack Credential Manager with GetSignInWithGoogleOption.
 */
@Composable
fun GlobalCompetitionSignInCard(
    onSignedIn: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("competition_sign_in_card"),
        shape = MaterialTheme.shapes.large,
        color = OcheSurface,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BrassGoldDim.copy(alpha = 0.7f))
                    .border(1.5.dp, BrassGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = stringResource(R.string.competition_sign_in_title),
                style = MaterialTheme.typography.headlineSmall,
                color = ChalkIvory,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.competition_sign_in_desc),
                style = MaterialTheme.typography.bodySmall,
                color = PewterMuted,
                textAlign = TextAlign.Center
            )

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = CrimsonMissDeep.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, CrimsonMiss.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ChalkIvory,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    errorMessage = null
                    isSigningIn = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isSigningIn = false
                            onSignedIn()
                        },
                        onAuthError = { msg ->
                            isSigningIn = false
                            errorMessage = msg
                        },
                        onAuthCancelled = {
                            isSigningIn = false
                        }
                    )
                },
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("google_sign_in_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = OcheObsidian
                )
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = OcheObsidian,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.competition_signing_in),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.competition_sign_in_cta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Authenticated global competition view backed by live Firestore snapshots,
 * featuring YouTube Video Challenge submissions (At Home / In a Pub) and the
 * Monthly Top 8 Live Finals Tournament qualification bracket.
 */
@Composable
fun GlobalCompetitionLeaderboard(
    leaderboardViewModel: GlobalLeaderboardViewModel,
    pubLeagueViewModel: PubLeagueViewModel? = null,
    friendsViewModel: FriendsViewModel? = null,
    profileViewModel: PlayerProfileViewModel?,
    selectedRing: TargetRing,
    isFriendsScope: Boolean = false,
    isPubLeagueScope: Boolean = false,
    localRecords: HighScoreRecords,
    selectedCharacter: ThrowCharacter,
    savedPubName: String = "",
    palette: AppPalette = AppPalette.CLASSIC_BRASS,
    lastRecordedAttempt: RecordedCircuitAttempt? = null,
    onOpenMyProfile: () -> Unit = {},
    onOpenPubTeamPack: () -> Unit = {},
    onOpenLiveCamera: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val doublesState by leaderboardViewModel.doublesLeaderboard.collectAsStateWithLifecycle()
    val treblesState by leaderboardViewModel.treblesLeaderboard.collectAsStateWithLifecycle()
    val syncStatus by leaderboardViewModel.syncStatus.collectAsStateWithLifecycle()
    val pubDoublesState = pubLeagueViewModel?.doublesSubmissions?.collectAsStateWithLifecycle()?.value
    val pubTreblesState = pubLeagueViewModel?.treblesSubmissions?.collectAsStateWithLifecycle()?.value
    val pubActionStatus = pubLeagueViewModel?.actionStatus?.collectAsStateWithLifecycle()?.value
        ?: PubLeagueActionStatus.Idle
    val friendsState = friendsViewModel?.friendsState?.collectAsStateWithLifecycle()?.value
    val friendActionStatus = friendsViewModel?.actionStatus?.collectAsStateWithLifecycle()?.value
        ?: FriendActionStatus.Idle
    val myProfileState = profileViewModel?.myProfileState?.collectAsStateWithLifecycle()?.value
    val inspectedPlayer = profileViewModel?.inspectedPlayer?.collectAsStateWithLifecycle()?.value
    val myCustomProfile = (myProfileState as? PlayerProfileUiState.Ready)?.profile

    val friendsList = (friendsState as? FriendsUiState.Ready)?.friends.orEmpty()
    val friendIds = remember(friendsList) { friendsList.mapTo(HashSet()) { it.friendUserId } }

    var sortMetric by remember { mutableStateOf(CompetitionSortMetric.FASTEST_TIME) }
    var subView by remember { mutableStateOf(CompetitionSubView.STANDINGS) }
    var videoVerifiedOnly by remember { mutableStateOf(false) }
    var showVideoSubmitDialog by remember { mutableStateOf(false) }
    var confirmWithdrawArmed by remember { mutableStateOf(false) }

    val activeState = if (selectedRing == TargetRing.DOUBLES) doublesState else treblesState
    val allGlobalEntriesForRing = (activeState as? LeaderboardUiState.Success)?.entries.orEmpty()

    val globalDirectoryCandidates = remember(doublesState, treblesState) {
        val doubles = (doublesState as? LeaderboardUiState.Success)?.entries.orEmpty()
        val trebles = (treblesState as? LeaderboardUiState.Success)?.entries.orEmpty()
        val byUser = LinkedHashMap<String, FriendDirectoryCandidate>()
        doubles.forEach { entry ->
            byUser[entry.userId] = FriendDirectoryCandidate(
                userId = entry.userId,
                displayName = entry.displayName,
                character = entry.characterOrDefault(),
                homePub = entry.venueName,
                bestDoublesTimeSeconds = entry.bestTimeSeconds.takeIf { it > 0L },
                bestTreblesTimeSeconds = null
            )
        }
        trebles.forEach { entry ->
            val existing = byUser[entry.userId]
            if (existing == null) {
                byUser[entry.userId] = FriendDirectoryCandidate(
                    userId = entry.userId,
                    displayName = entry.displayName,
                    character = entry.characterOrDefault(),
                    homePub = entry.venueName,
                    bestDoublesTimeSeconds = null,
                    bestTreblesTimeSeconds = entry.bestTimeSeconds.takeIf { it > 0L }
                )
            } else {
                byUser[entry.userId] = existing.copy(
                    bestTreblesTimeSeconds = entry.bestTimeSeconds.takeIf { it > 0L },
                    homePub = existing.homePub.ifBlank { entry.venueName }
                )
            }
        }
        byUser.values.toList()
    }

    val friendsSnapshot = remember(
        allGlobalEntriesForRing,
        friendsList,
        leaderboardViewModel.currentUserId,
        sortMetric,
        videoVerifiedOnly
    ) {
        LeaderboardTimeComparator.buildFriendsSnapshot(
            allGlobalEntries = allGlobalEntriesForRing,
            friends = friendsList,
            currentUserId = leaderboardViewModel.currentUserId,
            sortMetric = sortMetric,
            videoVerifiedOnly = videoVerifiedOnly
        )
    }

    val rankedEntries = remember(
        isFriendsScope,
        friendsSnapshot,
        activeState,
        sortMetric,
        videoVerifiedOnly
    ) {
        if (isFriendsScope) {
            friendsSnapshot.rankedEntries
        } else {
            when (activeState) {
                is LeaderboardUiState.Success -> CompetitionRanker.rankEntries(
                    entries = activeState.entries,
                    sortBy = sortMetric,
                    videoVerifiedOnly = videoVerifiedOnly
                )
                else -> emptyList()
            }
        }
    }
    val paceSummary = remember(rankedEntries, leaderboardViewModel.currentUserId) {
        LeaderboardTimeComparator.buildUserPaceSummary(
            rankedEntries = rankedEntries,
            currentUserId = leaderboardViewModel.currentUserId
        )
    }
    val top8SeedEntries = remember(activeState, sortMetric) {
        when (activeState) {
            is LeaderboardUiState.Success -> CompetitionRanker.rankEntries(
                entries = activeState.entries,
                sortBy = sortMetric,
                videoVerifiedOnly = false
            )
            else -> emptyList()
        }
    }
    val top8Bracket = remember(top8SeedEntries) {
        CompetitionRanker.buildMonthlyTop8Bracket(top8SeedEntries)
    }
    val currentUserEntry = remember(activeState, leaderboardViewModel.currentUserId) {
        (activeState as? LeaderboardUiState.Success)
            ?.entries
            ?.firstOrNull { it.userId == leaderboardViewModel.currentUserId }
    }
    val userRank = remember(rankedEntries, leaderboardViewModel.currentUserId) {
        CompetitionRanker.rankForUser(rankedEntries, leaderboardViewModel.currentUserId)
    }
    val userHasEntryOnBoard = currentUserEntry != null
    val effectiveMyName = myCustomProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUserEntry?.displayName?.takeIf { it.isNotBlank() }
        ?: leaderboardViewModel.displayName

    val openYouTubeUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val openInspectForEntry: (GlobalLeaderboardEntry) -> Unit = { entry ->
        val allDoubles = (doublesState as? LeaderboardUiState.Success)?.entries.orEmpty()
        val allTrebles = (treblesState as? LeaderboardUiState.Success)?.entries.orEmpty()
        profileViewModel?.inspectPlayer(
            userId = entry.userId,
            fallbackDisplayName = entry.displayName,
            fallbackCharacter = entry.characterOrDefault(),
            doublesEntry = allDoubles.firstOrNull { it.userId == entry.userId },
            treblesEntry = allTrebles.firstOrNull { it.userId == entry.userId }
        )
    }

    if (inspectedPlayer != null) {
        val inspectedIsCurrentUser = inspectedPlayer.userId == leaderboardViewModel.currentUserId
        val inspectedIsFriend = inspectedPlayer.userId in friendIds
        PublicPlayerProfileDialog(
            showcase = inspectedPlayer,
            isCurrentUser = inspectedIsCurrentUser,
            isFriend = inspectedIsFriend,
            palette = palette,
            onWatchVideo = openYouTubeUrl,
            onEditMyProfile = onOpenMyProfile,
            onToggleFriend = if (!inspectedIsCurrentUser && friendsViewModel != null) {
                {
                    if (inspectedIsFriend) {
                        friendsViewModel.removeFriend(
                            friendUserId = inspectedPlayer.userId,
                            friendDisplayName = inspectedPlayer.effectiveDisplayName
                        )
                    } else {
                        friendsViewModel.addFriend(
                            friendUserId = inspectedPlayer.userId,
                            friendDisplayName = inspectedPlayer.effectiveDisplayName,
                            friendCharacter = inspectedPlayer.effectiveCharacter
                        )
                    }
                }
            } else {
                null
            },
            onDismiss = { profileViewModel?.dismissInspectedPlayer() }
        )
    }

    if (showVideoSubmitDialog) {
        SubmitVideoChallengeDialog(
            selectedRing = selectedRing,
            defaultDisplayName = myCustomProfile?.displayName?.takeIf { it.isNotBlank() }
                ?: currentUserEntry?.displayName?.takeIf { it.isNotBlank() }
                ?: leaderboardViewModel.displayName,
            existingEntry = currentUserEntry,
            localModeScores = localRecords.forRing(selectedRing),
            lastRecordedAttempt = lastRecordedAttempt?.takeIf { it.targetRing == selectedRing },
            isSubmitting = syncStatus is CloudSyncStatus.Syncing,
            errorMessage = (syncStatus as? CloudSyncStatus.Error)?.message,
            onOpenYouTubeApp = {
                openYouTubeUrl("https://www.youtube.com/upload")
            },
            onDismiss = { showVideoSubmitDialog = false },
            onSubmit = { customName, youtubeUrl, venueType, venueName, darts, timeSeconds ->
                leaderboardViewModel.submitVideoChallenge(
                    ring = selectedRing,
                    customDisplayName = customName,
                    youtubeUrlInput = youtubeUrl,
                    venueType = venueType,
                    venueName = venueName,
                    challengeDarts = darts,
                    challengeTimeSeconds = timeSeconds,
                    character = selectedCharacter,
                    localScores = localRecords.forRing(selectedRing),
                    onSuccess = { showVideoSubmitDialog = false }
                )
                if (venueType == ChallengeVenueType.IN_A_PUB && venueName.isNotBlank()) {
                    val locHint = myCustomProfile?.location.orEmpty()
                    pubLeagueViewModel?.submitPubRun(
                        ring = selectedRing,
                        displayName = customName,
                        character = selectedCharacter,
                        pubName = venueName,
                        town = locHint,
                        region = PubLeagueRegion.inferFromLocation(locHint.ifBlank { venueName }),
                        timeSeconds = timeSeconds,
                        darts = darts.toLong(),
                        youtubeUrlInput = youtubeUrl
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_competition_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Competitor Profile + Live Rank + Sync + Sign Out
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = BrassGoldDim.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = selectedCharacter.avatarRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BrassGoldBright, CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.competition_signed_in_as,
                            myCustomProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: currentUserEntry?.displayName?.takeIf { it.isNotBlank() }
                                ?: leaderboardViewModel.displayName
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = ChalkIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (userRank != null) {
                                stringResource(R.string.competition_rank_badge, userRank, rankedEntries.size)
                            } else {
                                stringResource(R.string.competition_unranked_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright
                        )

                        // Edit Player Profile pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(OcheSurface.copy(alpha = 0.8f))
                                .clickable(onClick = onOpenMyProfile)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("competition_edit_profile_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_open_profile),
                                tint = BrassGoldBright,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = stringResource(R.string.profile_tap_to_view_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright
                            )
                        }

                        // Cloud sync pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(OcheSurface.copy(alpha = 0.75f))
                                .clickable(enabled = syncStatus !is CloudSyncStatus.Syncing) {
                                    leaderboardViewModel.syncAllLocalRecords(
                                        records = localRecords,
                                        character = selectedCharacter,
                                        registeredPubName = myCustomProfile?.homePub.orEmpty(),
                                        displayNameOverride = myCustomProfile?.displayName
                                    )
                                }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("sync_competition_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when (syncStatus) {
                                    CloudSyncStatus.Synced -> Icons.Rounded.CloudDone
                                    else -> Icons.Rounded.CloudSync
                                },
                                contentDescription = null,
                                tint = when (syncStatus) {
                                    CloudSyncStatus.Synced -> EmeraldHit
                                    is CloudSyncStatus.Error -> CrimsonMiss
                                    else -> PewterMuted
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when (syncStatus) {
                                    CloudSyncStatus.Syncing -> stringResource(R.string.competition_sync_syncing)
                                    CloudSyncStatus.Synced -> stringResource(R.string.competition_sync_synced)
                                    else -> stringResource(R.string.competition_sync_now)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (syncStatus) {
                                    CloudSyncStatus.Synced -> EmeraldHit
                                    is CloudSyncStatus.Error -> CrimsonMiss
                                    else -> ChalkIvory
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("competition_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = PewterMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (isPubLeagueScope) {
            val activePubState = if (selectedRing == TargetRing.DOUBLES) pubDoublesState else pubTreblesState
            val livePubSubmissions = (activePubState as? PubLeagueUiState.Success)?.submissions.orEmpty()
            val bothLoading = activeState is LeaderboardUiState.Loading &&
                (activePubState == null || activePubState is PubLeagueUiState.Loading)
            val bothErrored = activeState is LeaderboardUiState.Error &&
                (activePubState == null || activePubState is PubLeagueUiState.Error)

            when {
                bothLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = BrassGoldBright,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                bothErrored -> {
                    val errorMsg = (activePubState as? PubLeagueUiState.Error)?.message
                        ?: (activeState as? LeaderboardUiState.Error)?.message
                        ?: ""
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = CrimsonMissDeep.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CrimsonMiss.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonMiss,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.competition_error_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkIvory
                            )
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    PubLeagueSection(
                        liveSubmissions = livePubSubmissions,
                        allGlobalEntries = allGlobalEntriesForRing,
                        actionStatus = pubActionStatus,
                        selectedRing = selectedRing,
                        currentUserId = leaderboardViewModel.currentUserId,
                        defaultDisplayName = effectiveMyName,
                        homePubName = myCustomProfile?.homePub?.takeIf { it.isNotBlank() } ?: savedPubName,
                        homeLocation = myCustomProfile?.location.orEmpty(),
                        localModeScores = localRecords.forRing(selectedRing),
                        lastRecordedAttempt = lastRecordedAttempt,
                        palette = palette,
                        onSubmitPubRun = { name, pub, town, region, timeSecs, darts, youtubeUrl, onDone ->
                            pubLeagueViewModel?.submitPubRun(
                                ring = selectedRing,
                                displayName = name,
                                character = selectedCharacter,
                                pubName = pub,
                                town = town,
                                region = region,
                                timeSeconds = timeSecs,
                                darts = darts,
                                youtubeUrlInput = youtubeUrl,
                                onSuccess = { onDone() }
                            )
                        },
                        onWithdrawMySubmission = {
                            pubLeagueViewModel?.withdrawMySubmission(selectedRing)
                        },
                        onClearActionStatus = {
                            pubLeagueViewModel?.clearActionStatus()
                        },
                        onInspectPlayer = openInspectForEntry,
                        onWatchVideo = openYouTubeUrl,
                        onOpenMyProfile = onOpenMyProfile,
                        onOpenPubTeamPack = onOpenPubTeamPack,
                        onOpenLiveCamera = onOpenLiveCamera
                    )
                }
            }
        } else {
        if (isFriendsScope && friendsViewModel != null) {
            // Friends Hub: My Friend Code (Copy & Share) + Add by Code/Nickname + Quick Add
            FriendsLeaderboardHubCard(
                myFriendCode = friendsViewModel.myFriendCode,
                myDisplayName = effectiveMyName,
                myUserId = leaderboardViewModel.currentUserId,
                myBestTimeSeconds = currentUserEntry?.bestTimeSeconds?.takeIf { it > 0L }
                    ?: localRecords.forRing(selectedRing).bestTimeSeconds,
                friendIds = friendIds,
                globalCandidates = globalDirectoryCandidates,
                actionStatus = friendActionStatus,
                palette = palette,
                onAddFriendByQuery = { query, onAdded ->
                    friendsViewModel.addFriendBySearchOrCode(
                        rawQuery = query,
                        globalCandidates = globalDirectoryCandidates,
                        onAdded = onAdded
                    )
                },
                onQuickAddCandidate = { candidate ->
                    friendsViewModel.addFriend(
                        friendUserId = candidate.userId,
                        friendDisplayName = candidate.displayName,
                        friendCharacter = candidate.character
                    )
                },
                onClearActionStatus = friendsViewModel::clearActionStatus
            )
        } else {
            // Viral YouTube Video Challenge & Monthly Top 8 Live Finals Hero Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_top8_video_challenge_card"),
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.75f))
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
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = YouTubeRed
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = ChalkIvory,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.competition_top8_banner_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ChalkIvory
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.competition_top8_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )

                    Text(
                        text = stringResource(R.string.competition_top8_banner_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )

                    Button(
                        onClick = onOpenLiveCamera,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("competition_record_circuit_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YouTubeRed,
                            contentColor = ChalkIvory
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.competition_record_circuit_video_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showVideoSubmitDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("open_video_challenge_button"),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.75f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = ChalkIvory,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (currentUserEntry?.hasVideoProof() == true) {
                                    R.string.competition_update_video_cta
                                } else {
                                    R.string.competition_submit_video_cta
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ChalkIvory
                        )
                    }
                }
            }

            // View Switcher: Standings | Top 8 Live Bracket
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricFilterChip(
                    icon = Icons.Rounded.EmojiEvents,
                    label = stringResource(R.string.competition_view_standings),
                    selected = subView == CompetitionSubView.STANDINGS,
                    testTag = "competition_tab_standings",
                    modifier = Modifier.weight(1f),
                    onClick = { subView = CompetitionSubView.STANDINGS }
                )
                MetricFilterChip(
                    icon = Icons.Rounded.AccountTree,
                    label = stringResource(R.string.competition_view_top8_bracket),
                    selected = subView == CompetitionSubView.TOP_8_BRACKET,
                    testTag = "competition_tab_top8_bracket",
                    modifier = Modifier.weight(1f),
                    onClick = { subView = CompetitionSubView.TOP_8_BRACKET }
                )
            }
        }

        if (syncStatus is CloudSyncStatus.Error && !showVideoSubmitDialog) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = CrimsonMissDeep.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, CrimsonMiss.copy(alpha = 0.6f))
            ) {
                Text(
                    text = (syncStatus as CloudSyncStatus.Error).message,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkIvory,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Metric Sort Switcher: Fastest Time (default) | Fewest Darts | Best Streak
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricFilterChip(
                icon = Icons.Rounded.Timer,
                label = stringResource(R.string.competition_sort_time),
                selected = sortMetric == CompetitionSortMetric.FASTEST_TIME,
                testTag = "sort_fastest_time",
                modifier = Modifier.weight(1f),
                onClick = { sortMetric = CompetitionSortMetric.FASTEST_TIME }
            )
            MetricFilterChip(
                icon = Icons.Rounded.MyLocation,
                label = stringResource(R.string.competition_sort_darts),
                selected = sortMetric == CompetitionSortMetric.FEWEST_DARTS,
                testTag = "sort_fewest_darts",
                modifier = Modifier.weight(1f),
                onClick = { sortMetric = CompetitionSortMetric.FEWEST_DARTS }
            )
            MetricFilterChip(
                icon = Icons.Rounded.LocalFireDepartment,
                label = stringResource(R.string.competition_sort_streak),
                selected = sortMetric == CompetitionSortMetric.BEST_STREAK,
                testTag = "sort_best_streak",
                modifier = Modifier.weight(1f),
                onClick = { sortMetric = CompetitionSortMetric.BEST_STREAK }
            )
        }

        if (subView == CompetitionSubView.STANDINGS) {
            // Filter Toggle: All Ranked vs YouTube Proof Only
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricFilterChip(
                    icon = Icons.Rounded.Public,
                    label = stringResource(R.string.competition_filter_all_runs),
                    selected = !videoVerifiedOnly,
                    testTag = "filter_all_runs",
                    modifier = Modifier.weight(1f),
                    onClick = { videoVerifiedOnly = false }
                )
                MetricFilterChip(
                    icon = Icons.Rounded.Videocam,
                    label = stringResource(R.string.competition_filter_video_only),
                    selected = videoVerifiedOnly,
                    testTag = "filter_video_only",
                    modifier = Modifier.weight(1f),
                    onClick = { videoVerifiedOnly = true }
                )
            }
        }

        // Leaderboard / Bracket Body
        when (activeState) {
            LeaderboardUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = BrassGoldBright,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            is LeaderboardUiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = CrimsonMissDeep.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, CrimsonMiss.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonMiss,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = stringResource(R.string.competition_error_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkIvory
                        )
                        Text(
                            text = activeState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is LeaderboardUiState.Success -> {
                if (!isFriendsScope && subView == CompetitionSubView.TOP_8_BRACKET) {
                    MonthlyTop8BracketSection(
                        selectedRing = selectedRing,
                        sortMetric = sortMetric,
                        matches = top8Bracket,
                        currentUserId = leaderboardViewModel.currentUserId,
                        onWatchVideo = openYouTubeUrl,
                        onSubmitVideoClick = { showVideoSubmitDialog = true }
                    )
                } else {
                    YourPaceComparisonBanner(
                        paceSummary = paceSummary,
                        selectedRing = selectedRing,
                        sortMetric = sortMetric,
                        isFriendsScope = isFriendsScope
                    )

                    if (rankedEntries.size >= 2) {
                        CircuitTimePodium(
                            rankedEntries = rankedEntries,
                            selectedRing = selectedRing,
                            sortMetric = sortMetric,
                            isFriendsScope = isFriendsScope,
                            currentUserId = leaderboardViewModel.currentUserId,
                            palette = palette,
                            onInspectPlayer = openInspectForEntry
                        )
                    }

                    if (rankedEntries.isEmpty()) {
                        val modeName = stringResource(
                            if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = OcheSurface,
                            border = BorderStroke(1.dp, OcheBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFriendsScope) Icons.Rounded.Group else Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = BrassGold.copy(alpha = 0.75f),
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isFriendsScope && friendIds.isEmpty()) {
                                            R.string.friends_empty_title
                                        } else {
                                            R.string.competition_empty_title
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChalkIvory
                                )
                                Text(
                                    text = when {
                                        isFriendsScope && friendIds.isEmpty() ->
                                            stringResource(R.string.friends_empty_desc)
                                        sortMetric == CompetitionSortMetric.BEST_STREAK ->
                                            stringResource(R.string.competition_empty_streak_desc, modeName)
                                        else ->
                                            stringResource(R.string.competition_empty_desc, modeName)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PewterMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val leaderEntry = rankedEntries.firstOrNull()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rankedEntries.forEachIndexed { index, entry ->
                                val rank = index + 1
                                val isEntryCurrentUser = entry.userId == leaderboardViewModel.currentUserId
                                val isEntryFriend = entry.userId in friendIds
                                GlobalRankRow(
                                    rank = rank,
                                    entry = entry,
                                    leaderEntry = leaderEntry,
                                    sortMetric = sortMetric,
                                    isCurrentUser = isEntryCurrentUser,
                                    isFriendsScope = isFriendsScope,
                                    isFriend = isEntryFriend,
                                    onInspectPlayer = { openInspectForEntry(entry) },
                                    onToggleFriend = if (!isEntryCurrentUser && friendsViewModel != null) {
                                        {
                                            if (isEntryFriend) {
                                                friendsViewModel.removeFriend(entry.userId, entry.displayName)
                                            } else {
                                                friendsViewModel.addFriend(
                                                    friendUserId = entry.userId,
                                                    friendDisplayName = entry.displayName,
                                                    friendCharacter = entry.characterOrDefault()
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    onWatchVideo = openYouTubeUrl
                                )
                                if (!isFriendsScope &&
                                    rank == GlobalLeaderboardEntry.TOP_QUALIFIER_COUNT &&
                                    rankedEntries.size > GlobalLeaderboardEntry.TOP_QUALIFIER_COUNT
                                ) {
                                    Text(
                                        text = stringResource(R.string.competition_top8_cutoff_divider),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassGoldBright,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (isFriendsScope && friendIds.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = OcheSurface,
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = stringResource(R.string.friends_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PewterMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    if (isFriendsScope && friendsViewModel != null && friendsSnapshot.unrankedFriends.isNotEmpty()) {
                        UnrankedFriendsSection(
                            unrankedFriends = friendsSnapshot.unrankedFriends,
                            selectedRing = selectedRing,
                            onRemoveFriend = { friend ->
                                friendsViewModel.removeFriend(friend.friendUserId, friend.friendDisplayName)
                            }
                        )
                    }
                }
            }
        }
        }

        if (userHasEntryOnBoard) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = {
                        if (confirmWithdrawArmed) {
                            confirmWithdrawArmed = false
                            leaderboardViewModel.withdrawMyScores()
                        } else {
                            confirmWithdrawArmed = true
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("withdraw_global_score_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = if (confirmWithdrawArmed) CrimsonMiss else PewterMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (confirmWithdrawArmed) {
                                R.string.competition_withdraw_confirm
                            } else {
                                R.string.competition_withdraw_button
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (confirmWithdrawArmed) CrimsonMiss else PewterMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricFilterChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = if (selected) EmeraldHitDeep.copy(alpha = 0.8f) else OcheSurface,
        border = BorderStroke(1.dp, if (selected) EmeraldHit else OcheBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) EmeraldHit else PewterMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) ChalkIvory else PewterMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlobalRankRow(
    rank: Int,
    entry: GlobalLeaderboardEntry,
    leaderEntry: GlobalLeaderboardEntry?,
    sortMetric: CompetitionSortMetric,
    isCurrentUser: Boolean,
    isFriendsScope: Boolean,
    isFriend: Boolean,
    onInspectPlayer: () -> Unit,
    onToggleFriend: (() -> Unit)?,
    onWatchVideo: (String) -> Unit
) {
    val isTop8Qualifier = !isFriendsScope && rank <= GlobalLeaderboardEntry.TOP_QUALIFIER_COUNT
    val badgeBg = when (rank) {
        1 -> BrassGold
        2 -> SilverMedal
        3 -> BronzeMedal
        else -> OcheElevated
    }
    val badgeFg = if (rank <= 3) OcheObsidian else ChalkIvory
    val rowBg = when {
        isCurrentUser -> EmeraldHitDeep.copy(alpha = 0.48f)
        rank == 1 -> BrassGoldDim.copy(alpha = 0.32f)
        else -> OcheSurface
    }
    val rowBorder = when {
        isCurrentUser -> EmeraldHit.copy(alpha = 0.8f)
        rank == 1 -> BrassGold.copy(alpha = 0.75f)
        isTop8Qualifier -> BrassGold.copy(alpha = 0.45f)
        else -> OcheBorder
    }

    val character = entry.characterOrDefault()
    val venueType = entry.venueTypeOrDefault()
    val primaryMetricText = when (sortMetric) {
        CompetitionSortMetric.FEWEST_DARTS -> stringResource(R.string.competition_metric_darts, entry.bestDarts)
        CompetitionSortMetric.FASTEST_TIME -> HighScoreRepository.formatDuration(entry.bestTimeSeconds)
        CompetitionSortMetric.BEST_STREAK -> stringResource(R.string.competition_metric_streak, entry.bestHitStreak)
    }
    val primaryAccent = when (sortMetric) {
        CompetitionSortMetric.FEWEST_DARTS -> EmeraldHit
        CompetitionSortMetric.FASTEST_TIME -> BrassGoldBright
        CompetitionSortMetric.BEST_STREAK -> FlameOrange
    }
    val deltaText = when {
        rank == 1 -> stringResource(R.string.competition_leader_badge)
        leaderEntry != null && sortMetric == CompetitionSortMetric.FASTEST_TIME ->
            LeaderboardTimeComparator.formatDeltaBehindLeader(
                entryTimeSeconds = entry.bestTimeSeconds,
                leaderTimeSeconds = leaderEntry.bestTimeSeconds
            )
        leaderEntry != null && sortMetric == CompetitionSortMetric.FEWEST_DARTS -> {
            val diff = (entry.bestDarts - leaderEntry.bestDarts).coerceAtLeast(0L)
            if (diff > 0L) "+${diff}d" else null
        }
        else -> null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onInspectPlayer)
            .testTag("leaderboard_row_$rank"),
        shape = MaterialTheme.shapes.medium,
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }

                Image(
                    painter = painterResource(id = character.avatarRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(1.dp, character.dartFlightPrimary, CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrentUser) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = EmeraldHit
                            ) {
                                Text(
                                    text = stringResource(R.string.competition_you_tag),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OcheObsidian,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (isFriend && !isFriendsScope) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = EmeraldHitDeep,
                                border = BorderStroke(0.5.dp, EmeraldHit)
                            ) {
                                Text(
                                    text = stringResource(R.string.friends_tag_friend),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldHit,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isTop8Qualifier) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BrassGoldDim,
                                border = BorderStroke(0.5.dp, BrassGold)
                            ) {
                                Text(
                                    text = stringResource(R.string.competition_top8_qualifier_tag),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGoldBright,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (entry.hasCompletedRun()) {
                            stringResource(
                                R.string.competition_row_meta_full,
                                HighScoreRepository.formatDuration(entry.bestTimeSeconds),
                                entry.bestDarts,
                                entry.bestHitStreak,
                                entry.bestAccuracyPercent
                            )
                        } else {
                            stringResource(
                                R.string.competition_row_meta_streak,
                                entry.bestCleanLineStreak,
                                entry.gamesCompleted
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = primaryMetricText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.cd_open_profile),
                            tint = PewterMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (deltaText != null) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (rank == 1) BrassGoldBright else PewterMuted
                        )
                    }
                }
            }

            // Venue badge (At Home / In a Pub) + Watch YouTube Challenge + Add/Remove Friend pill
            if (venueType != ChallengeVenueType.NONE || entry.hasVideoProof() || onToggleFriend != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (venueType != ChallengeVenueType.NONE) {
                        val baseVenueLabel = stringResource(
                            if (venueType == ChallengeVenueType.IN_A_PUB) {
                                R.string.competition_venue_pub_badge
                            } else {
                                R.string.competition_venue_home_badge
                            }
                        )
                        val fullVenueText = if (entry.venueName.isNotBlank()) {
                            stringResource(
                                R.string.competition_venue_badge_with_name,
                                baseVenueLabel,
                                entry.venueName
                            )
                        } else {
                            baseVenueLabel
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = if (venueType == ChallengeVenueType.IN_A_PUB) {
                                    Icons.Rounded.LocalBar
                                } else {
                                    Icons.Rounded.Home
                                },
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = fullVenueText,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalkIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onToggleFriend != null) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onToggleFriend)
                                    .testTag("toggle_friend_button_$rank"),
                                shape = RoundedCornerShape(50),
                                color = if (isFriend) EmeraldHitDeep.copy(alpha = 0.7f) else OcheElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isFriend) EmeraldHit else BrassGold.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFriend) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                        contentDescription = stringResource(
                                            if (isFriend) R.string.cd_remove_friend_action else R.string.cd_add_friend_action
                                        ),
                                        tint = if (isFriend) EmeraldHit else BrassGoldBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isFriend) R.string.friends_tag_friend else R.string.friends_add_short
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFriend) EmeraldHit else ChalkIvory
                                    )
                                }
                            }
                        }

                        if (entry.hasVideoProof()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onWatchVideo(entry.youtubeUrl) }
                                    .testTag("watch_youtube_button_$rank"),
                                shape = RoundedCornerShape(50),
                                color = YouTubeRedDeep,
                                border = BorderStroke(1.dp, YouTubeRed)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = ChalkIvory,
                                        modifier = Modifier.size(14.dp)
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
                    }
                }
            }
        }
    }
}

/**
 * Interactive Monthly Top 8 Live Finals Tournament Bracket (#1 vs #8, #4 vs #5, #2 vs #7, #3 vs #6).
 */
@Composable
private fun MonthlyTop8BracketSection(
    selectedRing: TargetRing,
    sortMetric: CompetitionSortMetric,
    matches: List<Top8QuarterFinalMatch>,
    currentUserId: String,
    onWatchVideo: (String) -> Unit,
    onSubmitVideoClick: () -> Unit
) {
    val modeName = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_top8_bracket_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = BrassGoldDim.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.competition_bracket_header_title, modeName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright
                )
                Text(
                    text = stringResource(R.string.competition_bracket_header_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkIvory
                )
            }
        }

        Text(
            text = stringResource(R.string.competition_bracket_qf_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PewterMuted
        )

        matches.forEach { match ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top8_match_QF${match.matchNumber}"),
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "QF${match.matchNumber} • SEED #${match.highSeedRank} VS SEED #${match.lowSeedRank}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright
                    )

                    BracketSeedRow(
                        seedRank = match.highSeedRank,
                        player = match.highSeedPlayer,
                        sortMetric = sortMetric,
                        isCurrentUser = match.highSeedPlayer?.userId == currentUserId,
                        onWatchVideo = onWatchVideo,
                        onClaimSpot = onSubmitVideoClick
                    )

                    HorizontalDivider(color = OcheBorder.copy(alpha = 0.6f))

                    BracketSeedRow(
                        seedRank = match.lowSeedRank,
                        player = match.lowSeedPlayer,
                        sortMetric = sortMetric,
                        isCurrentUser = match.lowSeedPlayer?.userId == currentUserId,
                        onWatchVideo = onWatchVideo,
                        onClaimSpot = onSubmitVideoClick
                    )
                }
            }
        }

        // Semi-Finals & Live Grand Final Path Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = EmeraldHitDeep.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, EmeraldHit.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.competition_bracket_sf_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )
                }
                Text(
                    text = stringResource(R.string.competition_bracket_sf_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            }
        }
    }
}

@Composable
private fun BracketSeedRow(
    seedRank: Int,
    player: GlobalLeaderboardEntry?,
    sortMetric: CompetitionSortMetric,
    isCurrentUser: Boolean,
    onWatchVideo: (String) -> Unit,
    onClaimSpot: () -> Unit
) {
    if (player == null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClaimSpot)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(OcheElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$seedRank",
                    style = MaterialTheme.typography.labelSmall,
                    color = PewterMuted
                )
            }
            Text(
                text = stringResource(R.string.competition_bracket_open_seed),
                style = MaterialTheme.typography.bodySmall,
                color = PewterMuted,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        val metricText = when (sortMetric) {
            CompetitionSortMetric.FEWEST_DARTS -> stringResource(R.string.competition_metric_darts, player.bestDarts)
            CompetitionSortMetric.FASTEST_TIME -> HighScoreRepository.formatDuration(player.bestTimeSeconds)
            CompetitionSortMetric.BEST_STREAK -> stringResource(R.string.competition_metric_streak, player.bestHitStreak)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (seedRank <= 3) BrassGold else OcheElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$seedRank",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (seedRank <= 3) OcheObsidian else ChalkIvory
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrentUser) EmeraldHit else ChalkIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (player.venueName.isNotBlank()) {
                        Text(
                            text = "• ${player.venueName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PewterMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (player.hasVideoProof()) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onWatchVideo(player.youtubeUrl) },
                    shape = RoundedCornerShape(50),
                    color = YouTubeRedDeep,
                    border = BorderStroke(1.dp, YouTubeRed)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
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
                text = metricText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BrassGoldBright
            )
        }
    }
}

/**
 * Dialog for submitting a player's YouTube Challenge Video URL, display name,
 * venue type (At Home / In a Pub), venue name, darts, and completion time.
 */
@Composable
private fun SubmitVideoChallengeDialog(
    selectedRing: TargetRing,
    defaultDisplayName: String,
    existingEntry: GlobalLeaderboardEntry?,
    localModeScores: ModeHighScores,
    lastRecordedAttempt: RecordedCircuitAttempt? = null,
    isSubmitting: Boolean,
    errorMessage: String?,
    onOpenYouTubeApp: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        customDisplayName: String,
        youtubeUrlInput: String,
        venueType: ChallengeVenueType,
        venueName: String,
        darts: Int,
        timeSeconds: Long
    ) -> Unit
) {
    val modeName = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    val initialDarts = when {
        lastRecordedAttempt != null -> lastRecordedAttempt.dartsForSubmission
        (localModeScores.bestDarts ?: 0) > 0 -> localModeScores.bestDarts!!
        (existingEntry?.bestDarts ?: 0L) > 0L -> existingEntry!!.bestDarts.toInt()
        else -> 42
    }
    val initialTime = when {
        lastRecordedAttempt != null -> lastRecordedAttempt.bestTimeForSubmissionSeconds
        (localModeScores.bestTimeSeconds ?: 0L) > 0L -> localModeScores.bestTimeSeconds!!
        (existingEntry?.bestTimeSeconds ?: 0L) > 0L -> existingEntry!!.bestTimeSeconds
        else -> 150L
    }

    var displayName by remember { mutableStateOf(defaultDisplayName) }
    var venueType by remember {
        mutableStateOf(
            existingEntry?.venueTypeOrDefault()?.takeIf { it != ChallengeVenueType.NONE }
                ?: ChallengeVenueType.IN_A_PUB
        )
    }
    var venueName by remember { mutableStateOf(existingEntry?.venueName.orEmpty()) }
    var dartsInput by remember { mutableStateOf(initialDarts.toString()) }
    var timeInput by remember { mutableStateOf(initialTime.toString()) }
    var youtubeUrlInput by remember { mutableStateOf(existingEntry?.youtubeUrl.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!isSubmitting) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("submit_video_challenge_dialog"),
            shape = MaterialTheme.shapes.large,
            color = OcheObsidian,
            border = BorderStroke(1.5.dp, BrassGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = YouTubeRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.competition_video_dialog_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )
                }

                Text(
                    text = stringResource(R.string.competition_video_dialog_subtitle, modeName),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )

                // Helper button to open YouTube Upload
                OutlinedButton(
                    onClick = onOpenYouTubeApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("open_youtube_upload_button"),
                    border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.75f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        tint = YouTubeRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.competition_video_open_youtube_upload),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChalkIvory
                    )
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(40) },
                    label = { Text(stringResource(R.string.competition_video_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_challenge_name_input")
                )

                Text(
                    text = stringResource(R.string.competition_video_venue_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChalkIvory
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricFilterChip(
                        icon = Icons.Rounded.Home,
                        label = stringResource(R.string.competition_video_venue_home),
                        selected = venueType == ChallengeVenueType.AT_HOME,
                        testTag = "venue_at_home_chip",
                        modifier = Modifier.weight(1f),
                        onClick = { venueType = ChallengeVenueType.AT_HOME }
                    )
                    MetricFilterChip(
                        icon = Icons.Rounded.LocalBar,
                        label = stringResource(R.string.competition_video_venue_pub),
                        selected = venueType == ChallengeVenueType.IN_A_PUB,
                        testTag = "venue_in_pub_chip",
                        modifier = Modifier.weight(1f),
                        onClick = { venueType = ChallengeVenueType.IN_A_PUB }
                    )
                }

                OutlinedTextField(
                    value = venueName,
                    onValueChange = { venueName = it.take(60) },
                    label = { Text(stringResource(R.string.competition_video_venue_name_label)) },
                    placeholder = { Text(stringResource(R.string.competition_video_venue_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_challenge_venue_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dartsInput,
                        onValueChange = { dartsInput = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(stringResource(R.string.competition_video_darts_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_challenge_darts_input")
                    )
                    OutlinedTextField(
                        value = timeInput,
                        onValueChange = { timeInput = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text(stringResource(R.string.competition_video_time_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_challenge_time_input")
                    )
                }

                OutlinedTextField(
                    value = youtubeUrlInput,
                    onValueChange = {
                        youtubeUrlInput = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.competition_video_url_label)) },
                    placeholder = { Text(stringResource(R.string.competition_video_url_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_challenge_youtube_url_input")
                )

                val activeError = validationError ?: errorMessage
                if (!activeError.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = CrimsonMissDeep.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, CrimsonMiss)
                    ) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkIvory,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.competition_video_cancel_cta),
                            color = PewterMuted
                        )
                    }

                    Button(
                        onClick = {
                            val normalizedUrl = YouTubeUrlHelper.normalizeYouTubeUrl(youtubeUrlInput)
                            val parsedDarts = dartsInput.toIntOrNull() ?: 0
                            val parsedTime = timeInput.toLongOrNull() ?: 0L
                            when {
                                normalizedUrl.isNullOrEmpty() || !YouTubeUrlHelper.isValidYouTubeUrl(normalizedUrl) -> {
                                    validationError = "Please paste a valid YouTube video or Shorts URL (e.g. https://youtu.be/...)."
                                }
                                parsedDarts < 30 -> {
                                    validationError = "A full 10-line Crossline run requires at least 30 darts."
                                }
                                parsedTime < 15L -> {
                                    validationError = "Please enter your completion time in seconds (at least 15s)."
                                }
                                else -> {
                                    validationError = null
                                    onSubmit(
                                        displayName,
                                        normalizedUrl,
                                        venueType,
                                        venueName,
                                        parsedDarts,
                                        parsedTime
                                    )
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1.6f)
                            .heightIn(min = 48.dp)
                            .testTag("submit_video_challenge_confirm_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = OcheObsidian
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = OcheObsidian,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.competition_video_submit_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
