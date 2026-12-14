package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.competition.ChallengeVenueType
import com.example.competition.GlobalLeaderboardViewModel
import com.example.competition.YouTubeUrlHelper
import com.example.competition.onGoogleSignInClicked
import com.example.game.HighScoreRecords
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.practice.RecordedCircuitAttempt
import com.example.ui.theme.AppPalette

private val SubmitCardScrim = Color(0xFF090D14)
private val ShareAccentRed = Color(0xFFEF4444)

/**
 * Post-recording review & leaderboard submission overlay shown after CameraX saves a circuit video.
 * Allows instant clip playback, sharing/uploading to YouTube, and direct submission of the
 * player's recorded attempt and best time to the Global & Friends leaderboards.
 */
@Composable
fun RecordedAttemptSubmitCard(
    attempt: RecordedCircuitAttempt,
    defaultDisplayName: String,
    homePubName: String,
    selectedCharacter: ThrowCharacter,
    localRecords: HighScoreRecords,
    leaderboardViewModel: GlobalLeaderboardViewModel?,
    palette: AppPalette,
    onWatchClip: () -> Unit,
    onShareVideo: () -> Unit,
    onViewLeaderboards: () -> Unit,
    onRecordAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val ringName = stringResource(
        if (attempt.targetRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    var displayName by remember(defaultDisplayName) {
        mutableStateOf(defaultDisplayName.ifBlank { selectedCharacter.displayName })
    }
    var venueType by remember(homePubName) {
        mutableStateOf(
            if (homePubName.isNotBlank()) ChallengeVenueType.IN_A_PUB else ChallengeVenueType.AT_HOME
        )
    }
    var venueName by remember(homePubName) { mutableStateOf(homePubName) }
    var timeSecondsInput by remember(attempt) {
        mutableStateOf(attempt.bestTimeForSubmissionSeconds.toString())
    }
    var dartsInput by remember(attempt) {
        mutableStateOf(attempt.dartsForSubmission.toString())
    }
    var youtubeUrlInput by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var submittedSuccess by remember { mutableStateOf(false) }
    var submittedTimeSeconds by remember { mutableStateOf(attempt.bestTimeForSubmissionSeconds) }
    var submittedDarts by remember { mutableStateOf(attempt.dartsForSubmission) }

    val hasDistinctBestAndAttemptTime =
        attempt.bestTimeForSubmissionSeconds != attempt.attemptTimeSeconds

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SubmitCardScrim.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("practice_cam_saved_card"),
            shape = MaterialTheme.shapes.large,
            color = palette.bgTop,
            border = BorderStroke(1.5.dp, if (submittedSuccess) palette.hitColor else palette.primaryAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Badge + Personal Best pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.hitColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.practice_cam_saved_badge),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.hitColor
                    )
                }

                if (attempt.isPersonalBestTime) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.primaryDim,
                        border = BorderStroke(1.dp, palette.primaryBright)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.primaryBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.practice_cam_new_pb_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = palette.primaryBright
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.practice_cam_saved_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                // Recorded Attempt Stats Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AttemptStatCell(
                            label = stringResource(R.string.stat_line_label),
                            value = "${attempt.completedLines}/10",
                            accent = palette.textPrimary
                        )
                        AttemptStatCell(
                            label = stringResource(R.string.stat_time_label),
                            value = HighScoreRepository.formatDuration(attempt.attemptTimeSeconds),
                            accent = palette.primaryBright
                        )
                        AttemptStatCell(
                            label = stringResource(R.string.profile_stat_best_time),
                            value = HighScoreRepository.formatDuration(attempt.bestTimeForSubmissionSeconds),
                            accent = palette.hitColor
                        )
                        AttemptStatCell(
                            label = stringResource(R.string.stat_darts_label),
                            value = "${attempt.totalDarts.coerceAtLeast(attempt.dartsForSubmission)}",
                            accent = palette.secondaryAccent
                        )
                    }
                }

                // Video Playback & Share Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onWatchClip,
                        enabled = attempt.videoUri != null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_watch_clip_button"),
                        border = BorderStroke(1.dp, palette.primaryAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = palette.primaryBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.practice_cam_watch_clip_cta),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onShareVideo,
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_share_video_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShareAccentRed,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.practice_cam_share_video_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                // Direct Submit With Best Time Section
                if (submittedSuccess) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_cam_submitted_banner"),
                        shape = MaterialTheme.shapes.medium,
                        color = palette.hitDeep.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, palette.hitColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.practice_cam_submitted_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.hitColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(
                                    R.string.practice_cam_submitted_desc,
                                    ringName,
                                    HighScoreRepository.formatDuration(submittedTimeSeconds),
                                    submittedDarts
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onViewLeaderboards,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("practice_cam_view_leaderboards_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = palette.bgBottom
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.practice_cam_view_leaderboards_cta),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (leaderboardViewModel == null) {
                    // Inline Google Sign-In Gate so signed-out players can submit without leaving
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.practice_cam_sign_in_to_submit_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.practice_cam_sign_in_to_submit_desc, ringName),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center
                            )
                            if (submitError != null) {
                                Text(
                                    text = submitError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.missColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Button(
                                onClick = {
                                    submitError = null
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = { isSigningIn = false },
                                        onAuthError = { err ->
                                            isSigningIn = false
                                            submitError = err
                                        },
                                        onAuthCancelled = { isSigningIn = false }
                                    )
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("practice_cam_google_sign_in_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = palette.bgBottom
                                )
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.bgBottom,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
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
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = palette.primaryBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.practice_cam_submit_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryBright
                            )
                        }
                        Text(
                            text = stringResource(R.string.practice_cam_submit_section_desc, ringName),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )

                        // Quick time selector when attempt time differs from personal best
                        if (hasDistinctBestAndAttemptTime) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val usingBest = timeSecondsInput == attempt.bestTimeForSubmissionSeconds.toString()
                                TimePresetChip(
                                    label = stringResource(
                                        R.string.practice_cam_use_best_time,
                                        HighScoreRepository.formatDuration(attempt.bestTimeForSubmissionSeconds)
                                    ),
                                    selected = usingBest,
                                    palette = palette,
                                    testTag = "practice_cam_use_best_time_chip",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        timeSecondsInput = attempt.bestTimeForSubmissionSeconds.toString()
                                    }
                                )
                                TimePresetChip(
                                    label = stringResource(
                                        R.string.practice_cam_use_attempt_time,
                                        HighScoreRepository.formatDuration(attempt.attemptTimeSeconds)
                                    ),
                                    selected = !usingBest,
                                    palette = palette,
                                    testTag = "practice_cam_use_attempt_time_chip",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        timeSecondsInput = attempt.attemptTimeSeconds.toString()
                                    }
                                )
                            }
                        }

                        // Venue selection chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VenueTogglePill(
                                icon = Icons.Rounded.Home,
                                label = stringResource(R.string.competition_video_venue_home),
                                selected = venueType == ChallengeVenueType.AT_HOME,
                                palette = palette,
                                testTag = "practice_cam_venue_home_chip",
                                modifier = Modifier.weight(1f),
                                onClick = { venueType = ChallengeVenueType.AT_HOME }
                            )
                            VenueTogglePill(
                                icon = Icons.Rounded.LocalBar,
                                label = stringResource(R.string.competition_video_venue_pub),
                                selected = venueType == ChallengeVenueType.IN_A_PUB,
                                palette = palette,
                                testTag = "practice_cam_venue_pub_chip",
                                modifier = Modifier.weight(1f),
                                onClick = { venueType = ChallengeVenueType.IN_A_PUB }
                            )
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(40) },
                            label = { Text(stringResource(R.string.competition_video_name_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_cam_submit_name_input")
                        )

                        OutlinedTextField(
                            value = venueName,
                            onValueChange = { venueName = it.take(60) },
                            label = { Text(stringResource(R.string.competition_video_venue_name_label)) },
                            placeholder = { Text(stringResource(R.string.competition_video_venue_name_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_cam_submit_venue_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = timeSecondsInput,
                                onValueChange = {
                                    timeSecondsInput = it.filter { ch -> ch.isDigit() }.take(5)
                                    submitError = null
                                },
                                label = { Text(stringResource(R.string.competition_video_time_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_cam_submit_time_input")
                            )
                            OutlinedTextField(
                                value = dartsInput,
                                onValueChange = {
                                    dartsInput = it.filter { ch -> ch.isDigit() }.take(4)
                                    submitError = null
                                },
                                label = { Text(stringResource(R.string.competition_video_darts_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_cam_submit_darts_input")
                            )
                        }

                        OutlinedTextField(
                            value = youtubeUrlInput,
                            onValueChange = {
                                youtubeUrlInput = it
                                submitError = null
                            },
                            label = { Text(stringResource(R.string.practice_cam_youtube_optional_label)) },
                            placeholder = { Text(stringResource(R.string.competition_video_url_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_cam_submit_youtube_input")
                        )

                        if (!submitError.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = palette.missDeep.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, palette.missColor)
                            ) {
                                Text(
                                    text = submitError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val parsedTime = timeSecondsInput.toLongOrNull() ?: 0L
                                val parsedDarts = dartsInput.toIntOrNull() ?: 0
                                val trimmedUrl = youtubeUrlInput.trim()
                                val normalizedUrl = if (trimmedUrl.isEmpty()) {
                                    ""
                                } else {
                                    YouTubeUrlHelper.normalizeYouTubeUrl(trimmedUrl)
                                }
                                when {
                                    parsedTime < 1L -> {
                                        submitError = "Please enter your completion time in seconds (at least 1s)."
                                    }
                                    parsedDarts < 30 -> {
                                        submitError = "A full 10-line Crossline circuit requires at least 30 darts."
                                    }
                                    trimmedUrl.isNotEmpty() && normalizedUrl.isNullOrEmpty() -> {
                                        submitError = "Please paste a valid YouTube or Shorts link, or leave it blank."
                                    }
                                    else -> {
                                        submitError = null
                                        isSubmitting = true
                                        leaderboardViewModel.submitRecordedCircuitAttempt(
                                            ring = attempt.targetRing,
                                            customDisplayName = displayName,
                                            youtubeUrlInput = normalizedUrl.orEmpty(),
                                            venueType = venueType,
                                            venueName = venueName,
                                            attemptDarts = parsedDarts,
                                            attemptTimeSeconds = parsedTime,
                                            character = selectedCharacter,
                                            localScores = localRecords.forRing(attempt.targetRing),
                                            onSuccess = {
                                                isSubmitting = false
                                                submittedTimeSeconds = parsedTime
                                                submittedDarts = parsedDarts
                                                submittedSuccess = true
                                            },
                                            onError = { msg ->
                                                isSubmitting = false
                                                submitError = msg
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("practice_cam_submit_attempt_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = palette.bgBottom
                            )
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = palette.bgBottom,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.practice_cam_submitting_cta),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Upload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.practice_cam_submit_best_time_cta),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onRecordAnother,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_record_another_button")
                    ) {
                        Text(
                            text = stringResource(R.string.practice_cam_record_again_cta),
                            color = palette.textPrimary
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_saved_close_button")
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
private fun AttemptStatCell(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = accent
        )
    }
}

@Composable
private fun TimePresetChip(
    label: String,
    selected: Boolean,
    palette: AppPalette,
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
        color = if (selected) palette.primaryDim else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.primaryBright else palette.border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) palette.primaryBright else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VenueTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    palette: AppPalette,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.primaryDim else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.primaryBright else palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.primaryBright else palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) palette.primaryBright else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
