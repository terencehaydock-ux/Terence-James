package com.example.game

import com.example.billing.BillingUiState
import com.example.ui.theme.AppPalette

enum class PlayMode {
    SCORER,
    THROW_ARCADE
}

enum class BullRule {
    ANY_BULL,       // Outer (25) or Inner (50) counts
    INNER_BULL_ONLY // Red Inner Bull (50) only
}

enum class SweepDirection {
    CLOCKWISE,
    COUNTER_CLOCKWISE
}

/**
 * Controls how the 3 arrows in each visit target the active crossline:
 * - [ONE_ARROW_PER_TARGET]: 3 arrows with 1 arrow per target in sequence (e.g. D11 → Bull → D6).
 *   If you miss a target, your next dart must still advance to the next target on the line.
 * - [ANY_ORDER]: Throw at any open target on the current crossline in any order.
 */
enum class ThrowOrderRule {
    ONE_ARROW_PER_TARGET,
    ANY_ORDER
}

enum class TargetRing(val prefix: String, val pluralLower: String) {
    DOUBLES("D", "doubles"),
    TREBLES("T", "trebles")
}

enum class TargetSlot {
    FIRST_RING,
    BULL,
    SECOND_RING;

    companion object {
        val ORDERED_LINE_SLOTS = listOf(FIRST_RING, BULL, SECOND_RING)

        /**
         * Returns the next unhit target slot along the crossline (`FIRST_RING` → `BULL` → `SECOND_RING`),
         * wrapping around to the first remaining open target on the next visit.
         */
        fun nextOrderedSlotAfter(
            current: TargetSlot,
            clearedSlots: Set<TargetSlot>
        ): TargetSlot {
            val startIndex = ORDERED_LINE_SLOTS.indexOf(current).coerceAtLeast(0)
            for (offset in 1..ORDERED_LINE_SLOTS.size) {
                val candidate = ORDERED_LINE_SLOTS[(startIndex + offset) % ORDERED_LINE_SLOTS.size]
                if (candidate !in clearedSlots) {
                    return candidate
                }
            }
            return FIRST_RING
        }
    }
}

data class CrosslineStage(
    val index: Int,
    val firstWedgeIndex: Int,
    val secondWedgeIndex: Int,
    val firstNumber: Int,
    val secondNumber: Int,
    val rotationFromHorizontalDegrees: Float
) {
    fun firstTargetLabel(ring: TargetRing): String = "${ring.prefix}$firstNumber"
    fun secondTargetLabel(ring: TargetRing): String = "${ring.prefix}$secondNumber"
    fun shortSummary(ring: TargetRing): String = "${ring.prefix}$firstNumber • BULL • ${ring.prefix}$secondNumber"
    fun compactPairLabel(ring: TargetRing): String = "${ring.prefix}$firstNumber•${ring.prefix}$secondNumber"
}

sealed interface DartBed {
    val shortLabel: String

    data object InnerBull : DartBed {
        override val shortLabel: String = "DBULL"
    }

    data object OuterBull : DartBed {
        override val shortLabel: String = "BULL"
    }

    data class DoubleBed(val number: Int) : DartBed {
        override val shortLabel: String = "D$number"
    }

    data class TrebleBed(val number: Int) : DartBed {
        override val shortLabel: String = "T$number"
    }

    data class SingleBed(val number: Int) : DartBed {
        override val shortLabel: String = "S$number"
    }

    data object Miss : DartBed {
        override val shortLabel: String = "MISS"
    }

    data object Dropped : DartBed {
        override val shortLabel: String = "DROP"
    }

    data object RobinHood : DartBed {
        override val shortLabel: String = "HOOD"
    }
}

data class ThrowVisualEvent(
    val nonce: Int,
    val dartId: Int,
    val nx: Float,
    val ny: Float,
    val wasDropped: Boolean,
    val wasRobinHood: Boolean = false
)

data class ThrownDart(
    val id: Int,
    val bed: DartBed,
    val nx: Float,
    val ny: Float,
    val matchedSlot: TargetSlot?,
    val wasAlreadyCleared: Boolean,
    val stageIndexAtThrow: Int
)

data class CompletedStageRecord(
    val stage: CrosslineStage,
    val dartsTaken: Int
)

sealed interface FeedbackEvent {
    data class TargetLocked(
        val targetLabel: String,
        val remainingCount: Int,
        val nextOrderedTargetLabel: String? = null
    ) : FeedbackEvent
    data class LineCleared(
        val clearedStageNumber: Int,
        val dartsTaken: Int,
        val nextFirstLabel: String,
        val nextSecondLabel: String
    ) : FeedbackEvent
    data class AlreadyCleared(val targetLabel: String, val remainingLabels: String) : FeedbackEvent
    data class MissedBed(
        val bedLabel: String,
        val remainingLabels: String,
        val missedTargetLabel: String? = null,
        val nextOrderedTargetLabel: String? = null
    ) : FeedbackEvent
    data class MissedBoard(
        val remainingLabels: String,
        val missedTargetLabel: String? = null,
        val nextOrderedTargetLabel: String? = null
    ) : FeedbackEvent
    data class DartDropped(
        val intendedBedLabel: String?,
        val remainingLabels: String,
        val missedTargetLabel: String? = null,
        val nextOrderedTargetLabel: String? = null
    ) : FeedbackEvent
    data class RobinHood(
        val anchorBedLabel: String?,
        val remainingLabels: String,
        val missedTargetLabel: String? = null,
        val nextOrderedTargetLabel: String? = null
    ) : FeedbackEvent
    data object GameWon : FeedbackEvent
    data class TimeExpired(
        val stagesCompleted: Int,
        val timeLimitSeconds: Long
    ) : FeedbackEvent
    data class TimedCleared(
        val remainingSeconds: Long,
        val totalDarts: Int
    ) : FeedbackEvent
}

data class GameSettings(
    val playMode: PlayMode = PlayMode.THROW_ARCADE,
    val targetRing: TargetRing = TargetRing.DOUBLES,
    val bullRule: BullRule = BullRule.ANY_BULL,
    val sweepDirection: SweepDirection = SweepDirection.CLOCKWISE,
    val throwOrderRule: ThrowOrderRule = ThrowOrderRule.ONE_ARROW_PER_TARGET,
    val isTimedMode: Boolean = false,
    val timeLimitSeconds: Long = 120L,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val dropRatePer100: Int = 2, // Realistic average ~2 dropped/bounced darts per 100 throws
    val selectedCharacter: ThrowCharacter = ThrowCharacter.MAYA,
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_PUB,
    val dartStyle: DartStyle = DartStyle.CHARACTER_SIGNATURE,
    val appPalette: AppPalette = AppPalette.CLASSIC_BRASS,
    val pubTeamPassCode: String = "",
    val pubTeamName: String = ""
) {
    val hasActivePubTeamSeat: Boolean
        get() = com.example.pubteam.PubTeamPass.isValidPassCode(pubTeamPassCode)
}

data class GameUiState(
    val settings: GameSettings = GameSettings(),
    val stages: List<CrosslineStage> = DartboardGeometry.buildCrosslineSequence(SweepDirection.CLOCKWISE),
    val currentStageIndex: Int = 0,
    val clearedSlotsOnCurrentStage: Set<TargetSlot> = emptySet(),
    val orderedTargetSlot: TargetSlot = TargetSlot.FIRST_RING,
    val dartsOnCurrentStage: Int = 0,
    val totalDartsThrown: Int = 0,
    val totalTargetHits: Int = 0,
    val totalDroppedDarts: Int = 0,
    val totalRobinHoods: Int = 0,
    val currentVisitDarts: List<ThrownDart> = emptyList(),
    val visitNumber: Int = 1,
    val completedStages: List<CompletedStageRecord> = emptyList(),
    val elapsedSeconds: Long = 0L,
    val currentHitStreak: Int = 0,
    val bestRunHitStreak: Int = 0,
    val currentCleanLineStreak: Int = 0,
    val bestRunCleanLineStreak: Int = 0,
    val isGameComplete: Boolean = false,
    val isTimeExpired: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val highScores: HighScoreRecords = HighScoreRecords(),
    val newRecordFlags: NewRecordFlags = NewRecordFlags(),
    val newlyUnlockedMilestones: List<String> = emptyList(),
    val canUndo: Boolean = false,
    val lastFeedback: FeedbackEvent? = null,
    val lastThrowVisual: ThrowVisualEvent? = null,
    val feedbackNonce: Int = 0,
    val billing: BillingUiState = BillingUiState(),
    val aiMatch: com.example.multiplayer.AiMatchState? = null,
    val activePubTeamPass: com.example.pubteam.PubTeamPass? = null,
    val isPubTeamLoading: Boolean = false,
    val pubTeamStatusMessage: String? = null,
    val pubTeamErrorMessage: String? = null,
    val pendingInvitePubCode: String? = null,
    val showProUnlockSheet: Boolean = false,
    val showCosmeticsSheet: Boolean = false,
    val showHighScoresSheet: Boolean = false,
    val showMultiplayerSheet: Boolean = false,
    val dailyChallenge: DailyChallengeSpec = DailyChallengeEngine.challengeForDay(),
    val dailyProgress: DailyPracticeProgress = DailyPracticeProgress(),
    val isDailyChallengeRun: Boolean = false,
    val justClearedDailyChallenge: Boolean = false,
    val showDailyChallengeSheet: Boolean = false
) {
    val remainingTimeSeconds: Long
        get() = if (!settings.isTimedMode) 0L else (settings.timeLimitSeconds - elapsedSeconds).coerceAtLeast(0L)

    val isTimeRunningLow: Boolean
        get() = settings.isTimedMode && remainingTimeSeconds in 1L..15L
    val isProUnlocked: Boolean
        get() = UNLOCK_ALL_FEATURES_IN_EDIT_MODE || billing.isProUnlocked || settings.hasActivePubTeamSeat

    val isBoardPackUnlocked: Boolean
        get() = UNLOCK_ALL_FEATURES_IN_EDIT_MODE || billing.isBoardPackUnlocked || settings.hasActivePubTeamSeat

    val isDartPackUnlocked: Boolean
        get() = UNLOCK_ALL_FEATURES_IN_EDIT_MODE || billing.isDartPackUnlocked || settings.hasActivePubTeamSeat

    fun isBoardThemeUnlocked(theme: BoardTheme): Boolean =
        UNLOCK_ALL_FEATURES_IN_EDIT_MODE || theme.isUnlocked(isProUnlocked = isProUnlocked, records = highScores)

    fun isDartStyleUnlocked(style: DartStyle): Boolean =
        UNLOCK_ALL_FEATURES_IN_EDIT_MODE || style.isUnlocked(isProUnlocked = isProUnlocked, records = highScores)

    companion object {
        /**
         * Automatically unlocks all features ONLY in debug builds for preview/iteration,
         * and strictly enforces Google Play Billing, Pub Team 10-Pack seats, and milestone
         * gates in Release APK/AAB builds (where BuildConfig.DEBUG is false).
         */
        val UNLOCK_ALL_FEATURES_IN_EDIT_MODE: Boolean
            get() = com.example.BuildConfig.DEBUG
    }

    val unlockedBoardsCount: Int
        get() = BoardTheme.entries.count { isBoardThemeUnlocked(it) }

    val unlockedDartsCount: Int
        get() = DartStyle.entries.count { isDartStyleUnlocked(it) }

    val activeStage: CrosslineStage
        get() = stages[currentStageIndex.coerceIn(0, stages.lastIndex)]

    val activeModeHighScores: ModeHighScores
        get() = highScores.forRing(settings.targetRing)

    val sessionBestDarts: Int?
        get() = activeModeHighScores.bestDarts

    val isNewSessionBest: Boolean
        get() = newRecordFlags.anyNewRecord

    val accuracyPercent: Int
        get() = if (totalDartsThrown == 0) 0 else ((totalTargetHits * 100f) / totalDartsThrown).toInt()

    val remainingSlots: List<TargetSlot>
        get() = TargetSlot.ORDERED_LINE_SLOTS
            .filterNot { it in clearedSlotsOnCurrentStage }

    /**
     * When [ThrowOrderRule.ONE_ARROW_PER_TARGET] is active, returns the exact single target slot
     * (`FIRST_RING`, `BULL`, or `SECOND_RING`) that the current arrow must be thrown at.
     */
    val activeRequiredSlot: TargetSlot?
        get() = if (settings.throwOrderRule == ThrowOrderRule.ONE_ARROW_PER_TARGET && !isGameComplete) {
            if (orderedTargetSlot !in clearedSlotsOnCurrentStage) {
                orderedTargetSlot
            } else {
                remainingSlots.firstOrNull()
            }
        } else {
            null
        }

    /**
     * 1-based arrow number within the current 3-dart visit (1, 2, or 3).
     */
    val currentArrowInVisit: Int
        get() = if (currentVisitDarts.size >= 3) 1 else (currentVisitDarts.size + 1)

    fun nextRequiredSlotIfMissed(): TargetSlot? {
        val required = activeRequiredSlot ?: return null
        return TargetSlot.nextOrderedSlotAfter(required, clearedSlotsOnCurrentStage)
    }

    fun labelForSlot(slot: TargetSlot, stage: CrosslineStage = activeStage): String = when (slot) {
        TargetSlot.FIRST_RING -> stage.firstTargetLabel(settings.targetRing)
        TargetSlot.BULL -> if (settings.bullRule == BullRule.INNER_BULL_ONLY) "50 BULL" else "BULL"
        TargetSlot.SECOND_RING -> stage.secondTargetLabel(settings.targetRing)
    }

    fun remainingLabelsSummary(): String =
        remainingSlots.joinToString(" & ") { labelForSlot(it) }

    /**
     * Live Ghost Pace comparison against the player's saved personal-best dart count.
     * Negative values mean the player is ahead of their personal-best pace (fewer darts used);
     * zero means dead even; positive values mean behind pace.
     * Returns null if no personal best exists yet or no targets have been hit yet.
     */
    fun ghostPaceDeltaVsBest(): Int? {
        val pbDarts = activeModeHighScores.bestDarts?.takeIf { it >= 30 } ?: return null
        val targetsClearedSoFar = if (isGameComplete) {
            30
        } else {
            (completedStages.size * 3) + clearedSlotsOnCurrentStage.size
        }
        if (targetsClearedSoFar <= 0 || totalDartsThrown <= 0) return null
        val expectedDartsAtPbPace = kotlin.math.round((pbDarts.toFloat() * targetsClearedSoFar.toFloat()) / 30f).toInt()
        return totalDartsThrown - expectedDartsAtPbPace
    }

    val cleanThreeDartLinesCount: Int
        get() = completedStages.count { it.dartsTaken == 3 }

    val masteryGrade: OcheMasteryGrade
        get() = OcheMasteryGrade.forDarts(totalDartsThrown)

    /**
     * Builds a shareable scorecard that players can post to their pub WhatsApp group,
     * social feeds, or YouTube description after clearing all 10 crosslines.
     */
    fun buildShareableScorecardText(): String {
        val modeTitle = if (settings.targetRing == TargetRing.DOUBLES) "Doubles" else "Trebles"
        val timeFormatted = HighScoreRepository.formatDuration(elapsedSeconds)
        val lineBadges = if (completedStages.isNotEmpty()) {
            completedStages.joinToString(" ") { record ->
                if (record.dartsTaken == 3) "🟢3d" else "🎯${record.dartsTaken}d"
            }
        } else {
            ""
        }
        return buildString {
            appendLine("🎯 CROSSLINE DARTS — $modeTitle Sweep Cleared!")
            if (settings.pubTeamName.isNotBlank()) {
                appendLine("🍺 Pub Team: ${settings.pubTeamName}")
            }
            appendLine("🏆 Grade: ${masteryGrade.badgeTitle}")
            appendLine("• Total Darts: $totalDartsThrown ($accuracyPercent% Hit Rate)")
            appendLine("• Time: $timeFormatted • Best Streak: $bestRunHitStreak • 3-Dart Clean Lines: $cleanThreeDartLinesCount/10")
            if (totalRobinHoods > 0) {
                appendLine("• 🏹 Robin Hood Shots: $totalRobinHoods")
            }
            if (lineBadges.isNotBlank()) {
                appendLine("• Lines: $lineBadges")
            }
            appendLine("Can you beat $totalDartsThrown darts in $timeFormatted and qualify for the Monthly Top 8 Live Finals?")
            append("Play Crossline Darts: ${com.example.pubteam.PubTeamPass.OFFICIAL_WEBSITE_URL}")
        }
    }
}

enum class OcheMasteryGrade(val badgeTitle: String) {
    GRANDMASTER_30("30-DART PERFECT OCHE"),
    PUB_CHAMPION("PUB CHAMPION GRADE"),
    COUNTY_CONTENDER("COUNTY CONTENDER"),
    FIRST_TEAM_REGULAR("FIRST-TEAM REGULAR"),
    OCHE_FINISHER("CROSSLINE FINISHER");

    companion object {
        fun forDarts(totalDarts: Int): OcheMasteryGrade = when {
            totalDarts in 1..30 -> GRANDMASTER_30
            totalDarts in 31..42 -> PUB_CHAMPION
            totalDarts in 43..55 -> COUNTY_CONTENDER
            totalDarts in 56..70 -> FIRST_TEAM_REGULAR
            else -> OCHE_FINISHER
        }
    }
}

