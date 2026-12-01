package com.example.competition

import androidx.annotation.Keep
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CompetitionSortMetric {
    FEWEST_DARTS,
    FASTEST_TIME,
    BEST_STREAK
}

enum class ChallengeVenueType {
    NONE,
    AT_HOME,
    IN_A_PUB
}

sealed interface LeaderboardUiState {
    data object Loading : LeaderboardUiState
    data class Success(val entries: List<GlobalLeaderboardEntry>) : LeaderboardUiState
    data class Error(val message: String) : LeaderboardUiState
}

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data object Synced : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

/**
 * Validates and normalizes YouTube watch, Shorts, Live, or youtu.be links into canonical HTTPS URLs
 * that strictly satisfy `isValidYouTubeUrl` in `firestore.rules`.
 */
object YouTubeUrlHelper {
    private val RULES_YOUTUBE_REGEX = Regex(
        "^https://(www\\.|m\\.)?(youtube\\.com/(watch\\?v=|shorts/|live/)|youtu\\.be/)[A-Za-z0-9_\\-]{6,64}.*$"
    )
    private val BARE_VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_\\-]{11}$")
    private val EXTRACT_ID_REGEX = Regex(
        "(?:youtube\\.com/(?:watch\\?v=|shorts/|live/|embed/)|youtu\\.be/)([A-Za-z0-9_\\-]{6,64})"
    )

    fun isValidYouTubeUrl(url: String): Boolean {
        if (url.isEmpty()) return false
        return url.length <= 200 && RULES_YOUTUBE_REGEX.matches(url)
    }

    /**
     * Normalizes user input into a Firestore-valid HTTPS YouTube URL:
     * - Blank input returns `""` (clears video link).
     * - Valid YouTube URL or 11-char video ID returns `"https://youtu.be/<id>"`.
     * - Invalid non-YouTube input returns `null`.
     */
    fun normalizeYouTubeUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        if (BARE_VIDEO_ID_REGEX.matches(trimmed)) {
            return "https://youtu.be/$trimmed"
        }
        val match = EXTRACT_ID_REGEX.find(trimmed)
        if (match != null) {
            val videoId = match.groupValues[1]
            val candidate = "https://youtu.be/$videoId"
            if (isValidYouTubeUrl(candidate)) return candidate
        }
        val httpsCandidate = when {
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            trimmed.startsWith("youtube.com/") || trimmed.startsWith("www.youtube.com/") ||
                trimmed.startsWith("youtu.be/") -> "https://$trimmed"
            else -> trimmed
        }
        return httpsCandidate.takeIf { isValidYouTubeUrl(it) }
    }
}

/**
 * Public competition entry stored in `/leaderboard_entries/{userId}_{targetRing}`.
 * Contains zero PII and provides defaults for every property for safe Firestore deserialization.
 */
@Keep
@IgnoreExtraProperties
data class GlobalLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Crossline Player",
    val characterId: String = ThrowCharacter.MAYA.name,
    val targetRing: String = TargetRing.DOUBLES.name,
    val visibility: String = VISIBILITY_GLOBAL,
    val bestDarts: Long = 0L,
    val bestTimeSeconds: Long = 0L,
    val bestHitStreak: Long = 0L,
    val bestCleanLineStreak: Long = 0L,
    val bestAccuracyPercent: Long = 0L,
    val gamesCompleted: Long = 0L,
    val youtubeUrl: String = "",
    val venueType: String = ChallengeVenueType.NONE.name,
    val venueName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasCompletedRun(): Boolean = gamesCompleted > 0L && bestDarts >= MIN_VALID_DARTS && bestTimeSeconds >= 1L

    fun hasVideoProof(): Boolean = YouTubeUrlHelper.isValidYouTubeUrl(youtubeUrl)

    fun characterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == characterId } ?: ThrowCharacter.MAYA

    fun venueTypeOrDefault(): ChallengeVenueType =
        ChallengeVenueType.entries.firstOrNull { it.name == venueType } ?: ChallengeVenueType.NONE

    companion object {
        const val VISIBILITY_GLOBAL = "GLOBAL"
        const val MIN_VALID_DARTS = 30L
        const val MAX_VALID_DARTS = 5000L
        const val MAX_VALID_TIME_SECONDS = 86400L
        const val MAX_HIT_STREAK = 1000L
        const val MAX_CLEAN_LINE_STREAK = 10L
        const val MAX_GAMES_COMPLETED = 100000L
        const val TOP_QUALIFIER_COUNT = 8
    }
}

data class Top8QuarterFinalMatch(
    val matchNumber: Int,
    val highSeedRank: Int,
    val lowSeedRank: Int,
    val highSeedPlayer: GlobalLeaderboardEntry?,
    val lowSeedPlayer: GlobalLeaderboardEntry?
)

object CompetitionRanker {

    private val QUARTER_FINAL_SEED_PAIRS = listOf(
        1 to 8,
        4 to 5,
        2 to 7,
        3 to 6
    )

    /**
     * Ranks global entries according to the selected competition metric.
     * - FEWEST_DARTS & FASTEST_TIME include only players who have completed a full 10-line board.
     * - BEST_STREAK includes any player with a recorded hit streak (> 0).
     */
    fun rankEntries(
        entries: List<GlobalLeaderboardEntry>,
        sortBy: CompetitionSortMetric,
        videoVerifiedOnly: Boolean = false
    ): List<GlobalLeaderboardEntry> {
        val base = if (videoVerifiedOnly) entries.filter { it.hasVideoProof() } else entries
        return when (sortBy) {
            CompetitionSortMetric.FEWEST_DARTS -> base
                .filter { it.hasCompletedRun() }
                .sortedWith(
                    compareBy<GlobalLeaderboardEntry> { it.bestDarts }
                        .thenBy { it.bestTimeSeconds }
                        .thenByDescending { it.hasVideoProof() }
                        .thenByDescending { it.bestHitStreak }
                        .thenBy { it.updatedAt ?: Timestamp(0, 0) }
                )

            CompetitionSortMetric.FASTEST_TIME -> base
                .filter { it.hasCompletedRun() }
                .sortedWith(
                    compareBy<GlobalLeaderboardEntry> { it.bestTimeSeconds }
                        .thenBy { it.bestDarts }
                        .thenByDescending { it.hasVideoProof() }
                        .thenByDescending { it.bestHitStreak }
                        .thenBy { it.updatedAt ?: Timestamp(0, 0) }
                )

            CompetitionSortMetric.BEST_STREAK -> base
                .filter { it.bestHitStreak > 0L }
                .sortedWith(
                    compareByDescending<GlobalLeaderboardEntry> { it.bestHitStreak }
                        .thenByDescending { it.bestCleanLineStreak }
                        .thenByDescending { it.hasVideoProof() }
                        .thenBy { if (it.hasCompletedRun()) it.bestDarts else Long.MAX_VALUE }
                        .thenBy { it.updatedAt ?: Timestamp(0, 0) }
                )
        }
    }

    /**
     * Builds the Monthly Top 8 Live Tournament Quarter-Final matchups (#1 vs #8, #4 vs #5, #2 vs #7, #3 vs #6).
     */
    fun buildMonthlyTop8Bracket(rankedEntries: List<GlobalLeaderboardEntry>): List<Top8QuarterFinalMatch> {
        return QUARTER_FINAL_SEED_PAIRS.mapIndexed { idx, (highRank, lowRank) ->
            Top8QuarterFinalMatch(
                matchNumber = idx + 1,
                highSeedRank = highRank,
                lowSeedRank = lowRank,
                highSeedPlayer = rankedEntries.getOrNull(highRank - 1),
                lowSeedPlayer = rankedEntries.getOrNull(lowRank - 1)
            )
        }
    }

    /** Returns 1-based rank of [userId] in the ranked list, or null if not yet placed. */
    fun rankForUser(
        rankedEntries: List<GlobalLeaderboardEntry>,
        userId: String
    ): Int? {
        val idx = rankedEntries.indexOfFirst { it.userId == userId }
        return if (idx >= 0) idx + 1 else null
    }
}

