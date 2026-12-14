package com.example.competition

import android.content.Context
import com.example.R
import com.example.game.ModeHighScores
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for global competition leaderboards.
 * Always connects to the provisioned enterprise database ID via R.string.firestore_database_id.
 */
class GlobalLeaderboardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_LEADERBOARD = "leaderboard_entries"
        const val MAX_LEADERBOARD_QUERY_LIMIT = 100L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun entryDocId(uid: String, ring: TargetRing): String = "${uid}_${ring.name}"

    /**
     * Streams live global competition entries for [ring].
     * Query filters (`visibility == GLOBAL` and `targetRing == ring.name`) strictly align with
     * `firestore.rules` `allow list` requirements and require no custom composite index.
     */
    fun observeLeaderboard(ring: TargetRing): Flow<List<GlobalLeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_LEADERBOARD)
                .whereEqualTo("visibility", GlobalLeaderboardEntry.VISIBILITY_GLOBAL)
                .whereEqualTo("targetRing", ring.name)
                .limit(MAX_LEADERBOARD_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GlobalLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_LEADERBOARD)
                    }
                    throw error
                }
        )
    }

    /**
     * Upserts the signed-in player's global competition record for [ring], merging with any existing
     * cloud best so playing on multiple devices never regresses a player's best records.
     */
    suspend fun syncPersonalBest(
        ring: TargetRing,
        localScores: ModeHighScores,
        character: ThrowCharacter,
        displayName: String,
        registeredPubName: String = ""
    ): Result<Unit> {
        val hasLocalData = localScores.gamesCompleted > 0 ||
            localScores.bestHitStreak > 0 ||
            localScores.bestCleanLineStreak > 0
        if (!hasLocalData) return Result.success(Unit)

        var docPath = COLLECTION_LEADERBOARD
        return try {
            val uid = requireUserId()
            val docId = entryDocId(uid, ring)
            val docRef = db.collection(COLLECTION_LEADERBOARD).document(docId)
            docPath = docRef.path

            val safeName = displayName.trim().ifBlank { "Crossline Player" }.take(40)
            val cleanPubName = registeredPubName.trim().take(60)
            val localBestAccuracy = localScores.topRuns.maxOfOrNull { it.accuracyPercent }?.toLong() ?: 0L

            val existingSnap = docRef.get().await()
            val existingEntry = if (existingSnap.exists()) {
                existingSnap.toObject(
                    GlobalLeaderboardEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val mergedGames = maxOf(
                existingEntry?.gamesCompleted ?: 0L,
                localScores.gamesCompleted.toLong()
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_GAMES_COMPLETED)

            val localDarts = localScores.bestDarts?.toLong()?.takeIf {
                it in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS
            }
            val cloudDarts = existingEntry?.bestDarts?.takeIf {
                it in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS
            }

            val localTime = localScores.bestTimeSeconds?.takeIf {
                it in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS
            }
            val cloudTime = existingEntry?.bestTimeSeconds?.takeIf {
                it in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS
            }

            val hasCompletedRun = mergedGames >= 1L &&
                (localDarts != null || cloudDarts != null) &&
                (localTime != null || cloudTime != null)

            val finalGames = if (hasCompletedRun) mergedGames else 0L
            val finalDarts = if (hasCompletedRun) {
                listOfNotNull(localDarts, cloudDarts).min()
            } else {
                0L
            }
            val finalTime = if (hasCompletedRun) {
                listOfNotNull(localTime, cloudTime).min()
            } else {
                0L
            }
            val finalAccuracy = if (hasCompletedRun) {
                maxOf(existingEntry?.bestAccuracyPercent ?: 0L, localBestAccuracy).coerceIn(0L, 100L)
            } else {
                0L
            }
            val finalHitStreak = maxOf(
                existingEntry?.bestHitStreak ?: 0L,
                localScores.bestHitStreak.toLong()
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_HIT_STREAK)
            val finalCleanStreak = maxOf(
                existingEntry?.bestCleanLineStreak ?: 0L,
                localScores.bestCleanLineStreak.toLong()
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_CLEAN_LINE_STREAK)

            if (existingSnap.exists()) {
                val shouldAttachPubVenue = cleanPubName.isNotEmpty() &&
                    existingEntry?.venueName.isNullOrBlank()
                val updatePayload = buildMap<String, Any> {
                    put("displayName", safeName)
                    put("characterId", character.name)
                    put("bestDarts", finalDarts)
                    put("bestTimeSeconds", finalTime)
                    put("bestHitStreak", finalHitStreak)
                    put("bestCleanLineStreak", finalCleanStreak)
                    put("bestAccuracyPercent", finalAccuracy)
                    put("gamesCompleted", finalGames)
                    if (shouldAttachPubVenue) {
                        put("venueType", ChallengeVenueType.IN_A_PUB.name)
                        put("venueName", cleanPubName)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val initialVenueType = if (cleanPubName.isNotEmpty()) {
                    ChallengeVenueType.IN_A_PUB.name
                } else {
                    ChallengeVenueType.NONE.name
                }
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "targetRing" to ring.name,
                    "visibility" to GlobalLeaderboardEntry.VISIBILITY_GLOBAL,
                    "bestDarts" to finalDarts,
                    "bestTimeSeconds" to finalTime,
                    "bestHitStreak" to finalHitStreak,
                    "bestCleanLineStreak" to finalCleanStreak,
                    "bestAccuracyPercent" to finalAccuracy,
                    "gamesCompleted" to finalGames,
                    "youtubeUrl" to "",
                    "venueType" to initialVenueType,
                    "venueName" to cleanPubName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Submits or updates a player's YouTube Video Challenge entry (including their display name,
     * YouTube link, pub/home venue, darts count, and completion time) for the Monthly Top 8 Qualifier.
     */
    suspend fun submitVideoChallengeEntry(
        ring: TargetRing,
        displayName: String,
        character: ThrowCharacter,
        youtubeUrlInput: String,
        venueType: ChallengeVenueType,
        venueName: String,
        challengeDarts: Long,
        challengeTimeSeconds: Long,
        localScores: ModeHighScores
    ): Result<Unit> {
        val normalizedUrl = YouTubeUrlHelper.normalizeYouTubeUrl(youtubeUrlInput)
            ?: return Result.failure(
                IllegalArgumentException("Please enter a valid YouTube video or Shorts link (e.g. https://youtu.be/...).")
            )
        if (normalizedUrl.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Please paste your YouTube challenge video link.")
            )
        }

        val safeDarts = challengeDarts.coerceIn(
            GlobalLeaderboardEntry.MIN_VALID_DARTS,
            GlobalLeaderboardEntry.MAX_VALID_DARTS
        )
        val safeTime = challengeTimeSeconds.coerceIn(1L, GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS)
        val safeName = displayName.trim().ifBlank { "Crossline Player" }.take(40)
        val safeVenueName = venueName.trim().take(60)

        var docPath = COLLECTION_LEADERBOARD
        return try {
            val uid = requireUserId()
            val docId = entryDocId(uid, ring)
            val docRef = db.collection(COLLECTION_LEADERBOARD).document(docId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            val existingEntry = if (existingSnap.exists()) {
                existingSnap.toObject(
                    GlobalLeaderboardEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val cloudDarts = existingEntry?.bestDarts?.takeIf {
                it in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS
            }
            val cloudTime = existingEntry?.bestTimeSeconds?.takeIf {
                it in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS
            }

            val finalDarts = listOfNotNull(safeDarts, cloudDarts).min()
            val finalTime = listOfNotNull(safeTime, cloudTime).min()
            val finalGames = maxOf(
                existingEntry?.gamesCompleted ?: 0L,
                localScores.gamesCompleted.toLong(),
                1L
            ).coerceIn(1L, GlobalLeaderboardEntry.MAX_GAMES_COMPLETED)

            val calculatedAccuracy = ((30f * 100f) / finalDarts.toFloat()).toLong().coerceIn(1L, 100L)
            val finalAccuracy = maxOf(
                existingEntry?.bestAccuracyPercent ?: 0L,
                calculatedAccuracy
            ).coerceIn(0L, 100L)
            val finalHitStreak = maxOf(
                existingEntry?.bestHitStreak ?: 0L,
                localScores.bestHitStreak.toLong(),
                3L
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_HIT_STREAK)
            val finalCleanStreak = maxOf(
                existingEntry?.bestCleanLineStreak ?: 0L,
                localScores.bestCleanLineStreak.toLong()
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_CLEAN_LINE_STREAK)

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "bestDarts" to finalDarts,
                    "bestTimeSeconds" to finalTime,
                    "bestHitStreak" to finalHitStreak,
                    "bestCleanLineStreak" to finalCleanStreak,
                    "bestAccuracyPercent" to finalAccuracy,
                    "gamesCompleted" to finalGames,
                    "youtubeUrl" to normalizedUrl,
                    "venueType" to venueType.name,
                    "venueName" to safeVenueName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "targetRing" to ring.name,
                    "visibility" to GlobalLeaderboardEntry.VISIBILITY_GLOBAL,
                    "bestDarts" to finalDarts,
                    "bestTimeSeconds" to finalTime,
                    "bestHitStreak" to finalHitStreak,
                    "bestCleanLineStreak" to finalCleanStreak,
                    "bestAccuracyPercent" to finalAccuracy,
                    "gamesCompleted" to finalGames,
                    "youtubeUrl" to normalizedUrl,
                    "venueType" to venueType.name,
                    "venueName" to safeVenueName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Submits a CameraX-recorded circuit attempt along with the player's best time and darts.
     * Unlike [submitVideoChallengeEntry], the YouTube proof URL is optional here: players can
     * submit their recorded best time immediately (preserving any previously linked YouTube URL)
     * or include a fresh YouTube/Shorts link after sharing their clip.
     */
    suspend fun submitRecordedCircuitAttempt(
        ring: TargetRing,
        displayName: String,
        character: ThrowCharacter,
        youtubeUrlInput: String,
        venueType: ChallengeVenueType,
        venueName: String,
        attemptDarts: Long,
        attemptTimeSeconds: Long,
        localScores: ModeHighScores
    ): Result<Unit> {
        val trimmedUrl = youtubeUrlInput.trim()
        val validatedNewUrl = if (trimmedUrl.isEmpty()) {
            ""
        } else {
            YouTubeUrlHelper.normalizeYouTubeUrl(trimmedUrl)
                ?: return Result.failure(
                    IllegalArgumentException("Please enter a valid YouTube video or Shorts link, or leave it blank for now.")
                )
        }

        val safeDarts = attemptDarts.coerceIn(
            GlobalLeaderboardEntry.MIN_VALID_DARTS,
            GlobalLeaderboardEntry.MAX_VALID_DARTS
        )
        val safeTime = attemptTimeSeconds.coerceIn(1L, GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS)
        val safeName = displayName.trim().ifBlank { "Crossline Player" }.take(40)
        val safeVenueName = venueName.trim().take(60)

        var docPath = COLLECTION_LEADERBOARD
        return try {
            val uid = requireUserId()
            val docId = entryDocId(uid, ring)
            val docRef = db.collection(COLLECTION_LEADERBOARD).document(docId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            val existingEntry = if (existingSnap.exists()) {
                existingSnap.toObject(
                    GlobalLeaderboardEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val cloudDarts = existingEntry?.bestDarts?.takeIf {
                it in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS
            }
            val cloudTime = existingEntry?.bestTimeSeconds?.takeIf {
                it in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS
            }

            val finalDarts = listOfNotNull(safeDarts, cloudDarts).min()
            val finalTime = listOfNotNull(safeTime, cloudTime).min()
            val finalGames = maxOf(
                existingEntry?.gamesCompleted ?: 0L,
                localScores.gamesCompleted.toLong(),
                1L
            ).coerceIn(1L, GlobalLeaderboardEntry.MAX_GAMES_COMPLETED)

            val calculatedAccuracy = ((30f * 100f) / finalDarts.toFloat()).toLong().coerceIn(1L, 100L)
            val finalAccuracy = maxOf(
                existingEntry?.bestAccuracyPercent ?: 0L,
                calculatedAccuracy
            ).coerceIn(0L, 100L)
            val finalHitStreak = maxOf(
                existingEntry?.bestHitStreak ?: 0L,
                localScores.bestHitStreak.toLong(),
                3L
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_HIT_STREAK)
            val finalCleanStreak = maxOf(
                existingEntry?.bestCleanLineStreak ?: 0L,
                localScores.bestCleanLineStreak.toLong()
            ).coerceIn(0L, GlobalLeaderboardEntry.MAX_CLEAN_LINE_STREAK)
            val finalYoutubeUrl = validatedNewUrl.ifEmpty { existingEntry?.youtubeUrl.orEmpty() }

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "bestDarts" to finalDarts,
                    "bestTimeSeconds" to finalTime,
                    "bestHitStreak" to finalHitStreak,
                    "bestCleanLineStreak" to finalCleanStreak,
                    "bestAccuracyPercent" to finalAccuracy,
                    "gamesCompleted" to finalGames,
                    "youtubeUrl" to finalYoutubeUrl,
                    "venueType" to venueType.name,
                    "venueName" to safeVenueName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "targetRing" to ring.name,
                    "visibility" to GlobalLeaderboardEntry.VISIBILITY_GLOBAL,
                    "bestDarts" to finalDarts,
                    "bestTimeSeconds" to finalTime,
                    "bestHitStreak" to finalHitStreak,
                    "bestCleanLineStreak" to finalCleanStreak,
                    "bestAccuracyPercent" to finalAccuracy,
                    "gamesCompleted" to finalGames,
                    "youtubeUrl" to finalYoutubeUrl,
                    "venueType" to venueType.name,
                    "venueName" to safeVenueName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /** Withdraws the signed-in player's entries from both Doubles and Trebles leaderboards. */
    suspend fun withdrawMyEntries(): Result<Unit> {
        var docPath = COLLECTION_LEADERBOARD
        return try {
            val uid = requireUserId()
            for (ring in TargetRing.entries) {
                val docRef = db.collection(COLLECTION_LEADERBOARD).document(entryDocId(uid, ring))
                docPath = docRef.path
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
