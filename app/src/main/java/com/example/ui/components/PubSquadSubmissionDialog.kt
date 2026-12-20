package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.competition.GlobalLeaderboardEntry
import com.example.competition.PubLeagueRanker
import com.example.competition.PubLeagueRegion
import com.example.competition.PubLeagueSubmission
import com.example.competition.YouTubeUrlHelper
import com.example.game.HighScoreRepository
import com.example.game.ModeHighScores
import com.example.game.TargetRing
import com.example.practice.RecordedCircuitAttempt
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.CrimsonMissDeep
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

/**
 * Interactive dialog for submitting, updating, or withdrawing a player's live National Pub League
 * squad run directly into Firestore `/pub_league_submissions/{uid}_{ring}`.
 */
@Composable
fun PubSquadSubmissionDialog(
    selectedRing: TargetRing,
    defaultDisplayName: String,
    defaultPubName: String,
    defaultLocation: String,
    existingSubmission: PubLeagueSubmission?,
    localModeScores: ModeHighScores,
    lastRecordedAttempt: RecordedCircuitAttempt?,
    isSubmitting: Boolean,
    serverError: String?,
    onSubmit: (
        displayName: String,
        pubName: String,
        town: String,
        region: PubLeagueRegion,
        timeSeconds: Long,
        darts: Long,
        youtubeUrl: String
    ) -> Unit,
    onWithdraw: () -> Unit,
    onDismiss: () -> Unit
) {
    val modeName = stringResource(
        if (selectedRing == TargetRing.DOUBLES) R.string.ring_doubles else R.string.ring_trebles
    )

    val matchingRecorded = lastRecordedAttempt?.takeIf {
        it.targetRing == selectedRing && it.completedLines >= 10 && it.attemptTimeSeconds > 0L
    }

    val initialTimeSeconds = existingSubmission?.bestTimeSeconds?.takeIf { it > 0L }
        ?: matchingRecorded?.attemptTimeSeconds?.takeIf { it > 0L }
        ?: localModeScores.bestTimeSeconds
    val initialDarts = existingSubmission?.bestDarts?.takeIf { it >= GlobalLeaderboardEntry.MIN_VALID_DARTS }
        ?: matchingRecorded?.dartsForSubmission?.toLong()?.takeIf { it >= GlobalLeaderboardEntry.MIN_VALID_DARTS }
        ?: localModeScores.bestDarts?.toLong()

    var displayName by remember(existingSubmission, defaultDisplayName) {
        mutableStateOf(
            existingSubmission?.displayName?.takeIf { it.isNotBlank() } ?: defaultDisplayName
        )
    }
    var pubName by remember(existingSubmission, defaultPubName) {
        mutableStateOf(
            existingSubmission?.pubName?.takeIf { it.isNotBlank() } ?: defaultPubName
        )
    }
    var town by remember(existingSubmission, defaultLocation) {
        mutableStateOf(
            existingSubmission?.town?.takeIf { it.isNotBlank() } ?: defaultLocation
        )
    }
    var selectedRegion by remember(existingSubmission, defaultLocation, defaultPubName) {
        mutableStateOf(
            existingSubmission?.regionOrDefault()?.takeIf { it != PubLeagueRegion.OTHER }
                ?: PubLeagueRegion.inferFromLocation(
                    existingSubmission?.town?.ifBlank { defaultLocation } ?: defaultLocation.ifBlank { defaultPubName }
                )
        )
    }
    var timeInput by remember(initialTimeSeconds) {
        mutableStateOf(initialTimeSeconds?.let { formatEditableDuration(it) }.orEmpty())
    }
    var dartsInput by remember(initialDarts) {
        mutableStateOf(initialDarts?.toString().orEmpty())
    }
    var youtubeInput by remember(existingSubmission) {
        mutableStateOf(existingSubmission?.youtubeUrl.orEmpty())
    }
    var localError by remember { mutableStateOf<String?>(null) }
    var withdrawArmed by remember { mutableStateOf(false) }

    val errPubText = stringResource(R.string.pub_league_dialog_err_pub)
    val errTimeText = stringResource(R.string.pub_league_dialog_err_time)
    val errDartsText = stringResource(R.string.pub_league_dialog_err_darts)
    val errYoutubeText = stringResource(R.string.pub_league_dialog_err_youtube)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrassGoldBright,
        unfocusedBorderColor = OcheBorder,
        focusedLabelColor = BrassGoldBright,
        unfocusedLabelColor = PewterMuted,
        focusedTextColor = ChalkIvory,
        unfocusedTextColor = ChalkIvory,
        cursorColor = BrassGoldBright,
        focusedContainerColor = OcheSurface,
        unfocusedContainerColor = OcheSurface
    )

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("pub_squad_submission_dialog"),
            shape = MaterialTheme.shapes.large,
            color = OcheSlate,
            border = BorderStroke(1.25.dp, BrassGold.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalBar,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.pub_league_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ChalkIvory
                            )
                            Text(
                                text = stringResource(R.string.pub_league_dialog_subtitle, modeName),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!isSubmitting) onDismiss() },
                        modifier = Modifier.testTag("pub_dialog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = PewterMuted
                        )
                    }
                }

                // Quick-fill chips from Local PB or Recent Filmed Run
                val pbTime = localModeScores.bestTimeSeconds
                val pbDarts = localModeScores.bestDarts
                if ((pbTime != null && pbDarts != null) || matchingRecorded != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (pbTime != null && pbDarts != null) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        timeInput = formatEditableDuration(pbTime)
                                        dartsInput = pbDarts.toString()
                                        localError = null
                                    }
                                    .testTag("pub_dialog_fill_pb_chip"),
                                shape = RoundedCornerShape(50),
                                color = EmeraldHitDeep.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, EmeraldHit)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = EmeraldHit,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.pub_league_dialog_use_pb_chip,
                                            HighScoreRepository.formatDuration(pbTime),
                                            pbDarts
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ChalkIvory
                                    )
                                }
                            }
                        }

                        if (matchingRecorded != null) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        timeInput = formatEditableDuration(matchingRecorded.attemptTimeSeconds)
                                        dartsInput = matchingRecorded.dartsForSubmission.toString()
                                        localError = null
                                    }
                                    .testTag("pub_dialog_fill_clip_chip"),
                                shape = RoundedCornerShape(50),
                                color = BrassGoldDim.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, BrassGoldBright)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.pub_league_dialog_use_clip_chip,
                                            HighScoreRepository.formatDuration(matchingRecorded.attemptTimeSeconds)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ChalkIvory
                                    )
                                }
                            }
                        }
                    }
                }

                // Player Nickname
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(40)
                        localError = null
                    },
                    label = { Text(stringResource(R.string.pub_league_dialog_name_label)) },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_dialog_name_input")
                )

                // Pub Name
                OutlinedTextField(
                    value = pubName,
                    onValueChange = {
                        pubName = it.take(PubLeagueSubmission.MAX_PUB_NAME_LENGTH)
                        localError = null
                    },
                    label = { Text(stringResource(R.string.pub_league_dialog_pub_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.pub_league_dialog_pub_placeholder),
                            color = PewterMuted.copy(alpha = 0.65f)
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_dialog_pub_input")
                )

                // Town / City
                OutlinedTextField(
                    value = town,
                    onValueChange = { updated ->
                        town = updated.take(PubLeagueSubmission.MAX_TOWN_LENGTH)
                        val inferred = PubLeagueRegion.inferFromLocation(updated)
                        if (inferred != PubLeagueRegion.OTHER) {
                            selectedRegion = inferred
                        }
                        localError = null
                    },
                    label = { Text(stringResource(R.string.pub_league_dialog_town_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.pub_league_dialog_town_placeholder),
                            color = PewterMuted.copy(alpha = 0.65f)
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_dialog_town_input")
                )

                // UK Region selector chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pub_league_dialog_region_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PubLeagueRegion.entries.forEach { region ->
                            val isSelected = selectedRegion == region
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedRegion = region }
                                    .testTag("pub_dialog_region_${region.name.lowercase()}"),
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) BrassGold else OcheSurface,
                                border = BorderStroke(1.dp, if (isSelected) BrassGoldBright else OcheBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = region.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) OcheObsidian else ChalkIvory
                                    )
                                }
                            }
                        }
                    }
                }

                // Circuit Time + Total Darts side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = timeInput,
                        onValueChange = {
                            timeInput = it.take(10)
                            localError = null
                        },
                        label = { Text(stringResource(R.string.pub_league_dialog_time_label)) },
                        placeholder = { Text("1:42", color = PewterMuted.copy(alpha = 0.65f)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        colors = textFieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pub_dialog_time_input")
                    )
                    OutlinedTextField(
                        value = dartsInput,
                        onValueChange = { updated ->
                            dartsInput = updated.filter { it.isDigit() }.take(4)
                            localError = null
                        },
                        label = { Text(stringResource(R.string.pub_league_dialog_darts_label)) },
                        placeholder = { Text("42", color = PewterMuted.copy(alpha = 0.65f)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pub_dialog_darts_input")
                    )
                }

                // Optional YouTube Proof URL
                OutlinedTextField(
                    value = youtubeInput,
                    onValueChange = {
                        youtubeInput = it.take(128)
                        localError = null
                    },
                    label = { Text(stringResource(R.string.pub_league_dialog_youtube_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.pub_league_dialog_youtube_placeholder),
                            color = PewterMuted.copy(alpha = 0.65f)
                        )
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pub_dialog_youtube_input")
                )

                val displayError = localError ?: serverError
                if (!displayError.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = CrimsonMissDeep.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CrimsonMiss)
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkIvory,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // Submit CTA
                Button(
                    onClick = {
                        val cleanPub = pubName.trim()
                        val pubKey = PubLeagueRanker.slugifyPubKey(cleanPub)
                        val parsedTime = parseDurationSecondsInput(timeInput)
                        val parsedDarts = dartsInput.trim().toLongOrNull()
                        val rawYt = youtubeInput.trim()

                        when {
                            cleanPub.length < 2 || pubKey.isEmpty() -> {
                                localError = errPubText
                            }
                            parsedTime == null || parsedTime !in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS -> {
                                localError = errTimeText
                            }
                            parsedDarts == null || parsedDarts !in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS -> {
                                localError = errDartsText
                            }
                            rawYt.isNotEmpty() && YouTubeUrlHelper.normalizeYouTubeUrl(rawYt) == null -> {
                                localError = errYoutubeText
                            }
                            else -> {
                                localError = null
                                onSubmit(
                                    displayName.trim().ifBlank { defaultDisplayName },
                                    cleanPub,
                                    town.trim(),
                                    selectedRegion,
                                    parsedTime,
                                    parsedDarts,
                                    rawYt
                                )
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pub_dialog_submit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldHit,
                        contentColor = OcheObsidian
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = OcheObsidian,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pub_league_dialog_submitting_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pub_league_dialog_submit_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Bottom secondary actions (Withdraw if existing + Cancel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (existingSubmission != null) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.End
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existingSubmission != null) {
                        OutlinedButton(
                            onClick = {
                                if (withdrawArmed) {
                                    withdrawArmed = false
                                    onWithdraw()
                                } else {
                                    withdrawArmed = true
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pub_dialog_withdraw_button"),
                            border = BorderStroke(
                                1.dp,
                                if (withdrawArmed) CrimsonMiss else OcheBorder
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (withdrawArmed) CrimsonMiss else PewterMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (withdrawArmed) {
                                        R.string.pub_league_dialog_withdraw_confirm
                                    } else {
                                        R.string.pub_league_dialog_withdraw_cta
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (withdrawArmed) CrimsonMiss else PewterMuted
                            )
                        }
                    }

                    TextButton(
                        onClick = { if (!isSubmitting) onDismiss() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pub_dialog_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.pub_league_dialog_cancel),
                            color = PewterMuted
                        )
                    }
                }
            }
        }
    }
}

internal fun formatEditableDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val rem = safe % 60L
    return if (mins > 0L) "%d:%02d".format(mins, rem) else safe.toString()
}

internal fun parseDurationSecondsInput(raw: String): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    if (':' in trimmed) {
        val parts = trimmed.split(':')
        if (parts.size == 2) {
            val mins = parts[0].toLongOrNull() ?: return null
            val secs = parts[1].toLongOrNull() ?: return null
            if (mins < 0L || secs !in 0L..59L) return null
            return mins * 60L + secs
        }
        return null
    }
    return trimmed.toLongOrNull()
}
