package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.competition.FriendCodeHelper
import com.example.competition.GlobalLeaderboardEntry
import com.example.game.HighScoreRecords
import com.example.game.HighScoreRepository
import com.example.game.ModeHighScores
import com.example.game.ThrowCharacter
import com.example.profile.InspectedPlayerShowcase
import com.example.profile.PlayerAvatarIcon
import com.example.profile.PlayerProfile
import com.example.profile.PlayerProfileUiState
import com.example.profile.PlayerProfileViewModel
import com.example.profile.ProfileSaveStatus
import com.example.ui.theme.AppPalette

private val VideoAccentRed = Color(0xFFEF4444)

/**
 * Signed-in or guest modal bottom sheet for viewing and editing the player's own Crossline Profile,
 * circuit personal bests (Doubles & Trebles), and linked YouTube proof videos.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MyPlayerProfileSheet(
    profileViewModel: PlayerProfileViewModel?,
    selectedCharacter: ThrowCharacter,
    selectedAvatarIcon: PlayerAvatarIcon,
    localRecords: HighScoreRecords,
    doublesCloudEntry: GlobalLeaderboardEntry?,
    treblesCloudEntry: GlobalLeaderboardEntry?,
    savedPubName: String,
    palette: AppPalette,
    onSelectAvatarIcon: (PlayerAvatarIcon) -> Unit,
    onProfileSaved: (displayName: String, homePub: String) -> Unit,
    onOpenCompetitionVideos: () -> Unit,
    onOpenLiveCamera: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    val openVideoUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgTop,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("my_player_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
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
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = palette.primaryBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.profile_sheet_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.profile_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_player_profile_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.textMuted
                    )
                }
            }

            if (profileViewModel == null) {
                // Guest Preview Card + Custom Avatar Icon Picker available even before sign-in
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_profile_guest_hero_card"),
                    shape = MaterialTheme.shapes.large,
                    color = palette.surface,
                    border = BorderStroke(1.25.dp, palette.primaryAccent.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerAvatarBadge(
                            avatarIcon = selectedAvatarIcon,
                            character = selectedCharacter,
                            size = 58.dp,
                            borderColor = palette.primaryBright,
                            borderWidth = 2.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.profile_guest_avatar_label),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedCharacter.displayName} • ${selectedAvatarIcon.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryBright
                            )
                        }
                    }
                }
                PlayerAvatarIconPickerSection(
                    selectedAvatarIcon = selectedAvatarIcon,
                    selectedCharacter = selectedCharacter,
                    palette = palette,
                    onSelectAvatarIcon = onSelectAvatarIcon
                )
                GlobalCompetitionSignInCard()
            } else {
                val profileState by profileViewModel.myProfileState.collectAsStateWithLifecycle()
                val saveStatus by profileViewModel.saveStatus.collectAsStateWithLifecycle()
                val loadedProfile = (profileState as? PlayerProfileUiState.Ready)?.profile

                var isEditing by remember { mutableStateOf(false) }
                var nicknameInput by remember { mutableStateOf("") }
                var homePubInput by remember { mutableStateOf("") }
                var locationInput by remember { mutableStateOf("") }
                var dartSetupInput by remember { mutableStateOf("") }
                var bioInput by remember { mutableStateOf("") }

                // Seed editor fields when profile finishes loading or changes outside edit mode
                LaunchedEffect(loadedProfile, profileViewModel.defaultDisplayName, savedPubName, isEditing) {
                    if (!isEditing) {
                        nicknameInput = loadedProfile?.displayName?.takeIf { it.isNotBlank() }
                            ?: doublesCloudEntry?.displayName?.takeIf { it.isNotBlank() }
                            ?: profileViewModel.defaultDisplayName
                        homePubInput = loadedProfile?.homePub?.takeIf { it.isNotBlank() }
                            ?: savedPubName.ifBlank { doublesCloudEntry?.venueName.orEmpty() }
                        locationInput = loadedProfile?.location.orEmpty()
                        dartSetupInput = loadedProfile?.dartSetup.orEmpty()
                        bioInput = loadedProfile?.bio.orEmpty()
                    }
                }

                val effectiveName = loadedProfile?.displayName?.takeIf { it.isNotBlank() }
                    ?: doublesCloudEntry?.displayName?.takeIf { it.isNotBlank() }
                    ?: profileViewModel.defaultDisplayName
                val effectiveHomePub = loadedProfile?.homePub?.takeIf { it.isNotBlank() }
                    ?: savedPubName
                val effectiveLocation = loadedProfile?.location.orEmpty()
                val effectiveDartSetup = loadedProfile?.dartSetup.orEmpty()
                val effectiveBio = loadedProfile?.bio.orEmpty()

                // Hero Oche Identity Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_profile_hero_card"),
                    shape = MaterialTheme.shapes.large,
                    color = palette.surface,
                    border = BorderStroke(1.25.dp, palette.primaryAccent.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayerAvatarBadge(
                                avatarIcon = selectedAvatarIcon,
                                character = selectedCharacter,
                                size = 58.dp,
                                borderColor = palette.primaryBright,
                                borderWidth = 2.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = effectiveName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedCharacter.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primaryBright
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    profileViewModel.clearSaveStatus()
                                    isEditing = !isEditing
                                },
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("toggle_edit_profile_button"),
                                border = BorderStroke(1.dp, palette.primaryAccent)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = palette.primaryBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isEditing) R.string.profile_cancel_edit_button else R.string.profile_edit_button
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primaryBright
                                )
                            }
                        }

                        if (profileState is PlayerProfileUiState.Loading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = palette.primaryBright,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.profile_public_loading_details),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        } else if (!isEditing) {
                            if (effectiveHomePub.isNotBlank() || effectiveLocation.isNotBlank() || effectiveDartSetup.isNotBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (effectiveHomePub.isNotBlank()) {
                                        ProfileInfoChip(
                                            icon = Icons.Rounded.LocalBar,
                                            text = effectiveHomePub,
                                            palette = palette
                                        )
                                    }
                                    if (effectiveLocation.isNotBlank()) {
                                        ProfileInfoChip(
                                            icon = Icons.Rounded.LocationOn,
                                            text = effectiveLocation,
                                            palette = palette
                                        )
                                    }
                                    if (effectiveDartSetup.isNotBlank()) {
                                        ProfileInfoChip(
                                            icon = Icons.Rounded.MyLocation,
                                            text = effectiveDartSetup,
                                            palette = palette
                                        )
                                    }
                                }
                            }
                            Text(
                                text = effectiveBio.ifBlank { stringResource(R.string.profile_empty_details_prompt) },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (effectiveBio.isNotBlank()) {
                                    palette.textPrimary.copy(alpha = 0.9f)
                                } else {
                                    palette.textMuted
                                }
                            )
                        }
                    }
                }

                // Custom Player Avatar Icon Picker (instant local save + live Firestore sync)
                PlayerAvatarIconPickerSection(
                    selectedAvatarIcon = selectedAvatarIcon,
                    selectedCharacter = selectedCharacter,
                    palette = palette,
                    onSelectAvatarIcon = { chosenIcon ->
                        onSelectAvatarIcon(chosenIcon)
                        profileViewModel.updateAvatarIcon(
                            avatarIcon = chosenIcon,
                            character = selectedCharacter,
                            fallbackHomePub = effectiveHomePub
                        )
                    }
                )

                // Inline Profile Editor
                AnimatedVisibility(visible = isEditing) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileTextField(
                                value = nicknameInput,
                                onValueChange = { nicknameInput = it.take(PlayerProfile.MAX_DISPLAY_NAME_LENGTH) },
                                label = stringResource(R.string.profile_nickname_label),
                                placeholder = stringResource(R.string.profile_nickname_hint),
                                maxChars = PlayerProfile.MAX_DISPLAY_NAME_LENGTH,
                                palette = palette,
                                testTag = "profile_nickname_input"
                            )
                            ProfileTextField(
                                value = homePubInput,
                                onValueChange = { homePubInput = it.take(PlayerProfile.MAX_HOME_PUB_LENGTH) },
                                label = stringResource(R.string.profile_home_pub_label),
                                placeholder = stringResource(R.string.profile_home_pub_hint),
                                maxChars = PlayerProfile.MAX_HOME_PUB_LENGTH,
                                palette = palette,
                                testTag = "profile_home_pub_input"
                            )
                            ProfileTextField(
                                value = locationInput,
                                onValueChange = { locationInput = it.take(PlayerProfile.MAX_LOCATION_LENGTH) },
                                label = stringResource(R.string.profile_location_label),
                                placeholder = stringResource(R.string.profile_location_hint),
                                maxChars = PlayerProfile.MAX_LOCATION_LENGTH,
                                palette = palette,
                                testTag = "profile_location_input"
                            )
                            ProfileTextField(
                                value = dartSetupInput,
                                onValueChange = { dartSetupInput = it.take(PlayerProfile.MAX_DART_SETUP_LENGTH) },
                                label = stringResource(R.string.profile_dart_setup_label),
                                placeholder = stringResource(R.string.profile_dart_setup_hint),
                                maxChars = PlayerProfile.MAX_DART_SETUP_LENGTH,
                                palette = palette,
                                testTag = "profile_dart_setup_input"
                            )
                            ProfileTextField(
                                value = bioInput,
                                onValueChange = { bioInput = it.take(PlayerProfile.MAX_BIO_LENGTH) },
                                label = stringResource(R.string.profile_bio_label),
                                placeholder = stringResource(R.string.profile_bio_hint),
                                maxChars = PlayerProfile.MAX_BIO_LENGTH,
                                singleLine = false,
                                maxLines = 3,
                                palette = palette,
                                testTag = "profile_bio_input"
                            )

                            if (saveStatus is ProfileSaveStatus.Error) {
                                Text(
                                    text = (saveStatus as ProfileSaveStatus.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.missColor
                                )
                            }

                            Button(
                                onClick = {
                                    profileViewModel.saveMyProfile(
                                        displayName = nicknameInput,
                                        character = selectedCharacter,
                                        avatarIcon = selectedAvatarIcon,
                                        homePub = homePubInput,
                                        location = locationInput,
                                        dartSetup = dartSetupInput,
                                        bio = bioInput,
                                        onSaved = { draft ->
                                            isEditing = false
                                            onProfileSaved(draft.displayName, draft.homePub)
                                        }
                                    )
                                },
                                enabled = saveStatus !is ProfileSaveStatus.Saving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_player_profile_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = palette.bgBottom
                                )
                            ) {
                                if (saveStatus is ProfileSaveStatus.Saving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.bgBottom,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.profile_saving_button),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.profile_save_button),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (saveStatus is ProfileSaveStatus.Saved && !isEditing) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = palette.hitDeep.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, palette.hitColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.hitColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.profile_saved_banner),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }

                // Doubles & Trebles Circuit Personal Bests
                Text(
                    text = stringResource(R.string.profile_circuit_bests_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primaryBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircuitSummaryCard(
                        ringLabel = stringResource(R.string.ring_doubles),
                        localScores = localRecords.doubles,
                        cloudEntry = doublesCloudEntry,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    CircuitSummaryCard(
                        ringLabel = stringResource(R.string.ring_trebles),
                        localScores = localRecords.trebles,
                        cloudEntry = treblesCloudEntry,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Proof Videos Section
                Text(
                    text = stringResource(R.string.profile_proof_videos_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primaryBright
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val hasDoublesVideo = doublesCloudEntry?.hasVideoProof() == true
                        val hasTreblesVideo = treblesCloudEntry?.hasVideoProof() == true
                        if (hasDoublesVideo) {
                            WatchProofVideoButton(
                                ringLabel = stringResource(R.string.ring_doubles),
                                bestTimeSeconds = doublesCloudEntry!!.bestTimeSeconds,
                                bestDarts = doublesCloudEntry.bestDarts,
                                onClick = { openVideoUrl(doublesCloudEntry.youtubeUrl) }
                            )
                        }
                        if (hasTreblesVideo) {
                            WatchProofVideoButton(
                                ringLabel = stringResource(R.string.ring_trebles),
                                bestTimeSeconds = treblesCloudEntry!!.bestTimeSeconds,
                                bestDarts = treblesCloudEntry.bestDarts,
                                onClick = { openVideoUrl(treblesCloudEntry.youtubeUrl) }
                            )
                        }
                        if (!hasDoublesVideo && !hasTreblesVideo) {
                            Text(
                                text = stringResource(R.string.profile_proof_videos_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenLiveCamera()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_film_live_run_cta"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VideoAccentRed,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.practice_cam_profile_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenCompetitionVideos()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_submit_video_cta"),
                            border = BorderStroke(1.dp, palette.primaryAccent)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = palette.primaryBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.profile_open_competition_videos_cta),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryBright
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Public Player Profile viewer dialog opened when tapping any competitor on the global leaderboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicPlayerProfileDialog(
    showcase: InspectedPlayerShowcase,
    isCurrentUser: Boolean,
    isFriend: Boolean = false,
    palette: AppPalette,
    onWatchVideo: (String) -> Unit,
    onEditMyProfile: (() -> Unit)? = null,
    onToggleFriend: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val character = showcase.effectiveCharacter
    val profile = showcase.profile
    val friendCode = remember(showcase.userId) { FriendCodeHelper.codeForUid(showcase.userId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("public_player_profile_dialog"),
            shape = MaterialTheme.shapes.large,
            color = palette.bgTop,
            border = BorderStroke(1.25.dp, palette.primaryAccent.copy(alpha = 0.75f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarIcon = showcase.effectiveAvatarIcon,
                        character = character,
                        size = 54.dp,
                        borderColor = palette.primaryBright,
                        borderWidth = 2.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = showcase.effectiveDisplayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${character.displayName} • $friendCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primaryBright
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_public_profile_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = palette.textMuted
                        )
                    }
                }

                if (showcase.isLoadingProfile) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = palette.primaryBright,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = stringResource(R.string.profile_public_loading_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                } else {
                    val pubText = showcase.effectiveHomePub
                    val locText = profile?.location.orEmpty()
                    val setupText = profile?.dartSetup.orEmpty()
                    if (pubText.isNotBlank() || locText.isNotBlank() || setupText.isNotBlank()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (pubText.isNotBlank()) {
                                ProfileInfoChip(Icons.Rounded.LocalBar, pubText, palette)
                            }
                            if (locText.isNotBlank()) {
                                ProfileInfoChip(Icons.Rounded.LocationOn, locText, palette)
                            }
                            if (setupText.isNotBlank()) {
                                ProfileInfoChip(Icons.Rounded.MyLocation, setupText, palette)
                            }
                        }
                    }

                    val bioText = profile?.bio.orEmpty()
                    Text(
                        text = bioText.ifBlank { stringResource(R.string.profile_public_no_bio) },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bioText.isNotBlank()) {
                            palette.textPrimary.copy(alpha = 0.9f)
                        } else {
                            palette.textMuted
                        }
                    )
                }

                // Doubles & Trebles Circuit Best Times
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircuitSummaryCard(
                        ringLabel = stringResource(R.string.ring_doubles),
                        localScores = null,
                        cloudEntry = showcase.doublesEntry,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    CircuitSummaryCard(
                        ringLabel = stringResource(R.string.ring_trebles),
                        localScores = null,
                        cloudEntry = showcase.treblesEntry,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Video Proof Watch Actions
                val doublesVideo = showcase.doublesEntry?.takeIf { it.hasVideoProof() }
                val treblesVideo = showcase.treblesEntry?.takeIf { it.hasVideoProof() }
                if (doublesVideo != null) {
                    WatchProofVideoButton(
                        ringLabel = stringResource(R.string.ring_doubles),
                        bestTimeSeconds = doublesVideo.bestTimeSeconds,
                        bestDarts = doublesVideo.bestDarts,
                        onClick = { onWatchVideo(doublesVideo.youtubeUrl) }
                    )
                }
                if (treblesVideo != null) {
                    WatchProofVideoButton(
                        ringLabel = stringResource(R.string.ring_trebles),
                        bestTimeSeconds = treblesVideo.bestTimeSeconds,
                        bestDarts = treblesVideo.bestDarts,
                        onClick = { onWatchVideo(treblesVideo.youtubeUrl) }
                    )
                }

                if (!isCurrentUser && onToggleFriend != null) {
                    if (isFriend) {
                        OutlinedButton(
                            onClick = onToggleFriend,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("public_profile_remove_friend_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonRemove,
                                contentDescription = stringResource(R.string.cd_remove_friend_action),
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.friends_remove_short),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onToggleFriend,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("public_profile_add_friend_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = palette.bgBottom
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = stringResource(R.string.cd_add_friend_action),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.friends_add_short),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isCurrentUser && onEditMyProfile != null) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onEditMyProfile()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.profile_edit_button),
                                color = palette.primaryBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cd_close_sheet),
                            color = palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoChip(
    icon: ImageVector,
    text: String,
    palette: AppPalette
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryBright,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CircuitSummaryCard(
    ringLabel: String,
    localScores: ModeHighScores?,
    cloudEntry: GlobalLeaderboardEntry?,
    palette: AppPalette,
    modifier: Modifier = Modifier
) {
    val bestTimeSeconds = listOfNotNull(
        localScores?.bestTimeSeconds?.takeIf { it > 0L },
        cloudEntry?.bestTimeSeconds?.takeIf { it > 0L }
    ).minOrNull()
    val bestDarts = listOfNotNull(
        localScores?.bestDarts?.toLong()?.takeIf { it >= GlobalLeaderboardEntry.MIN_VALID_DARTS },
        cloudEntry?.bestDarts?.takeIf { it >= GlobalLeaderboardEntry.MIN_VALID_DARTS }
    ).minOrNull()
    val bestStreak = maxOf(
        localScores?.bestHitStreak ?: 0,
        (cloudEntry?.bestHitStreak ?: 0L).toInt()
    )
    val completedRuns = maxOf(
        localScores?.gamesCompleted ?: 0,
        (cloudEntry?.gamesCompleted ?: 0L).toInt()
    )

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = ringLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.primaryBright
            )
            if (bestTimeSeconds == null && bestDarts == null && bestStreak == 0) {
                Text(
                    text = stringResource(R.string.profile_no_completed_circuit),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            } else {
                ProfileStatLine(
                    label = stringResource(R.string.profile_stat_best_time),
                    value = bestTimeSeconds?.let { HighScoreRepository.formatDuration(it) } ?: "—",
                    valueColor = palette.primaryBright,
                    palette = palette
                )
                ProfileStatLine(
                    label = stringResource(R.string.profile_stat_best_darts),
                    value = bestDarts?.let { "${it}d" } ?: "—",
                    valueColor = palette.hitColor,
                    palette = palette
                )
                ProfileStatLine(
                    label = stringResource(R.string.profile_stat_streak),
                    value = if (bestStreak > 0) "$bestStreak" else "—",
                    valueColor = palette.textPrimary,
                    palette = palette
                )
                ProfileStatLine(
                    label = stringResource(R.string.profile_stat_runs),
                    value = "$completedRuns",
                    valueColor = palette.textMuted,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun ProfileStatLine(
    label: String,
    value: String,
    valueColor: Color,
    palette: AppPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun WatchProofVideoButton(
    ringLabel: String,
    bestTimeSeconds: Long,
    bestDarts: Long,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("watch_proof_video_${ringLabel.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = VideoAccentRed,
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${stringResource(R.string.profile_watch_ring_video, ringLabel)} (${HighScoreRepository.formatDuration(bestTimeSeconds)} • ${bestDarts}d)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    maxChars: Int,
    palette: AppPalette,
    testTag: String,
    singleLine: Boolean = true,
    maxLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("$label (${value.length}/$maxChars)") },
        placeholder = { Text(placeholder, color = palette.textMuted.copy(alpha = 0.7f)) },
        singleLine = singleLine,
        maxLines = maxLines,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.primaryAccent,
            unfocusedBorderColor = palette.border,
            focusedLabelColor = palette.primaryBright,
            unfocusedLabelColor = palette.textMuted,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.primaryBright
        )
    )
}
