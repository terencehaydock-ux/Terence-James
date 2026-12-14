package com.example.competition

import androidx.annotation.Keep
import com.example.game.HighScoreRepository
import com.example.game.ThrowCharacter
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Locale

/**
 * Owner-isolated friend connection stored at `/users/{userId}/friends/{friendId}`.
 * Every field matches `isValidFriendConnection` in `firestore.rules` 1:1.
 */
@Keep
@IgnoreExtraProperties
data class FriendConnection(
    @DocumentId val id: String = "",
    val friendUserId: String = "",
    val friendDisplayName: String = "Crossline Player",
    val friendCharacterId: String = ThrowCharacter.MAYA.name,
    @ServerTimestamp val addedAt: Timestamp? = null
) {
    fun characterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == friendCharacterId } ?: ThrowCharacter.MAYA
}

sealed interface FriendsUiState {
    data object Loading : FriendsUiState
    data class Ready(val friends: List<FriendConnection>) : FriendsUiState
    data class Error(val message: String) : FriendsUiState
}

sealed interface FriendActionStatus {
    data object Idle : FriendActionStatus
    data object Working : FriendActionStatus
    data class Success(val message: String) : FriendActionStatus
    data class Error(val message: String) : FriendActionStatus
}

/**
 * Candidate player surfaced for quick-add on the Friends Leaderboard from either the live
 * global leaderboard or public `/player_profiles` documents.
 */
data class FriendDirectoryCandidate(
    val userId: String,
    val displayName: String,
    val character: ThrowCharacter,
    val homePub: String = "",
    val bestDoublesTimeSeconds: Long? = null,
    val bestTreblesTimeSeconds: Long? = null
) {
    val friendCode: String
        get() = FriendCodeHelper.codeForUid(userId)
}

/**
 * Combined Friends Leaderboard projection: ranked entries (You + Friends with a recorded metric)
 * plus any added friends who have not yet set a circuit time in the selected ring.
 */
data class FriendsLeaderboardSnapshot(
    val rankedEntries: List<GlobalLeaderboardEntry>,
    val unrankedFriends: List<FriendConnection>
)

/**
 * Summary comparing the signed-in player's circuit pace against #1 and the next rival ahead.
 */
data class UserPaceSummary(
    val rank: Int,
    val totalRanked: Int,
    val userEntry: GlobalLeaderboardEntry,
    val leaderEntry: GlobalLeaderboardEntry,
    val rivalAheadEntry: GlobalLeaderboardEntry?,
    val secondsBehindLeader: Long,
    val secondsBehindRivalAhead: Long?,
    val dartsBehindLeader: Long
)

/**
 * Generates deterministic, pub-friendly Friend Codes (`CL-XXXXXX`) from any Firebase Auth UID
 * and matches players by code, UID, darts nickname, or home pub.
 */
object FriendCodeHelper {
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_PREFIX = "CL-"
    private const val CODE_LENGTH = 6
    const val OFFICIAL_WEBSITE = "https://crosslinedarts.co.uk"

    fun codeForUid(uid: String): String {
        val clean = uid.trim()
        if (clean.isEmpty()) return "${CODE_PREFIX}000000"
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        val chars = CharArray(CODE_LENGTH) { idx ->
            val unsigned = digest[idx].toInt() and 0xFF
            CODE_ALPHABET[unsigned % CODE_ALPHABET.length]
        }
        return "$CODE_PREFIX${String(chars)}"
    }

    fun normalizeCodeCandidate(raw: String): String {
        val cleaned = raw.trim().uppercase(Locale.US).replace(" ", "")
        return when {
            cleaned.startsWith(CODE_PREFIX) -> cleaned
            cleaned.length == CODE_LENGTH && cleaned.all { it in CODE_ALPHABET } -> "$CODE_PREFIX$cleaned"
            else -> cleaned
        }
    }

    fun matchesQuery(
        rawQuery: String,
        userId: String,
        displayName: String,
        homePub: String = ""
    ): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return false
        if (userId.equals(trimmed, ignoreCase = true)) return true
        val normalizedCode = normalizeCodeCandidate(trimmed)
        if (codeForUid(userId).equals(normalizedCode, ignoreCase = true)) return true
        val lower = trimmed.lowercase(Locale.US)
        return displayName.lowercase(Locale.US).contains(lower) ||
            (homePub.isNotBlank() && homePub.lowercase(Locale.US).contains(lower))
    }

    fun buildFriendInviteMessage(
        displayName: String,
        myUid: String,
        bestTimeSeconds: Long?
    ): String {
        val code = codeForUid(myUid)
        val bestPart = bestTimeSeconds?.takeIf { it > 0L }?.let {
            " My best Crossline circuit time is ${HighScoreRepository.formatDuration(it)} — see if you can beat it!"
        } ?: " Let's compare our best Crossline Darts circuit times!"
        return "Add me on Crossline Darts ($displayName) with Friend Code $code!$bestPart $OFFICIAL_WEBSITE"
    }
}

/**
 * Pure ranking and circuit-time comparison helpers shared by Global & Friends leaderboards.
 */
object LeaderboardTimeComparator {

    fun buildFriendsSnapshot(
        allGlobalEntries: List<GlobalLeaderboardEntry>,
        friends: List<FriendConnection>,
        currentUserId: String,
        sortMetric: CompetitionSortMetric,
        videoVerifiedOnly: Boolean = false
    ): FriendsLeaderboardSnapshot {
        val allowedIds = buildSet {
            add(currentUserId)
            friends.forEach { add(it.friendUserId) }
        }
        val scopedEntries = allGlobalEntries.filter { it.userId in allowedIds }
        val ranked = CompetitionRanker.rankEntries(
            entries = scopedEntries,
            sortBy = sortMetric,
            videoVerifiedOnly = videoVerifiedOnly
        )
        val rankedIds = ranked.mapTo(HashSet()) { it.userId }
        val unranked = friends
            .filter { it.friendUserId !in rankedIds }
            .sortedBy { it.friendDisplayName.lowercase(Locale.US) }

        return FriendsLeaderboardSnapshot(
            rankedEntries = ranked,
            unrankedFriends = unranked
        )
    }

    /**
     * Formats how many seconds slower [entryTimeSeconds] is compared to [leaderTimeSeconds].
     * Returns null when the entry equals or beats the leader time.
     */
    fun formatDeltaBehindLeader(
        entryTimeSeconds: Long,
        leaderTimeSeconds: Long
    ): String? {
        if (leaderTimeSeconds <= 0L || entryTimeSeconds <= leaderTimeSeconds) return null
        val diff = entryTimeSeconds - leaderTimeSeconds
        return formatSignedSecondsDelta(diff)
    }

    fun formatSignedSecondsDelta(diffSeconds: Long): String {
        val absDiff = kotlin.math.abs(diffSeconds)
        val prefix = if (diffSeconds >= 0L) "+" else "-"
        return if (absDiff < 60L) {
            "${prefix}${absDiff}s"
        } else {
            val mins = absDiff / 60L
            val secs = absDiff % 60L
            String.format(Locale.US, "%s%dm %02ds", prefix, mins, secs)
        }
    }

    /**
     * Computes the signed-in user's pace summary relative to #1 and the rival directly above them.
     */
    fun buildUserPaceSummary(
        rankedEntries: List<GlobalLeaderboardEntry>,
        currentUserId: String
    ): UserPaceSummary? {
        if (rankedEntries.isEmpty()) return null
        val userIndex = rankedEntries.indexOfFirst { it.userId == currentUserId }
        if (userIndex < 0) return null
        val userEntry = rankedEntries[userIndex]
        val leaderEntry = rankedEntries.first()
        val rivalAhead = if (userIndex > 0) rankedEntries[userIndex - 1] else null

        val secondsBehindLeader = if (userEntry.hasCompletedRun() && leaderEntry.hasCompletedRun()) {
            (userEntry.bestTimeSeconds - leaderEntry.bestTimeSeconds).coerceAtLeast(0L)
        } else {
            0L
        }
        val secondsBehindRival = if (rivalAhead != null && userEntry.hasCompletedRun() && rivalAhead.hasCompletedRun()) {
            (userEntry.bestTimeSeconds - rivalAhead.bestTimeSeconds).coerceAtLeast(0L)
        } else {
            null
        }
        val dartsBehindLeader = if (userEntry.hasCompletedRun() && leaderEntry.hasCompletedRun()) {
            (userEntry.bestDarts - leaderEntry.bestDarts).coerceAtLeast(0L)
        } else {
            0L
        }

        return UserPaceSummary(
            rank = userIndex + 1,
            totalRanked = rankedEntries.size,
            userEntry = userEntry,
            leaderEntry = leaderEntry,
            rivalAheadEntry = rivalAhead,
            secondsBehindLeader = secondsBehindLeader,
            secondsBehindRivalAhead = secondsBehindRival,
            dartsBehindLeader = dartsBehindLeader
        )
    }
}
