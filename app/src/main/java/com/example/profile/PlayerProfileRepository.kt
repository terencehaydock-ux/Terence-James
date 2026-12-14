package com.example.profile

import android.content.Context
import com.example.R
import com.example.competition.OperationType
import com.example.competition.handleFirestoreError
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
 * Firestore repository for `/player_profiles/{userId}`.
 * Always connects to the provisioned enterprise database ID via R.string.firestore_database_id.
 */
class PlayerProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_PLAYER_PROFILES = "player_profiles"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing player profiles.")

    /**
     * Streams the currently signed-in player's own profile document in real time.
     * Emits `null` if the player has not saved a custom profile yet.
     */
    fun observeMyProfile(): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        val docRef = db.collection(COLLECTION_PLAYER_PROFILES).document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Fetches any signed-in competitor's public profile by their Firebase Auth UID.
     * Returns `Result.success(null)` cleanly if the player has not filled out a custom profile yet.
     */
    suspend fun fetchPlayerProfile(targetUserId: String): Result<PlayerProfile?> {
        if (!PlayerProfile.isValidUserId(targetUserId)) {
            return Result.success(null)
        }
        var docPath = "$COLLECTION_PLAYER_PROFILES/$targetUserId"
        return try {
            requireUserId()
            val docRef = db.collection(COLLECTION_PLAYER_PROFILES).document(targetUserId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(
                    PlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Creates or partial-updates the signed-in player's public profile at `/player_profiles/{uid}`.
     * Strictly aligns keys, types, and immutable `createdAt`/`userId`/`visibility` with `firestore.rules`.
     */
    suspend fun saveMyProfile(
        displayName: String,
        character: ThrowCharacter,
        homePub: String,
        location: String,
        dartSetup: String,
        bio: String
    ): Result<SanitizedPlayerProfileDraft> {
        val draftResult = PlayerProfileValidator.sanitize(
            displayName = displayName,
            character = character,
            homePub = homePub,
            location = location,
            dartSetup = dartSetup,
            bio = bio
        )
        val draft = draftResult.getOrElse { return Result.failure(it) }

        var docPath = COLLECTION_PLAYER_PROFILES
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PLAYER_PROFILES).document(uid)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to draft.displayName,
                    "characterId" to draft.character.name,
                    "homePub" to draft.homePub,
                    "location" to draft.location,
                    "dartSetup" to draft.dartSetup,
                    "bio" to draft.bio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to draft.displayName,
                    "characterId" to draft.character.name,
                    "homePub" to draft.homePub,
                    "location" to draft.location,
                    "dartSetup" to draft.dartSetup,
                    "bio" to draft.bio,
                    "visibility" to PlayerProfile.VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(draft)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
