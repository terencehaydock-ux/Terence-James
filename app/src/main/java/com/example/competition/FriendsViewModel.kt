package com.example.competition

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.ThrowCharacter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Auth-scoped ViewModel instantiated ONLY when a user is signed in with Google (keyed by uid).
 * Manages the player's Friends list for the Crossline Darts Friends Leaderboard.
 */
class FriendsViewModel(
    private val repository: FriendsRepository,
    val currentUserId: String
) : ViewModel() {

    val myFriendCode: String = FriendCodeHelper.codeForUid(currentUserId)

    val friendsState: StateFlow<FriendsUiState> =
        repository.observeMyFriends()
            .map<List<FriendConnection>, FriendsUiState> { FriendsUiState.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing friends list", rootError)
                emit(FriendsUiState.Error(rootError.message ?: "Could not load your friends list."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FriendsUiState.Loading
            )

    private val _actionStatus = MutableStateFlow<FriendActionStatus>(FriendActionStatus.Idle)
    val actionStatus: StateFlow<FriendActionStatus> = _actionStatus.asStateFlow()

    fun addFriend(
        friendUserId: String,
        friendDisplayName: String,
        friendCharacter: ThrowCharacter
    ) {
        viewModelScope.launch {
            _actionStatus.value = FriendActionStatus.Working
            val result = repository.addFriend(
                friendUserId = friendUserId,
                friendDisplayName = friendDisplayName,
                friendCharacter = friendCharacter
            )
            result.fold(
                onSuccess = {
                    _actionStatus.value = FriendActionStatus.Success(
                        "Added ${friendDisplayName.trim().ifBlank { "player" }} to your Friends Leaderboard!"
                    )
                },
                onFailure = { error ->
                    _actionStatus.value = FriendActionStatus.Error(
                        error.localizedMessage ?: "Couldn't add friend right now."
                    )
                }
            )
        }
    }

    fun removeFriend(friendUserId: String, friendDisplayName: String) {
        viewModelScope.launch {
            _actionStatus.value = FriendActionStatus.Working
            val result = repository.removeFriend(friendUserId)
            result.fold(
                onSuccess = {
                    _actionStatus.value = FriendActionStatus.Success(
                        "Removed ${friendDisplayName.trim().ifBlank { "player" }} from friends."
                    )
                },
                onFailure = { error ->
                    _actionStatus.value = FriendActionStatus.Error(
                        error.localizedMessage ?: "Couldn't remove friend right now."
                    )
                }
            )
        }
    }

    /**
     * Looks up a player by Friend Code (`CL-XXXXXX`), darts nickname, home pub, or UID across
     * the live global leaderboard entries first, falling back to public `/player_profiles`, and
     * adds the matched player to the signed-in user's Friends Leaderboard.
     */
    fun addFriendBySearchOrCode(
        rawQuery: String,
        globalCandidates: List<FriendDirectoryCandidate>,
        onAdded: () -> Unit = {}
    ) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            _actionStatus.value = FriendActionStatus.Error("Enter a Friend Code (e.g. CL-7K4M2P) or darts nickname.")
            return
        }

        if (FriendCodeHelper.matchesQuery(trimmed, currentUserId, "")) {
            _actionStatus.value = FriendActionStatus.Error("That's your own Friend Code — share it with mates to compare times!")
            return
        }

        viewModelScope.launch {
            _actionStatus.value = FriendActionStatus.Working

            val localMatch = globalCandidates.firstOrNull { candidate ->
                candidate.userId != currentUserId &&
                    FriendCodeHelper.matchesQuery(
                        rawQuery = trimmed,
                        userId = candidate.userId,
                        displayName = candidate.displayName,
                        homePub = candidate.homePub
                    )
            }

            if (localMatch != null) {
                val addResult = repository.addFriend(
                    friendUserId = localMatch.userId,
                    friendDisplayName = localMatch.displayName,
                    friendCharacter = localMatch.character
                )
                addResult.fold(
                    onSuccess = {
                        _actionStatus.value = FriendActionStatus.Success(
                            "Added ${localMatch.displayName} to your Friends Leaderboard!"
                        )
                        onAdded()
                    },
                    onFailure = { error ->
                        _actionStatus.value = FriendActionStatus.Error(
                            error.localizedMessage ?: "Couldn't add friend right now."
                        )
                    }
                )
                return@launch
            }

            // Fallback: look up public player profiles in Firestore
            val remoteLookup = repository.findPublicProfileMatch(trimmed)
            val matchedProfile = remoteLookup.getOrNull()
            if (matchedProfile != null) {
                val addResult = repository.addFriend(
                    friendUserId = matchedProfile.userId,
                    friendDisplayName = matchedProfile.displayName.ifBlank { "Crossline Player" },
                    friendCharacter = matchedProfile.characterOrDefault()
                )
                addResult.fold(
                    onSuccess = {
                        _actionStatus.value = FriendActionStatus.Success(
                            "Added ${matchedProfile.displayName.ifBlank { "player" }} to your Friends Leaderboard!"
                        )
                        onAdded()
                    },
                    onFailure = { error ->
                        _actionStatus.value = FriendActionStatus.Error(
                            error.localizedMessage ?: "Couldn't add friend right now."
                        )
                    }
                )
            } else if (remoteLookup.isFailure) {
                _actionStatus.value = FriendActionStatus.Error(
                    remoteLookup.exceptionOrNull()?.localizedMessage
                        ?: "Couldn't search players right now."
                )
            } else {
                _actionStatus.value = FriendActionStatus.Error(
                    "No player found for \"$trimmed\". Ask them to sign in or share their Friend Code."
                )
            }
        }
    }

    fun clearActionStatus() {
        _actionStatus.value = FriendActionStatus.Idle
    }

    private companion object {
        const val TAG = "FriendsViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
