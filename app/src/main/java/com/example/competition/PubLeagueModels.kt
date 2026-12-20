package com.example.competition

import androidx.annotation.Keep
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.example.pubteam.PubTeamPass
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class PubLeagueRegion(
    val displayName: String,
    val shortLabel: String
) {
    NORTH("North", "North"),
    MIDLANDS("Midlands", "Midlands"),
    LONDON_SOUTH("London & South", "South"),
    SCOTLAND_WALES("Scotland & Wales", "Scot & Wales"),
    OTHER("UK / Other", "Other");

    companion object {
        fun fromName(raw: String?): PubLeagueRegion =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OTHER

        fun inferFromLocation(location: String): PubLeagueRegion {
            val lower = location.trim().lowercase()
            if (lower.isEmpty()) return OTHER
            return when {
                listOf(
                    "manchester", "leeds", "liverpool", "newcastle", "sheffield",
                    "york", "bolton", "wigan", "preston", "hull", "sunderland",
                    "lancashire", "yorkshire", "cheshire", "cumbria", "blackpool", "salford"
                ).any { it in lower } -> NORTH

                listOf(
                    "birmingham", "nottingham", "leicester", "coventry", "derby",
                    "wolverhampton", "stoke", "stafford", "worcester", "shrewsbury",
                    "midlands", "lincoln", "northampton"
                ).any { it in lower } -> MIDLANDS

                listOf(
                    "london", "croydon", "bristol", "brighton", "oxford", "cambridge",
                    "reading", "southampton", "portsmouth", "kent", "essex", "surrey",
                    "sussex", "devon", "cornwall", "exeter", "bath", "norwich", "hampshire"
                ).any { it in lower } -> LONDON_SOUTH

                listOf(
                    "glasgow", "edinburgh", "aberdeen", "dundee", "inverness", "scotland",
                    "cardiff", "swansea", "newport", "wrexham", "wales", "cymru"
                ).any { it in lower } -> SCOTLAND_WALES

                else -> OTHER
            }
        }
    }
}

sealed interface PubLeagueUiState {
    data object Loading : PubLeagueUiState
    data class Success(val submissions: List<PubLeagueSubmission>) : PubLeagueUiState
    data class Error(val message: String) : PubLeagueUiState
}

sealed interface PubLeagueActionStatus {
    data object Idle : PubLeagueActionStatus
    data object Submitting : PubLeagueActionStatus
    data class Success(val message: String) : PubLeagueActionStatus
    data class Error(val message: String) : PubLeagueActionStatus
}

/**
 * Real-time National Pub vs. Pub League submission stored in `/pub_league_submissions/{uid}_{ring}`.
 * Strictly mirrors `firebase-blueprint.json` and `firestore.rules`. Contains zero PII.
 */
@Keep
@IgnoreExtraProperties
data class PubLeagueSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Crossline Player",
    val characterId: String = ThrowCharacter.MAYA.name,
    val targetRing: String = TargetRing.DOUBLES.name,
    val visibility: String = VISIBILITY_NATIONAL,
    val pubKey: String = "",
    val pubName: String = "",
    val town: String = "",
    val region: String = PubLeagueRegion.OTHER.name,
    val bestTimeSeconds: Long = 0L,
    val bestDarts: Long = 0L,
    val accuracyPercent: Long = 0L,
    val runsSubmitted: Long = 1L,
    val youtubeUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasCompletedRun(): Boolean =
        bestDarts in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS &&
            bestTimeSeconds in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS &&
            pubName.isNotBlank()

    fun hasVideoProof(): Boolean = YouTubeUrlHelper.isValidYouTubeUrl(youtubeUrl)

    fun characterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == characterId } ?: ThrowCharacter.MAYA

    fun regionOrDefault(): PubLeagueRegion = PubLeagueRegion.fromName(region)

    fun toLeaderboardEntry(): GlobalLeaderboardEntry = GlobalLeaderboardEntry(
        id = id,
        userId = userId,
        displayName = displayName,
        characterId = characterId,
        targetRing = targetRing,
        visibility = GlobalLeaderboardEntry.VISIBILITY_GLOBAL,
        bestDarts = bestDarts,
        bestTimeSeconds = bestTimeSeconds,
        bestHitStreak = 0L,
        bestCleanLineStreak = 0L,
        bestAccuracyPercent = accuracyPercent,
        gamesCompleted = runsSubmitted.coerceAtLeast(1L),
        youtubeUrl = youtubeUrl,
        venueType = ChallengeVenueType.IN_A_PUB.name,
        venueName = pubName,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        const val VISIBILITY_NATIONAL = "NATIONAL"
        const val MAX_PUB_NAME_LENGTH = 60
        const val MAX_TOWN_LENGTH = 50
        const val MAX_PUB_KEY_LENGTH = 64
    }
}

/**
 * Aggregated Pub vs. Pub League table row derived live from Firestore `/pub_league_submissions`
 * and verified `IN_A_PUB` leaderboard entries. Full squads (3+ ranked players from the same pub)
 * rank by the average fastest circuit time of their top 3 throwers; smaller pubs (1-2 players)
 * appear below full squads so landlords and players can immediately see their pub and recruit.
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
    val containsCurrentUser: Boolean,
    val town: String = "",
    val region: PubLeagueRegion = PubLeagueRegion.OTHER,
    val liveSubmissionCount: Int = 0
) {
    val playerCount: Int get() = squadMembers.size
    val playersNeededForFullSquad: Int
        get() = (PubLeagueRanker.OFFICIAL_SQUAD_SIZE - scoringMembers.size).coerceAtLeast(0)
}

object PubLeagueRanker {

    const val OFFICIAL_SQUAD_SIZE = 3

    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")

    /**
     * Generates a canonical lowercase hyphenated pub slug that strictly satisfies
     * `isValidPubKey` (`^[a-z0-9]+(?:-[a-z0-9]+)*$`, length 1..64) in `firestore.rules`.
     */
    fun slugifyPubKey(rawName: String): String {
        val replacedAmpersand = rawName.trim().lowercase().replace("&", " and ")
        val slug = replacedAmpersand
            .replace(NON_ALNUM_REGEX, "-")
            .trim('-')
            .take(PubLeagueSubmission.MAX_PUB_KEY_LENGTH)
            .trimEnd('-')
        return slug
    }

    fun normalizePubKey(rawName: String): String = slugifyPubKey(rawName)

    /**
     * Builds national pub league standings by merging dedicated real-time `/pub_league_submissions`
     * with any legacy `IN_A_PUB` global leaderboard entries (preferring the live pub submission
     * per userId when both exist). National rank is always assigned across all eligible pubs before
     * optional regional or search filtering.
     */
    fun buildPubStandingsFromSources(
        liveSubmissions: List<PubLeagueSubmission>,
        legacyGlobalEntries: List<GlobalLeaderboardEntry>,
        currentUserId: String,
        videoVerifiedOnly: Boolean = false,
        regionFilter: PubLeagueRegion? = null,
        searchQuery: String = ""
    ): List<PubLeagueStanding> {
        data class MergedMember(
            val pubKey: String,
            val pubName: String,
            val town: String,
            val region: PubLeagueRegion,
            val entry: GlobalLeaderboardEntry,
            val isLiveSubmission: Boolean
        )

        val byUserId = linkedMapOf<String, MergedMember>()

        // 1. Live dedicated /pub_league_submissions take precedence per userId
        liveSubmissions
            .filter { it.hasCompletedRun() && (!videoVerifiedOnly || it.hasVideoProof()) }
            .forEach { submission ->
                val resolvedKey = submission.pubKey.takeIf { it.isNotBlank() }
                    ?: slugifyPubKey(submission.pubName)
                if (resolvedKey.isNotEmpty() && submission.userId.isNotBlank()) {
                    byUserId[submission.userId] = MergedMember(
                        pubKey = resolvedKey,
                        pubName = submission.pubName.trim().replace(MULTI_SPACE_REGEX, " "),
                        town = submission.town.trim(),
                        region = submission.regionOrDefault(),
                        entry = submission.toLeaderboardEntry(),
                        isLiveSubmission = true
                    )
                }
            }

        // 2. Backfill any legacy IN_A_PUB global leaderboard entries for users not yet in liveSubmissions
        legacyGlobalEntries
            .filter { entry ->
                entry.hasCompletedRun() &&
                    entry.venueTypeOrDefault() == ChallengeVenueType.IN_A_PUB &&
                    entry.venueName.isNotBlank() &&
                    (!videoVerifiedOnly || entry.hasVideoProof())
            }
            .forEach { entry ->
                if (entry.userId.isNotBlank() && !byUserId.containsKey(entry.userId)) {
                    val key = slugifyPubKey(entry.venueName)
                    if (key.isNotEmpty()) {
                        byUserId[entry.userId] = MergedMember(
                            pubKey = key,
                            pubName = entry.venueName.trim().replace(MULTI_SPACE_REGEX, " "),
                            town = "",
                            region = PubLeagueRegion.inferFromLocation(entry.venueName),
                            entry = entry,
                            isLiveSubmission = false
                        )
                    }
                }
            }

        if (byUserId.isEmpty()) return emptyList()

        val grouped = byUserId.values.groupBy { it.pubKey }
            .filterKeys { it.isNotEmpty() }

        val unsorted = grouped.map { (pubKey, members) ->
            val bestDisplayName = members
                .map { it.pubName }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: members.first().pubName

            val bestTown = members
                .map { it.town }
                .filter { it.isNotBlank() }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                .orEmpty()

            val bestRegion = members
                .map { it.region }
                .filter { it != PubLeagueRegion.OTHER }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: PubLeagueRegion.inferFromLocation(bestTown.ifBlank { bestDisplayName })

            val sortedEntries = members
                .map { it.entry }
                .sortedWith(
                    compareBy<GlobalLeaderboardEntry> { it.bestTimeSeconds }
                        .thenBy { it.bestDarts }
                        .thenByDescending { it.hasVideoProof() }
                        .thenByDescending { it.bestHitStreak }
                )

            val scoring = sortedEntries.take(OFFICIAL_SQUAD_SIZE)
            val avgTime = scoring.map { it.bestTimeSeconds }.average().roundToLong().coerceAtLeast(1L)
            val avgDarts = scoring.map { it.bestDarts }.average()
            val fastest = sortedEntries.first()

            PubLeagueStanding(
                pubKey = pubKey,
                pubName = bestDisplayName,
                rank = 0,
                squadMembers = sortedEntries,
                scoringMembers = scoring,
                isFullSquad = scoring.size >= OFFICIAL_SQUAD_SIZE,
                avgTimeSeconds = avgTime,
                avgDarts = avgDarts,
                fastestTimeSeconds = fastest.bestTimeSeconds,
                fastestPlayerName = fastest.displayName,
                totalCompletedRuns = sortedEntries.sumOf { it.gamesCompleted },
                verifiedVideoCount = sortedEntries.count { it.hasVideoProof() },
                containsCurrentUser = sortedEntries.any { it.userId == currentUserId },
                town = bestTown,
                region = bestRegion,
                liveSubmissionCount = members.count { it.isLiveSubmission }
            )
        }

        val rankedNational = unsorted.sortedWith(
            compareByDescending<PubLeagueStanding> { it.isFullSquad }
                .thenBy { it.avgTimeSeconds }
                .thenBy { it.avgDarts }
                .thenBy { it.fastestTimeSeconds }
                .thenByDescending { it.playerCount }
                .thenBy { it.pubKey }
        ).mapIndexed { idx, standing ->
            standing.copy(rank = idx + 1)
        }

        val cleanQuery = searchQuery.trim().lowercase()
        return rankedNational.filter { standing ->
            val matchesRegion = regionFilter == null || standing.region == regionFilter
            val matchesQuery = cleanQuery.isEmpty() ||
                standing.pubName.lowercase().contains(cleanQuery) ||
                standing.town.lowercase().contains(cleanQuery) ||
                standing.region.displayName.lowercase().contains(cleanQuery)
            matchesRegion && matchesQuery
        }
    }

    /** Backward-compatible helper for deriving standings purely from global leaderboard entries. */
    fun buildPubStandings(
        entries: List<GlobalLeaderboardEntry>,
        currentUserId: String,
        videoVerifiedOnly: Boolean = false
    ): List<PubLeagueStanding> = buildPubStandingsFromSources(
        liveSubmissions = emptyList(),
        legacyGlobalEntries = entries,
        currentUserId = currentUserId,
        videoVerifiedOnly = videoVerifiedOnly
    )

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
