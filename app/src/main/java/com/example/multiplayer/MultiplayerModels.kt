package com.example.multiplayer

import androidx.annotation.Keep
import com.example.game.BullRule
import com.example.game.CrosslineStage
import com.example.game.SweepDirection
import com.example.game.TargetRing
import com.example.game.TargetSlot
import com.example.game.ThrowCharacter
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Built-in AI opponents with realistic throwing accuracy and cadence.
 */
enum class AiOpponentProfile(
    val displayName: String,
    val title: String,
    val character: ThrowCharacter,
    val hitChancePercent: Int,
    val throwIntervalMs: Long,
    val avgDartsEstimate: String
) {
    ROOKIE_FINN(
        displayName = "Pub Rookie Finn",
        title = "Casual Oche Regular",
        character = ThrowCharacter.MAYA,
        hitChancePercent = 34,
        throwIntervalMs = 2300L,
        avgDartsEstimate = "~85–95 darts"
    ),
    BARON_BOT(
        displayName = "Arthur \"The Baron\"",
        title = "Club Night Captain",
        character = ThrowCharacter.ARTHUR,
        hitChancePercent = 52,
        throwIntervalMs = 1950L,
        avgDartsEstimate = "~55–65 darts"
    ),
    VIPER_PRO(
        displayName = "Devon \"Viper\" AI",
        title = "County Circuit Contender",
        character = ThrowCharacter.DEVON,
        hitChancePercent = 68,
        throwIntervalMs = 1700L,
        avgDartsEstimate = "~42–48 darts"
    ),
    CHROME_APEX(
        displayName = "Chrome-9 Apex",
        title = "Precision Cyber Thrower",
        character = ThrowCharacter.CHROME_9,
        hitChancePercent = 82,
        throwIntervalMs = 1450L,
        avgDartsEstimate = "~34–38 darts"
    )
}

/**
 * Live state for an active AI Match race.
 */
data class AiMatchState(
    val profile: AiOpponentProfile,
    val stageIndex: Int = 0,
    val clearedSlotsOnCurrentStage: Set<TargetSlot> = emptySet(),
    val orderedTargetSlot: TargetSlot = TargetSlot.FIRST_RING,
    val totalDartsThrown: Int = 0,
    val completedLines: Int = 0,
    val isFinished: Boolean = false,
    val lastActionSummary: String = "Stepping up to the oche…"
) {
    val clearedCountOnCurrentStage: Int
        get() = clearedSlotsOnCurrentStage.size
}

/**
 * Unified opponent progress shown on the Head-to-Head Versus HUD bar during a live match.
 */
data class VersusBannerState(
    val isOnlineMatch: Boolean,
    val roomCode: String? = null,
    val isWaitingForOpponent: Boolean = false,
    val opponentName: String,
    val opponentTitle: String,
    val opponentCharacter: ThrowCharacter,
    val opponentStageIndex: Int,
    val opponentClearedCount: Int,
    val opponentTotalDarts: Int,
    val opponentCompletedLines: Int,
    val opponentFinished: Boolean,
    val winnerName: String? = null,
    val didLocalPlayerWin: Boolean? = null,
    val statusLine: String? = null
) {
    fun opponentStageLabel(stages: List<CrosslineStage>, ring: TargetRing): String {
        if (opponentFinished || opponentCompletedLines >= 10) return "10/10 FINISHED"
        val stage = stages.getOrNull(opponentStageIndex.coerceIn(0, stages.lastIndex))
        val pair = stage?.compactPairLabel(ring) ?: ""
        return "Line ${opponentStageIndex + 1}/10 ($pair) • $opponentClearedCount/3"
    }
}

sealed interface RoomListUiState {
    data object Loading : RoomListUiState
    data class Success(val rooms: List<MatchRoom>) : RoomListUiState
    data class Error(val message: String) : RoomListUiState
}

/**
 * Firestore document model for `/match_rooms/{roomCode}`.
 * Provides default values for every property for parameterless deserialization.
 */
@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val status: String = STATUS_WAITING,
    val visibility: String = VISIBILITY_PUBLIC,
    val targetRing: String = TargetRing.DOUBLES.name,
    val bullRule: String = BullRule.ANY_BULL.name,
    val sweepDirection: String = SweepDirection.CLOCKWISE.name,
    val hostId: String = "",
    val hostName: String = "Host",
    val hostCharacterId: String = ThrowCharacter.MAYA.name,
    val hostStageIndex: Long = 0L,
    val hostClearedCount: Long = 0L,
    val hostTotalDarts: Long = 0L,
    val hostCompletedLines: Long = 0L,
    val hostFinished: Boolean = false,
    val guestId: String = "",
    val guestName: String = "",
    val guestCharacterId: String = ThrowCharacter.MAYA.name,
    val guestStageIndex: Long = 0L,
    val guestClearedCount: Long = 0L,
    val guestTotalDarts: Long = 0L,
    val guestCompletedLines: Long = 0L,
    val guestFinished: Boolean = false,
    val winnerId: String = "",
    val winnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun targetRingOrDefault(): TargetRing =
        TargetRing.entries.firstOrNull { it.name == targetRing } ?: TargetRing.DOUBLES

    fun bullRuleOrDefault(): BullRule =
        BullRule.entries.firstOrNull { it.name == bullRule } ?: BullRule.ANY_BULL

    fun sweepDirectionOrDefault(): SweepDirection =
        SweepDirection.entries.firstOrNull { it.name == sweepDirection } ?: SweepDirection.CLOCKWISE

    fun hostCharacterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == hostCharacterId } ?: ThrowCharacter.MAYA

    fun guestCharacterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == guestCharacterId } ?: ThrowCharacter.DEVON

    companion object {
        const val STATUS_WAITING = "WAITING"
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_FINISHED = "FINISHED"
        const val VISIBILITY_PUBLIC = "PUBLIC"

        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun generateRoomCode(seedRandom: (Int) -> Int): String =
            buildString(6) {
                repeat(6) {
                    append(CODE_CHARS[seedRandom(CODE_CHARS.length)])
                }
            }

        /**
         * Pure deterministic step function for advancing an AI opponent by one dart throw,
         * following the 1-arrow-per-target rule (`FIRST_RING` → `BULL` → `SECOND_RING`).
         */
        fun advanceAiThrow(
            current: AiMatchState,
            stages: List<CrosslineStage>,
            ring: TargetRing,
            roll0To99: Int
        ): AiMatchState {
            if (current.isFinished) return current
            val stage = stages.getOrNull(current.stageIndex.coerceIn(0, stages.lastIndex)) ?: return current
            val remaining = TargetSlot.ORDERED_LINE_SLOTS
                .filterNot { it in current.clearedSlotsOnCurrentStage }
            if (remaining.isEmpty()) return current

            val currentTarget = if (current.orderedTargetSlot !in current.clearedSlotsOnCurrentStage) {
                current.orderedTargetSlot
            } else {
                remaining.first()
            }
            val targetLabel = when (currentTarget) {
                TargetSlot.FIRST_RING -> stage.firstTargetLabel(ring)
                TargetSlot.BULL -> "BULL"
                TargetSlot.SECOND_RING -> stage.secondTargetLabel(ring)
            }
            val newDarts = current.totalDartsThrown + 1
            val didHit = roll0To99 in 0 until current.profile.hitChancePercent

            if (!didHit) {
                val nextSlot = TargetSlot.nextOrderedSlotAfter(
                    current = currentTarget,
                    clearedSlots = current.clearedSlotsOnCurrentStage
                )
                return current.copy(
                    orderedTargetSlot = nextSlot,
                    totalDartsThrown = newDarts,
                    lastActionSummary = "${current.profile.displayName} missed $targetLabel ($newDarts darts)"
                )
            }

            val updatedCleared = current.clearedSlotsOnCurrentStage + currentTarget
            return if (updatedCleared.size >= 3) {
                val newCompletedLines = current.completedLines + 1
                val finishedAll = current.stageIndex >= stages.lastIndex || newCompletedLines >= stages.size
                if (finishedAll) {
                    current.copy(
                        clearedSlotsOnCurrentStage = updatedCleared,
                        orderedTargetSlot = TargetSlot.FIRST_RING,
                        totalDartsThrown = newDarts,
                        completedLines = stages.size,
                        isFinished = true,
                        lastActionSummary = "${current.profile.displayName} cleared all 10 lines in $newDarts darts!"
                    )
                } else {
                    val nextIdx = current.stageIndex + 1
                    val nextStage = stages[nextIdx]
                    current.copy(
                        stageIndex = nextIdx,
                        clearedSlotsOnCurrentStage = emptySet(),
                        orderedTargetSlot = TargetSlot.FIRST_RING,
                        totalDartsThrown = newDarts,
                        completedLines = newCompletedLines,
                        isFinished = false,
                        lastActionSummary = "${current.profile.displayName} cleared Line ${current.stageIndex + 1} → ${nextStage.compactPairLabel(ring)}"
                    )
                }
            } else {
                val nextSlot = TargetSlot.nextOrderedSlotAfter(
                    current = currentTarget,
                    clearedSlots = updatedCleared
                )
                current.copy(
                    clearedSlotsOnCurrentStage = updatedCleared,
                    orderedTargetSlot = nextSlot,
                    totalDartsThrown = newDarts,
                    lastActionSummary = "${current.profile.displayName} hit $targetLabel (${updatedCleared.size}/3)"
                )
            }
        }
    }
}
