package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dailyChallengeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crossline_daily_challenge"
)

/**
 * Preferences DataStore persistence for Daily Crossline Challenge completions and practice streaks.
 */
class DailyChallengeRepository(private val context: Context) {

    private object Keys {
        val CURRENT_STREAK = intPreferencesKey("current_practice_streak")
        val BEST_STREAK = intPreferencesKey("best_practice_streak")
        val LAST_PRACTICE_DAY = longPreferencesKey("last_practice_day_epoch")
        val TOTAL_PRACTICE_DAYS = intPreferencesKey("total_practice_days")
        val DAILY_CHALLENGES_COMPLETED = intPreferencesKey("daily_challenges_completed")
        val LAST_COMPLETED_CHALLENGE_DAY = longPreferencesKey("last_completed_challenge_day_epoch")
        val TODAY_CHALLENGE_BEST_TIME = longPreferencesKey("today_challenge_best_time_sec")
        val TODAY_CHALLENGE_BEST_DARTS = intPreferencesKey("today_challenge_best_darts")
    }

    val progressFlow: Flow<DailyPracticeProgress> = context.dailyChallengeDataStore.data.map { prefs ->
        DailyPracticeProgress(
            currentPracticeStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
            bestPracticeStreak = prefs[Keys.BEST_STREAK] ?: 0,
            lastPracticeDayEpoch = prefs[Keys.LAST_PRACTICE_DAY] ?: -1L,
            totalPracticeDays = prefs[Keys.TOTAL_PRACTICE_DAYS] ?: 0,
            dailyChallengesCompleted = prefs[Keys.DAILY_CHALLENGES_COMPLETED] ?: 0,
            lastCompletedChallengeDayEpoch = prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] ?: -1L,
            todayChallengeBestTimeSeconds = prefs[Keys.TODAY_CHALLENGE_BEST_TIME],
            todayChallengeBestDarts = prefs[Keys.TODAY_CHALLENGE_BEST_DARTS]
        )
    }

    suspend fun recordCircuitCompletion(
        todayEpoch: Long,
        isDailyChallengeRun: Boolean,
        totalDarts: Int,
        completionTimeSeconds: Long
    ) {
        context.dailyChallengeDataStore.edit { prefs ->
            val current = DailyPracticeProgress(
                currentPracticeStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
                bestPracticeStreak = prefs[Keys.BEST_STREAK] ?: 0,
                lastPracticeDayEpoch = prefs[Keys.LAST_PRACTICE_DAY] ?: -1L,
                totalPracticeDays = prefs[Keys.TOTAL_PRACTICE_DAYS] ?: 0,
                dailyChallengesCompleted = prefs[Keys.DAILY_CHALLENGES_COMPLETED] ?: 0,
                lastCompletedChallengeDayEpoch = prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] ?: -1L,
                todayChallengeBestTimeSeconds = prefs[Keys.TODAY_CHALLENGE_BEST_TIME],
                todayChallengeBestDarts = prefs[Keys.TODAY_CHALLENGE_BEST_DARTS]
            )
            val updated = DailyChallengeEngine.applyCompletedCircuit(
                current = current,
                todayEpoch = todayEpoch,
                isDailyChallengeRun = isDailyChallengeRun,
                totalDarts = totalDarts,
                completionTimeSeconds = completionTimeSeconds
            )
            prefs[Keys.CURRENT_STREAK] = updated.currentPracticeStreak
            prefs[Keys.BEST_STREAK] = updated.bestPracticeStreak
            prefs[Keys.LAST_PRACTICE_DAY] = updated.lastPracticeDayEpoch
            prefs[Keys.TOTAL_PRACTICE_DAYS] = updated.totalPracticeDays
            prefs[Keys.DAILY_CHALLENGES_COMPLETED] = updated.dailyChallengesCompleted
            prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] = updated.lastCompletedChallengeDayEpoch
            updated.todayChallengeBestTimeSeconds?.let { prefs[Keys.TODAY_CHALLENGE_BEST_TIME] = it }
            updated.todayChallengeBestDarts?.let { prefs[Keys.TODAY_CHALLENGE_BEST_DARTS] = it }
        }
    }
}
