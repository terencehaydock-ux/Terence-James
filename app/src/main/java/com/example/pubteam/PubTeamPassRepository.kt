package com.example.pubteam

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/**
 * Firestore repository for registering a Pub Darts Team 10-Pack License (`/pub_team_passes/{passCode}`)
 * and allowing up to 10 members of the pub's darts team to claim a full-game seat via shareable link or code.
 */
class PubTeamPassRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_PUB_PASSES = "pub_team_passes"
        private const val TAG = "PubTeamPassRepo"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to register or claim a Pub Team Pass.")

    /**
     * Registers a new 10-seat Pub Team Pass for [pubName], assigning Seat #1 to the registering captain
     * and returning the created [PubTeamPass] with its shareable 8-character team code.
     */
    suspend fun registerPubTeamPass(
        pubName: String,
        captainName: String
    ): Result<PubTeamPass> {
        val cleanPubName = pubName.trim().take(60)
        if (cleanPubName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your pub or darts team name."))
        }
        val cleanCaptain = captainName.trim().ifBlank { "Team Captain" }.take(40)

        var docPath = COLLECTION_PUB_PASSES
        return try {
            val uid = requireUserId()
            var candidateCode = PubTeamPass.generatePassCode { bound -> Random.nextInt(bound) }
            var attempts = 0
            while (attempts < 5) {
                val checkRef = db.collection(COLLECTION_PUB_PASSES).document(candidateCode)
                val existing = checkRef.get().await()
                if (!existing.exists()) break
                candidateCode = PubTeamPass.generatePassCode { bound -> Random.nextInt(bound) }
                attempts++
            }

            val docRef = db.collection(COLLECTION_PUB_PASSES).document(candidateCode)
            docPath = docRef.path

            val createPayload = mapOf(
                "passCode" to candidateCode,
                "pubName" to cleanPubName,
                "captainId" to uid,
                "captainName" to cleanCaptain,
                "totalSeats" to PubTeamPass.TOTAL_TEAM_SEATS,
                "claimedSeatCount" to 1L,
                "claimedMemberIds" to listOf(uid),
                "claimedMemberNames" to listOf(cleanCaptain),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(createPayload).await()

            val createdPass = PubTeamPass(
                id = candidateCode,
                passCode = candidateCode,
                pubName = cleanPubName,
                captainId = uid,
                captainName = cleanCaptain,
                totalSeats = PubTeamPass.TOTAL_TEAM_SEATS,
                claimedSeatCount = 1L,
                claimedMemberIds = listOf(uid),
                claimedMemberNames = listOf(cleanCaptain)
            )
            Result.success(createdPass)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logStructuredFirestoreError(e, "CREATE", docPath)
            Result.failure(e)
        }
    }

    /**
     * Redeems a seat on a pub's 10-player team pass using either a shareable link or an 8-character code.
     * If the signed-in player has already claimed a seat on this pass, returns the pass immediately.
     */
    suspend fun claimPubTeamSeat(
        codeOrLinkInput: String,
        memberName: String
    ): Result<PubTeamPass> {
        val code = PubTeamPass.extractPassCode(codeOrLinkInput)
            ?: return Result.failure(
                IllegalArgumentException("Please enter a valid 8-character Pub Team Code (e.g. PUB7K9M2) or paste your pub's invite link.")
            )
        val cleanMemberName = memberName.trim().ifBlank { "Darts Team Player" }.take(40)

        var docPath = "$COLLECTION_PUB_PASSES/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PUB_PASSES).document(code)
            docPath = docRef.path

            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalArgumentException("No Pub Team Pass found for code $code. Check the code with your pub captain.")
                )
            }

            val existingPass = snap.toObject(
                PubTeamPass::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Could not read Pub Team Pass."))

            // If this user is already the captain or a claimed team member, restore their seat immediately
            if (uid in existingPass.claimedMemberIds) {
                return Result.success(existingPass)
            }

            if (existingPass.claimedSeatCount >= existingPass.totalSeats ||
                existingPass.claimedMemberIds.size >= PubTeamPass.TOTAL_TEAM_SEATS.toInt()
            ) {
                return Result.failure(
                    IllegalStateException("All ${existingPass.totalSeats} team downloads for ${existingPass.pubName} have already been claimed.")
                )
            }

            val updatedMemberIds = existingPass.claimedMemberIds + uid
            val updatedMemberNames = existingPass.claimedMemberNames + cleanMemberName
            val updatedCount = existingPass.claimedSeatCount + 1L

            val updatePayload = mapOf(
                "claimedSeatCount" to updatedCount,
                "claimedMemberIds" to updatedMemberIds,
                "claimedMemberNames" to updatedMemberNames,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updatePayload).await()

            Result.success(
                existingPass.copy(
                    claimedSeatCount = updatedCount,
                    claimedMemberIds = updatedMemberIds,
                    claimedMemberNames = updatedMemberNames
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logStructuredFirestoreError(e, "UPDATE", docPath)
            Result.failure(e)
        }
    }

    /**
     * Fetches the active [PubTeamPass] by [savedPassCode], or queries the most recent pass where
     * the signed-in user is in `claimedMemberIds`.
     */
    suspend fun fetchActivePass(savedPassCode: String?): Result<PubTeamPass?> {
        var docPath = COLLECTION_PUB_PASSES
        return try {
            val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
                ?: return Result.success(null)

            val cleanSaved = savedPassCode?.let { PubTeamPass.extractPassCode(it) }
            if (cleanSaved != null) {
                val docRef = db.collection(COLLECTION_PUB_PASSES).document(cleanSaved)
                docPath = docRef.path
                val snap = docRef.get().await()
                if (snap.exists()) {
                    val pass = snap.toObject(
                        PubTeamPass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (pass != null && uid in pass.claimedMemberIds) {
                        return Result.success(pass)
                    }
                }
            }

            val querySnap = db.collection(COLLECTION_PUB_PASSES)
                .whereArrayContains("claimedMemberIds", uid)
                .limit(1)
                .get()
                .await()

            val found = querySnap.documents.firstOrNull()?.toObject(
                PubTeamPass::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(found)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logStructuredFirestoreError(e, "GET", docPath)
            Result.failure(e)
        }
    }

    private fun logStructuredFirestoreError(error: Exception, operationType: String, path: String) {
        val currentUser = auth.currentUser
        val providerInfos = JSONArray().apply {
            currentUser?.providerData?.forEach { profile ->
                put(
                    JSONObject().apply {
                        put("providerId", profile.providerId)
                        put("displayName", profile.displayName)
                        put("email", profile.email)
                    }
                )
            }
        }
        val errInfo = JSONObject().apply {
            put("error", error.message ?: error.toString())
            put("operationType", operationType)
            put("path", path)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", currentUser?.uid)
                    put("email", currentUser?.email)
                    put("emailVerified", currentUser?.isEmailVerified)
                    put("isAnonymous", currentUser?.isAnonymous)
                    put("providerInfo", providerInfos)
                }
            )
        }
        Log.e(TAG, "Firestore Error: $errInfo", error)
    }
}
