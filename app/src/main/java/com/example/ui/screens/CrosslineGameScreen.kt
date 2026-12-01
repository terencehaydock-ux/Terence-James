package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.competition.GlobalLeaderboardRepository
import com.example.competition.GlobalLeaderboardViewModel
import com.example.competition.attemptAutoSignIn
import com.example.competition.authStateFlow
import com.example.competition.publicCompetitionName
import com.example.competition.signOutFromCompetition
import com.example.game.CrosslineViewModel
import com.example.game.FeedbackEvent
import com.example.game.GameUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.game.HighScoreRepository
import com.example.game.PlayMode
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.multiplayer.MatchRoom
import com.example.multiplayer.MultiplayerRepository
import com.example.multiplayer.MultiplayerViewModel
import com.example.multiplayer.VersusBannerState
import com.example.ui.components.CharacterPickerSheet
import com.example.ui.components.CosmeticsSheet
import com.example.ui.components.DartboardCanvas
import com.example.ui.components.HighScoresSheet
import com.example.ui.components.MultiplayerLobbySheet
import com.example.ui.components.ProUnlockSheet
import com.example.ui.components.SequenceModalSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TargetControlDeck
import com.example.ui.components.TargetSequenceStrip
import com.example.ui.components.VersusHudBanner
import com.example.ui.components.VictoryOverlay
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

@Composable
fun CrosslineGameScreen(
    viewModel: CrosslineViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var showSequenceSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCharacterSheet by remember { mutableStateOf(false) }
    var isAiming by remember { mutableStateOf(false) }
    var isSteadyAim by remember { mutableStateOf(false) }
    var steadinessPercent by remember { mutableStateOf(72) }
    var isSteadyAimLocked by remember { mutableStateOf(false) }
    var activeOnlineRoom by remember { mutableStateOf<MatchRoom?>(null) }
    var leaveOnlineRoomAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var lastStartedOnlineRoomKey by remember { mutableStateOf<String?>(null) }

    // Silently restore authorized Google competition session on launch
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope
        )
    }

    // Re-verify active Google Play Billing entitlements whenever the app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Trigger tactile haptic feedback on meaningful dart impacts
    LaunchedEffect(state.feedbackNonce) {
        if (!state.settings.hapticsEnabled) return@LaunchedEffect
        when (state.lastFeedback) {
            is FeedbackEvent.LineCleared,
            is FeedbackEvent.DartDropped,
            FeedbackEvent.GameWon -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            is FeedbackEvent.TargetLocked,
            is FeedbackEvent.MissedBed,
            is FeedbackEvent.MissedBoard,
            is FeedbackEvent.AlreadyCleared -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            null -> Unit
        }
    }

    val signedInUser = currentUser
    val versusBannerState: VersusBannerState? = remember(
        activeOnlineRoom,
        signedInUser?.uid,
        state.aiMatch,
        state.isGameComplete
    ) {
        val room = activeOnlineRoom
        val uid = signedInUser?.uid
        val ai = state.aiMatch
        when {
            room != null && uid != null -> {
                val isHost = room.hostId == uid
                val oppName = if (isHost) {
                    room.guestName.ifBlank { "Waiting…" }
                } else {
                    room.hostName
                }
                val oppChar = if (isHost) room.guestCharacterOrDefault() else room.hostCharacterOrDefault()
                val oppStage = (if (isHost) room.guestStageIndex else room.hostStageIndex).toInt()
                val oppCleared = (if (isHost) room.guestClearedCount else room.hostClearedCount).toInt()
                val oppDarts = (if (isHost) room.guestTotalDarts else room.hostTotalDarts).toInt()
                val oppLines = (if (isHost) room.guestCompletedLines else room.hostCompletedLines).toInt()
                val oppDone = if (isHost) room.guestFinished else room.hostFinished
                val didWin = when {
                    room.status == MatchRoom.STATUS_FINISHED && room.winnerId == uid -> true
                    room.status == MatchRoom.STATUS_FINISHED && room.winnerId.isNotBlank() -> false
                    else -> null
                }
                VersusBannerState(
                    isOnlineMatch = true,
                    roomCode = room.roomCode,
                    isWaitingForOpponent = room.status == MatchRoom.STATUS_WAITING,
                    opponentName = oppName,
                    opponentTitle = "Live Online Room • ${room.roomCode}",
                    opponentCharacter = oppChar,
                    opponentStageIndex = oppStage,
                    opponentClearedCount = oppCleared,
                    opponentTotalDarts = oppDarts,
                    opponentCompletedLines = oppLines,
                    opponentFinished = oppDone,
                    winnerName = room.winnerName.takeIf { it.isNotBlank() },
                    didLocalPlayerWin = didWin,
                    statusLine = null
                )
            }
            ai != null -> {
                val didWin = when {
                    state.isGameComplete && !ai.isFinished -> true
                    ai.isFinished && !state.isGameComplete -> false
                    state.isGameComplete && ai.isFinished -> state.totalDartsThrown <= ai.totalDartsThrown
                    else -> null
                }
                VersusBannerState(
                    isOnlineMatch = false,
                    roomCode = null,
                    isWaitingForOpponent = false,
                    opponentName = ai.profile.displayName,
                    opponentTitle = ai.profile.title,
                    opponentCharacter = ai.profile.character,
                    opponentStageIndex = ai.stageIndex,
                    opponentClearedCount = ai.clearedCountOnCurrentStage,
                    opponentTotalDarts = ai.totalDartsThrown,
                    opponentCompletedLines = ai.completedLines,
                    opponentFinished = ai.isFinished,
                    winnerName = if (didWin == true) "YOU" else if (didWin == false) ai.profile.displayName else null,
                    didLocalPlayerWin = didWin,
                    statusLine = ai.lastActionSummary
                )
            }
            else -> null
        }
    }

    val isMultiplayerActive = versusBannerState != null
    val activeBoardTheme = state.settings.boardTheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        activeBoardTheme.backdropTop,
                        activeBoardTheme.backdropBottom,
                        activeBoardTheme.backdropBottom
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            val isWideLayout = maxWidth >= 660.dp && maxWidth > maxHeight

            if (isWideLayout) {
                // Symmetrical centralized arena layout for wide / tablet / landscape screens:
                // Top header bar across the top, Hero Dartboard dead-center in the middle column,
                // flanked equally by the Scoreboard/Sequence on the left and Target Controls on the right.
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopHeaderBar(
                        selectedCharacter = state.settings.selectedCharacter,
                        isMultiplayerActive = isMultiplayerActive,
                        onOpenCharacterPicker = { showCharacterSheet = true },
                        onOpenMultiplayer = viewModel::openMultiplayerSheet,
                        onOpenCosmetics = viewModel::openCosmeticsSheet,
                        onOpenSequence = { showSequenceSheet = true },
                        onRestart = viewModel::onRestartGame,
                        onOpenSettings = { showSettingsSheet = true }
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Flank (weight 1f): Ring/Mode + Scoreboard + Sequence + Live Feedback
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                        ) {
                            ModeAndRingBar(
                                targetRing = state.settings.targetRing,
                                playMode = state.settings.playMode,
                                isProUnlocked = state.isProUnlocked,
                                onTargetRingSelected = viewModel::setTargetRing,
                                onModeSelected = viewModel::setPlayMode
                            )
                            StatsRibbonAndProgress(
                                state = state,
                                onSequenceClick = { showSequenceSheet = true },
                                onOpenRecords = viewModel::openHighScoresSheet
                            )
                            if (versusBannerState != null) {
                                VersusHudBanner(
                                    versusState = versusBannerState,
                                    localCharacter = state.settings.selectedCharacter,
                                    localStageIndex = state.currentStageIndex,
                                    localClearedCount = state.clearedSlotsOnCurrentStage.size,
                                    localCompletedLines = state.completedStages.size,
                                    localTotalDarts = state.totalDartsThrown,
                                    stages = state.stages,
                                    ring = state.settings.targetRing,
                                    onOpenLobby = viewModel::openMultiplayerSheet,
                                    onLeaveMatch = {
                                        viewModel.stopAiMatch()
                                        leaveOnlineRoomAction?.invoke()
                                    }
                                )
                            }
                            FeedbackBanner(state = state)
                        }

                        // Center Hero Stage (weight 1.3f): Dartboard dead-center horizontally & vertically
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            DartboardCanvas(
                                activeStage = state.activeStage,
                                clearedSlots = state.clearedSlotsOnCurrentStage,
                                completedStages = state.completedStages,
                                currentVisitDarts = state.currentVisitDarts,
                                playMode = state.settings.playMode,
                                targetRing = state.settings.targetRing,
                                bullRule = state.settings.bullRule,
                                selectedCharacter = state.settings.selectedCharacter,
                                boardTheme = state.settings.boardTheme,
                                dartStyle = state.settings.dartStyle,
                                lastThrowVisual = state.lastThrowVisual,
                                isGameComplete = state.isGameComplete,
                                activeRequiredSlot = state.activeRequiredSlot,
                                isSteadyAimLocked = isSteadyAimLocked,
                                onBoardImpact = viewModel::onBoardImpact,
                                onAimingChanged = { isAiming = it },
                                onSteadyStateChanged = { steady, pct ->
                                    isSteadyAim = steady
                                    steadinessPercent = pct
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Right Flank (weight 1f): Compact Target Control Deck centered vertically
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            TargetControlDeck(
                                state = state,
                                isAiming = isAiming,
                                isSteadyAim = isSteadyAim,
                                steadinessPercent = steadinessPercent,
                                isSteadyAimLocked = isSteadyAimLocked,
                                onToggleSteadyAimLock = { isSteadyAimLocked = !isSteadyAimLocked },
                                onTargetTapped = viewModel::onTargetButtonTapped,
                                onMissTapped = viewModel::onMissButtonTapped,
                                onUndoTapped = viewModel::onUndo,
                                onPullDartsTapped = viewModel::onPullDarts,
                                onShowVictoryTapped = viewModel::openVictoryDialog
                            )
                        }
                    }
                }
            } else {
                // Mobile portrait layout centered cleanly with balanced top & bottom vertical weight
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TopHeaderBar(
                            selectedCharacter = state.settings.selectedCharacter,
                            isMultiplayerActive = isMultiplayerActive,
                            onOpenCharacterPicker = { showCharacterSheet = true },
                            onOpenMultiplayer = viewModel::openMultiplayerSheet,
                            onOpenCosmetics = viewModel::openCosmeticsSheet,
                            onOpenSequence = { showSequenceSheet = true },
                            onRestart = viewModel::onRestartGame,
                            onOpenSettings = { showSettingsSheet = true }
                        )
                        ModeAndRingBar(
                            targetRing = state.settings.targetRing,
                            playMode = state.settings.playMode,
                            isProUnlocked = state.isProUnlocked,
                            onTargetRingSelected = viewModel::setTargetRing,
                            onModeSelected = viewModel::setPlayMode
                        )
                        StatsRibbonAndProgress(
                            state = state,
                            onSequenceClick = { showSequenceSheet = true },
                            onOpenRecords = viewModel::openHighScoresSheet
                        )
                        if (versusBannerState != null) {
                            VersusHudBanner(
                                versusState = versusBannerState,
                                localCharacter = state.settings.selectedCharacter,
                                localStageIndex = state.currentStageIndex,
                                localClearedCount = state.clearedSlotsOnCurrentStage.size,
                                localCompletedLines = state.completedStages.size,
                                localTotalDarts = state.totalDartsThrown,
                                stages = state.stages,
                                ring = state.settings.targetRing,
                                onOpenLobby = viewModel::openMultiplayerSheet,
                                onLeaveMatch = {
                                    viewModel.stopAiMatch()
                                    leaveOnlineRoomAction?.invoke()
                                }
                            )
                        }
                    }

                    // Centralized Hero Dartboard filling available middle arena symmetrically
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DartboardCanvas(
                            activeStage = state.activeStage,
                            clearedSlots = state.clearedSlotsOnCurrentStage,
                            completedStages = state.completedStages,
                            currentVisitDarts = state.currentVisitDarts,
                            playMode = state.settings.playMode,
                            targetRing = state.settings.targetRing,
                            bullRule = state.settings.bullRule,
                            selectedCharacter = state.settings.selectedCharacter,
                            boardTheme = state.settings.boardTheme,
                            dartStyle = state.settings.dartStyle,
                            lastThrowVisual = state.lastThrowVisual,
                            isGameComplete = state.isGameComplete,
                            activeRequiredSlot = state.activeRequiredSlot,
                            isSteadyAimLocked = isSteadyAimLocked,
                            onBoardImpact = viewModel::onBoardImpact,
                            onAimingChanged = { isAiming = it },
                            onSteadyStateChanged = { steady, pct ->
                                isSteadyAim = steady
                                steadinessPercent = pct
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FeedbackBanner(state = state)
                        TargetControlDeck(
                            state = state,
                            isAiming = isAiming,
                            isSteadyAim = isSteadyAim,
                            steadinessPercent = steadinessPercent,
                            isSteadyAimLocked = isSteadyAimLocked,
                            onToggleSteadyAimLock = { isSteadyAimLocked = !isSteadyAimLocked },
                            onTargetTapped = viewModel::onTargetButtonTapped,
                            onMissTapped = viewModel::onMissButtonTapped,
                            onUndoTapped = viewModel::onUndo,
                            onPullDartsTapped = viewModel::onPullDarts,
                            onShowVictoryTapped = viewModel::openVictoryDialog
                        )
                    }
                }
            }
        }
    }

    if (showCharacterSheet) {
        CharacterPickerSheet(
            selectedCharacter = state.settings.selectedCharacter,
            isProUnlocked = state.isProUnlocked,
            onSelectCharacter = viewModel::setSelectedCharacter,
            onDismiss = { showCharacterSheet = false }
        )
    }

    if (showSequenceSheet) {
        SequenceModalSheet(
            state = state,
            onDismiss = { showSequenceSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = state.settings,
            billingState = state.billing,
            modeHighScores = state.activeModeHighScores,
            onOpenProUnlock = viewModel::openProUnlockSheet,
            onOpenCosmetics = viewModel::openCosmeticsSheet,
            onOpenRecords = viewModel::openHighScoresSheet,
            onTargetRingChange = viewModel::setTargetRing,
            onThrowOrderRuleChange = viewModel::setThrowOrderRule,
            onBullRuleChange = viewModel::setBullRule,
            onDirectionChange = viewModel::setSweepDirection,
            onDropRateChange = viewModel::setDropRatePer100,
            onSoundEffectsChange = viewModel::setSoundEffectsEnabled,
            onHapticsChange = viewModel::setHapticsEnabled,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (signedInUser != null) {
        key(signedInUser.uid) {
            val leaderboardViewModel: GlobalLeaderboardViewModel = viewModel(
                key = "leaderboard_${signedInUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GlobalLeaderboardViewModel(
                            repository = GlobalLeaderboardRepository(db),
                            currentUserId = signedInUser.uid,
                            displayName = signedInUser.publicCompetitionName()
                        )
                    }
                }
            )

            val multiplayerViewModel: MultiplayerViewModel = viewModel(
                key = "multiplayer_${signedInUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        MultiplayerViewModel(
                            repository = MultiplayerRepository(db),
                            currentUserId = signedInUser.uid,
                            displayName = signedInUser.publicCompetitionName()
                        )
                    }
                }
            )

            val observedRoom by multiplayerViewModel.activeRoom.collectAsStateWithLifecycle()

            LaunchedEffect(observedRoom) {
                activeOnlineRoom = observedRoom
                leaveOnlineRoomAction = { multiplayerViewModel.leaveActiveRoom() }
                val room = observedRoom
                if (room != null && room.status == MatchRoom.STATUS_IN_PROGRESS) {
                    val startKey = "${room.roomCode}_IN_PROGRESS"
                    if (lastStartedOnlineRoomKey != startKey) {
                        lastStartedOnlineRoomKey = startKey
                        viewModel.prepareBoardForOnlineRoom(room)
                    }
                }
            }

            // Push live throw progress to Firestore whenever an online room is IN_PROGRESS
            LaunchedEffect(
                observedRoom?.roomCode,
                observedRoom?.status,
                state.currentStageIndex,
                state.clearedSlotsOnCurrentStage.size,
                state.totalDartsThrown,
                state.completedStages.size,
                state.isGameComplete
            ) {
                if (observedRoom?.status == MatchRoom.STATUS_IN_PROGRESS) {
                    multiplayerViewModel.syncLocalProgress(
                        stageIndex = state.currentStageIndex,
                        clearedCount = state.clearedSlotsOnCurrentStage.size,
                        totalDarts = state.totalDartsThrown,
                        completedLines = state.completedStages.size,
                        isFinished = state.isGameComplete
                    )
                }
            }

            // Sync personal records, streaks, and registered pub team name to global competition whenever updated
            LaunchedEffect(state.highScores, state.settings.selectedCharacter, state.settings.pubTeamName) {
                leaderboardViewModel.syncAllLocalRecords(
                    records = state.highScores,
                    character = state.settings.selectedCharacter,
                    registeredPubName = state.settings.pubTeamName
                )
            }

            if (state.showHighScoresSheet) {
                HighScoresSheet(
                    records = state.highScores,
                    initialRing = state.settings.targetRing,
                    selectedCharacter = state.settings.selectedCharacter,
                    activeElapsedSeconds = state.elapsedSeconds,
                    activeHitStreak = state.currentHitStreak,
                    activeRunInProgress = state.totalDartsThrown > 0 && !state.isGameComplete,
                    leaderboardViewModel = leaderboardViewModel,
                    onSignOutCompetition = {
                        multiplayerViewModel.leaveActiveRoom()
                        signOutFromCompetition(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    },
                    onClearAllRecords = viewModel::clearHighScores,
                    onDismiss = viewModel::dismissHighScoresSheet
                )
            }

            if (state.showMultiplayerSheet) {
                MultiplayerLobbySheet(
                    settings = state.settings,
                    activeAiMatch = state.aiMatch,
                    multiplayerViewModel = multiplayerViewModel,
                    onStartAiMatch = { profile ->
                        multiplayerViewModel.leaveActiveRoom()
                        viewModel.startAiMatch(profile)
                    },
                    onStopAiMatch = viewModel::stopAiMatch,
                    onOnlineRoomReadyToStart = { room ->
                        val startKey = "${room.roomCode}_IN_PROGRESS"
                        lastStartedOnlineRoomKey = startKey
                        viewModel.prepareBoardForOnlineRoom(room)
                    },
                    onDismiss = viewModel::dismissMultiplayerSheet
                )
            }
        }
    } else {
        LaunchedEffect(Unit) {
            activeOnlineRoom = null
            leaveOnlineRoomAction = null
        }

        if (state.showHighScoresSheet) {
            HighScoresSheet(
                records = state.highScores,
                initialRing = state.settings.targetRing,
                selectedCharacter = state.settings.selectedCharacter,
                activeElapsedSeconds = state.elapsedSeconds,
                activeHitStreak = state.currentHitStreak,
                activeRunInProgress = state.totalDartsThrown > 0 && !state.isGameComplete,
                leaderboardViewModel = null,
                onSignOutCompetition = {},
                onClearAllRecords = viewModel::clearHighScores,
                onDismiss = viewModel::dismissHighScoresSheet
            )
        }

        if (state.showMultiplayerSheet) {
            MultiplayerLobbySheet(
                settings = state.settings,
                activeAiMatch = state.aiMatch,
                multiplayerViewModel = null,
                onStartAiMatch = viewModel::startAiMatch,
                onStopAiMatch = viewModel::stopAiMatch,
                onOnlineRoomReadyToStart = {},
                onDismiss = viewModel::dismissMultiplayerSheet
            )
        }
    }

    if (state.showCosmeticsSheet) {
        CosmeticsSheet(
            equippedTheme = state.settings.boardTheme,
            equippedDartStyle = state.settings.dartStyle,
            selectedCharacter = state.settings.selectedCharacter,
            isProUnlocked = state.isProUnlocked,
            highScores = state.highScores,
            onEquipBoardTheme = viewModel::setBoardTheme,
            onEquipDartStyle = viewModel::setDartStyle,
            onOpenProUnlock = viewModel::openProUnlockSheet,
            onDismiss = viewModel::dismissCosmeticsSheet
        )
    }

    if (state.showProUnlockSheet) {
        ProUnlockSheet(
            billingState = state.billing,
            isSignedInWithGoogle = signedInUser != null,
            defaultPlayerName = signedInUser?.publicCompetitionName() ?: state.settings.selectedCharacter.displayName,
            savedPubName = state.settings.pubTeamName,
            savedPubPassCode = state.settings.pubTeamPassCode,
            activePubTeamPass = state.activePubTeamPass,
            pendingInvitePubCode = state.pendingInvitePubCode,
            isPubTeamLoading = state.isPubTeamLoading,
            pubTeamStatusMessage = state.pubTeamStatusMessage,
            pubTeamErrorMessage = state.pubTeamErrorMessage,
            onPurchaseClick = {
                context.findActivity()?.let { activity ->
                    viewModel.launchProPurchase(activity)
                }
            },
            onPurchasePubTeam10PackClick = {
                context.findActivity()?.let { activity ->
                    viewModel.launchPubTeam10PackPurchase(activity)
                }
            },
            onRegisterPubTeamClick = viewModel::registerPubTeam10Pack,
            onClaimPubTeamSeatClick = viewModel::claimPubTeamSeat,
            onRestoreClick = viewModel::restoreProPurchase,
            onDismiss = viewModel::dismissProUnlockSheet
        )
    }

    if (state.showVictoryDialog) {
        VictoryOverlay(
            state = state,
            isSignedInForCompetition = currentUser != null,
            versusBannerState = versusBannerState,
            onPlayAgain = viewModel::onRestartGame,
            onOpenRecords = viewModel::openHighScoresSheet,
            onOpenCosmetics = viewModel::openCosmeticsSheet,
            onDismiss = viewModel::dismissVictoryDialog
        )
    }
}

@Composable
private fun TopHeaderBar(
    selectedCharacter: ThrowCharacter,
    isMultiplayerActive: Boolean,
    onOpenCharacterPicker: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onOpenSequence: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Prominent Game Name Title Lockup (sized cleanly so the header never wraps on compact phones)
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CROSSLINE",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = BrassGoldBright,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = BrassGoldDim.copy(alpha = 0.85f),
                        border = BorderStroke(0.75.dp, BrassGold.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = "DARTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ChalkIvory,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(106.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    BrassGoldBright,
                                    BrassGold.copy(alpha = 0.55f),
                                    androidx.compose.ui.graphics.Color.Transparent
                                )
                            )
                        )
                )
            }

            // Sleek Character Avatar Picker Pill with subtle thin border
            Surface(
                modifier = Modifier
                    .heightIn(min = 26.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenCharacterPicker)
                    .testTag("character_picker_button"),
                shape = RoundedCornerShape(50),
                color = OcheSurface.copy(alpha = 0.85f),
                border = BorderStroke(0.65.dp, OcheBorder.copy(alpha = 0.8f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 3.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = selectedCharacter.avatarRes),
                        contentDescription = stringResource(R.string.cd_character_button),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .border(0.65.dp, selectedCharacter.dartFlightPrimary.copy(alpha = 0.85f), CircleShape)
                    )
                    Text(
                        text = selectedCharacter.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ChalkIvory,
                        maxLines = 1
                    )
                }
            }

            // Sleek Multiplayer (VS) Pill Button with subtle thin border
            Surface(
                modifier = Modifier
                    .heightIn(min = 26.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenMultiplayer)
                    .testTag("multiplayer_button"),
                shape = RoundedCornerShape(50),
                color = if (isMultiplayerActive) EmeraldHitDeep.copy(alpha = 0.85f) else OcheSurface.copy(alpha = 0.85f),
                border = BorderStroke(
                    0.65.dp,
                    if (isMultiplayerActive) EmeraldHit.copy(alpha = 0.8f) else BrassGold.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = stringResource(R.string.cd_multiplayer_button),
                        tint = if (isMultiplayerActive) EmeraldHit else BrassGoldBright,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.multiplayer_button_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMultiplayerActive) EmeraldHit else BrassGoldBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Compact Utility Icons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onOpenCosmetics,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("cosmetics_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = stringResource(R.string.cd_cosmetics_button),
                    tint = BrassGoldBright,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onOpenSequence,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("sequence_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatListNumbered,
                    contentDescription = stringResource(R.string.cd_sequence_button),
                    tint = ChalkIvory,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onRestart,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("restart_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_restart_button),
                    tint = PewterMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    tint = ChalkIvory,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeAndRingBar(
    targetRing: TargetRing,
    playMode: PlayMode,
    isProUnlocked: Boolean,
    onTargetRingSelected: (TargetRing) -> Unit,
    onModeSelected: (PlayMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Doubles | Trebles Switcher
        Surface(
            shape = RoundedCornerShape(50),
            color = OcheSurface,
            border = BorderStroke(1.25.dp, OcheBorder)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                ModePillButton(
                    label = stringResource(R.string.ring_doubles),
                    selected = targetRing == TargetRing.DOUBLES,
                    testTag = "ring_doubles_button",
                    onClick = { onTargetRingSelected(TargetRing.DOUBLES) }
                )
                ModePillButton(
                    label = stringResource(R.string.ring_trebles),
                    selected = targetRing == TargetRing.TREBLES,
                    locked = !isProUnlocked,
                    testTag = "ring_trebles_button",
                    onClick = { onTargetRingSelected(TargetRing.TREBLES) }
                )
            }
        }

        // Scorer | Throw Switcher
        Surface(
            shape = RoundedCornerShape(50),
            color = OcheSurface,
            border = BorderStroke(1.25.dp, OcheBorder)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                ModePillButton(
                    label = stringResource(R.string.mode_scorer),
                    selected = playMode == PlayMode.SCORER,
                    testTag = "mode_scorer_button",
                    onClick = { onModeSelected(PlayMode.SCORER) }
                )
                ModePillButton(
                    label = stringResource(R.string.mode_throw),
                    selected = playMode == PlayMode.THROW_ARCADE,
                    testTag = "mode_throw_button",
                    onClick = { onModeSelected(PlayMode.THROW_ARCADE) }
                )
            }
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    locked: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) BrassGold else OcheSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) OcheObsidian else PewterMuted
        )
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_pro_locked),
                tint = if (selected) OcheObsidian else BrassGold,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun StatsRibbonAndProgress(
    state: GameUiState,
    onSequenceClick: () -> Unit,
    onOpenRecords: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onSequenceClick)
            .testTag("stats_ribbon"),
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.25.dp, BrassGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Enlarged Top Scoreboard Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatChip(
                    label = stringResource(R.string.stat_line_label),
                    value = if (state.isGameComplete) "10/10" else "${state.currentStageIndex + 1}/10",
                    valueColor = BrassGoldBright,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = stringResource(R.string.stat_time_label),
                    value = HighScoreRepository.formatDuration(state.elapsedSeconds),
                    valueColor = ChalkIvory,
                    modifier = Modifier.weight(1.1f)
                )
                StatChip(
                    label = stringResource(R.string.stat_streak_label),
                    value = "${state.currentHitStreak}",
                    valueColor = if (state.currentHitStreak >= 2) EmeraldHit else ChalkIvory,
                    modifier = Modifier.weight(0.95f)
                )
                StatChip(
                    label = stringResource(R.string.stat_darts_label),
                    value = "${state.totalDartsThrown}",
                    valueColor = ChalkIvory,
                    modifier = Modifier.weight(0.95f)
                )

                val paceDelta = state.ghostPaceDeltaVsBest()
                if (paceDelta != null) {
                    val paceText = when {
                        paceDelta < 0 -> "${paceDelta}d"
                        paceDelta == 0 -> "EVEN"
                        else -> "+${paceDelta}d"
                    }
                    val paceColor = when {
                        paceDelta <= 0 -> EmeraldHit
                        else -> CrimsonMiss
                    }
                    StatChip(
                        label = stringResource(R.string.stat_pace_label),
                        value = paceText,
                        valueColor = paceColor,
                        modifier = Modifier.weight(0.95f)
                    )
                }

                // Prominent Personal Records Trophy Card
                Surface(
                    modifier = Modifier
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenRecords)
                        .testTag("records_ribbon_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = BrassGoldDim.copy(alpha = 0.85f),
                    border = BorderStroke(1.25.dp, BrassGold)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = stringResource(R.string.cd_records_button),
                                tint = BrassGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.stat_best_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright
                            )
                        }
                        Text(
                            text = state.activeModeHighScores.bestDarts?.let { "${it}d" }
                                ?: state.activeModeHighScores.bestTimeSeconds?.let {
                                    HighScoreRepository.formatDuration(it)
                                }
                                ?: state.activeModeHighScores.bestHitStreak.takeIf { it > 0 }?.let { "${it}🔥" }
                                ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ChalkIvory
                        )
                    }
                }
            }

            // Enlarged Live 10-Stage Opposite-Ring + Bullseye Sequence Strip
            TargetSequenceStrip(
                stages = state.stages,
                currentStageIndex = state.currentStageIndex,
                clearedSlotsOnCurrentStage = state.clearedSlotsOnCurrentStage,
                completedStages = state.completedStages,
                targetRing = state.settings.targetRing,
                isGameComplete = state.isGameComplete,
                onStageStripClick = onSequenceClick
            )
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(10.dp),
        color = OcheElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, OcheBorder.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PewterMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeedbackBanner(state: GameUiState) {
    val event = state.lastFeedback
    val (text, bg, border, fg) = when (event) {
        is FeedbackEvent.LineCleared -> Quad(
            stringResource(
                R.string.banner_line_cleared,
                event.clearedStageNumber,
                event.dartsTaken,
                event.nextFirstLabel,
                event.nextSecondLabel
            ),
            EmeraldHitDeep,
            EmeraldHit,
            EmeraldHit
        )
        is FeedbackEvent.TargetLocked -> Quad(
            if (event.nextOrderedTargetLabel != null) {
                stringResource(R.string.banner_hit_target_ordered, event.targetLabel, event.nextOrderedTargetLabel)
            } else {
                stringResource(R.string.banner_hit_target, event.targetLabel)
            },
            EmeraldHitDeep.copy(alpha = 0.7f),
            EmeraldHit.copy(alpha = 0.6f),
            EmeraldHit
        )
        is FeedbackEvent.AlreadyCleared -> Quad(
            stringResource(R.string.banner_already_cleared, event.targetLabel, event.remainingLabels),
            BrassGoldDim,
            BrassGold.copy(alpha = 0.7f),
            BrassGoldBright
        )
        is FeedbackEvent.MissedBed -> Quad(
            if (event.missedTargetLabel != null && event.nextOrderedTargetLabel != null) {
                stringResource(
                    R.string.banner_miss_bed_ordered,
                    event.bedLabel,
                    event.missedTargetLabel,
                    event.nextOrderedTargetLabel
                )
            } else {
                stringResource(R.string.banner_miss_bed, event.bedLabel, event.remainingLabels)
            },
            OcheSurface,
            OcheBorder,
            PewterMuted
        )
        is FeedbackEvent.MissedBoard -> Quad(
            if (event.missedTargetLabel != null && event.nextOrderedTargetLabel != null) {
                stringResource(
                    R.string.banner_miss_board_ordered,
                    event.missedTargetLabel,
                    event.nextOrderedTargetLabel
                )
            } else {
                stringResource(R.string.banner_miss_board, event.remainingLabels)
            },
            OcheSurface,
            CrimsonMiss.copy(alpha = 0.4f),
            PewterMuted
        )
        is FeedbackEvent.DartDropped -> Quad(
            if (event.missedTargetLabel != null && event.nextOrderedTargetLabel != null) {
                stringResource(
                    R.string.banner_dart_dropped_ordered,
                    event.missedTargetLabel,
                    event.nextOrderedTargetLabel
                )
            } else if (event.intendedBedLabel != null) {
                stringResource(R.string.banner_dart_dropped, event.intendedBedLabel, event.remainingLabels)
            } else {
                stringResource(R.string.banner_dart_dropped_generic, event.remainingLabels)
            },
            CrimsonMissDeep,
            CrimsonMiss,
            CrimsonMiss
        )
        FeedbackEvent.GameWon -> Quad(
            stringResource(R.string.victory_title),
            EmeraldHitDeep,
            EmeraldHit,
            EmeraldHit
        )
        null -> {
            val activeRequired = state.activeRequiredSlot
            val activeLabel = activeRequired?.let { state.labelForSlot(it) }
            val nextIfMissed = state.nextRequiredSlotIfMissed()?.let { state.labelForSlot(it) }
            Quad(
                if (activeLabel != null && nextIfMissed != null) {
                    if (state.settings.playMode == PlayMode.SCORER) {
                        stringResource(
                            R.string.scorer_hint_ordered,
                            state.currentArrowInVisit,
                            activeLabel,
                            nextIfMissed
                        )
                    } else {
                        stringResource(
                            R.string.throw_hint_ready_ordered,
                            state.currentArrowInVisit,
                            activeLabel
                        )
                    }
                } else if (state.settings.playMode == PlayMode.SCORER) {
                    stringResource(R.string.scorer_hint)
                } else {
                    stringResource(R.string.throw_hint_ready)
                },
                OcheSurface.copy(alpha = 0.75f),
                OcheBorder.copy(alpha = 0.55f),
                PewterMuted
            )
        }
    }

    AnimatedContent(
        targetState = Pair(state.feedbackNonce, text),
        transitionSpec = {
            (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 })
        },
        label = "feedback_banner"
    ) { (_, displayText) ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 25.dp)
                .testTag("feedback_banner"),
            shape = MaterialTheme.shapes.small,
            color = bg,
            border = BorderStroke(1.dp, border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
