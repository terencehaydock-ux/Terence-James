package com.example.competition

import com.example.game.HighScoreRepository
import com.example.pubteam.PubTeamPass
import kotlin.math.roundToLong

/**
 * Aggregated Pub vs. Pub League table row derived live from verified Firestore leaderboard entries.
 * Full squads (3+ ranked players from the same pub) rank by the average fastest circuit time of
 * their top 3 throwers; smaller pubs (1-2 players) appear below full squads so landlords and
 * players can immediately see their pub and recruit teammates.
 */
data class PubLeagueStanding(
    val pubKey: String,
    val pubName: String,
    val rank: Int,
    val squadMembers: List<GlobalLeaderboardEntry>,
    val scoringMembers: List<GlobalLeaderboardEntry>,
    val isFullSquad: Boolean,
    val avgTimeSeconds: Long,
    val avgDarts: Double,
    val fastestTimeSeconds: Long,
    val fastestPlayerName: String,
    val totalCompletedRuns: Long,
    val verifiedVideoCount: Int,
    val containsCurrentUser: Boolean
) {
    val playerCount: Int get() = squadMembers.size
    val playersNeededForFullSquad: Int get() = (PubLeagueRanker.OFFICIAL_SQUAD_SIZE - scoringMembers.size).coerceAtLeast(0)
}

object PubLeagueRanker {

    const val OFFICIAL_SQUAD_SIZE = 3

    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun normalizePubKey(rawName: String): String =
        rawName.trim().replace(MULTI_SPACE_REGEX, " ").lowercase()

    fun buildPubStandings(
        entries: List<GlobalLeaderboardEntry>,
        currentUserId: String,
        videoVerifiedOnly: Boolean = false
    ): List<PubLeagueStanding> {
        val eligible = entries.filter { entry ->
            entry.hasCompletedRun() &&
                entry.venueTypeOrDefault() == ChallengeVenueType.IN_A_PUB &&
                entry.venueName.isNotBlank() &&
                (!videoVerifiedOnly || entry.hasVideoProof())
        }
        if (eligible.isEmpty()) return emptyList()

        val grouped = eligible.groupBy { normalizePubKey(it.venueName) }
            .filterKeys { it.isNotEmpty() }

        val unsorted = grouped.map { (pubKey, pubEntries) ->
            val bestDisplayName = pubEntries
                .map { it.venueName.trim().replace(MULTI_SPACE_REGEX, " ") }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: pubEntries.first().venueName.trim()

            val sortedMembers = pubEntries.sortedWith(
                compareBy<GlobalLeaderboardEntry> { it.bestTimeSeconds }
                    .thenBy { it.bestDarts }
                    .thenByDescending { it.hasVideoProof() }
                    .thenByDescending { it.bestHitStreak }
            )
            val scoring = sortedMembers.take(OFFICIAL_SQUAD_SIZE)
            val avgTime = scoring.map { it.bestTimeSeconds }.average().roundToLong().coerceAtLeast(1L)
            val avgDarts = scoring.map { it.bestDarts }.average()
            val fastest = sortedMembers.first()

            PubLeagueStanding(
                pubKey = pubKey,
                pubName = bestDisplayName,
                rank = 0,
                squadMembers = sortedMembers,
                scoringMembers = scoring,
                isFullSquad = scoring.size >= OFFICIAL_SQUAD_SIZE,
                avgTimeSeconds = avgTime,
                avgDarts = avgDarts,
                fastestTimeSeconds = fastest.bestTimeSeconds,
                fastestPlayerName = fastest.displayName,
                totalCompletedRuns = sortedMembers.sumOf { it.gamesCompleted },
                verifiedVideoCount = sortedMembers.count { it.hasVideoProof() },
                containsCurrentUser = sortedMembers.any { it.userId == currentUserId }
            )
        }

        val ranked = unsorted.sortedWith(
            compareByDescending<PubLeagueStanding> { it.isFullSquad }
                .thenBy { it.avgTimeSeconds }
                .thenBy { it.avgDarts }
                .thenBy { it.fastestTimeSeconds }
                .thenByDescending { it.playerCount }
                .thenBy { it.pubKey }
        )

        return ranked.mapIndexed { idx, standing ->
            standing.copy(rank = idx + 1)
        }
    }

    fun findUserPubStanding(
        standings: List<PubLeagueStanding>,
        currentUserId: String,
        homePubName: String
    ): PubLeagueStanding? {
        standings.firstOrNull { it.containsCurrentUser }?.let { return it }
        val normalizedHome = normalizePubKey(homePubName)
        if (normalizedHome.isEmpty()) return null
        return standings.firstOrNull { it.pubKey == normalizedHome }
    }

    fun buildPubRecruitInviteMessage(
        pubName: String,
        avgTimeSeconds: Long?,
        playersNeeded: Int
    ): String {
        val cleanPub = pubName.trim().ifBlank { "our pub" }
        val timeLine = avgTimeSeconds?.takeIf { it > 0L }?.let {
            "Our current squad average is ${HighScoreRepository.formatDuration(it)}. "
        }.orEmpty()
        val recruitLine = if (playersNeeded > 0) {
            "We need $playersNeeded more ranked player${if (playersNeeded == 1) "" else "s"} to lock in an official 3-player Pub League squad!"
        } else {
            "Post a faster Crossline circuit time to climb the Pub vs. Pub League table!"
        }
        return "Join $cleanPub on the Crossline Darts Pub League! $timeLine$recruitLine Download & play at ${PubTeamPass.OFFICIAL_WEBSITE_URL}"
    }
}
