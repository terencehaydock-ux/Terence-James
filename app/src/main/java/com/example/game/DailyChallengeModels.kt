package com.example.game

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyChallengeSpec(
    val dayEpoch: Long,
    val dateLabel: String,
    val title: String,
    val subtitle: String,
    val targetRing: TargetRing,
    val sweepDirection: SweepDirection,
    val bullRule: BullRule,
    val throwOrderRule: ThrowOrderRule,
    val isTimedMode: Boolean,
    val timeLimitSeconds: Long,
    val parTimeSeconds: Long,
    val parDarts: Int
) {
    fun ruleTags(): List<String> = buildList {
        add(if (targetRing == TargetRing.DOUBLES) "Doubles" else "Trebles")
        add(if (sweepDirection == SweepDirection.CLOCKWISE) "Clockwise" else "Counter-CW")
        add(if (bullRule == BullRule.INNER_BULL_ONLY) "Red Bull 50 Only" else "25/50 Bull")
        add(if (throwOrderRule == ThrowOrderRule.ONE_ARROW_PER_TARGET) "1-Arrow Order" else "Any Order")
        if (isTimedMode) add("${timeLimitSeconds}s Clock")
    }
}

data class DailyPracticeProgress(
    val currentPracticeStreak: Int = 0,
    val bestPracticeStreak: Int = 0,
    val lastPracticeDayEpoch: Long = -1L,
    val totalPracticeDays: Int = 0,
    val dailyChallengesCompleted: Int = 0,
    val lastCompletedChallengeDayEpoch: Long = -1L,
    val todayChallengeBestTimeSeconds: Long? = null,
    val todayChallengeBestDarts: Int? = null
) {
    fun isTodayPracticed(todayEpoch: Long): Boolean = lastPracticeDayEpoch == todayEpoch

    fun isTodayChallengeCleared(todayEpoch: Long): Boolean = lastCompletedChallengeDayEpoch == todayEpoch

    /** Returns the active streak if the user practiced today or yesterday; otherwise 0. */
    fun effectiveCurrentStreak(todayEpoch: Long): Int =
        if (lastPracticeDayEpoch == todayEpoch || lastPracticeDayEpoch == todayEpoch - 1L) {
            currentPracticeStreak
        } else {
            0
        }

    fun todayBestTimeOrNull(todayEpoch: Long): Long? =
        if (isTodayChallengeCleared(todayEpoch)) todayChallengeBestTimeSeconds else null

    fun todayBestDartsOrNull(todayEpoch: Long): Int? =
        if (isTodayChallengeCleared(todayEpoch)) todayChallengeBestDarts else null
}

/**
 * Deterministic daily Crossline challenge generator & practice streak calculator.
 * Every player worldwide receives the exact same daily rule twist on a given date.
 */
object DailyChallengeEngine {

    private data class ChallengeTemplate(
        val title: String,
        val subtitle: String,
        val targetRing: TargetRing,
        val sweepDirection: SweepDirection,
        val bullRule: BullRule,
        val throwOrderRule: ThrowOrderRule,
        val isTimedMode: Boolean,
        val timeLimitSeconds: Long,
        val parTimeSeconds: Long,
        val parDarts: Int
    )

    private val ROTATING_CHALLENGES = listOf(
        ChallengeTemplate(
            title = "Reverse Doubles Blitz",
            subtitle = "Sweep all 10 Doubles counter-clockwise before the 2-minute clock hits zero.",
            targetRing = TargetRing.DOUBLES,
            sweepDirection = SweepDirection.COUNTER_CLOCKWISE,
            bullRule = BullRule.ANY_BULL,
            throwOrderRule = ThrowOrderRule.ANY_ORDER,
            isTimedMode = true,
            timeLimitSeconds = 120L,
            parTimeSeconds = 95L,
            parDarts = 48
        ),
        ChallengeTemplate(
            title = "Red Bull Sniper",
            subtitle = "Inner 50 Bull only! Clear all 10 Doubles lines in strict 1-arrow order.",
            targetRing = TargetRing.DOUBLES,
            sweepDirection = SweepDirection.CLOCKWISE,
            bullRule = BullRule.INNER_BULL_ONLY,
            throwOrderRule = ThrowOrderRule.ONE_ARROW_PER_TARGET,
            isTimedMode = false,
            timeLimitSeconds = 120L,
            parTimeSeconds = 130L,
            parDarts = 52
        ),
        ChallengeTemplate(
            title = "Trebles Speed Sweep",
            subtitle = "Attack the treble ring in any order and beat the 2:30 countdown clock.",
            targetRing = TargetRing.TREBLES,
            sweepDirection = SweepDirection.CLOCKWISE,
            bullRule = BullRule.ANY_BULL,
            throwOrderRule = ThrowOrderRule.ANY_ORDER,
            isTimedMode = true,
            timeLimitSeconds = 150L,
            parTimeSeconds = 110L,
            parDarts = 50
        ),
        ChallengeTemplate(
            title = "90-Second Oche Sprint",
            subtitle = "Pure speed drill: clear all 10 Doubles lines in under 90 seconds!",
            targetRing = TargetRing.DOUBLES,
            sweepDirection = SweepDirection.CLOCKWISE,
            bullRule = BullRule.ANY_BULL,
            throwOrderRule = ThrowOrderRule.ANY_ORDER,
            isTimedMode = true,
            timeLimitSeconds = 90L,
            parTimeSeconds = 72L,
            parDarts = 44
        ),
        ChallengeTemplate(
            title = "Counter-CW Trebles Gauntlet",
            subtitle = "Reverse rotation across the treble beds using strict 1-arrow-per-target rhythm.",
            targetRing = TargetRing.TREBLES,
            sweepDirection = SweepDirection.COUNTER_CLOCKWISE,
            bullRule = BullRule.ANY_BULL,
            throwOrderRule = ThrowOrderRule.ONE_ARROW_PER_TARGET,
            isTimedMode = false,
            timeLimitSeconds = 120L,
            parTimeSeconds = 135L,
            parDarts = 54
        ),
        ChallengeTemplate(
            title = "Bullseye Master Trebles",
            subtitle = "Red Bull 50 only through the treble circuit — clinical grouping required.",
            targetRing = TargetRing.TREBLES,
            sweepDirection = SweepDirection.CLOCKWISE,
            bullRule = BullRule.INNER_BULL_ONLY,
            throwOrderRule = ThrowOrderRule.ANY_ORDER,
            isTimedMode = false,
            timeLimitSeconds = 120L,
            parTimeSeconds = 125L,
            parDarts = 48
        ),
        ChallengeTemplate(
            title = "Pub Night Timed Classic",
            subtitle = "Counter-clockwise Doubles in 1-arrow order against a crisp 2-minute clock.",
            targetRing = TargetRing.DOUBLES,
            sweepDirection = SweepDirection.COUNTER_CLOCKWISE,
            bullRule = BullRule.ANY_BULL,
            throwOrderRule = ThrowOrderRule.ONE_ARROW_PER_TARGET,
            isTimedMode = true,
            timeLimitSeconds = 120L,
            parTimeSeconds = 100L,
            parDarts = 46
        )
    )

    /** Returns the local calendar day index (days since epoch in local time). */
    fun localDayEpoch(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val offsetMillis = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return (nowMillis + offsetMillis) / 86_400_000L
    }

    fun challengeForDay(
        dayEpoch: Long = localDayEpoch(),
        nowMillis: Long = System.currentTimeMillis()
    ): DailyChallengeSpec {
        val index = ((dayEpoch % ROTATING_CHALLENGES.size) + ROTATING_CHALLENGES.size).toInt() % ROTATING_CHALLENGES.size
        val template = ROTATING_CHALLENGES[index]
        val dateLabel = SimpleDateFormat("EEE d MMM", Locale.UK).format(Date(nowMillis))
        return DailyChallengeSpec(
            dayEpoch = dayEpoch,
            dateLabel = dateLabel,
            title = template.title,
            subtitle = template.subtitle,
            targetRing = template.targetRing,
            sweepDirection = template.sweepDirection,
            bullRule = template.bullRule,
            throwOrderRule = template.throwOrderRule,
            isTimedMode = template.isTimedMode,
            timeLimitSeconds = template.timeLimitSeconds,
            parTimeSeconds = template.parTimeSeconds,
            parDarts = template.parDarts
        )
    }

    /** Formats time remaining until local midnight (e.g., "6h 14m"). */
    fun formatTimeUntilReset(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val remainingMinutes = ((cal.timeInMillis - nowMillis).coerceAtLeast(60_000L)) / 60_000L
        val hours = remainingMinutes / 60L
        val mins = remainingMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    /**
     * Pure state transition when a player finishes a 10-line circuit.
     * - Any completed 10-line circuit keeps the player's Daily Practice Streak alive.
     * - Completing Today's Daily Challenge additionally marks today's challenge cleared and
     *   updates today's Daily Challenge best time and darts.
     */
    fun applyCompletedCircuit(
        current: DailyPracticeProgress,
        todayEpoch: Long,
        isDailyChallengeRun: Boolean,
        totalDarts: Int,
        completionTimeSeconds: Long
    ): DailyPracticeProgress {
        val safeTime = completionTimeSeconds.coerceAtLeast(1L)
        val safeDarts = totalDarts.coerceAtLeast(30)

        val (nextStreak, nextTotalDays) = when (current.lastPracticeDayEpoch) {
            todayEpoch -> current.currentPracticeStreak.coerceAtLeast(1) to current.totalPracticeDays.coerceAtLeast(1)
            todayEpoch - 1L -> (current.currentPracticeStreak + 1) to (current.totalPracticeDays + 1)
            else -> 1 to (current.totalPracticeDays + 1)
        }
        val nextBestStreak = maxOf(current.bestPracticeStreak, nextStreak)

        return if (isDailyChallengeRun) {
            val alreadyClearedToday = current.lastCompletedChallengeDayEpoch == todayEpoch
            val nextDailyCount = if (alreadyClearedToday) {
                current.dailyChallengesCompleted
            } else {
                current.dailyChallengesCompleted + 1
            }
            val nextTodayTime = if (alreadyClearedToday && current.todayChallengeBestTimeSeconds != null) {
                minOf(current.todayChallengeBestTimeSeconds, safeTime)
            } else {
                safeTime
            }
            val nextTodayDarts = if (alreadyClearedToday && current.todayChallengeBestDarts != null) {
                minOf(current.todayChallengeBestDarts, safeDarts)
            } else {
                safeDarts
            }
            current.copy(
                currentPracticeStreak = nextStreak,
                bestPracticeStreak = nextBestStreak,
                lastPracticeDayEpoch = todayEpoch,
                totalPracticeDays = nextTotalDays,
                dailyChallengesCompleted = nextDailyCount,
                lastCompletedChallengeDayEpoch = todayEpoch,
                todayChallengeBestTimeSeconds = nextTodayTime,
                todayChallengeBestDarts = nextTodayDarts
            )
        } else {
            current.copy(
                currentPracticeStreak = nextStreak,
                bestPracticeStreak = nextBestStreak,
                lastPracticeDayEpoch = todayEpoch,
                totalPracticeDays = nextTotalDays
            )
        }
    }
}
