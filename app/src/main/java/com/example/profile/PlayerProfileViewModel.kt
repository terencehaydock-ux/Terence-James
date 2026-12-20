package com.example.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.competition.GlobalLeaderboardEntry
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
 * Auth-scoped ViewModel instantiated ONLY when signed in with Google (keyed by uid).
 * Manages the user's own darts profile and on-demand inspection of competitor profiles.
 */
class PlayerProfileViewModel(
    private val repository: PlayerProfileRepository,
    val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    val myProfileState: StateFlow<PlayerProfileUiState> =
        repository.observeMyProfile()
            .map<PlayerProfile?, PlayerProfileUiState> { PlayerProfileUiState.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing player profile", rootError)
                emit(PlayerProfileUiState.Error(rootError.message ?: "Could not load your player profile."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = PlayerProfileUiState.Loading
            )

    private val _saveStatus = MutableStateFlow<ProfileSaveStatus>(ProfileSaveStatus.Idle)
    val saveStatus: StateFlow<ProfileSaveStatus> = _saveStatus.asStateFlow()

    private val _inspectedPlayer = MutableStateFlow<InspectedPlayerShowcase?>(null)
    val inspectedPlayer: StateFlow<InspectedPlayerShowcase?> = _inspectedPlayer.asStateFlow()

    fun saveMyProfile(
        displayName: String,
        character: ThrowCharacter,
        avatarIcon: PlayerAvatarIcon = PlayerAvatarIcon.CHARACTER,
        homePub: String,
        location: String,
        dartSetup: String,
        bio: String,
        onSaved: (SanitizedPlayerProfileDraft) -> Unit = {}
    ) {
        viewModelScope.launch {
            _saveStatus.value = ProfileSaveStatus.Saving
            val result = repository.saveMyProfile(
                displayName = displayName,
                character = character,
                avatarIcon = avatarIcon,
                homePub = homePub,
                location = location,
                dartSetup = dartSetup,
                bio = bio
            )
            result.fold(
                onSuccess = { draft ->
                    _saveStatus.value = ProfileSaveStatus.Saved
                    onSaved(draft)
                },
                onFailure = { error ->
                    _saveStatus.value = ProfileSaveStatus.Error(
                        error.localizedMessage ?: "Couldn't save your profile right now."
                    )
                }
            )
        }
    }

    fun updateAvatarIcon(
        avatarIcon: PlayerAvatarIcon,
        character: ThrowCharacter,
        fallbackHomePub: String = ""
    ) {
        viewModelScope.launch {
            repository.updateMyAvatarIcon(
                avatarIcon = avatarIcon,
                fallbackDisplayName = defaultDisplayName,
                character = character,
                fallbackHomePub = fallbackHomePub
            )
        }
    }

    fun clearSaveStatus() {
        _saveStatus.value = ProfileSaveStatus.Idle
    }

    fun inspectPlayer(
        userId: String,
        fallbackDisplayName: String,
        fallbackCharacter: ThrowCharacter,
        doublesEntry: GlobalLeaderboardEntry?,
        treblesEntry: GlobalLeaderboardEntry?
    ) {
        _inspectedPlayer.value = InspectedPlayerShowcase(
            userId = userId,
            fallbackDisplayName = fallbackDisplayName,
            fallbackCharacter = fallbackCharacter,
            profile = null,
            doublesEntry = doublesEntry,
            treblesEntry = treblesEntry,
            isLoadingProfile = true,
            errorMessage = null
        )

        viewModelScope.launch {
            val result = repository.fetchPlayerProfile(userId)
            val current = _inspectedPlayer.value
            if (current?.userId != userId) return@launch

            result.fold(
                onSuccess = { fetchedProfile ->
                    _inspectedPlayer.value = current.copy(
                        profile = fetchedProfile,
                        isLoadingProfile = false,
                        errorMessage = null
                    )
                },
                onFailure = { error ->
                    _inspectedPlayer.value = current.copy(
                        isLoadingProfile = false,
                        errorMessage = error.localizedMessage ?: "Couldn't load extra profile details."
                    )
                }
            )
        }
    }

    fun dismissInspectedPlayer() {
        _inspectedPlayer.value = null
    }

    private companion object {
        const val TAG = "PlayerProfileVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
