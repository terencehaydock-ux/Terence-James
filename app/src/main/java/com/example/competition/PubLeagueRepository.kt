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
 * Real-time Firestore repository for the National Pub vs. Pub League (`/pub_league_submissions`).
 * Always connects to the provisioned enterprise database ID via `R.string.firestore_database_id`.
 */
class PubLeagueRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_PUB_LEAGUE = "pub_league_submissions"
        const val MAX_SUBMISSIONS_QUERY_LIMIT = 200L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to access the National Pub League.")

    private fun submissionDocId(uid: String, ring: TargetRing): String = "${uid}_${ring.name}"

    /**
     * Streams live national pub squad submissions for [ring].
     * Query filters (`visibility == NATIONAL` and `targetRing == ring.name`) strictly align with
     * `firestore.rules` `allow list` requirements and require no custom composite index.
     */
    fun observeNationalSubmissions(ring: TargetRing): Flow<List<PubLeagueSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_PUB_LEAGUE)
                .whereEqualTo("visibility", PubLeagueSubmission.VISIBILITY_NATIONAL)
                .whereEqualTo("targetRing", ring.name)
                .limit(MAX_SUBMISSIONS_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PubLeagueSubmission::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_PUB_LEAGUE)
                    }
                    throw error
                }
        )
    }

    /**
     * Submits or updates the signed-in player's National Pub League squad run for [ring].
     * Validates all inputs against `firestore.rules` bounds up front and preserves immutable `createdAt`.
     */
    suspend fun submitPubSquadRun(
        ring: TargetRing,
        displayName: String,
        character: ThrowCharacter,
        pubName: String,
        town: String,
        region: PubLeagueRegion,
        timeSeconds: Long,
        darts: Long,
        youtubeUrlInput: String = "",
        keepBestIfFaster: Boolean = false
    ): Result<PubLeagueSubmission> {
        val cleanPubName = pubName.trim().take(PubLeagueSubmission.MAX_PUB_NAME_LENGTH)
        if (cleanPubName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your pub or darts club name."))
        }
        val cleanPubKey = PubLeagueRanker.slugifyPubKey(cleanPubName)
        if (cleanPubKey.isEmpty()) {
            return Result.failure(IllegalArgumentException("Pub name must include letters or numbers."))
        }
        if (timeSeconds !in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS) {
            return Result.failure(IllegalArgumentException("Enter a valid completion time (e.g. 2:30 or 150s)."))
        }
        if (darts !in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS) {
            return Result.failure(
                IllegalArgumentException("Total darts must be between ${GlobalLeaderboardEntry.MIN_VALID_DARTS} and ${GlobalLeaderboardEntry.MAX_VALID_DARTS}.")
            )
        }

        val trimmedUrl = youtubeUrlInput.trim()
        val validatedUrl = if (trimmedUrl.isEmpty()) {
            ""
        } else {
            YouTubeUrlHelper.normalizeYouTubeUrl(trimmedUrl)
                ?: return Result.failure(
                    IllegalArgumentException("Enter a valid YouTube or Shorts link, or leave it blank.")
                )
        }

        val safeDisplayName = displayName.trim().ifBlank { "Crossline Player" }.take(40)
        val safeTown = town.trim().take(PubLeagueSubmission.MAX_TOWN_LENGTH)

        var docPath = COLLECTION_PUB_LEAGUE
        return try {
            val uid = requireUserId()
            val docId = submissionDocId(uid, ring)
            val docRef = db.collection(COLLECTION_PUB_LEAGUE).document(docId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            val existing = if (existingSnap.exists()) {
                existingSnap.toObject(
                    PubLeagueSubmission::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val samePub = existing != null && existing.pubKey == cleanPubKey
            val finalTime = if (keepBestIfFaster && samePub && existing != null && existing.bestTimeSeconds in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS) {
                minOf(existing.bestTimeSeconds, timeSeconds)
            } else {
                timeSeconds
            }
            val finalDarts = if (keepBestIfFaster && samePub && existing != null && existing.bestDarts in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS) {
                minOf(existing.bestDarts, darts)
            } else {
                darts
            }
            val finalAccuracy = ((30f * 100f) / finalDarts.toFloat()).toLong().coerceIn(1L, 100L)
            val finalRuns = ((existing?.runsSubmitted ?: 0L) + 1L)
                .coerceIn(1L, GlobalLeaderboardEntry.MAX_GAMES_COMPLETED)
            val finalYoutubeUrl = validatedUrl.ifEmpty { existing?.youtubeUrl.orEmpty() }

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to safeDisplayName,
                    "characterId" to character.name,
                    "pubKey" to cleanPubKey,
                    "pubName" to cleanPubName,
                    "town" to safeTown,
                    "region" to region.name,
                    "bestTimeSeconds" to finalTime,
                    "bestDarts" to finalDarts,
                    "accuracyPercent" to finalAccuracy,
                    "runsSubmitted" to finalRuns,
                    "youtubeUrl" to finalYoutubeUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplayName,
                    "characterId" to character.name,
                    "targetRing" to ring.name,
                    "visibility" to PubLeagueSubmission.VISIBILITY_NATIONAL,
                    "pubKey" to cleanPubKey,
                    "pubName" to cleanPubName,
                    "town" to safeTown,
                    "region" to region.name,
                    "bestTimeSeconds" to finalTime,
                    "bestDarts" to finalDarts,
                    "accuracyPercent" to finalAccuracy,
                    "runsSubmitted" to finalRuns,
                    "youtubeUrl" to finalYoutubeUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }

            Result.success(
                PubLeagueSubmission(
                    id = docId,
                    userId = uid,
                    displayName = safeDisplayName,
                    characterId = character.name,
                    targetRing = ring.name,
                    visibility = PubLeagueSubmission.VISIBILITY_NATIONAL,
                    pubKey = cleanPubKey,
                    pubName = cleanPubName,
                    town = safeTown,
                    region = region.name,
                    bestTimeSeconds = finalTime,
                    bestDarts = finalDarts,
                    accuracyPercent = finalAccuracy,
                    runsSubmitted = finalRuns,
                    youtubeUrl = finalYoutubeUrl
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Automatically synchronizes a player's completed local personal best into `/pub_league_submissions`
     * when they have a Home Pub or Pub Team Pass configured, without overwriting a manually chosen town/region.
     */
    suspend fun syncAutoPubBest(
        ring: TargetRing,
        localScores: ModeHighScores,
        displayName: String,
        character: ThrowCharacter,
        pubName: String,
        locationHint: String = ""
    ): Result<Unit> {
        val cleanPubName = pubName.trim().take(PubLeagueSubmission.MAX_PUB_NAME_LENGTH)
        val cleanPubKey = PubLeagueRanker.slugifyPubKey(cleanPubName)
        val localTime = localScores.bestTimeSeconds?.takeIf {
            it in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS
        }
        val localDarts = localScores.bestDarts?.toLong()?.takeIf {
            it in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS
        }
        if (cleanPubKey.isEmpty() || localScores.gamesCompleted <= 0 || localTime == null || localDarts == null) {
            return Result.success(Unit)
        }

        var docPath = COLLECTION_PUB_LEAGUE
        return try {
            val uid = requireUserId()
            val docId = submissionDocId(uid, ring)
            val docRef = db.collection(COLLECTION_PUB_LEAGUE).document(docId)
            docPath = docRef.path

            val safeName = displayName.trim().ifBlank { "Crossline Player" }.take(40)
            val existingSnap = docRef.get().await()
            val existing = if (existingSnap.exists()) {
                existingSnap.toObject(
                    PubLeagueSubmission::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val resolvedTown = existing?.town?.takeIf { it.isNotBlank() }
                ?: locationHint.trim().take(PubLeagueSubmission.MAX_TOWN_LENGTH)
            val resolvedRegion = existing?.regionOrDefault()?.takeIf { it != PubLeagueRegion.OTHER }
                ?: PubLeagueRegion.inferFromLocation(resolvedTown.ifBlank { cleanPubName })

            val finalTime = if (existing != null && existing.bestTimeSeconds in 1L..GlobalLeaderboardEntry.MAX_VALID_TIME_SECONDS) {
                minOf(existing.bestTimeSeconds, localTime)
            } else {
                localTime
            }
            val finalDarts = if (existing != null && existing.bestDarts in GlobalLeaderboardEntry.MIN_VALID_DARTS..GlobalLeaderboardEntry.MAX_VALID_DARTS) {
                minOf(existing.bestDarts, localDarts)
            } else {
                localDarts
            }
            val calculatedAccuracy = ((30f * 100f) / finalDarts.toFloat()).toLong().coerceIn(1L, 100L)
            val finalAccuracy = maxOf(existing?.accuracyPercent ?: 0L, calculatedAccuracy).coerceIn(0L, 100L)
            val finalRuns = maxOf(
                existing?.runsSubmitted ?: 0L,
                localScores.gamesCompleted.toLong(),
                1L
            ).coerceIn(1L, GlobalLeaderboardEntry.MAX_GAMES_COMPLETED)

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "pubKey" to cleanPubKey,
                    "pubName" to cleanPubName,
                    "town" to resolvedTown,
                    "region" to resolvedRegion.name,
                    "bestTimeSeconds" to finalTime,
                    "bestDarts" to finalDarts,
                    "accuracyPercent" to finalAccuracy,
                    "runsSubmitted" to finalRuns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "characterId" to character.name,
                    "targetRing" to ring.name,
                    "visibility" to PubLeagueSubmission.VISIBILITY_NATIONAL,
                    "pubKey" to cleanPubKey,
                    "pubName" to cleanPubName,
                    "town" to resolvedTown,
                    "region" to resolvedRegion.name,
                    "bestTimeSeconds" to finalTime,
                    "bestDarts" to finalDarts,
                    "accuracyPercent" to finalAccuracy,
                    "runsSubmitted" to finalRuns,
                    "youtubeUrl" to "",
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

    /** Removes the signed-in player's submission from the National Pub League for [ring]. */
    suspend fun withdrawMySubmission(ring: TargetRing): Result<Unit> {
        var docPath = COLLECTION_PUB_LEAGUE
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PUB_LEAGUE).document(submissionDocId(uid, ring))
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.delete().await()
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
