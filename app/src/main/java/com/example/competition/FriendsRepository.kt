package com.example.competition

import com.example.game.ThrowCharacter
import com.example.profile.PlayerProfile
import com.example.profile.PlayerProfileRepository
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
 * Firestore repository for owner-isolated Crossline Darts friends at `/users/{userId}/friends/{friendId}`.
 * Always receives a FirebaseFirestore instance backed by `R.string.firestore_database_id`.
 */
class FriendsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_FRIENDS = "friends"
        const val MAX_FRIENDS_QUERY_LIMIT = 100L
        const val MAX_PUBLIC_DIRECTORY_LIMIT = 100L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing friends.")

    private fun friendsCollection(uid: String) =
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_FRIENDS)

    /**
     * Streams the signed-in user's saved friends in real time.
     * Strictly scoped to `/users/{uid}/friends` matching `firestore.rules`.
     */
    fun observeMyFriends(): Flow<List<FriendConnection>> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_USERS/$uid/$SUBCOLLECTION_FRIENDS"
        emitAll(
            friendsCollection(uid)
                .limit(MAX_FRIENDS_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendConnection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.friendDisplayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Adds (or refreshes cached name/avatar of) a friend under `/users/{uid}/friends/{friendUid}`.
     */
    suspend fun addFriend(
        friendUserId: String,
        friendDisplayName: String,
        friendCharacter: ThrowCharacter
    ): Result<Unit> {
        val cleanFriendId = friendUserId.trim()
        if (!PlayerProfile.isValidUserId(cleanFriendId)) {
            return Result.failure(IllegalArgumentException("Invalid player ID."))
        }
        val safeName = friendDisplayName.trim().ifBlank { "Crossline Player" }.take(40)
        var docPath = SUBCOLLECTION_FRIENDS
        return try {
            val uid = requireUserId()
            if (cleanFriendId == uid) {
                return Result.failure(IllegalArgumentException("You're already on your own Friends Leaderboard!"))
            }
            val docRef = friendsCollection(uid).document(cleanFriendId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mapOf(
                    "friendDisplayName" to safeName,
                    "friendCharacterId" to friendCharacter.name
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "friendUserId" to cleanFriendId,
                    "friendDisplayName" to safeName,
                    "friendCharacterId" to friendCharacter.name,
                    "addedAt" to FieldValue.serverTimestamp()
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
     * Removes a friend from `/users/{uid}/friends/{friendUid}`.
     */
    suspend fun removeFriend(friendUserId: String): Result<Unit> {
        val cleanFriendId = friendUserId.trim()
        if (!PlayerProfile.isValidUserId(cleanFriendId)) {
            return Result.failure(IllegalArgumentException("Invalid player ID."))
        }
        var docPath = SUBCOLLECTION_FRIENDS
        return try {
            val uid = requireUserId()
            val docRef = friendsCollection(uid).document(cleanFriendId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Searches public `/player_profiles` (explicitly filtered by `visibility == PUBLIC`) to find
     * a player matching a Friend Code (`CL-XXXXXX`), exact UID, nickname, or home pub.
     */
    suspend fun findPublicProfileMatch(rawQuery: String): Result<PlayerProfile?> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return Result.success(null)
        return try {
            val uid = requireUserId()
            // Fast path: if the query looks like a direct valid UID, inspect that single doc first
            if (PlayerProfile.isValidUserId(trimmed) && trimmed != uid) {
                val directSnap = db.collection(PlayerProfileRepository.COLLECTION_PLAYER_PROFILES)
                    .document(trimmed)
                    .get()
                    .await()
                if (directSnap.exists()) {
                    val directProfile = directSnap.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (directProfile != null && directProfile.userId.isNotBlank()) {
                        return Result.success(directProfile)
                    }
                }
            }

            // Directory scan across public profiles (matches `allow list: if isSignedIn() && existing().visibility == 'PUBLIC'`)
            val snapshot = db.collection(PlayerProfileRepository.COLLECTION_PLAYER_PROFILES)
                .whereEqualTo("visibility", PlayerProfile.VISIBILITY_PUBLIC)
                .limit(MAX_PUBLIC_DIRECTORY_LIMIT)
                .get()
                .await()

            val profiles = snapshot.toObjects(
                PlayerProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val match = profiles.firstOrNull { profile ->
                profile.userId.isNotBlank() &&
                    profile.userId != uid &&
                    FriendCodeHelper.matchesQuery(
                        rawQuery = trimmed,
                        userId = profile.userId,
                        displayName = profile.displayName,
                        homePub = profile.homePub
                    )
            }
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, PlayerProfileRepository.COLLECTION_PLAYER_PROFILES)
            Result.failure(e)
        }
    }
}
