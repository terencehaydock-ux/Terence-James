package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.highScoreDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crossline_high_scores"
)

data class CompletedRunEntry(
    val totalDarts: Int,
    val completionTimeSeconds: Long,
    val bestHitStreak: Int,
    val accuracyPercent: Int,
    val timestampMillis: Long
)

data class ModeHighScores(
    val bestDarts: Int? = null,
    val bestTimeSeconds: Long? = null,
    val bestHitStreak: Int = 0,
    val bestCleanLineStreak: Int = 0,
    val gamesCompleted: Int = 0,
    val topRuns: List<CompletedRunEntry> = emptyList()
)

data class HighScoreRecords(
    val doubles: ModeHighScores = ModeHighScores(),
    val trebles: ModeHighScores = ModeHighScores()
) {
    fun forRing(ring: TargetRing): ModeHighScores = when (ring) {
        TargetRing.DOUBLES -> doubles
        TargetRing.TREBLES -> trebles
    }

    /** Fewest darts achieved across any completed 10-line run (Doubles or Trebles). */
    val overallBestDarts: Int?
        get() = listOfNotNull(
            doubles.bestDarts?.takeIf { it >= 30 },
            trebles.bestDarts?.takeIf { it >= 30 }
        ).minOrNull()

    /** Fastest completion time (in seconds) achieved across any completed 10-line run. */
    val overallBestTimeSeconds: Long?
        get() = listOfNotNull(
            doubles.bestTimeSeconds?.takeIf { it > 0L },
            trebles.bestTimeSeconds?.takeIf { it > 0L }
        ).minOrNull()

    val totalGamesCompleted: Int
        get() = doubles.gamesCompleted + trebles.gamesCompleted
}

data class NewRecordFlags(
    val isNewBestDarts: Boolean = false,
    val isNewBestTime: Boolean = false,
    val isNewBestStreak: Boolean = false
) {
    val anyNewRecord: Boolean
        get() = isNewBestDarts || isNewBestTime || isNewBestStreak
}

/**
 * Local persistent high-score storage backed by Preferences DataStore.
 * Tracks all-time best completion times, fewest darts, hit streaks, 3-dart clear streaks,
 * and Top 5 completed runs separately for Doubles and Trebles modes.
 */
class HighScoreRepository(private val context: Context) {

    private object Keys {
        val DOUBLES_BEST_DARTS = intPreferencesKey("doubles_best_darts")
        val DOUBLES_BEST_TIME_SEC = longPreferencesKey("doubles_best_time_sec")
        val DOUBLES_BEST_HIT_STREAK = intPreferencesKey("doubles_best_hit_streak")
        val DOUBLES_BEST_CLEAN_STREAK = intPreferencesKey("doubles_best_clean_streak")
        val DOUBLES_GAMES_COMPLETED = intPreferencesKey("doubles_games_completed")
        val DOUBLES_TOP_RUNS = stringPreferencesKey("doubles_top_runs")

        val TREBLES_BEST_DARTS = intPreferencesKey("trebles_best_darts")
        val TREBLES_BEST_TIME_SEC = longPreferencesKey("trebles_best_time_sec")
        val TREBLES_BEST_HIT_STREAK = intPreferencesKey("trebles_best_hit_streak")
        val TREBLES_BEST_CLEAN_STREAK = intPreferencesKey("trebles_best_clean_streak")
        val TREBLES_GAMES_COMPLETED = intPreferencesKey("trebles_games_completed")
        val TREBLES_TOP_RUNS = stringPreferencesKey("trebles_top_runs")
    }

    val recordsFlow: Flow<HighScoreRecords> = context.highScoreDataStore.data.map { prefs ->
        HighScoreRecords(
            doubles = ModeHighScores(
                bestDarts = prefs[Keys.DOUBLES_BEST_DARTS],
                bestTimeSeconds = prefs[Keys.DOUBLES_BEST_TIME_SEC],
                bestHitStreak = prefs[Keys.DOUBLES_BEST_HIT_STREAK] ?: 0,
                bestCleanLineStreak = prefs[Keys.DOUBLES_BEST_CLEAN_STREAK] ?: 0,
                gamesCompleted = prefs[Keys.DOUBLES_GAMES_COMPLETED] ?: 0,
                topRuns = deserializeRuns(prefs[Keys.DOUBLES_TOP_RUNS])
            ),
            trebles = ModeHighScores(
                bestDarts = prefs[Keys.TREBLES_BEST_DARTS],
                bestTimeSeconds = prefs[Keys.TREBLES_BEST_TIME_SEC],
                bestHitStreak = prefs[Keys.TREBLES_BEST_HIT_STREAK] ?: 0,
                bestCleanLineStreak = prefs[Keys.TREBLES_BEST_CLEAN_STREAK] ?: 0,
                gamesCompleted = prefs[Keys.TREBLES_GAMES_COMPLETED] ?: 0,
                topRuns = deserializeRuns(prefs[Keys.TREBLES_TOP_RUNS])
            )
        )
    }

    /** Persists a new all-time hit or 3-dart line streak live as soon as the player beats it. */
    suspend fun recordLiveStreaks(
        ring: TargetRing,
        hitStreak: Int,
        cleanLineStreak: Int
    ) {
        context.highScoreDataStore.edit { prefs ->
            val hitKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_HIT_STREAK else Keys.TREBLES_BEST_HIT_STREAK
            val cleanKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_CLEAN_STREAK else Keys.TREBLES_BEST_CLEAN_STREAK
            val prevHit = prefs[hitKey] ?: 0
            val prevClean = prefs[cleanKey] ?: 0
            if (hitStreak > prevHit) {
                prefs[hitKey] = hitStreak
            }
            if (cleanLineStreak > prevClean) {
                prefs[cleanKey] = cleanLineStreak
            }
        }
    }

    /** Records a completed 10-line run and updates all-time bests + Top 5 leaderboard in DataStore. */
    suspend fun recordCompletedRun(
        ring: TargetRing,
        totalDarts: Int,
        completionTimeSeconds: Long,
        bestRunHitStreak: Int,
        bestRunCleanLineStreak: Int,
        accuracyPercent: Int,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val safeTime = completionTimeSeconds.coerceAtLeast(1L)
        context.highScoreDataStore.edit { prefs ->
            val dartsKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_DARTS else Keys.TREBLES_BEST_DARTS
            val timeKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_TIME_SEC else Keys.TREBLES_BEST_TIME_SEC
            val hitKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_HIT_STREAK else Keys.TREBLES_BEST_HIT_STREAK
            val cleanKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_BEST_CLEAN_STREAK else Keys.TREBLES_BEST_CLEAN_STREAK
            val gamesKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_GAMES_COMPLETED else Keys.TREBLES_GAMES_COMPLETED
            val runsKey = if (ring == TargetRing.DOUBLES) Keys.DOUBLES_TOP_RUNS else Keys.TREBLES_TOP_RUNS

            val existing = ModeHighScores(
                bestDarts = prefs[dartsKey],
                bestTimeSeconds = prefs[timeKey],
                bestHitStreak = prefs[hitKey] ?: 0,
                bestCleanLineStreak = prefs[cleanKey] ?: 0,
                gamesCompleted = prefs[gamesKey] ?: 0,
                topRuns = deserializeRuns(prefs[runsKey])
            )

            val updated = applyCompletedRun(
                current = existing,
                entry = CompletedRunEntry(
                    totalDarts = totalDarts,
                    completionTimeSeconds = safeTime,
                    bestHitStreak = bestRunHitStreak,
                    accuracyPercent = accuracyPercent,
                    timestampMillis = timestampMillis
                ),
                bestRunCleanLineStreak = bestRunCleanLineStreak
            )

            updated.bestDarts?.let { prefs[dartsKey] = it }
            updated.bestTimeSeconds?.let { prefs[timeKey] = it }
            prefs[hitKey] = updated.bestHitStreak
            prefs[cleanKey] = updated.bestCleanLineStreak
            prefs[gamesKey] = updated.gamesCompleted
            prefs[runsKey] = serializeRuns(updated.topRuns)
        }
    }

    suspend fun clearAllRecords() {
        context.highScoreDataStore.edit { it.clear() }
    }

    companion object {
        const val MAX_TOP_RUNS = 5

        /** Formats elapsed seconds cleanly as MM:SS (or H:MM:SS for long sessions). */
        fun formatDuration(seconds: Long): String {
            val safe = seconds.coerceAtLeast(0L)
            val hours = safe / 3600L
            val mins = (safe % 3600L) / 60L
            val secs = safe % 60L
            return if (hours > 0L) {
                "%d:%02d:%02d".format(hours, mins, secs)
            } else {
                "%02d:%02d".format(mins, secs)
            }
        }

        /** Pure record merger for deterministic unit testing and DataStore updates. */
        fun applyCompletedRun(
            current: ModeHighScores,
            entry: CompletedRunEntry,
            bestRunCleanLineStreak: Int
        ): ModeHighScores {
            val newBestDarts = if (current.bestDarts == null || entry.totalDarts < current.bestDarts) {
                entry.totalDarts
            } else {
                current.bestDarts
            }
            val newBestTime = if (current.bestTimeSeconds == null || entry.completionTimeSeconds < current.bestTimeSeconds) {
                entry.completionTimeSeconds
            } else {
                current.bestTimeSeconds
            }
            val mergedRuns = (current.topRuns + entry)
                .sortedWith(
                    compareBy<CompletedRunEntry> { it.totalDarts }
                        .thenBy { it.completionTimeSeconds }
                        .thenByDescending { it.bestHitStreak }
                )
                .take(MAX_TOP_RUNS)

            return current.copy(
                bestDarts = newBestDarts,
                bestTimeSeconds = newBestTime,
                bestHitStreak = maxOf(current.bestHitStreak, entry.bestHitStreak),
                bestCleanLineStreak = maxOf(current.bestCleanLineStreak, bestRunCleanLineStreak),
                gamesCompleted = current.gamesCompleted + 1,
                topRuns = mergedRuns
            )
        }

        /** Evaluates which personal records a completed run beat compared to prior saved records. */
        fun evaluateNewRecords(
            previous: ModeHighScores,
            totalDarts: Int,
            completionTimeSeconds: Long,
            bestRunHitStreak: Int
        ): NewRecordFlags = NewRecordFlags(
            isNewBestDarts = previous.bestDarts == null || totalDarts < previous.bestDarts,
            isNewBestTime = previous.bestTimeSeconds == null || completionTimeSeconds < previous.bestTimeSeconds,
            isNewBestStreak = bestRunHitStreak > 0 && bestRunHitStreak > previous.bestHitStreak
        )

        fun serializeRuns(runs: List<CompletedRunEntry>): String =
            runs.take(MAX_TOP_RUNS).joinToString(";") { run ->
                "${run.totalDarts}|${run.completionTimeSeconds}|${run.bestHitStreak}|${run.accuracyPercent}|${run.timestampMillis}"
            }

        fun deserializeRuns(raw: String?): List<CompletedRunEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(";").mapNotNull { token ->
                val parts = token.split("|")
                if (parts.size < 5) return@mapNotNull null
                val darts = parts[0].toIntOrNull() ?: return@mapNotNull null
                val secs = parts[1].toLongOrNull() ?: return@mapNotNull null
                val streak = parts[2].toIntOrNull() ?: return@mapNotNull null
                val acc = parts[3].toIntOrNull() ?: return@mapNotNull null
                val ts = parts[4].toLongOrNull() ?: return@mapNotNull null
                CompletedRunEntry(
                    totalDarts = darts,
                    completionTimeSeconds = secs,
                    bestHitStreak = streak,
                    accuracyPercent = acc,
                    timestampMillis = ts
                )
            }
        }
    }
}
