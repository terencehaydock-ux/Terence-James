package com.example.game

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.billing.BillingStatusMessage
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.pubteam.PubTeamPass
import com.example.pubteam.PubTeamPassRepository
import com.example.ui.theme.AppPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class CrosslineViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        // Matches 85ms arm whip release + ~200ms flight in DartboardCanvas
        const val DART_IMPACT_DELAY_MS = 285L
        const val FANFARE_AFTER_THWACK_DELAY_MS = 95L
    }

    private val settingsRepository = SettingsRepository(application.applicationContext)
    private val highScoreRepository = HighScoreRepository(application.applicationContext)
    private val dailyChallengeRepository = DailyChallengeRepository(application.applicationContext)
    private val billingManager = PlayBillingManager(application.applicationContext)
    private val pubTeamPassRepository = PubTeamPassRepository(application.applicationContext)
    private val soundManager = SoundManager(application.applicationContext)
    private var previousBillingStatus = BillingStatusMessage.NONE
    private var previousOwnedProducts: Set<String> = emptySet()
    private var hasInitializedBillingSnapshot = false
    private var runStartTimeMillis: Long? = null
    private var timerJob: Job? = null

    private data class GameSnapshot(
        val currentStageIndex: Int,
        val clearedSlotsOnCurrentStage: Set<TargetSlot>,
        val orderedTargetSlot: TargetSlot,
        val dartsOnCurrentStage: Int,
        val totalDartsThrown: Int,
        val totalTargetHits: Int,
        val totalDroppedDarts: Int,
        val totalRobinHoods: Int,
        val currentVisitDarts: List<ThrownDart>,
        val visitNumber: Int,
        val completedStages: List<CompletedStageRecord>,
        val currentHitStreak: Int,
        val bestRunHitStreak: Int,
        val currentCleanLineStreak: Int,
        val bestRunCleanLineStreak: Int,
        val isGameComplete: Boolean
    )

    private val undoStack = ArrayDeque<GameSnapshot>()
    private var nextDartId = 1

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        billingManager.connectAndSync()

        viewModelScope.launch {
            dailyChallengeRepository.progressFlow.collect { progress ->
                val todayChallenge = DailyChallengeEngine.challengeForDay()
                _uiState.update { current ->
                    current.copy(
                        dailyProgress = progress,
                        dailyChallenge = todayChallenge
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                settingsRepository.settingsFlow,
                billingManager.billingState,
                highScoreRepository.recordsFlow
            ) { loaded, billing, records ->
                Triple(loaded, billing, records)
            }.collect { (loaded, billing, records) ->
                soundManager.setEnabled(loaded.soundEffectsEnabled)

                // Play celebratory unlock chime when a Pro purchase completes/restores
                val statusJustSucceeded = billing.statusMessage != previousBillingStatus &&
                    billing.statusMessage in setOf(
                        BillingStatusMessage.PURCHASE_SUCCESS,
                        BillingStatusMessage.RESTORED_SUCCESS
                    )
                val newlyUnlockedSku = hasInitializedBillingSnapshot &&
                    (billing.ownedProductIds - previousOwnedProducts).isNotEmpty()
                if (statusJustSucceeded || newlyUnlockedSku) {
                    soundManager.playCosmeticUnlock()
                }
                previousBillingStatus = billing.statusMessage
                previousOwnedProducts = billing.ownedProductIds
                hasInitializedBillingSnapshot = true

                _uiState.update { current ->
                    val mergedBilling = billing.copy(isPubTeamSeatUnlocked = loaded.hasActivePubTeamSeat)
                    val effective = enforceEntitlements(
                        settings = loaded,
                        billing = mergedBilling,
                        records = records,
                        allowDailyChallengeRules = current.isDailyChallengeRun
                    )
                    val directionChanged = current.settings.sweepDirection != effective.sweepDirection
                    val ringChanged = current.settings.targetRing != effective.targetRing
                    if ((directionChanged || ringChanged) && current.totalDartsThrown == 0) {
                        current.copy(
                            billing = mergedBilling,
                            highScores = records,
                            settings = effective,
                            stages = DartboardGeometry.buildCrosslineSequence(effective.sweepDirection),
                            orderedTargetSlot = TargetSlot.FIRST_RING
                        )
                    } else if (directionChanged || ringChanged) {
                        undoStack.clear()
                        stopAndResetTimer()
                        current.copy(
                            billing = mergedBilling,
                            highScores = records,
                            settings = effective,
                            stages = DartboardGeometry.buildCrosslineSequence(effective.sweepDirection),
                            currentStageIndex = 0,
                            clearedSlotsOnCurrentStage = emptySet(),
                            orderedTargetSlot = TargetSlot.FIRST_RING,
                            dartsOnCurrentStage = 0,
                            totalDartsThrown = 0,
                            totalTargetHits = 0,
                            totalDroppedDarts = 0,
                            totalRobinHoods = 0,
                            currentVisitDarts = emptyList(),
                            visitNumber = 1,
                            completedStages = emptyList(),
                            elapsedSeconds = 0L,
                            currentHitStreak = 0,
                            bestRunHitStreak = 0,
                            currentCleanLineStreak = 0,
                            bestRunCleanLineStreak = 0,
                            isGameComplete = false,
                            showVictoryDialog = false,
                            newRecordFlags = NewRecordFlags(),
                            newlyUnlockedMilestones = emptyList(),
                            canUndo = false,
                            lastFeedback = null,
                            lastThrowVisual = null,
                            feedbackNonce = current.feedbackNonce + 1
                        )
                    } else {
                        current.copy(
                            billing = mergedBilling,
                            highScores = records,
                            settings = effective
                        )
                    }
                }
            }
        }
    }

    private fun enforceEntitlements(
        settings: GameSettings,
        billing: BillingUiState,
        records: HighScoreRecords,
        allowDailyChallengeRules: Boolean = false
    ): GameSettings {
        if (GameUiState.UNLOCK_ALL_FEATURES_IN_EDIT_MODE) {
            return settings
        }
        val targetRing = if (billing.isProUnlocked || allowDailyChallengeRules) {
            settings.targetRing
        } else {
            TargetRing.DOUBLES
        }
        val selectedCharacter = if (!billing.isProUnlocked && settings.selectedCharacter.requiresPro) {
            ThrowCharacter.MAYA
        } else {
            settings.selectedCharacter
        }
        val dropRate = if (billing.isProUnlocked) settings.dropRatePer100 else 2
        val boardTheme = if (!settings.boardTheme.isUnlocked(billing.isProUnlocked, records)) {
            BoardTheme.CLASSIC_PUB
        } else {
            settings.boardTheme
        }
        val dartStyle = if (!settings.dartStyle.isUnlocked(billing.isProUnlocked, records)) {
            DartStyle.CHARACTER_SIGNATURE
        } else {
            settings.dartStyle
        }
        return settings.copy(
            targetRing = targetRing,
            selectedCharacter = selectedCharacter,
            dropRatePer100 = dropRate,
            boardTheme = boardTheme,
            dartStyle = dartStyle
        )
    }

    fun onAppResumed() {
        billingManager.onActivityResumed()
    }

    fun openProUnlockSheet() {
        billingManager.clearStatusMessage()
        _uiState.update {
            it.copy(
                showProUnlockSheet = true,
                pubTeamErrorMessage = null
            )
        }
        refreshPubTeamPass()
    }

    fun dismissProUnlockSheet() {
        _uiState.update {
            it.copy(
                showProUnlockSheet = false,
                pubTeamStatusMessage = null,
                pubTeamErrorMessage = null
            )
        }
    }

    fun handleIncomingPubTeamInvite(rawCodeOrUrl: String?) {
        val code = rawCodeOrUrl?.let { PubTeamPass.extractPassCode(it) } ?: return
        _uiState.update {
            it.copy(
                pendingInvitePubCode = code,
                showProUnlockSheet = true,
                pubTeamErrorMessage = null
            )
        }
        refreshPubTeamPass()
    }

    fun refreshPubTeamPass() {
        viewModelScope.launch {
            val savedCode = _uiState.value.settings.pubTeamPassCode.takeIf { it.isNotBlank() }
            val result = pubTeamPassRepository.fetchActivePass(savedCode)
            val pass = result.getOrNull()
            if (pass != null) {
                settingsRepository.savePubTeamSeat(pass.passCode, pass.pubName)
                _uiState.update { it.copy(activePubTeamPass = pass) }
            }
        }
    }

    fun registerPubTeam10Pack(pubName: String, captainName: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPubTeamLoading = true,
                    pubTeamErrorMessage = null,
                    pubTeamStatusMessage = null
                )
            }
            val result = pubTeamPassRepository.registerPubTeamPass(
                pubName = pubName,
                captainName = captainName
            )
            val pass = result.getOrNull()
            if (pass != null) {
                settingsRepository.savePubTeamSeat(pass.passCode, pass.pubName)
                soundManager.playCosmeticUnlock()
                _uiState.update {
                    it.copy(
                        isPubTeamLoading = false,
                        activePubTeamPass = pass,
                        pubTeamStatusMessage = "Registered ${pass.pubName}! Share link or code ${pass.passCode} with your 9 darts teammates."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isPubTeamLoading = false,
                        pubTeamErrorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Could not register Pub Team Pass."
                    )
                }
            }
        }
    }

    fun claimPubTeamSeat(codeOrLinkInput: String, memberName: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPubTeamLoading = true,
                    pubTeamErrorMessage = null,
                    pubTeamStatusMessage = null
                )
            }
            val result = pubTeamPassRepository.claimPubTeamSeat(
                codeOrLinkInput = codeOrLinkInput,
                memberName = memberName
            )
            val pass = result.getOrNull()
            if (pass != null) {
                settingsRepository.savePubTeamSeat(pass.passCode, pass.pubName)
                soundManager.playCosmeticUnlock()
                _uiState.update {
                    it.copy(
                        isPubTeamLoading = false,
                        activePubTeamPass = pass,
                        pendingInvitePubCode = null,
                        pubTeamStatusMessage = "Team seat claimed for ${pass.pubName} (${pass.claimedSeatCount}/${pass.totalSeats} seats used)! Full game unlocked."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isPubTeamLoading = false,
                        pubTeamErrorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Could not claim Pub Team seat."
                    )
                }
            }
        }
    }

    fun openCosmeticsSheet() {
        billingManager.clearStatusMessage()
        _uiState.update { it.copy(showCosmeticsSheet = true) }
    }

    fun dismissCosmeticsSheet() {
        _uiState.update { it.copy(showCosmeticsSheet = false) }
    }

    fun openHighScoresSheet() {
        _uiState.update { it.copy(showHighScoresSheet = true) }
    }

    fun dismissHighScoresSheet() {
        _uiState.update { it.copy(showHighScoresSheet = false) }
    }

    fun openMultiplayerSheet() {
        _uiState.update { it.copy(showMultiplayerSheet = true) }
    }

    fun dismissMultiplayerSheet() {
        _uiState.update { it.copy(showMultiplayerSheet = false) }
    }

    fun openDailyChallengeSheet() {
        val todaySpec = DailyChallengeEngine.challengeForDay()
        _uiState.update {
            it.copy(
                dailyChallenge = todaySpec,
                showDailyChallengeSheet = true
            )
        }
    }

    fun dismissDailyChallengeSheet() {
        _uiState.update { it.copy(showDailyChallengeSheet = false) }
    }

    fun startDailyChallengeRun() {
        val todaySpec = DailyChallengeEngine.challengeForDay()
        aiLoopJob?.cancel()
        undoStack.clear()
        stopAndResetTimer()
        viewModelScope.launch {
            settingsRepository.applyDailyChallengeRules(todaySpec)
        }
        _uiState.update { current ->
            val updatedSettings = current.settings.copy(
                targetRing = todaySpec.targetRing,
                sweepDirection = todaySpec.sweepDirection,
                bullRule = todaySpec.bullRule,
                throwOrderRule = todaySpec.throwOrderRule,
                isTimedMode = todaySpec.isTimedMode,
                timeLimitSeconds = todaySpec.timeLimitSeconds
            )
            current.copy(
                settings = updatedSettings,
                stages = DartboardGeometry.buildCrosslineSequence(todaySpec.sweepDirection),
                currentStageIndex = 0,
                clearedSlotsOnCurrentStage = emptySet(),
                orderedTargetSlot = TargetSlot.FIRST_RING,
                dartsOnCurrentStage = 0,
                totalDartsThrown = 0,
                totalTargetHits = 0,
                totalDroppedDarts = 0,
                totalRobinHoods = 0,
                currentVisitDarts = emptyList(),
                visitNumber = 1,
                completedStages = emptyList(),
                elapsedSeconds = 0L,
                currentHitStreak = 0,
                bestRunHitStreak = 0,
                currentCleanLineStreak = 0,
                bestRunCleanLineStreak = 0,
                isGameComplete = false,
                isTimeExpired = false,
                showVictoryDialog = false,
                newRecordFlags = NewRecordFlags(),
                newlyUnlockedMilestones = emptyList(),
                canUndo = false,
                lastFeedback = null,
                lastThrowVisual = null,
                aiMatch = null,
                dailyChallenge = todaySpec,
                isDailyChallengeRun = true,
                justClearedDailyChallenge = false,
                showDailyChallengeSheet = false,
                feedbackNonce = current.feedbackNonce + 1
            )
        }
    }

    fun exitDailyChallengeMode() {
        _uiState.update { it.copy(isDailyChallengeRun = false, justClearedDailyChallenge = false) }
    }

    private var aiLoopJob: Job? = null

    fun startAiMatch(profile: com.example.multiplayer.AiOpponentProfile) {
        aiLoopJob?.cancel()
        undoStack.clear()
        stopAndResetTimer()
        _uiState.update { current ->
            current.copy(
                stages = DartboardGeometry.buildCrosslineSequence(current.settings.sweepDirection),
                currentStageIndex = 0,
                clearedSlotsOnCurrentStage = emptySet(),
                orderedTargetSlot = TargetSlot.FIRST_RING,
                dartsOnCurrentStage = 0,
                totalDartsThrown = 0,
                totalTargetHits = 0,
                totalDroppedDarts = 0,
                totalRobinHoods = 0,
                currentVisitDarts = emptyList(),
                visitNumber = 1,
                completedStages = emptyList(),
                elapsedSeconds = 0L,
                currentHitStreak = 0,
                bestRunHitStreak = 0,
                currentCleanLineStreak = 0,
                bestRunCleanLineStreak = 0,
                isGameComplete = false,
                showVictoryDialog = false,
                showMultiplayerSheet = false,
                aiMatch = com.example.multiplayer.AiMatchState(profile = profile),
                newRecordFlags = NewRecordFlags(),
                canUndo = false,
                lastFeedback = null,
                lastThrowVisual = null,
                feedbackNonce = current.feedbackNonce + 1
            )
        }
        soundManager.playCosmeticEquip()
        launchAiThrowingLoop(profile)
    }

    fun stopAiMatch() {
        aiLoopJob?.cancel()
        aiLoopJob = null
        _uiState.update { it.copy(aiMatch = null) }
    }

    /**
     * Resets the board and aligns rules with an active online MatchRoom when head-to-head play starts.
     */
    fun prepareBoardForOnlineRoom(room: com.example.multiplayer.MatchRoom) {
        aiLoopJob?.cancel()
        aiLoopJob = null
        undoStack.clear()
        stopAndResetTimer()
        val ring = room.targetRingOrDefault()
        val bull = room.bullRuleOrDefault()
        val direction = room.sweepDirectionOrDefault()
        _uiState.update { current ->
            val updatedSettings = current.settings.copy(
                targetRing = ring,
                bullRule = bull,
                sweepDirection = direction
            )
            current.copy(
                settings = updatedSettings,
                stages = DartboardGeometry.buildCrosslineSequence(direction),
                currentStageIndex = 0,
                clearedSlotsOnCurrentStage = emptySet(),
                orderedTargetSlot = TargetSlot.FIRST_RING,
                dartsOnCurrentStage = 0,
                totalDartsThrown = 0,
                totalTargetHits = 0,
                totalDroppedDarts = 0,
                totalRobinHoods = 0,
                currentVisitDarts = emptyList(),
                visitNumber = 1,
                completedStages = emptyList(),
                elapsedSeconds = 0L,
                currentHitStreak = 0,
                bestRunHitStreak = 0,
                currentCleanLineStreak = 0,
                bestRunCleanLineStreak = 0,
                isGameComplete = false,
                showVictoryDialog = false,
                showMultiplayerSheet = false,
                aiMatch = null,
                newRecordFlags = NewRecordFlags(),
                canUndo = false,
                lastFeedback = null,
                lastThrowVisual = null,
                feedbackNonce = current.feedbackNonce + 1
            )
        }
        soundManager.playCosmeticEquip()
    }

    private fun launchAiThrowingLoop(profile: com.example.multiplayer.AiOpponentProfile) {
        aiLoopJob?.cancel()
        aiLoopJob = viewModelScope.launch {
            delay(1100L)
            while (isActive) {
                delay(profile.throwIntervalMs)
                val snapshot = _uiState.value
                val currentAi = snapshot.aiMatch ?: break
                if (snapshot.isGameComplete || currentAi.isFinished) break

                val updatedAi = com.example.multiplayer.MatchRoom.advanceAiThrow(
                    current = currentAi,
                    stages = snapshot.stages,
                    ring = snapshot.settings.targetRing,
                    roll0To99 = Random.nextInt(100)
                )
                _uiState.update { it.copy(aiMatch = updatedAi) }
                if (updatedAi.isFinished && !currentAi.isFinished) {
                    soundManager.playLineCleared()
                    break
                }
            }
        }
    }

    fun clearHighScores() {
        viewModelScope.launch { highScoreRepository.clearAllRecords() }
    }

    fun launchProPurchase(activity: Activity) {
        billingManager.launchPurchaseFlow(activity, PlayBillingManager.PRO_PRODUCT_ID)
    }

    fun launchPubTeam10PackPurchase(activity: Activity) {
        billingManager.launchPurchaseFlow(activity, PlayBillingManager.PUB_TEAM_10_PACK_PRODUCT_ID)
    }

    fun launchProductPurchase(activity: Activity, productId: String) {
        billingManager.launchPurchaseFlow(activity, productId)
    }

    fun restoreProPurchase() {
        billingManager.restorePurchases()
    }

    fun setPlayMode(mode: PlayMode) {
        _uiState.update { it.copy(settings = it.settings.copy(playMode = mode)) }
        viewModelScope.launch { settingsRepository.updatePlayMode(mode) }
    }

    fun setTargetRing(ring: TargetRing) {
        if (ring == TargetRing.TREBLES && !_uiState.value.isProUnlocked) {
            openProUnlockSheet()
            return
        }
        if (_uiState.value.settings.targetRing == ring) return
        viewModelScope.launch { settingsRepository.updateTargetRing(ring) }
    }

    fun setBullRule(rule: BullRule) {
        _uiState.update { it.copy(settings = it.settings.copy(bullRule = rule)) }
        viewModelScope.launch { settingsRepository.updateBullRule(rule) }
    }

    fun setSweepDirection(direction: SweepDirection) {
        viewModelScope.launch { settingsRepository.updateSweepDirection(direction) }
    }

    fun setThrowOrderRule(rule: ThrowOrderRule) {
        _uiState.update { current ->
            val validNextSlot = if (current.orderedTargetSlot !in current.clearedSlotsOnCurrentStage) {
                current.orderedTargetSlot
            } else {
                current.remainingSlots.firstOrNull() ?: TargetSlot.FIRST_RING
            }
            current.copy(
                settings = current.settings.copy(throwOrderRule = rule),
                orderedTargetSlot = validNextSlot
            )
        }
        viewModelScope.launch { settingsRepository.updateThrowOrderRule(rule) }
    }

    fun setTimedMode(enabled: Boolean) {
        if (_uiState.value.settings.isTimedMode == enabled) return
        _uiState.update { it.copy(settings = it.settings.copy(isTimedMode = enabled)) }
        viewModelScope.launch { settingsRepository.updateTimedMode(enabled) }
        onRestartGame()
    }

    fun setTimeLimitSeconds(seconds: Long) {
        val clamped = seconds.coerceIn(30L, 600L)
        if (_uiState.value.settings.timeLimitSeconds == clamped) return
        _uiState.update { it.copy(settings = it.settings.copy(timeLimitSeconds = clamped)) }
        viewModelScope.launch { settingsRepository.updateTimeLimitSeconds(clamped) }
        onRestartGame()
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        soundManager.setEnabled(enabled)
        if (enabled) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(soundEffectsEnabled = enabled)) }
        viewModelScope.launch { settingsRepository.updateSoundEffectsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(hapticsEnabled = enabled)) }
        viewModelScope.launch { settingsRepository.updateHapticsEnabled(enabled) }
    }

    fun setDropRatePer100(rate: Int) {
        if (!_uiState.value.isProUnlocked) {
            openProUnlockSheet()
            return
        }
        val clamped = rate.coerceIn(0, 15)
        _uiState.update { it.copy(settings = it.settings.copy(dropRatePer100 = clamped)) }
        viewModelScope.launch { settingsRepository.updateDropRatePer100(clamped) }
    }

    fun setSelectedCharacter(character: ThrowCharacter) {
        if (character.requiresPro && !_uiState.value.isProUnlocked) {
            openProUnlockSheet()
            return
        }
        if (_uiState.value.settings.selectedCharacter != character) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(selectedCharacter = character)) }
        viewModelScope.launch { settingsRepository.updateSelectedCharacter(character) }
    }

    fun setSelectedAvatarIcon(icon: com.example.profile.PlayerAvatarIcon) {
        if (_uiState.value.settings.selectedAvatarIcon != icon) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(selectedAvatarIcon = icon)) }
        viewModelScope.launch { settingsRepository.updateSelectedAvatarIcon(icon) }
    }

    fun syncAvatarIconFromCloud(icon: com.example.profile.PlayerAvatarIcon) {
        if (_uiState.value.settings.selectedAvatarIcon == icon) return
        _uiState.update { it.copy(settings = it.settings.copy(selectedAvatarIcon = icon)) }
        viewModelScope.launch { settingsRepository.updateSelectedAvatarIcon(icon) }
    }

    fun setBoardTheme(theme: BoardTheme) {
        val current = _uiState.value
        if (theme.requiresUnlock && !current.isProUnlocked) {
            openProUnlockSheet()
            return
        }
        if (!current.isBoardThemeUnlocked(theme)) {
            return
        }
        if (current.settings.boardTheme != theme) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(boardTheme = theme)) }
        viewModelScope.launch { settingsRepository.updateBoardTheme(theme) }
    }

    fun setDartStyle(style: DartStyle) {
        val current = _uiState.value
        if (style.requiresUnlock && !current.isProUnlocked) {
            openProUnlockSheet()
            return
        }
        if (!current.isDartStyleUnlocked(style)) {
            return
        }
        if (current.settings.dartStyle != style) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(dartStyle = style)) }
        viewModelScope.launch { settingsRepository.updateDartStyle(style) }
    }

    fun setAppPalette(palette: AppPalette) {
        if (_uiState.value.settings.appPalette != palette) {
            soundManager.playCosmeticEquip()
        }
        _uiState.update { it.copy(settings = it.settings.copy(appPalette = palette)) }
        viewModelScope.launch { settingsRepository.updateAppPalette(palette) }
    }

    fun cycleNextPalette() {
        val next = _uiState.value.settings.appPalette.next()
        setAppPalette(next)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        aiLoopJob?.cancel()
        billingManager.destroy()
        soundManager.release()
    }

    private var lastWarnedRemainingSecond: Long? = null

    private fun startTimerIfNeeded() {
        if (runStartTimeMillis != null) return
        val start = System.currentTimeMillis()
        runStartTimeMillis = start
        lastWarnedRemainingSecond = null
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val currentStart = runStartTimeMillis ?: break
                if (_uiState.value.isGameComplete) break
                val secs = ((System.currentTimeMillis() - currentStart) / 1000L).coerceAtLeast(0L)
                val isTimed = _uiState.value.settings.isTimedMode
                val limit = _uiState.value.settings.timeLimitSeconds

                if (isTimed && secs >= limit) {
                    val completedCount = _uiState.value.completedStages.size
                    _uiState.update { current ->
                        if (current.isGameComplete) current else {
                            current.copy(
                                elapsedSeconds = limit,
                                isGameComplete = true,
                                isTimeExpired = true,
                                showVictoryDialog = true,
                                lastFeedback = FeedbackEvent.TimeExpired(
                                    stagesCompleted = completedCount,
                                    timeLimitSeconds = limit
                                )
                            )
                        }
                    }
                    soundManager.playTimeExpired()
                    break
                } else {
                    if (isTimed) {
                        val remaining = limit - secs
                        if (remaining in 1L..5L && remaining != lastWarnedRemainingSecond) {
                            lastWarnedRemainingSecond = remaining
                            soundManager.playTimeWarning()
                        }
                    }
                    _uiState.update { it.copy(elapsedSeconds = secs) }
                }
            }
        }
    }

    private fun stopTimerKeepingElapsed(): Long {
        timerJob?.cancel()
        timerJob = null
        val start = runStartTimeMillis
        val finalSeconds = if (start != null) {
            ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(1L)
        } else {
            _uiState.value.elapsedSeconds.coerceAtLeast(1L)
        }
        return finalSeconds
    }

    private fun stopAndResetTimer() {
        timerJob?.cancel()
        timerJob = null
        runStartTimeMillis = null
        lastWarnedRemainingSecond = null
    }

    /** Called when user taps one of the 3 target buttons (D11/T11, BULL, D6/T6) in Scorer mode. */
    fun onTargetButtonTapped(slot: TargetSlot) {
        val state = _uiState.value
        if (state.isGameComplete || state.isTimeExpired) return
        val required = state.activeRequiredSlot
        if (required != null && slot != required) return
        val stage = state.activeStage
        val targetRing = state.settings.targetRing
        val (nx, ny) = DartboardGeometry.canonicalCoordinateFor(slot, stage, targetRing, nextDartId)
        val bed = when (slot) {
            TargetSlot.FIRST_RING -> if (targetRing == TargetRing.DOUBLES) {
                DartBed.DoubleBed(stage.firstNumber)
            } else {
                DartBed.TrebleBed(stage.firstNumber)
            }
            TargetSlot.SECOND_RING -> if (targetRing == TargetRing.DOUBLES) {
                DartBed.DoubleBed(stage.secondNumber)
            } else {
                DartBed.TrebleBed(stage.secondNumber)
            }
            TargetSlot.BULL -> DartBed.InnerBull
        }
        recordDart(bed = bed, nx = nx, ny = ny)
    }

    /** Called when user taps the MISS button in Scorer mode. */
    fun onMissButtonTapped() {
        val state = _uiState.value
        if (state.isGameComplete || state.isTimeExpired) return
        val (nx, ny) = DartboardGeometry.missCoordinate(state.activeStage, nextDartId)
        recordDart(bed = DartBed.Miss, nx = nx, ny = ny)
    }

    /** Called when user taps directly on the board (Scorer) or releases a throw (Throw Arcade). */
    fun onBoardImpact(nx: Float, ny: Float) {
        val state = _uiState.value
        if (state.isGameComplete || state.isTimeExpired) return
        val bed = DartboardGeometry.evaluateHit(nx, ny)
        recordDart(bed = bed, nx = nx, ny = ny)
    }

    /** Manually clears the 3 dart pins from the board to start the next visit cleanly. */
    fun onPullDarts() {
        val state = _uiState.value
        if (state.currentVisitDarts.isEmpty()) return
        pushSnapshot(state)
        _uiState.update {
            it.copy(
                currentVisitDarts = emptyList(),
                visitNumber = it.visitNumber + 1,
                canUndo = undoStack.isNotEmpty()
            )
        }
    }

    fun onUndo() {
        val prev = undoStack.removeLastOrNull() ?: return
        if (prev.totalDartsThrown == 0) {
            stopAndResetTimer()
        } else if (!prev.isGameComplete && runStartTimeMillis != null && timerJob == null) {
            // Resume live ticking if undoing out of a completed game
            val start = runStartTimeMillis!!
            timerJob = viewModelScope.launch {
                while (isActive) {
                    delay(1000L)
                    if (_uiState.value.isGameComplete) break
                    val secs = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
                    _uiState.update { it.copy(elapsedSeconds = secs) }
                }
            }
        }
        _uiState.update { current ->
            current.copy(
                currentStageIndex = prev.currentStageIndex,
                clearedSlotsOnCurrentStage = prev.clearedSlotsOnCurrentStage,
                orderedTargetSlot = prev.orderedTargetSlot,
                dartsOnCurrentStage = prev.dartsOnCurrentStage,
                totalDartsThrown = prev.totalDartsThrown,
                totalTargetHits = prev.totalTargetHits,
                totalDroppedDarts = prev.totalDroppedDarts,
                totalRobinHoods = prev.totalRobinHoods,
                currentVisitDarts = prev.currentVisitDarts,
                visitNumber = prev.visitNumber,
                completedStages = prev.completedStages,
                elapsedSeconds = if (prev.totalDartsThrown == 0) 0L else current.elapsedSeconds,
                currentHitStreak = prev.currentHitStreak,
                bestRunHitStreak = prev.bestRunHitStreak,
                currentCleanLineStreak = prev.currentCleanLineStreak,
                bestRunCleanLineStreak = prev.bestRunCleanLineStreak,
                isGameComplete = prev.isGameComplete,
                showVictoryDialog = false,
                newRecordFlags = NewRecordFlags(),
                canUndo = undoStack.isNotEmpty(),
                lastFeedback = null,
                feedbackNonce = current.feedbackNonce + 1
            )
        }
    }

    fun onRestartGame() {
        val activeAiProfile = _uiState.value.aiMatch?.profile
        if (activeAiProfile != null) {
            startAiMatch(activeAiProfile)
            return
        }
        undoStack.clear()
        stopAndResetTimer()
        _uiState.update { current ->
            current.copy(
                stages = DartboardGeometry.buildCrosslineSequence(current.settings.sweepDirection),
                currentStageIndex = 0,
                clearedSlotsOnCurrentStage = emptySet(),
                orderedTargetSlot = TargetSlot.FIRST_RING,
                dartsOnCurrentStage = 0,
                totalDartsThrown = 0,
                totalTargetHits = 0,
                totalDroppedDarts = 0,
                totalRobinHoods = 0,
                currentVisitDarts = emptyList(),
                visitNumber = 1,
                completedStages = emptyList(),
                elapsedSeconds = 0L,
                currentHitStreak = 0,
                bestRunHitStreak = 0,
                currentCleanLineStreak = 0,
                bestRunCleanLineStreak = 0,
                isGameComplete = false,
                isTimeExpired = false,
                showVictoryDialog = false,
                justClearedDailyChallenge = false,
                newRecordFlags = NewRecordFlags(),
                canUndo = false,
                lastFeedback = null,
                lastThrowVisual = null,
                feedbackNonce = current.feedbackNonce + 1
            )
        }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun openVictoryDialog() {
        if (_uiState.value.isGameComplete) {
            _uiState.update { it.copy(showVictoryDialog = true) }
        }
    }

    private fun recordDart(bed: DartBed, nx: Float, ny: Float) {
        val state = _uiState.value
        if (state.isGameComplete || state.isTimeExpired) return
        pushSnapshot(state)
        startTimerIfNeeded()

        // Immediate aerodynamic flight whoosh on dart throw release
        soundManager.playDartThrow()

        val requiredSlot = state.activeRequiredSlot

        // Random dropped dart / bounce-out occurrence based on configured rate per 100 throws
        val didDrop = DartboardGeometry.shouldDropDart(
            dropRatePer100 = state.settings.dropRatePer100,
            roll0To99 = Random.nextInt(100)
        )

        // Start a fresh 3-dart visit automatically once the previous visit already has 3 darts
        val startingNewVisit = state.currentVisitDarts.size >= 3
        val updatedVisitNumber = if (startingNewVisit) state.visitNumber + 1 else state.visitNumber
        val baseVisitDarts = if (startingNewVisit) emptyList() else state.currentVisitDarts

        if (didDrop) {
            val dartId = nextDartId++
            val droppedDart = ThrownDart(
                id = dartId,
                bed = DartBed.Dropped,
                nx = nx,
                ny = ny,
                matchedSlot = null,
                wasAlreadyCleared = false,
                stageIndexAtThrow = state.currentStageIndex
            )
            val intendedLabel = if (bed is DartBed.Miss) null else bed.shortLabel
            val nextOrderedSlot = if (requiredSlot != null) {
                TargetSlot.nextOrderedSlotAfter(requiredSlot, state.clearedSlotsOnCurrentStage)
            } else {
                state.orderedTargetSlot
            }
            val nextNonce = state.feedbackNonce + 1
            _uiState.update {
                it.copy(
                    orderedTargetSlot = nextOrderedSlot,
                    dartsOnCurrentStage = state.dartsOnCurrentStage + 1,
                    totalDartsThrown = state.totalDartsThrown + 1,
                    totalDroppedDarts = state.totalDroppedDarts + 1,
                    currentVisitDarts = baseVisitDarts + droppedDart,
                    visitNumber = updatedVisitNumber,
                    currentHitStreak = 0,
                    canUndo = undoStack.isNotEmpty(),
                    lastFeedback = FeedbackEvent.DartDropped(
                        intendedBedLabel = intendedLabel,
                        remainingLabels = state.remainingLabelsSummary(),
                        missedTargetLabel = requiredSlot?.let { slot -> state.labelForSlot(slot) },
                        nextOrderedTargetLabel = if (requiredSlot != null) {
                            state.labelForSlot(nextOrderedSlot)
                        } else {
                            null
                        }
                    ),
                    lastThrowVisual = ThrowVisualEvent(
                        nonce = nextNonce,
                        dartId = dartId,
                        nx = nx,
                        ny = ny,
                        wasDropped = true
                    ),
                    feedbackNonce = nextNonce
                )
            }
            scheduleDartImpactSound(
                didDrop = true,
                didRobinHood = false,
                stageFinished = false,
                isGameWon = false,
                matchedSlot = null,
                wasBoardMiss = false,
                hitStreak = 0,
                milestoneAchieved = false
            )
            return
        }

        // Rare Robin Hood check: did this dart land dead-on a dart already stuck in the board this visit?
        val robinHoodAnchor = DartboardGeometry.findRobinHoodAnchor(
            nx = nx,
            ny = ny,
            existingVisitDarts = baseVisitDarts
        )
        val didRobinHood = DartboardGeometry.shouldTriggerRobinHood(
            anchorDart = robinHoodAnchor,
            roll0To99 = Random.nextInt(100)
        )
        if (didRobinHood && robinHoodAnchor != null) {
            val dartId = nextDartId++
            // Snap onto the anchor dart's shaft so the 2nd dart visually splits its tail
            val hoodNx = robinHoodAnchor.nx
            val hoodNy = robinHoodAnchor.ny
            val robinHoodDart = ThrownDart(
                id = dartId,
                bed = DartBed.RobinHood,
                nx = hoodNx,
                ny = hoodNy,
                matchedSlot = null,
                wasAlreadyCleared = false,
                stageIndexAtThrow = state.currentStageIndex
            )
            val anchorBedLabel = if (robinHoodAnchor.bed is DartBed.Miss) null else robinHoodAnchor.bed.shortLabel
            val nextOrderedSlot = if (requiredSlot != null) {
                TargetSlot.nextOrderedSlotAfter(requiredSlot, state.clearedSlotsOnCurrentStage)
            } else {
                state.orderedTargetSlot
            }
            val nextNonce = state.feedbackNonce + 1
            _uiState.update {
                it.copy(
                    orderedTargetSlot = nextOrderedSlot,
                    dartsOnCurrentStage = state.dartsOnCurrentStage + 1,
                    totalDartsThrown = state.totalDartsThrown + 1,
                    totalRobinHoods = state.totalRobinHoods + 1,
                    currentVisitDarts = baseVisitDarts + robinHoodDart,
                    visitNumber = updatedVisitNumber,
                    currentHitStreak = 0,
                    canUndo = undoStack.isNotEmpty(),
                    lastFeedback = FeedbackEvent.RobinHood(
                        anchorBedLabel = anchorBedLabel,
                        remainingLabels = state.remainingLabelsSummary(),
                        missedTargetLabel = requiredSlot?.let { slot -> state.labelForSlot(slot) },
                        nextOrderedTargetLabel = if (requiredSlot != null) {
                            state.labelForSlot(nextOrderedSlot)
                        } else {
                            null
                        }
                    ),
                    lastThrowVisual = ThrowVisualEvent(
                        nonce = nextNonce,
                        dartId = dartId,
                        nx = hoodNx,
                        ny = hoodNy,
                        wasDropped = false,
                        wasRobinHood = true
                    ),
                    feedbackNonce = nextNonce
                )
            }
            scheduleDartImpactSound(
                didDrop = false,
                didRobinHood = true,
                stageFinished = false,
                isGameWon = false,
                matchedSlot = null,
                wasBoardMiss = false,
                hitStreak = 0,
                milestoneAchieved = false
            )
            return
        }

        val stage = state.activeStage
        val targetRing = state.settings.targetRing
        val rawMatchingSlot = matchSlotForBed(bed, stage, state.settings.bullRule, targetRing)

        // Under ONE_ARROW_PER_TARGET, only the single activeRequiredSlot for this arrow counts as a hit
        val matchingSlot = if (requiredSlot != null) {
            rawMatchingSlot.takeIf { it == requiredSlot }
        } else {
            rawMatchingSlot
        }

        val alreadyCleared = matchingSlot != null && matchingSlot in state.clearedSlotsOnCurrentStage
        val isNewHit = matchingSlot != null && !alreadyCleared

        val dartId = nextDartId++
        val thrownDart = ThrownDart(
            id = dartId,
            bed = bed,
            nx = nx,
            ny = ny,
            matchedSlot = if (isNewHit) matchingSlot else null,
            wasAlreadyCleared = alreadyCleared,
            stageIndexAtThrow = state.currentStageIndex
        )

        val newVisitDarts = baseVisitDarts + thrownDart
        val newTotalDarts = state.totalDartsThrown + 1
        val newTotalHits = state.totalTargetHits + if (isNewHit) 1 else 0
        val newDartsOnStage = state.dartsOnCurrentStage + 1
        val newCurrentHitStreak = if (isNewHit) state.currentHitStreak + 1 else 0
        val newBestRunHitStreak = maxOf(state.bestRunHitStreak, newCurrentHitStreak)
        val newClearedSlots = if (isNewHit) {
            state.clearedSlotsOnCurrentStage + matchingSlot!!
        } else {
            state.clearedSlotsOnCurrentStage
        }

        val stageFinished = newClearedSlots.size == 3
        val newCurrentCleanLineStreak = if (stageFinished) {
            if (newDartsOnStage == 3) state.currentCleanLineStreak + 1 else 0
        } else {
            state.currentCleanLineStreak
        }
        val newBestRunCleanLineStreak = maxOf(state.bestRunCleanLineStreak, newCurrentCleanLineStreak)

        // Persist new all-time streak records live to DataStore as soon as the player beats them
        val priorRecords = state.highScores.forRing(targetRing)
        val liveStreakMilestone = SoundManager.isLiveStreakMilestone(
            previousHitStreak = state.currentHitStreak,
            newHitStreak = newCurrentHitStreak,
            allTimeBestHitStreak = priorRecords.bestHitStreak,
            previousCleanLineStreak = state.currentCleanLineStreak,
            newCleanLineStreak = newCurrentCleanLineStreak,
            allTimeBestCleanLineStreak = priorRecords.bestCleanLineStreak
        )
        if (newBestRunHitStreak > priorRecords.bestHitStreak ||
            newBestRunCleanLineStreak > priorRecords.bestCleanLineStreak
        ) {
            viewModelScope.launch {
                highScoreRepository.recordLiveStreaks(
                    ring = targetRing,
                    hitStreak = newBestRunHitStreak,
                    cleanLineStreak = newBestRunCleanLineStreak
                )
            }
        }

        val nextNonce = state.feedbackNonce + 1
        val throwVisual = ThrowVisualEvent(
            nonce = nextNonce,
            dartId = dartId,
            nx = nx,
            ny = ny,
            wasDropped = false
        )
        var achievedMilestoneOnThisThrow = liveStreakMilestone

        if (stageFinished) {
            val completedRecord = CompletedStageRecord(stage = stage, dartsTaken = newDartsOnStage)
            val newCompletedList = state.completedStages + completedRecord
            val isLastStage = state.currentStageIndex >= state.stages.lastIndex

            if (isLastStage) {
                val finalTimeSeconds = stopTimerKeepingElapsed()
                val finalAccuracy = ((newTotalHits * 100f) / newTotalDarts).toInt()
                val recordFlags = HighScoreRepository.evaluateNewRecords(
                    previous = priorRecords,
                    totalDarts = newTotalDarts,
                    completionTimeSeconds = finalTimeSeconds,
                    bestRunHitStreak = newBestRunHitStreak
                )
                val updatedModeScores = HighScoreRepository.applyCompletedRun(
                    current = priorRecords,
                    entry = CompletedRunEntry(
                        totalDarts = newTotalDarts,
                        completionTimeSeconds = finalTimeSeconds.coerceAtLeast(1L),
                        bestHitStreak = newBestRunHitStreak,
                        accuracyPercent = finalAccuracy,
                        timestampMillis = System.currentTimeMillis()
                    ),
                    bestRunCleanLineStreak = newBestRunCleanLineStreak
                )
                val updatedRecords = if (targetRing == TargetRing.DOUBLES) {
                    state.highScores.copy(doubles = updatedModeScores)
                } else {
                    state.highScores.copy(trebles = updatedModeScores)
                }
                val newlyUnlocked = CosmeticMilestones.newlyUnlockedUpgrades(
                    previousRecords = state.highScores,
                    updatedRecords = updatedRecords
                )
                if (newlyUnlocked.isNotEmpty() || recordFlags.anyNewRecord || state.isDailyChallengeRun) {
                    achievedMilestoneOnThisThrow = true
                }
                val todayEpoch = DailyChallengeEngine.localDayEpoch()
                val updatedDailyProgress = DailyChallengeEngine.applyCompletedCircuit(
                    current = state.dailyProgress,
                    todayEpoch = todayEpoch,
                    isDailyChallengeRun = state.isDailyChallengeRun,
                    totalDarts = newTotalDarts,
                    completionTimeSeconds = finalTimeSeconds
                )
                viewModelScope.launch {
                    highScoreRepository.recordCompletedRun(
                        ring = targetRing,
                        totalDarts = newTotalDarts,
                        completionTimeSeconds = finalTimeSeconds,
                        bestRunHitStreak = newBestRunHitStreak,
                        bestRunCleanLineStreak = newBestRunCleanLineStreak,
                        accuracyPercent = finalAccuracy
                    )
                    dailyChallengeRepository.recordCircuitCompletion(
                        todayEpoch = todayEpoch,
                        isDailyChallengeRun = state.isDailyChallengeRun,
                        totalDarts = newTotalDarts,
                        completionTimeSeconds = finalTimeSeconds
                    )
                }
                _uiState.update {
                    it.copy(
                        clearedSlotsOnCurrentStage = newClearedSlots,
                        orderedTargetSlot = TargetSlot.FIRST_RING,
                        dartsOnCurrentStage = newDartsOnStage,
                        totalDartsThrown = newTotalDarts,
                        totalTargetHits = newTotalHits,
                        currentVisitDarts = newVisitDarts,
                        visitNumber = updatedVisitNumber,
                        completedStages = newCompletedList,
                        elapsedSeconds = finalTimeSeconds,
                        currentHitStreak = newCurrentHitStreak,
                        bestRunHitStreak = newBestRunHitStreak,
                        currentCleanLineStreak = newCurrentCleanLineStreak,
                        bestRunCleanLineStreak = newBestRunCleanLineStreak,
                        isGameComplete = true,
                        showVictoryDialog = true,
                        highScores = updatedRecords,
                        dailyProgress = updatedDailyProgress,
                        justClearedDailyChallenge = state.isDailyChallengeRun,
                        newRecordFlags = recordFlags,
                        newlyUnlockedMilestones = newlyUnlocked,
                        canUndo = undoStack.isNotEmpty(),
                        lastFeedback = if (state.settings.isTimedMode) {
                            FeedbackEvent.TimedCleared(
                                remainingSeconds = maxOf(0L, state.settings.timeLimitSeconds - finalTimeSeconds),
                                totalDarts = newTotalDarts
                            )
                        } else {
                            FeedbackEvent.GameWon
                        },
                        lastThrowVisual = throwVisual,
                        feedbackNonce = nextNonce
                    )
                }
            } else {
                val nextIndex = state.currentStageIndex + 1
                val nextStage = state.stages[nextIndex]
                // Start a fresh 3-dart visit on the new crossline starting at the 1st target (FIRST_RING)
                _uiState.update {
                    it.copy(
                        currentStageIndex = nextIndex,
                        clearedSlotsOnCurrentStage = emptySet(),
                        orderedTargetSlot = TargetSlot.FIRST_RING,
                        dartsOnCurrentStage = 0,
                        totalDartsThrown = newTotalDarts,
                        totalTargetHits = newTotalHits,
                        currentVisitDarts = newVisitDarts,
                        visitNumber = updatedVisitNumber,
                        completedStages = newCompletedList,
                        currentHitStreak = newCurrentHitStreak,
                        bestRunHitStreak = newBestRunHitStreak,
                        currentCleanLineStreak = newCurrentCleanLineStreak,
                        bestRunCleanLineStreak = newBestRunCleanLineStreak,
                        canUndo = undoStack.isNotEmpty(),
                        lastFeedback = FeedbackEvent.LineCleared(
                            clearedStageNumber = stage.index + 1,
                            dartsTaken = newDartsOnStage,
                            nextFirstLabel = nextStage.firstTargetLabel(targetRing),
                            nextSecondLabel = nextStage.secondTargetLabel(targetRing)
                        ),
                        lastThrowVisual = throwVisual,
                        feedbackNonce = nextNonce
                    )
                }
            }
        } else {
            val baseSlotForStep = requiredSlot ?: matchingSlot ?: state.orderedTargetSlot
            val nextOrderedSlot = TargetSlot.nextOrderedSlotAfter(baseSlotForStep, newClearedSlots)
            val nextOrderedLabel = if (requiredSlot != null) {
                state.labelForSlot(nextOrderedSlot)
            } else {
                null
            }
            val missedTargetLabel = requiredSlot?.let { state.labelForSlot(it) }

            val tempState = state.copy(
                clearedSlotsOnCurrentStage = newClearedSlots,
                orderedTargetSlot = nextOrderedSlot
            )
            val remainingSummary = tempState.remainingLabelsSummary()
            val feedback = when {
                isNewHit -> FeedbackEvent.TargetLocked(
                    targetLabel = state.labelForSlot(matchingSlot!!),
                    remainingCount = 3 - newClearedSlots.size,
                    nextOrderedTargetLabel = nextOrderedLabel
                )
                alreadyCleared -> FeedbackEvent.AlreadyCleared(
                    targetLabel = state.labelForSlot(matchingSlot!!),
                    remainingLabels = remainingSummary
                )
                bed is DartBed.Miss -> FeedbackEvent.MissedBoard(
                    remainingLabels = remainingSummary,
                    missedTargetLabel = missedTargetLabel,
                    nextOrderedTargetLabel = nextOrderedLabel
                )
                else -> FeedbackEvent.MissedBed(
                    bedLabel = bed.shortLabel,
                    remainingLabels = remainingSummary,
                    missedTargetLabel = missedTargetLabel,
                    nextOrderedTargetLabel = nextOrderedLabel
                )
            }
            _uiState.update {
                it.copy(
                    clearedSlotsOnCurrentStage = newClearedSlots,
                    orderedTargetSlot = nextOrderedSlot,
                    dartsOnCurrentStage = newDartsOnStage,
                    totalDartsThrown = newTotalDarts,
                    totalTargetHits = newTotalHits,
                    currentVisitDarts = newVisitDarts,
                    visitNumber = updatedVisitNumber,
                    currentHitStreak = newCurrentHitStreak,
                    bestRunHitStreak = newBestRunHitStreak,
                    currentCleanLineStreak = newCurrentCleanLineStreak,
                    bestRunCleanLineStreak = newBestRunCleanLineStreak,
                    canUndo = undoStack.isNotEmpty(),
                    lastFeedback = feedback,
                    lastThrowVisual = throwVisual,
                    feedbackNonce = nextNonce
                )
            }
        }

        scheduleDartImpactSound(
            didDrop = false,
            didRobinHood = false,
            stageFinished = stageFinished,
            isGameWon = stageFinished && state.currentStageIndex >= state.stages.lastIndex,
            matchedSlot = if (isNewHit) matchingSlot else null,
            wasBoardMiss = bed is DartBed.Miss,
            hitStreak = newCurrentHitStreak,
            milestoneAchieved = achievedMilestoneOnThisThrow
        )
    }

    private fun scheduleDartImpactSound(
        didDrop: Boolean,
        didRobinHood: Boolean,
        stageFinished: Boolean,
        isGameWon: Boolean,
        matchedSlot: TargetSlot?,
        wasBoardMiss: Boolean,
        hitStreak: Int,
        milestoneAchieved: Boolean
    ) {
        viewModelScope.launch {
            delay(DART_IMPACT_DELAY_MS)
            when {
                didDrop -> soundManager.playDartDrop()
                didRobinHood -> soundManager.playRobinHood()
                isGameWon -> {
                    soundManager.playDartThwack()
                    delay(FANFARE_AFTER_THWACK_DELAY_MS)
                    soundManager.playGameWon()
                    if (milestoneAchieved) {
                        delay(260L)
                        soundManager.playMilestoneAchieved()
                    }
                }
                stageFinished -> {
                    soundManager.playDartThwack()
                    delay(FANFARE_AFTER_THWACK_DELAY_MS)
                    soundManager.playLineCleared()
                    if (milestoneAchieved) {
                        delay(220L)
                        soundManager.playMilestoneAchieved()
                    }
                }
                matchedSlot == TargetSlot.BULL -> {
                    soundManager.playBullHit()
                    if (milestoneAchieved) {
                        delay(150L)
                        soundManager.playMilestoneAchieved()
                    }
                }
                matchedSlot != null -> {
                    soundManager.playTargetHit(hitStreak = hitStreak)
                    if (milestoneAchieved) {
                        delay(150L)
                        soundManager.playMilestoneAchieved()
                    }
                }
                wasBoardMiss -> soundManager.playDartThwack(soft = true)
                else -> soundManager.playDartThwack(soft = false)
            }
        }
    }

    private fun matchSlotForBed(
        bed: DartBed,
        stage: CrosslineStage,
        bullRule: BullRule,
        targetRing: TargetRing
    ): TargetSlot? = when (bed) {
        is DartBed.DoubleBed -> if (targetRing == TargetRing.DOUBLES) {
            when (bed.number) {
                stage.firstNumber -> TargetSlot.FIRST_RING
                stage.secondNumber -> TargetSlot.SECOND_RING
                else -> null
            }
        } else {
            null
        }
        is DartBed.TrebleBed -> if (targetRing == TargetRing.TREBLES) {
            when (bed.number) {
                stage.firstNumber -> TargetSlot.FIRST_RING
                stage.secondNumber -> TargetSlot.SECOND_RING
                else -> null
            }
        } else {
            null
        }
        DartBed.InnerBull -> TargetSlot.BULL
        DartBed.OuterBull -> if (bullRule == BullRule.ANY_BULL) TargetSlot.BULL else null
        else -> null
    }

    private fun pushSnapshot(state: GameUiState) {
        undoStack.addLast(
            GameSnapshot(
                currentStageIndex = state.currentStageIndex,
                clearedSlotsOnCurrentStage = state.clearedSlotsOnCurrentStage,
                orderedTargetSlot = state.orderedTargetSlot,
                dartsOnCurrentStage = state.dartsOnCurrentStage,
                totalDartsThrown = state.totalDartsThrown,
                totalTargetHits = state.totalTargetHits,
                totalDroppedDarts = state.totalDroppedDarts,
                totalRobinHoods = state.totalRobinHoods,
                currentVisitDarts = state.currentVisitDarts,
                visitNumber = state.visitNumber,
                completedStages = state.completedStages,
                currentHitStreak = state.currentHitStreak,
                bestRunHitStreak = state.bestRunHitStreak,
                currentCleanLineStreak = state.currentCleanLineStreak,
                bestRunCleanLineStreak = state.bestRunCleanLineStreak,
                isGameComplete = state.isGameComplete
            )
        )
        // Keep a generous undo stack (up to 300 darts)
        if (undoStack.size > 300) {
            undoStack.removeFirst()
        }
    }
}
