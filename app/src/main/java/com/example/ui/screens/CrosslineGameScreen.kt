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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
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
import com.example.competition.FriendsRepository
import com.example.competition.FriendsViewModel
import com.example.competition.GlobalLeaderboardRepository
import com.example.competition.GlobalLeaderboardViewModel
import com.example.competition.PubLeagueRepository
import com.example.competition.PubLeagueViewModel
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
import com.example.competition.LeaderboardUiState
import com.example.multiplayer.MatchRoom
import com.example.multiplayer.MultiplayerRepository
import com.example.multiplayer.MultiplayerViewModel
import com.example.multiplayer.VersusBannerState
import com.example.practice.RecordedCircuitAttempt
import com.example.profile.PlayerProfileRepository
import com.example.profile.PlayerProfileUiState
import com.example.profile.PlayerProfileViewModel
import com.example.ui.components.ArenaAtmosphereLayer
import com.example.ui.components.ArenaLayoutMode
import com.example.ui.components.ArenaLayoutPolicy
import com.example.ui.components.ArenaNavigationRail
import com.example.ui.components.CharacterPickerSheet
import com.example.ui.components.CosmeticsSheet
import com.example.ui.components.DailyChallengeSheet
import com.example.ui.components.DartboardCanvas
import com.example.ui.components.HighScoresSheet
import com.example.ui.components.LivePracticeCameraScreen
import com.example.ui.components.MultiplayerLobbySheet
import com.example.ui.components.MyPlayerProfileSheet
import com.example.ui.components.ProUnlockSheet
import com.example.ui.components.SequenceModalSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.ShareStageCornerPill
import com.example.ui.components.SocialShareStageDialog
import com.example.ui.components.TargetControlDeck
import com.example.ui.components.TargetSequenceStrip
import com.example.ui.components.VersusHudBanner
import com.example.ui.components.VictoryOverlay
import com.example.ui.theme.AppPalette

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
    var showProfileSheet by remember { mutableStateOf(false) }
    var showLiveCamera by remember { mutableStateOf(false) }
    var showShareStageDialog by remember { mutableStateOf(false) }
    var lastRecordedAttempt by remember { mutableStateOf<RecordedCircuitAttempt?>(null) }
    var activeLeaderboardViewModel by remember { mutableStateOf<GlobalLeaderboardViewModel?>(null) }
    var cachedProfileName by remember(currentUser?.uid) {
        mutableStateOf(currentUser?.publicCompetitionName())
    }
    var cachedHomePub by remember(currentUser?.uid, state.settings.pubTeamName) {
        mutableStateOf(state.settings.pubTeamName)
    }
    val openLivePracticeCamera: () -> Unit = {
        viewModel.setPlayMode(PlayMode.SCORER)
        showLiveCamera = true
    }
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
            is FeedbackEvent.RobinHood,
            FeedbackEvent.GameWon,
            is FeedbackEvent.TimeExpired,
            is FeedbackEvent.TimedCleared -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
    val activePalette = state.settings.appPalette

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(activePalette.bgBottom)
    ) {
        // Edge-to-edge championship pub darts arena backdrop artwork
        Image(
            painter = painterResource(id = R.drawable.img_arena_backdrop_1797335478816),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dynamic palette color-grading wash & overhead oche spotlight vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            activePalette.bgTop.copy(alpha = 0.56f),
                            activePalette.bgBottom.copy(alpha = 0.70f),
                            activePalette.bgBottom.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        // Animated volumetric oche lamp beam & floating dust motes
        ArenaAtmosphereLayer(
            palette = activePalette,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val layoutMode = ArenaLayoutPolicy.classify(
                widthDp = maxWidth.value,
                heightDp = maxHeight.value
            )
            val isLandscapeArena = layoutMode == ArenaLayoutMode.TABLET_LANDSCAPE ||
                layoutMode == ArenaLayoutMode.MOBILE_LANDSCAPE
            val isTabletPortrait = layoutMode == ArenaLayoutMode.TABLET_PORTRAIT
            val isShortMobilePortrait = layoutMode == ArenaLayoutMode.MOBILE_PORTRAIT && maxHeight < 710.dp

            if (isLandscapeArena) {
                val isMobileLandscape = layoutMode == ArenaLayoutMode.MOBILE_LANDSCAPE
                val railWidthDp = if (isMobileLandscape) 58f else 72f
                val consoleWidth = ArenaLayoutPolicy.landscapeConsoleWidthDp(
                    totalWidthDp = maxWidth.value,
                    totalHeightDp = maxHeight.value,
                    railWidthDp = railWidthDp
                ).dp

                // Board-maximizing Tablet & Mobile Landscape Arena:
                // Left Navigation Rail + Full-Height Edge-to-Edge Hero Dartboard + Unified Right Command Console.
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isMobileLandscape) 6.dp else 12.dp,
                            vertical = if (isMobileLandscape) 4.dp else 8.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(if (isMobileLandscape) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArenaNavigationRail(
                        selectedCharacter = state.settings.selectedCharacter,
                        isMultiplayerActive = isMultiplayerActive,
                        palette = activePalette,
                        compact = isMobileLandscape,
                        onCyclePalette = viewModel::cycleNextPalette,
                        onOpenCharacterPicker = { showCharacterSheet = true },
                        onOpenMultiplayer = viewModel::openMultiplayerSheet,
                        onOpenCosmetics = viewModel::openCosmeticsSheet,
                        onRestart = viewModel::onRestartGame,
                        onOpenSettings = { showSettingsSheet = true }
                    )

                    // Center Hero Stage: Full-height square dartboard with zero top-bar height loss
                    Box(
                        modifier = Modifier
                            .weight(1f)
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
                        DailyStreakCornerPill(
                            state = state,
                            palette = activePalette,
                            onClick = viewModel::openDailyChallengeSheet,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 2.dp, start = 2.dp)
                        )
                        if (state.settings.playMode == PlayMode.SCORER && !state.isGameComplete) {
                            ScorerFilmRunPill(
                                palette = activePalette,
                                onClick = openLivePracticeCamera,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 2.dp)
                            )
                        }
                        ShareStageCornerPill(
                            palette = activePalette,
                            onClick = { showShareStageDialog = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = 2.dp, end = 2.dp)
                        )
                    }

                    // Right Unified Command Console (scrollable on short screens so nothing ever clips)
                    Column(
                        modifier = Modifier
                            .width(consoleWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(
                            space = if (isMobileLandscape) 5.dp else 9.dp,
                            alignment = Alignment.CenterVertically
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!isMobileLandscape) {
                            LandscapeConsoleBrandHeader(palette = activePalette)
                        }
                        ModeAndRingBar(
                            targetRing = state.settings.targetRing,
                            playMode = state.settings.playMode,
                            isProUnlocked = state.isProUnlocked,
                            isTimedMode = state.settings.isTimedMode,
                            timeLimitSeconds = state.settings.timeLimitSeconds,
                            palette = activePalette,
                            compact = true,
                            onTargetRingSelected = viewModel::setTargetRing,
                            onModeSelected = viewModel::setPlayMode,
                            onToggleTimedMode = { viewModel.setTimedMode(!state.settings.isTimedMode) }
                        )
                        StatsRibbonAndProgress(
                            state = state,
                            palette = activePalette,
                            compact = isMobileLandscape || consoleWidth < 340.dp,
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
                        FeedbackBanner(
                            state = state,
                            palette = activePalette,
                            compact = isMobileLandscape
                        )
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
                            onShowVictoryTapped = viewModel::openVictoryDialog,
                            palette = activePalette,
                            compact = isMobileLandscape
                        )
                    }
                }
            } else {
                // Portrait Arena for Mobile Portrait and Tablet Portrait:
                // - On Mobile Portrait: streamlined chrome + edge-to-edge dartboard container (2dp side margin)
                // - On Tablet Portrait: uncapped full-width hero dartboard + balanced centered top/bottom decks
                val chromeMaxWidth = if (isTabletPortrait) 760.dp else 560.dp
                val chromeHorizontalPadding = if (isTabletPortrait) 16.dp else 8.dp
                val boardHorizontalPadding = if (isTabletPortrait) 10.dp else 2.dp
                val sectionSpacing = when {
                    isTabletPortrait -> 8.dp
                    isShortMobilePortrait -> 2.dp
                    else -> 4.dp
                }
                val compactChrome = !isTabletPortrait

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = if (isTabletPortrait) 8.dp else 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = chromeMaxWidth)
                            .padding(horizontal = chromeHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TopHeaderBar(
                            selectedCharacter = state.settings.selectedCharacter,
                            isMultiplayerActive = isMultiplayerActive,
                            palette = activePalette,
                            compact = compactChrome,
                            onCyclePalette = viewModel::cycleNextPalette,
                            onOpenCharacterPicker = { showCharacterSheet = true },
                            onOpenMultiplayer = viewModel::openMultiplayerSheet,
                            onOpenCosmetics = viewModel::openCosmeticsSheet,
                            onRestart = viewModel::onRestartGame,
                            onOpenSettings = { showSettingsSheet = true }
                        )
                        ModeAndRingBar(
                            targetRing = state.settings.targetRing,
                            playMode = state.settings.playMode,
                            isProUnlocked = state.isProUnlocked,
                            isTimedMode = state.settings.isTimedMode,
                            timeLimitSeconds = state.settings.timeLimitSeconds,
                            palette = activePalette,
                            compact = compactChrome,
                            onTargetRingSelected = viewModel::setTargetRing,
                            onModeSelected = viewModel::setPlayMode,
                            onToggleTimedMode = { viewModel.setTimedMode(!state.settings.isTimedMode) }
                        )
                        StatsRibbonAndProgress(
                            state = state,
                            palette = activePalette,
                            compact = compactChrome,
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

                    // Centralized Hero Dartboard filling full width & all remaining middle height (uncapped on tablets!)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = boardHorizontalPadding),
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
                        DailyStreakCornerPill(
                            state = state,
                            palette = activePalette,
                            onClick = viewModel::openDailyChallengeSheet,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 2.dp, start = 4.dp)
                        )
                        if (state.settings.playMode == PlayMode.SCORER && !state.isGameComplete) {
                            ScorerFilmRunPill(
                                palette = activePalette,
                                onClick = openLivePracticeCamera,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 4.dp)
                            )
                        }
                        ShareStageCornerPill(
                            palette = activePalette,
                            onClick = { showShareStageDialog = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = 2.dp, end = 4.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isTabletPortrait) 720.dp else 560.dp)
                            .padding(horizontal = chromeHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FeedbackBanner(state = state, palette = activePalette, compact = compactChrome)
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
                            onShowVictoryTapped = viewModel::openVictoryDialog,
                            palette = activePalette,
                            compact = compactChrome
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

    if (showShareStageDialog) {
        SocialShareStageDialog(
            state = state,
            homePubName = cachedHomePub,
            palette = activePalette,
            onDismiss = { showShareStageDialog = false }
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
            playerProfileName = cachedProfileName,
            onOpenProfile = { showProfileSheet = true },
            onOpenLiveCamera = openLivePracticeCamera,
            onOpenProUnlock = viewModel::openProUnlockSheet,
            onOpenCosmetics = viewModel::openCosmeticsSheet,
            onOpenRecords = viewModel::openHighScoresSheet,
            onTimedModeChange = viewModel::setTimedMode,
            onTimeLimitChange = viewModel::setTimeLimitSeconds,
            onPaletteChange = viewModel::setAppPalette,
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

            DisposableEffect(leaderboardViewModel) {
                activeLeaderboardViewModel = leaderboardViewModel
                onDispose {
                    if (activeLeaderboardViewModel === leaderboardViewModel) {
                        activeLeaderboardViewModel = null
                    }
                }
            }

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

            val playerProfileViewModel: PlayerProfileViewModel = viewModel(
                key = "profile_${signedInUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PlayerProfileViewModel(
                            repository = PlayerProfileRepository(db),
                            currentUserId = signedInUser.uid,
                            defaultDisplayName = signedInUser.publicCompetitionName()
                        )
                    }
                }
            )

            val friendsViewModel: FriendsViewModel = viewModel(
                key = "friends_${signedInUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FriendsViewModel(
                            repository = FriendsRepository(db),
                            currentUserId = signedInUser.uid
                        )
                    }
                }
            )

            val pubLeagueViewModel: PubLeagueViewModel = viewModel(
                key = "pub_league_${signedInUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        PubLeagueViewModel(
                            repository = PubLeagueRepository(app),
                            currentUserId = signedInUser.uid,
                            defaultDisplayName = signedInUser.publicCompetitionName()
                        )
                    }
                }
            )

            val myProfileState by playerProfileViewModel.myProfileState.collectAsStateWithLifecycle()
            val doublesBoardState by leaderboardViewModel.doublesLeaderboard.collectAsStateWithLifecycle()
            val treblesBoardState by leaderboardViewModel.treblesLeaderboard.collectAsStateWithLifecycle()
            val myProfile = (myProfileState as? PlayerProfileUiState.Ready)?.profile

            LaunchedEffect(myProfile?.displayName, myProfile?.homePub, signedInUser.uid, state.settings.pubTeamName) {
                cachedProfileName = myProfile?.displayName?.takeIf { it.isNotBlank() }
                    ?: signedInUser.publicCompetitionName()
                cachedHomePub = myProfile?.homePub?.takeIf { it.isNotBlank() }
                    ?: state.settings.pubTeamName
            }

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

            // Sync personal records, streaks, custom profile nickname, and home pub to global competition & national pub league whenever updated
            LaunchedEffect(
                state.highScores,
                state.settings.selectedCharacter,
                state.settings.pubTeamName,
                myProfile?.displayName,
                myProfile?.homePub,
                myProfile?.location
            ) {
                val effectivePub = myProfile?.homePub?.takeIf { it.isNotBlank() } ?: state.settings.pubTeamName
                leaderboardViewModel.syncAllLocalRecords(
                    records = state.highScores,
                    character = state.settings.selectedCharacter,
                    registeredPubName = effectivePub,
                    displayNameOverride = myProfile?.displayName
                )
                pubLeagueViewModel.syncLocalRecordsToPubLeague(
                    records = state.highScores,
                    character = state.settings.selectedCharacter,
                    pubName = effectivePub,
                    locationHint = myProfile?.location.orEmpty(),
                    displayNameOverride = myProfile?.displayName
                )
            }

            LaunchedEffect(myProfile?.avatarIconId) {
                val cloudIcon = myProfile?.avatarIconOrDefault() ?: return@LaunchedEffect
                viewModel.syncAvatarIconFromCloud(cloudIcon)
            }

            if (showProfileSheet) {
                val myDoublesEntry = (doublesBoardState as? LeaderboardUiState.Success)
                    ?.entries
                    ?.firstOrNull { it.userId == signedInUser.uid }
                val myTreblesEntry = (treblesBoardState as? LeaderboardUiState.Success)
                    ?.entries
                    ?.firstOrNull { it.userId == signedInUser.uid }
                MyPlayerProfileSheet(
                    profileViewModel = playerProfileViewModel,
                    selectedCharacter = state.settings.selectedCharacter,
                    selectedAvatarIcon = state.settings.selectedAvatarIcon,
                    localRecords = state.highScores,
                    doublesCloudEntry = myDoublesEntry,
                    treblesCloudEntry = myTreblesEntry,
                    savedPubName = state.settings.pubTeamName,
                    palette = activePalette,
                    onSelectAvatarIcon = viewModel::setSelectedAvatarIcon,
                    onProfileSaved = { savedName, savedHomePub ->
                        cachedProfileName = savedName
                        val effectivePub = savedHomePub.ifBlank { state.settings.pubTeamName }
                        leaderboardViewModel.syncAllLocalRecords(
                            records = state.highScores,
                            character = state.settings.selectedCharacter,
                            registeredPubName = effectivePub,
                            displayNameOverride = savedName
                        )
                        pubLeagueViewModel.syncLocalRecordsToPubLeague(
                            records = state.highScores,
                            character = state.settings.selectedCharacter,
                            pubName = effectivePub,
                            locationHint = myProfile?.location.orEmpty(),
                            displayNameOverride = savedName
                        )
                    },
                    onOpenCompetitionVideos = {
                        showProfileSheet = false
                        viewModel.openHighScoresSheet()
                    },
                    onOpenLiveCamera = {
                        showProfileSheet = false
                        openLivePracticeCamera()
                    },
                    onDismiss = { showProfileSheet = false }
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
                    pubLeagueViewModel = pubLeagueViewModel,
                    friendsViewModel = friendsViewModel,
                    profileViewModel = playerProfileViewModel,
                    savedPubName = cachedHomePub,
                    palette = activePalette,
                    lastRecordedAttempt = lastRecordedAttempt,
                    onOpenMyProfile = {
                        viewModel.dismissHighScoresSheet()
                        showProfileSheet = true
                    },
                    onOpenPubTeamPack = {
                        viewModel.dismissHighScoresSheet()
                        viewModel.openProUnlockSheet()
                    },
                    onOpenLiveCamera = {
                        viewModel.dismissHighScoresSheet()
                        openLivePracticeCamera()
                    },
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

        if (showProfileSheet) {
            MyPlayerProfileSheet(
                profileViewModel = null,
                selectedCharacter = state.settings.selectedCharacter,
                selectedAvatarIcon = state.settings.selectedAvatarIcon,
                localRecords = state.highScores,
                doublesCloudEntry = null,
                treblesCloudEntry = null,
                savedPubName = state.settings.pubTeamName,
                palette = activePalette,
                onSelectAvatarIcon = viewModel::setSelectedAvatarIcon,
                onProfileSaved = { _, _ -> },
                onOpenCompetitionVideos = {
                    showProfileSheet = false
                    viewModel.openHighScoresSheet()
                },
                onOpenLiveCamera = {
                    showProfileSheet = false
                    openLivePracticeCamera()
                },
                onDismiss = { showProfileSheet = false }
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
                leaderboardViewModel = null,
                friendsViewModel = null,
                profileViewModel = null,
                savedPubName = cachedHomePub,
                palette = activePalette,
                lastRecordedAttempt = lastRecordedAttempt,
                onOpenMyProfile = {
                    viewModel.dismissHighScoresSheet()
                    showProfileSheet = true
                },
                onOpenPubTeamPack = {
                    viewModel.dismissHighScoresSheet()
                    viewModel.openProUnlockSheet()
                },
                onOpenLiveCamera = {
                    viewModel.dismissHighScoresSheet()
                    openLivePracticeCamera()
                },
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

    if (state.showVictoryDialog && !showLiveCamera) {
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

    if (state.showDailyChallengeSheet) {
        DailyChallengeSheet(
            challenge = state.dailyChallenge,
            progress = state.dailyProgress,
            isDailyChallengeActive = state.isDailyChallengeRun,
            palette = activePalette,
            onStartDailyChallenge = viewModel::startDailyChallengeRun,
            onFilmDailyChallenge = {
                viewModel.startDailyChallengeRun()
                openLivePracticeCamera()
            },
            onExitDailyMode = viewModel::exitDailyChallengeMode,
            onDismiss = viewModel::dismissDailyChallengeSheet
        )
    }

    if (showLiveCamera) {
        LivePracticeCameraScreen(
            state = state,
            defaultDisplayName = cachedProfileName ?: state.settings.selectedCharacter.displayName,
            homePubName = cachedHomePub,
            leaderboardViewModel = activeLeaderboardViewModel,
            palette = activePalette,
            onTargetTapped = viewModel::onTargetButtonTapped,
            onMissTapped = viewModel::onMissButtonTapped,
            onUndoTapped = viewModel::onUndo,
            onStartFreshRun = viewModel::onRestartGame,
            onAttemptSaved = { attempt -> lastRecordedAttempt = attempt },
            onOpenLeaderboards = {
                showLiveCamera = false
                viewModel.openHighScoresSheet()
            },
            onClose = { showLiveCamera = false }
        )
    }
}

@Composable
private fun TopHeaderBar(
    selectedCharacter: ThrowCharacter,
    isMultiplayerActive: Boolean,
    palette: AppPalette,
    onCyclePalette: () -> Unit,
    onOpenCharacterPicker: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    compact: Boolean = false
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 5.dp)
    ) {
        if (compact) {
            // Razor-slim single-line flanked brand header on mobile portrait to maximize dartboard height
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(androidx.compose.ui.graphics.Color.Transparent, palette.primaryAccent.copy(alpha = 0.7f))
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "CROSSLINE",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp),
                            fontWeight = FontWeight.Black,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(1.6f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = palette.primaryBright,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = palette.primaryDim.copy(alpha = 0.9f),
                        border = BorderStroke(0.85.dp, palette.primaryAccent.copy(alpha = 0.9f))
                    ) {
                        Text(
                            text = "DARTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(9.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = androidx.compose.ui.unit.TextUnit(1f, androidx.compose.ui.unit.TextUnitType.Sp)
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.secondaryAccent.copy(alpha = 0.7f), androidx.compose.ui.graphics.Color.Transparent)
                            )
                        )
                )
            }
        } else {
            // Centered Championship Title Lockup on Tablet Portrait
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CROSSLINE",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(24f, androidx.compose.ui.unit.TextUnitType.Sp),
                            fontWeight = FontWeight.Black,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(2.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = palette.primaryBright,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = palette.primaryDim.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.9f))
                    ) {
                        Text(
                            text = "DARTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(196.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    androidx.compose.ui.graphics.Color.Transparent,
                                    palette.primaryAccent.copy(alpha = 0.7f),
                                    palette.primaryBright,
                                    palette.secondaryAccent.copy(alpha = 0.7f),
                                    androidx.compose.ui.graphics.Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // User-Friendly Labeled Quick Action Dock with brushed-metal glass gradient & specular top rim
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    colors = listOf(
                        palette.primaryBright.copy(alpha = 0.42f),
                        palette.border.copy(alpha = 0.85f),
                        palette.bgBottom.copy(alpha = 0.9f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.surfaceElevated.copy(alpha = 0.94f),
                                palette.surface.copy(alpha = 0.92f),
                                palette.bgBottom.copy(alpha = 0.95f)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    androidx.compose.ui.graphics.Color.Transparent,
                                    palette.primaryBright.copy(alpha = 0.55f),
                                    androidx.compose.ui.graphics.Color.Transparent
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compact) 2.5.dp else 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.dp)
                ) {
                // 1. Thrower Character Picker
                HeaderActionSlot(
                    label = selectedCharacter.shortName,
                    labelColor = palette.textPrimary,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.7f),
                    borderColor = selectedCharacter.dartFlightPrimary.copy(alpha = 0.55f),
                    testTag = "character_picker_button",
                    onClick = onOpenCharacterPicker,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Image(
                            painter = painterResource(id = selectedCharacter.avatarRes),
                            contentDescription = stringResource(R.string.cd_character_button),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (compact) 18.dp else 21.dp)
                                .clip(CircleShape)
                                .border(1.dp, selectedCharacter.dartFlightPrimary.copy(alpha = 0.9f), CircleShape)
                        )
                    }
                )

                // 2. Color Theme Palette Switcher (dual-swatch preview)
                HeaderActionSlot(
                    label = stringResource(R.string.dock_label_theme),
                    labelColor = palette.primaryBright,
                    containerColor = palette.primaryDim.copy(alpha = 0.55f),
                    borderColor = palette.primaryAccent.copy(alpha = 0.65f),
                    testTag = "palette_cycle_button",
                    onClick = onCyclePalette,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-4).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 11.dp else 13.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryBright)
                                    .border(1.dp, palette.bgBottom, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 11.dp else 13.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondaryAccent)
                                    .border(1.dp, palette.bgBottom, CircleShape)
                            )
                        }
                    }
                )

                // 3. Multiplayer / VS AI & Online Match
                HeaderActionSlot(
                    label = stringResource(
                        if (isMultiplayerActive) R.string.dock_label_vs_live else R.string.dock_label_vs
                    ),
                    labelColor = if (isMultiplayerActive) palette.hitColor else palette.primaryBright,
                    containerColor = if (isMultiplayerActive) {
                        palette.hitDeep.copy(alpha = 0.85f)
                    } else {
                        palette.surfaceElevated.copy(alpha = 0.45f)
                    },
                    borderColor = if (isMultiplayerActive) {
                        palette.hitColor.copy(alpha = 0.85f)
                    } else {
                        palette.border.copy(alpha = 0.5f)
                    },
                    testTag = "multiplayer_button",
                    onClick = onOpenMultiplayer,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = stringResource(R.string.cd_multiplayer_button),
                            tint = if (isMultiplayerActive) palette.hitColor else palette.primaryBright,
                            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                        )
                    }
                )

                // 4. Boards & Darts Upgrades (Gear)
                HeaderActionSlot(
                    label = stringResource(R.string.dock_label_gear),
                    labelColor = palette.textPrimary,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.45f),
                    borderColor = palette.border.copy(alpha = 0.5f),
                    testTag = "cosmetics_button",
                    onClick = onOpenCosmetics,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_cosmetics_button),
                            tint = palette.primaryBright,
                            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                        )
                    }
                )

                // 5. New Game (Restart)
                HeaderActionSlot(
                    label = stringResource(R.string.dock_label_new),
                    labelColor = palette.textMuted,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.35f),
                    borderColor = palette.border.copy(alpha = 0.4f),
                    testTag = "restart_button",
                    onClick = onRestart,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_restart_button),
                            tint = palette.textPrimary,
                            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                        )
                    }
                )

                // 6. Rules & Settings
                HeaderActionSlot(
                    label = stringResource(R.string.dock_label_rules),
                    labelColor = palette.textMuted,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.35f),
                    borderColor = palette.border.copy(alpha = 0.4f),
                    testTag = "settings_button",
                    onClick = onOpenSettings,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                    iconContent = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.cd_settings_button),
                            tint = palette.textPrimary,
                            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                        )
                    }
                )
            }
            }
        }
    }
}

@Composable
private fun HeaderActionSlot(
    label: String,
    labelColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    iconContent: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 2.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier.height(if (compact) 18.dp else 21.dp),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(
                        if (compact) 9.5f else 11f,
                        androidx.compose.ui.unit.TextUnitType.Sp
                    )
                ),
                fontWeight = FontWeight.Bold,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeAndRingBar(
    targetRing: TargetRing,
    playMode: PlayMode,
    isProUnlocked: Boolean,
    isTimedMode: Boolean,
    timeLimitSeconds: Long,
    palette: AppPalette,
    onTargetRingSelected: (TargetRing) -> Unit,
    onModeSelected: (PlayMode) -> Unit,
    onToggleTimedMode: () -> Unit,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Doubles | Trebles Switcher
        Surface(
            modifier = if (compact) Modifier.weight(1.15f) else Modifier,
            shape = RoundedCornerShape(50),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                ModePillButton(
                    label = stringResource(R.string.ring_doubles),
                    selected = targetRing == TargetRing.DOUBLES,
                    palette = palette,
                    testTag = "ring_doubles_button",
                    compact = compact,
                    modifier = if (compact) Modifier.weight(1f) else Modifier,
                    onClick = { onTargetRingSelected(TargetRing.DOUBLES) }
                )
                ModePillButton(
                    label = stringResource(R.string.ring_trebles),
                    selected = targetRing == TargetRing.TREBLES,
                    locked = !isProUnlocked,
                    palette = palette,
                    testTag = "ring_trebles_button",
                    compact = compact,
                    modifier = if (compact) Modifier.weight(1f) else Modifier,
                    onClick = { onTargetRingSelected(TargetRing.TREBLES) }
                )
            }
        }

        // Timed Mode Quick Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isTimedMode) palette.primaryDim.copy(alpha = 0.65f) else palette.surface,
            border = BorderStroke(1.dp, if (isTimedMode) palette.primaryAccent else palette.border),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onToggleTimedMode)
                .testTag("timed_mode_quick_toggle")
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 9.dp,
                    vertical = if (compact) 5.dp else 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = stringResource(R.string.settings_timed_mode_title),
                    tint = if (isTimedMode) palette.primaryBright else palette.textMuted,
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
                Text(
                    text = if (isTimedMode) "${timeLimitSeconds}s" else stringResource(R.string.stat_timed_mode_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(
                            if (compact) 10.5f else 11.5f,
                            androidx.compose.ui.unit.TextUnitType.Sp
                        ),
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isTimedMode) palette.primaryBright else palette.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Scorer | Throw Switcher
        Surface(
            modifier = if (compact) Modifier.weight(1.05f) else Modifier,
            shape = RoundedCornerShape(50),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                ModePillButton(
                    label = stringResource(R.string.mode_scorer),
                    selected = playMode == PlayMode.SCORER,
                    palette = palette,
                    testTag = "mode_scorer_button",
                    compact = compact,
                    modifier = if (compact) Modifier.weight(1f) else Modifier,
                    onClick = { onModeSelected(PlayMode.SCORER) }
                )
                ModePillButton(
                    label = stringResource(R.string.mode_throw),
                    selected = playMode == PlayMode.THROW_ARCADE,
                    palette = palette,
                    testTag = "mode_throw_button",
                    compact = compact,
                    modifier = if (compact) Modifier.weight(1f) else Modifier,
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
    palette: AppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.primaryAccent else palette.surface)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 6.dp else 14.dp,
                vertical = if (compact) 5.dp else 7.dp
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
    ) {
        Text(
            text = label,
            style = if (compact) {
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp)
                )
            } else {
                MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.bgBottom else palette.textMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_pro_locked),
                tint = if (selected) palette.bgBottom else palette.primaryAccent,
                modifier = Modifier.size(if (compact) 11.dp else 14.dp)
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
    palette: AppPalette,
    onSequenceClick: () -> Unit,
    onOpenRecords: () -> Unit,
    compact: Boolean = false
) {
    val timeLabel = if (state.settings.isTimedMode) {
        stringResource(R.string.stat_time_remaining_label)
    } else {
        stringResource(R.string.stat_time_label)
    }
    val timeValue = if (state.settings.isTimedMode) {
        HighScoreRepository.formatDuration(state.remainingTimeSeconds)
    } else {
        HighScoreRepository.formatDuration(state.elapsedSeconds)
    }
    val timeColor = if (state.settings.isTimedMode && (state.isTimeExpired || state.isTimeRunningLow)) {
        palette.missColor
    } else {
        palette.textPrimary
    }
    val paceDelta = state.ghostPaceDeltaVsBest()
    val bestSummaryText = state.activeModeHighScores.bestDarts?.let { "${it}d" }
        ?: state.activeModeHighScores.bestTimeSeconds?.let {
            HighScoreRepository.formatDuration(it)
        }
        ?: state.activeModeHighScores.bestHitStreak.takeIf { it > 0 }?.let { "${it}🔥" }
        ?: "—"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
            .clickable(onClick = onSequenceClick)
            .testTag("stats_ribbon"),
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = palette.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 6.dp else 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
        ) {
            if (compact) {
                // Sleek divider-separated inline mobile scoreboard (zero nested-card clutter or clipping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactInlineStat(
                        label = stringResource(R.string.stat_accuracy_label),
                        value = "${state.accuracyPercent}%",
                        valueColor = if (state.accuracyPercent >= 50) palette.hitColor else palette.primaryBright,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    StatHairlineDivider(palette)
                    CompactInlineStat(
                        label = if (state.settings.isTimedMode) {
                            stringResource(R.string.stat_time_left_short)
                        } else {
                            timeLabel
                        },
                        value = timeValue,
                        valueColor = timeColor,
                        palette = palette,
                        modifier = Modifier.weight(1.15f)
                    )
                    StatHairlineDivider(palette)
                    CompactInlineStat(
                        label = stringResource(R.string.stat_streak_label),
                        value = if (state.currentHitStreak >= 2) "${state.currentHitStreak}🔥" else "${state.currentHitStreak}",
                        valueColor = if (state.currentHitStreak >= 2) palette.hitColor else palette.textPrimary,
                        palette = palette,
                        modifier = Modifier.weight(0.95f)
                    )
                    StatHairlineDivider(palette)
                    CompactInlineStat(
                        label = stringResource(R.string.stat_darts_label),
                        value = "${state.totalDartsThrown}",
                        valueColor = palette.textPrimary,
                        palette = palette,
                        modifier = Modifier.weight(0.85f)
                    )
                    if (paceDelta != null) {
                        StatHairlineDivider(palette)
                        CompactInlineStat(
                            label = stringResource(R.string.stat_pace_label),
                            value = when {
                                paceDelta < 0 -> "${paceDelta}d"
                                paceDelta == 0 -> "0d"
                                else -> "+${paceDelta}d"
                            },
                            valueColor = if (paceDelta <= 0) palette.hitColor else palette.missColor,
                            palette = palette,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    // Compact Records Trophy Pill
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenRecords)
                            .testTag("records_ribbon_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = palette.primaryDim.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.primaryAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = stringResource(R.string.cd_records_button),
                                tint = palette.primaryBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = bestSummaryText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                // Wide/tablet boxed scoreboard tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatChip(
                        label = stringResource(R.string.stat_accuracy_label),
                        value = "${state.accuracyPercent}%",
                        valueColor = if (state.accuracyPercent >= 50) palette.hitColor else palette.primaryBright,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        label = timeLabel,
                        value = timeValue,
                        valueColor = timeColor,
                        palette = palette,
                        modifier = Modifier.weight(1.1f)
                    )
                    StatChip(
                        label = stringResource(R.string.stat_streak_label),
                        value = if (state.currentHitStreak >= 2) "${state.currentHitStreak}🔥" else "${state.currentHitStreak}",
                        valueColor = if (state.currentHitStreak >= 2) palette.hitColor else palette.textPrimary,
                        palette = palette,
                        modifier = Modifier.weight(0.95f)
                    )
                    StatChip(
                        label = stringResource(R.string.stat_darts_label),
                        value = "${state.totalDartsThrown}",
                        valueColor = palette.textPrimary,
                        palette = palette,
                        modifier = Modifier.weight(0.95f)
                    )
                    if (paceDelta != null) {
                        val paceText = when {
                            paceDelta < 0 -> "${paceDelta}d"
                            paceDelta == 0 -> "EVEN"
                            else -> "+${paceDelta}d"
                        }
                        val paceColor = if (paceDelta <= 0) palette.hitColor else palette.missColor
                        StatChip(
                            label = stringResource(R.string.stat_pace_label),
                            value = paceText,
                            valueColor = paceColor,
                            palette = palette,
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
                        color = palette.primaryDim.copy(alpha = 0.85f),
                        border = BorderStroke(1.25.dp, palette.primaryAccent)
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
                                    tint = palette.primaryBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.stat_best_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primaryBright
                                )
                            }
                            Text(
                                text = bestSummaryText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Live 10-Stage Opposite-Ring + Bullseye Sequence Strip
            TargetSequenceStrip(
                stages = state.stages,
                currentStageIndex = state.currentStageIndex,
                clearedSlotsOnCurrentStage = state.clearedSlotsOnCurrentStage,
                completedStages = state.completedStages,
                targetRing = state.settings.targetRing,
                isGameComplete = state.isGameComplete,
                onStageStripClick = onSequenceClick,
                palette = palette,
                compact = compact
            )
        }
    }
}

@Composable
private fun CompactInlineStat(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    palette: AppPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp)
            ),
            color = palette.textMuted,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = androidx.compose.ui.unit.TextUnit(13.5f, androidx.compose.ui.unit.TextUnitType.Sp)
            ),
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatHairlineDivider(palette: AppPalette) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(palette.border.copy(alpha = 0.65f))
    )
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    palette: AppPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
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
private fun FeedbackBanner(
    state: GameUiState,
    palette: AppPalette,
    compact: Boolean = false
) {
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
            palette.hitDeep,
            palette.hitColor,
            palette.hitColor
        )
        is FeedbackEvent.TargetLocked -> Quad(
            if (event.nextOrderedTargetLabel != null) {
                stringResource(R.string.banner_hit_target_ordered, event.targetLabel, event.nextOrderedTargetLabel)
            } else {
                stringResource(R.string.banner_hit_target, event.targetLabel)
            },
            palette.hitDeep.copy(alpha = 0.75f),
            palette.hitColor.copy(alpha = 0.75f),
            palette.hitColor
        )
        is FeedbackEvent.AlreadyCleared -> Quad(
            stringResource(R.string.banner_already_cleared, event.targetLabel, event.remainingLabels),
            palette.primaryDim,
            palette.primaryAccent.copy(alpha = 0.7f),
            palette.primaryBright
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
            palette.surface,
            palette.border,
            palette.textMuted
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
            palette.surface,
            palette.missColor.copy(alpha = 0.45f),
            palette.missColor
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
            palette.missDeep,
            palette.missColor,
            palette.missColor
        )
        is FeedbackEvent.RobinHood -> Quad(
            if (event.missedTargetLabel != null && event.nextOrderedTargetLabel != null) {
                stringResource(
                    R.string.banner_robin_hood_ordered,
                    event.missedTargetLabel,
                    event.nextOrderedTargetLabel
                )
            } else if (event.anchorBedLabel != null) {
                stringResource(R.string.banner_robin_hood, event.anchorBedLabel, event.remainingLabels)
            } else {
                stringResource(R.string.banner_robin_hood_generic, event.remainingLabels)
            },
            palette.primaryDim,
            palette.primaryBright,
            palette.primaryBright
        )
        FeedbackEvent.GameWon -> Quad(
            stringResource(R.string.victory_title),
            palette.hitDeep,
            palette.hitColor,
            palette.hitColor
        )
        is FeedbackEvent.TimeExpired -> Quad(
            stringResource(R.string.banner_time_expired, event.stagesCompleted),
            palette.missDeep,
            palette.missColor,
            palette.missColor
        )
        is FeedbackEvent.TimedCleared -> Quad(
            stringResource(
                R.string.banner_timed_mode_cleared,
                HighScoreRepository.formatDuration(event.remainingSeconds)
            ),
            palette.hitDeep,
            palette.hitColor,
            palette.hitColor
        )
        null -> {
            val idleText = when {
                state.isTimeExpired -> stringResource(R.string.victory_timed_out_title)
                state.isGameComplete -> stringResource(R.string.victory_title)
                state.currentHitStreak >= 3 -> stringResource(R.string.banner_idle_streak, state.currentHitStreak)
                state.settings.isTimedMode && state.isTimeRunningLow -> stringResource(R.string.banner_idle_low_time)
                state.clearedSlotsOnCurrentStage.size == 2 -> stringResource(R.string.banner_idle_final_target)
                state.settings.playMode == PlayMode.THROW_ARCADE -> stringResource(R.string.banner_idle_throw)
                state.totalDartsThrown == 0 -> stringResource(R.string.banner_idle_start)
                else -> stringResource(R.string.banner_idle_focus)
            }
            Quad(
                idleText,
                palette.surface.copy(alpha = 0.85f),
                palette.border.copy(alpha = 0.65f),
                palette.textMuted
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
                .heightIn(min = if (compact) 24.dp else 28.dp)
                .testTag("feedback_banner"),
            shape = RoundedCornerShape(50),
            color = bg,
            border = BorderStroke(1.dp, border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = if (compact) 3.dp else 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(
                            if (compact) 11f else 12f,
                            androidx.compose.ui.unit.TextUnitType.Sp
                        )
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyStreakCornerPill(
    state: GameUiState,
    palette: AppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayEpoch = state.dailyChallenge.dayEpoch
    val isClearedToday = state.dailyProgress.isTodayChallengeCleared(todayEpoch)
    val activeStreak = state.dailyProgress.effectiveCurrentStreak(todayEpoch)
    val isLiveDaily = state.isDailyChallengeRun

    val accentColor = when {
        isClearedToday -> palette.hitColor
        isLiveDaily -> palette.primaryBright
        else -> palette.primaryAccent
    }
    val containerColor = when {
        isClearedToday -> palette.hitDeep.copy(alpha = 0.90f)
        isLiveDaily -> palette.primaryDim.copy(alpha = 0.94f)
        else -> palette.surface.copy(alpha = 0.90f)
    }
    val label = when {
        isLiveDaily -> stringResource(R.string.daily_pill_active)
        activeStreak > 0 -> "${stringResource(R.string.daily_pill_label)} • ${activeStreak}d"
        else -> stringResource(R.string.daily_pill_label)
    }
    val openDesc = stringResource(R.string.cd_open_daily_challenge)

    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable(
                onClickLabel = openDesc,
                onClick = onClick
            )
            .testTag("daily_challenge_pill"),
        contentAlignment = Alignment.TopStart
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = if (isLiveDaily || isClearedToday) 0.95f else 0.7f)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isClearedToday) Icons.Rounded.CheckCircle else Icons.Rounded.LocalFireDepartment,
                    contentDescription = openDesc,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isClearedToday || isLiveDaily) accentColor else palette.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LandscapeConsoleBrandHeader(palette: AppPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(androidx.compose.ui.graphics.Color.Transparent, palette.primaryAccent.copy(alpha = 0.7f))
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "CROSSLINE",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp),
                    fontWeight = FontWeight.Black,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(1.8f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = palette.primaryBright,
                maxLines = 1
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = palette.primaryDim.copy(alpha = 0.9f),
                border = BorderStroke(0.85.dp, palette.primaryAccent.copy(alpha = 0.9f))
            ) {
                Text(
                    text = "DARTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(9.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1f, androidx.compose.ui.unit.TextUnitType.Sp)
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(palette.secondaryAccent.copy(alpha = 0.7f), androidx.compose.ui.graphics.Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun ScorerFilmRunPill(
    palette: AppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filmDesc = stringResource(R.string.cd_open_practice_camera)
    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = filmDesc, onClick = onClick)
            .testTag("scorer_film_run_pill"),
        contentAlignment = Alignment.TopEnd
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, palette.missColor.copy(alpha = 0.82f)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = filmDesc,
                    tint = palette.missColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.practice_cam_quick_pill),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
