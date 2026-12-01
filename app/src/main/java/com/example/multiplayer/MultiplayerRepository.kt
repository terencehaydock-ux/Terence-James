package com.example.multiplayer

import android.content.Context
import com.example.R
import com.example.competition.OperationType
import com.example.competition.handleFirestoreError
import com.example.game.BullRule
import com.example.game.SweepDirection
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
import kotlin.random.Random

/**
 * Firestore repository for real-time head-to-head online multiplayer match rooms.
 * Always connects to the provisioned enterprise database ID via R.string.firestore_database_id.
 */
class MultiplayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_MATCH_ROOMS = "match_rooms"
        const val MAX_OPEN_ROOMS_LIMIT = 20L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing multiplayer rooms.")

    /**
     * Streams open waiting match rooms (`visibility == PUBLIC` and `status == WAITING`).
     * Filters strictly match `firestore.rules` `allow list`.
     */
    fun observeOpenRooms(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_MATCH_ROOMS)
                .whereEqualTo("visibility", MatchRoom.VISIBILITY_PUBLIC)
                .whereEqualTo("status", MatchRoom.STATUS_WAITING)
                .limit(MAX_OPEN_ROOMS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_MATCH_ROOMS)
                    }
                    throw error
                }
        )
    }

    /**
     * Streams real-time updates for a single match room by its 6-character [roomCode].
     */
    fun observeRoom(roomCode: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val normalized = roomCode.trim().uppercase()
        val path = "$COLLECTION_MATCH_ROOMS/$normalized"
        emitAll(
            db.collection(COLLECTION_MATCH_ROOMS)
                .document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            MatchRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Creates a new WAITING match room with a unique 6-character code and returns the code.
     */
    suspend fun createRoom(
        hostName: String,
        hostCharacter: ThrowCharacter,
        targetRing: TargetRing,
        bullRule: BullRule,
        sweepDirection: SweepDirection
    ): Result<String> {
        var docPath = COLLECTION_MATCH_ROOMS
        return try {
            val uid = requireUserId()
            val safeName = hostName.trim().ifBlank { "Host Player" }.take(40)
            var chosenCode = MatchRoom.generateRoomCode { Random.nextInt(it) }
            for (attempt in 0 until 4) {
                val candidate = MatchRoom.generateRoomCode { Random.nextInt(it) }
                val snap = db.collection(COLLECTION_MATCH_ROOMS).document(candidate).get().await()
                if (!snap.exists()) {
                    chosenCode = candidate
                    break
                }
            }

            val docRef = db.collection(COLLECTION_MATCH_ROOMS).document(chosenCode)
            docPath = docRef.path

            val payload = mapOf(
                "roomCode" to chosenCode,
                "status" to MatchRoom.STATUS_WAITING,
                "visibility" to MatchRoom.VISIBILITY_PUBLIC,
                "targetRing" to targetRing.name,
                "bullRule" to bullRule.name,
                "sweepDirection" to sweepDirection.name,
                "hostId" to uid,
                "hostName" to safeName,
                "hostCharacterId" to hostCharacter.name,
                "hostStageIndex" to 0L,
                "hostClearedCount" to 0L,
                "hostTotalDarts" to 0L,
                "hostCompletedLines" to 0L,
                "hostFinished" to false,
                "guestId" to "",
                "guestName" to "",
                "guestCharacterId" to ThrowCharacter.MAYA.name,
                "guestStageIndex" to 0L,
                "guestClearedCount" to 0L,
                "guestTotalDarts" to 0L,
                "guestCompletedLines" to 0L,
                "guestFinished" to false,
                "winnerId" to "",
                "winnerName" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(chosenCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Joins an existing WAITING room by its 6-character [rawRoomCode].
     * If the caller is already the host or guest of the room, reconnects cleanly.
     */
    suspend fun joinRoom(
        rawRoomCode: String,
        guestName: String,
        guestCharacter: ThrowCharacter
    ): Result<MatchRoom> {
        val code = rawRoomCode.trim().uppercase()
        var docPath = "$COLLECTION_MATCH_ROOMS/$code"
        return try {
            val uid = requireUserId()
            require(code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }) {
                "Enter a valid 6-character room code."
            }
            val docRef = db.collection(COLLECTION_MATCH_ROOMS).document(code)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room $code was not found."))
            }
            val room = snap.toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Could not read room $code."))

            if (room.hostId == uid || room.guestId == uid) {
                return Result.success(room)
            }
            if (room.status != MatchRoom.STATUS_WAITING || room.guestId.isNotBlank()) {
                return Result.failure(IllegalStateException("Room $code is already full or in progress."))
            }

            val safeName = guestName.trim().ifBlank { "Challenger" }.take(40)
            docRef.update(
                mapOf(
                    "guestId" to uid,
                    "guestName" to safeName,
                    "guestCharacterId" to guestCharacter.name,
                    "status" to MatchRoom.STATUS_IN_PROGRESS,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedSnap = docRef.get().await()
            val updatedRoom = updatedSnap.toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: room.copy(
                guestId = uid,
                guestName = safeName,
                guestCharacterId = guestCharacter.name,
                status = MatchRoom.STATUS_IN_PROGRESS
            )
            Result.success(updatedRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Syncs the local player's throw progress (and victory claim if all 10 lines are cleared)
     * to `/match_rooms/{roomCode}`.
     */
    suspend fun updatePlayerProgress(
        roomCode: String,
        isHost: Boolean,
        playerName: String,
        stageIndex: Int,
        clearedCount: Int,
        totalDarts: Int,
        completedLines: Int,
        isFinished: Boolean
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val docPath = "$COLLECTION_MATCH_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_MATCH_ROOMS).document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val room = snap.toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(Unit)

            // Do not write to a WAITING or already FINISHED room (respects terminal state lock in rules)
            if (room.status != MatchRoom.STATUS_IN_PROGRESS) {
                return Result.success(Unit)
            }

            val clampedStage = stageIndex.coerceIn(0, 9).toLong()
            val clampedCleared = clearedCount.coerceIn(0, 3).toLong()
            val clampedDarts = totalDarts.coerceIn(0, 5000).toLong()
            val clampedLines = completedLines.coerceIn(0, 10).toLong()
            val wonMatch = isFinished && clampedLines == 10L
            val safeName = playerName.trim().ifBlank { "Player" }.take(40)

            val payload = if (isHost) {
                check(room.hostId == uid) { "Only the room host can update host progress." }
                mapOf(
                    "hostStageIndex" to clampedStage,
                    "hostClearedCount" to clampedCleared,
                    "hostTotalDarts" to clampedDarts,
                    "hostCompletedLines" to clampedLines,
                    "hostFinished" to wonMatch,
                    "status" to if (wonMatch) MatchRoom.STATUS_FINISHED else MatchRoom.STATUS_IN_PROGRESS,
                    "winnerId" to if (wonMatch) uid else "",
                    "winnerName" to if (wonMatch) safeName else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                check(room.guestId == uid) { "Only the room guest can update guest progress." }
                mapOf(
                    "guestStageIndex" to clampedStage,
                    "guestClearedCount" to clampedCleared,
                    "guestTotalDarts" to clampedDarts,
                    "guestCompletedLines" to clampedLines,
                    "guestFinished" to wonMatch,
                    "status" to if (wonMatch) MatchRoom.STATUS_FINISHED else MatchRoom.STATUS_IN_PROGRESS,
                    "winnerId" to if (wonMatch) uid else "",
                    "winnerName" to if (wonMatch) safeName else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes a WAITING room when the host cancels or closes it.
     */
    suspend fun deleteHostRoomIfOwned(roomCode: String): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val docPath = "$COLLECTION_MATCH_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_MATCH_ROOMS).document(code)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("hostId") == uid) {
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
