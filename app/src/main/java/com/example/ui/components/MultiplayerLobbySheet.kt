package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.BullRule
import com.example.game.CrosslineStage
import com.example.game.GameSettings
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.multiplayer.AiMatchState
import com.example.multiplayer.AiOpponentProfile
import com.example.multiplayer.MatchRoom
import com.example.multiplayer.MultiplayerViewModel
import com.example.multiplayer.RoomListUiState
import com.example.multiplayer.VersusBannerState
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
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

private enum class MultiplayerTab {
    AI_BOT,
    ONLINE_ROOM
}

/**
 * Compact Head-to-Head Versus HUD bar rendered directly on the main game screen
 * whenever an AI match or Online Multiplayer room is active.
 */
@Composable
fun VersusHudBanner(
    versusState: VersusBannerState,
    localCharacter: ThrowCharacter,
    localStageIndex: Int,
    localClearedCount: Int,
    localCompletedLines: Int,
    localTotalDarts: Int,
    stages: List<CrosslineStage>,
    ring: TargetRing,
    onOpenLobby: () -> Unit,
    onLeaveMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        versusState.didLocalPlayerWin == true -> EmeraldHit
        versusState.didLocalPlayerWin == false -> CrimsonMiss
        else -> BrassGold
    }
    val containerColor = when {
        versusState.didLocalPlayerWin == true -> EmeraldHitDeep.copy(alpha = 0.85f)
        versusState.didLocalPlayerWin == false -> CrimsonMissDeep.copy(alpha = 0.85f)
        else -> OcheSurface
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenLobby)
            .testTag("versus_hud_banner"),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        if (versusState.isWaitingForOpponent && versusState.roomCode != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CircularProgressIndicator(
                        color = BrassGoldBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.multiplayer_hud_waiting_short, versusState.roomCode),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrassGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stringResource(R.string.multiplayer_leave_room_cta),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonMiss,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLeaveMatch)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Local Player Progress
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = localCharacter.avatarRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(1.dp, EmeraldHit, CircleShape)
                        )
                        Column {
                            Text(
                                text = "${stringResource(R.string.multiplayer_hud_you)} • ${localCompletedLines}/10",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHit,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "L${(localStageIndex + 1).coerceAtMost(10)} ($localClearedCount/3) • ${localTotalDarts}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChalkIvory,
                                maxLines = 1
                            )
                        }
                    }

                    // Center VS / Room Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrassGoldDim,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = versusState.roomCode?.let { "VS • $it" }
                                ?: stringResource(R.string.multiplayer_hud_vs),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    // Opponent Progress
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${versusState.opponentName} • ${versusState.opponentCompletedLines}/10",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "L${(versusState.opponentStageIndex + 1).coerceAtMost(10)} (${versusState.opponentClearedCount}/3) • ${versusState.opponentTotalDarts}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChalkIvory,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Image(
                            painter = painterResource(id = versusState.opponentCharacter.avatarRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(1.dp, BrassGoldBright, CircleShape)
                        )
                    }
                }

                // Live status or winner ticker
                val tickerText = when {
                    versusState.didLocalPlayerWin == true ->
                        stringResource(R.string.multiplayer_hud_you_won)
                    versusState.didLocalPlayerWin == false ->
                        stringResource(
                            R.string.multiplayer_hud_opponent_won,
                            versusState.opponentName,
                            versusState.opponentTotalDarts
                        )
                    !versusState.statusLine.isNullOrBlank() -> versusState.statusLine
                    else -> versusState.opponentStageLabel(stages, ring)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tickerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (versusState.didLocalPlayerWin) {
                            true -> EmeraldHit
                            false -> CrimsonMiss
                            null -> PewterMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "✕",
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onLeaveMatch)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                            .testTag("leave_versus_match_button")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerLobbySheet(
    settings: GameSettings,
    activeAiMatch: AiMatchState?,
    multiplayerViewModel: MultiplayerViewModel?,
    onStartAiMatch: (AiOpponentProfile) -> Unit,
    onStopAiMatch: () -> Unit,
    onOnlineRoomReadyToStart: (MatchRoom) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable {
        mutableStateOf(
            if (multiplayerViewModel?.activeRoom?.value != null) {
                MultiplayerTab.ONLINE_ROOM
            } else {
                MultiplayerTab.AI_BOT
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OcheSlate,
        contentColor = ChalkIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("multiplayer_lobby_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.multiplayer_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassGoldBright
                    )
                    Text(
                        text = stringResource(R.string.multiplayer_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_multiplayer_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            // Segmented Tab Toggle: VS AI Bot | Online Match
            Surface(
                shape = RoundedCornerShape(50),
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MultiplayerTabPill(
                        label = stringResource(R.string.multiplayer_tab_ai),
                        icon = Icons.Rounded.SmartToy,
                        selected = selectedTab == MultiplayerTab.AI_BOT,
                        testTag = "multiplayer_tab_ai",
                        onClick = { selectedTab = MultiplayerTab.AI_BOT },
                        modifier = Modifier.weight(1f)
                    )
                    MultiplayerTabPill(
                        label = stringResource(R.string.multiplayer_tab_online),
                        icon = Icons.Rounded.Public,
                        selected = selectedTab == MultiplayerTab.ONLINE_ROOM,
                        testTag = "multiplayer_tab_online",
                        onClick = { selectedTab = MultiplayerTab.ONLINE_ROOM },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (selectedTab) {
                MultiplayerTab.AI_BOT -> AiOpponentsSection(
                    activeAiMatch = activeAiMatch,
                    onStartAiMatch = onStartAiMatch,
                    onStopAiMatch = onStopAiMatch
                )

                MultiplayerTab.ONLINE_ROOM -> OnlineRoomsSection(
                    settings = settings,
                    multiplayerViewModel = multiplayerViewModel,
                    onStopAiMatch = onStopAiMatch,
                    onOnlineRoomReadyToStart = onOnlineRoomReadyToStart,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun MultiplayerTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) BrassGold else OcheSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) OcheObsidian else PewterMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OcheObsidian else ChalkIvory
        )
    }
}

@Composable
private fun AiOpponentsSection(
    activeAiMatch: AiMatchState?,
    onStartAiMatch: (AiOpponentProfile) -> Unit,
    onStopAiMatch: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        if (activeAiMatch != null) {
            item(key = "active_ai_banner") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = EmeraldHitDeep.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, EmeraldHit)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.multiplayer_ai_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHit
                            )
                            Text(
                                text = "${activeAiMatch.profile.displayName} • ${activeAiMatch.completedLines}/10 lines (${activeAiMatch.totalDartsThrown}d)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkIvory
                            )
                        }
                        OutlinedButton(
                            onClick = onStopAiMatch,
                            border = BorderStroke(1.dp, CrimsonMiss),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonMiss)
                        ) {
                            Text(
                                text = stringResource(R.string.multiplayer_ai_stop_cta),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        items(AiOpponentProfile.entries, key = { it.name }) { profile ->
            val isCurrentOpponent = activeAiMatch?.profile == profile
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_opponent_card_${profile.name}"),
                shape = MaterialTheme.shapes.medium,
                color = if (isCurrentOpponent) BrassGoldDim.copy(alpha = 0.45f) else OcheSurface,
                border = BorderStroke(
                    1.dp,
                    if (isCurrentOpponent) BrassGoldBright else OcheBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = profile.character.avatarRes),
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, profile.character.dartFlightPrimary, CircleShape)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkIvory
                            )
                            Text(
                                text = profile.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted
                            )
                            Text(
                                text = stringResource(
                                    R.string.multiplayer_ai_hit_rate,
                                    profile.hitChancePercent,
                                    profile.avgDartsEstimate
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright
                            )
                        }
                    }

                    Button(
                        onClick = { onStartAiMatch(profile) },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("start_ai_button_${profile.name}"),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = OcheObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (isCurrentOpponent) {
                                    R.string.multiplayer_ai_rematch_cta
                                } else {
                                    R.string.multiplayer_ai_race_cta
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineRoomsSection(
    settings: GameSettings,
    multiplayerViewModel: MultiplayerViewModel?,
    onStopAiMatch: () -> Unit,
    onOnlineRoomReadyToStart: (MatchRoom) -> Unit,
    onDismiss: () -> Unit
) {
    if (multiplayerViewModel == null) {
        // User is not signed in yet — render the Jetpack Credential Manager Google Sign-In card
        GlobalCompetitionSignInCard()
        return
    }

    val activeRoom by multiplayerViewModel.activeRoom.collectAsStateWithLifecycle()
    val openRoomsState by multiplayerViewModel.openRoomsState.collectAsStateWithLifecycle()
    val isBusy by multiplayerViewModel.isBusy.collectAsStateWithLifecycle()
    val errorMessage by multiplayerViewModel.errorMessage.collectAsStateWithLifecycle()
    var roomCodeInput by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMessage != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CrimsonMissDeep,
                border = BorderStroke(1.dp, CrimsonMiss)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChalkIvory,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "✕",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonMiss,
                        modifier = Modifier
                            .clickable { multiplayerViewModel.clearError() }
                            .padding(4.dp)
                    )
                }
            }
        }

        val currentRoom = activeRoom
        if (currentRoom != null) {
            ActiveOnlineRoomCard(
                room = currentRoom,
                currentUserId = multiplayerViewModel.currentUserId,
                onLeaveRoom = { multiplayerViewModel.leaveActiveRoom() },
                onReturnToBoard = onDismiss
            )
        } else {
            // Host New Room Card
            val rulesSummary = buildString {
                append(if (settings.targetRing == TargetRing.DOUBLES) "Doubles" else "Trebles")
                append(" • ")
                append(if (settings.bullRule == BullRule.INNER_BULL_ONLY) "50 Bull" else "25/50 Bull")
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.multiplayer_online_host_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BrassGoldBright
                    )
                    Text(
                        text = stringResource(R.string.multiplayer_online_host_desc, rulesSummary),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                    Button(
                        onClick = {
                            onStopAiMatch()
                            multiplayerViewModel.hostNewRoom(
                                character = settings.selectedCharacter,
                                targetRing = settings.targetRing,
                                bullRule = settings.bullRule,
                                sweepDirection = settings.sweepDirection,
                                onRoomCreated = { /* stay on sheet so host sees their 6-char room code */ }
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("host_online_room_button"),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = OcheObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.multiplayer_online_host_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Join by 6-Character Room Code
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.multiplayer_online_join_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = ChalkIvory
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { input ->
                                roomCodeInput = input
                                    .uppercase()
                                    .filter { it in 'A'..'Z' || it in '0'..'9' }
                                    .take(6)
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.multiplayer_online_join_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PewterMuted
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrassGoldBright,
                                unfocusedBorderColor = OcheBorder,
                                focusedTextColor = ChalkIvory,
                                unfocusedTextColor = ChalkIvory
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_code_input")
                        )

                        Button(
                            onClick = {
                                onStopAiMatch()
                                multiplayerViewModel.joinRoomByCode(
                                    rawCode = roomCodeInput,
                                    character = settings.selectedCharacter,
                                    onRoomJoined = { joinedRoom ->
                                        onOnlineRoomReadyToStart(joinedRoom)
                                    }
                                )
                            },
                            enabled = !isBusy && roomCodeInput.length == 6,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("join_room_code_button"),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldHit,
                                contentColor = OcheObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.multiplayer_online_join_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Open Waiting Rooms List
            Text(
                text = stringResource(R.string.multiplayer_online_open_rooms_title),
                style = MaterialTheme.typography.labelMedium,
                color = PewterMuted
            )

            when (val roomsState = openRoomsState) {
                is RoomListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = BrassGoldBright,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                is RoomListUiState.Error -> {
                    Text(
                        text = roomsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonMiss
                    )
                }

                is RoomListUiState.Success -> {
                    val joinableRooms = roomsState.rooms
                        .filter { it.hostId != multiplayerViewModel.currentUserId }
                    if (joinableRooms.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = OcheSurface.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, OcheBorder)
                        ) {
                            Text(
                                text = stringResource(R.string.multiplayer_online_open_rooms_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(joinableRooms, key = { it.roomCode }) { room ->
                                OpenRoomRow(
                                    room = room,
                                    enabled = !isBusy,
                                    onJoin = {
                                        onStopAiMatch()
                                        multiplayerViewModel.joinRoomByCode(
                                            rawCode = room.roomCode,
                                            character = settings.selectedCharacter,
                                            onRoomJoined = { joined ->
                                                onOnlineRoomReadyToStart(joined)
                                            }
                                        )
                                    }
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
private fun ActiveOnlineRoomCard(
    room: MatchRoom,
    currentUserId: String,
    onLeaveRoom: () -> Unit,
    onReturnToBoard: () -> Unit
) {
    val isWaiting = room.status == MatchRoom.STATUS_WAITING
    val isFinished = room.status == MatchRoom.STATUS_FINISHED

    Surface(
        shape = MaterialTheme.shapes.large,
        color = OcheSurface,
        border = BorderStroke(1.5.dp, if (isWaiting) BrassGold else EmeraldHit)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Room Code Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrassGoldDim,
                border = BorderStroke(1.dp, BrassGold)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.multiplayer_room_code_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = PewterMuted
                    )
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.displayMedium,
                        color = BrassGoldBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (isWaiting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = BrassGoldBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.multiplayer_room_waiting_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkIvory
                    )
                }
                Text(
                    text = stringResource(R.string.multiplayer_room_waiting_desc, room.roomCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = stringResource(
                        if (isFinished) {
                            R.string.multiplayer_room_finished_badge
                        } else {
                            R.string.multiplayer_room_live_badge
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldHit
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (room.hostId == currentUserId) EmeraldHit else ChalkIvory
                        )
                        Text(
                            text = "${room.hostCompletedLines}/10 lines • ${room.hostTotalDarts}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrassGoldBright
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = room.guestName.ifBlank { "Challenger" },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (room.guestId == currentUserId) EmeraldHit else ChalkIvory
                        )
                        Text(
                            text = "${room.guestCompletedLines}/10 lines • ${room.guestTotalDarts}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLeaveRoom,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("leave_online_room_button"),
                    border = BorderStroke(1.dp, CrimsonMiss),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonMiss)
                ) {
                    Text(text = stringResource(R.string.multiplayer_leave_room_cta))
                }

                if (!isWaiting) {
                    Button(
                        onClick = onReturnToBoard,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldHit,
                            contentColor = OcheObsidian
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.victory_review_board),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenRoomRow(
    room: MatchRoom,
    enabled: Boolean,
    onJoin: () -> Unit
) {
    val hostChar = room.hostCharacterOrDefault()
    val ringLabel = if (room.targetRingOrDefault() == TargetRing.DOUBLES) "Doubles" else "Trebles"

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, OcheBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = hostChar.avatarRes),
                    contentDescription = room.hostName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, BrassGold, CircleShape)
                )
                Column {
                    Text(
                        text = "${room.hostName} • ${room.roomCode}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChalkIvory
                    )
                    Text(
                        text = "$ringLabel • 10 Crosslines",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright
                    )
                }
            }

            Button(
                onClick = onJoin,
                enabled = enabled,
                modifier = Modifier.heightIn(min = 40.dp),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = OcheObsidian
                )
            ) {
                Text(
                    text = stringResource(R.string.multiplayer_online_join_room_cta),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
