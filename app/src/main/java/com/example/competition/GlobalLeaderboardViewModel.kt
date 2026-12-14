package com.example.competition

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.HighScoreRecords
import com.example.game.TargetRing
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
 * Receives a repository backed by R.string.firestore_database_id from the ViewModelFactory boundary.
 */
class GlobalLeaderboardViewModel(
    private val repository: GlobalLeaderboardRepository,
    val currentUserId: String,
    val displayName: String
) : ViewModel() {

    val doublesLeaderboard: StateFlow<LeaderboardUiState> =
        observeRingState(TargetRing.DOUBLES)

    val treblesLeaderboard: StateFlow<LeaderboardUiState> =
        observeRingState(TargetRing.TREBLES)

    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    private fun observeRingState(ring: TargetRing): StateFlow<LeaderboardUiState> =
        repository.observeLeaderboard(ring)
            .map<List<GlobalLeaderboardEntry>, LeaderboardUiState> { LeaderboardUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing ${ring.name} leaderboard", rootError)
                emit(LeaderboardUiState.Error(rootError.message ?: "Failed to load global leaderboard"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = LeaderboardUiState.Loading
            )

    fun syncAllLocalRecords(
        records: HighScoreRecords,
        character: ThrowCharacter,
        registeredPubName: String = "",
        displayNameOverride: String? = null
    ) {
        val hasAny = records.doubles.gamesCompleted > 0 ||
            records.doubles.bestHitStreak > 0 ||
            records.trebles.gamesCompleted > 0 ||
            records.trebles.bestHitStreak > 0
        if (!hasAny) return

        val effectiveName = displayNameOverride?.trim()?.takeIf { it.isNotEmpty() } ?: displayName

        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val doublesResult = repository.syncPersonalBest(
                ring = TargetRing.DOUBLES,
                localScores = records.doubles,
                character = character,
                displayName = effectiveName,
                registeredPubName = registeredPubName
            )
            val treblesResult = repository.syncPersonalBest(
                ring = TargetRing.TREBLES,
                localScores = records.trebles,
                character = character,
                displayName = effectiveName,
                registeredPubName = registeredPubName
            )
            val failure = doublesResult.exceptionOrNull() ?: treblesResult.exceptionOrNull()
            _syncStatus.value = if (failure != null) {
                CloudSyncStatus.Error(failure.localizedMessage ?: "Couldn't sync scores right now.")
            } else {
                CloudSyncStatus.Synced
            }
        }
    }

    fun submitVideoChallenge(
        ring: TargetRing,
        customDisplayName: String,
        youtubeUrlInput: String,
        venueType: ChallengeVenueType,
        venueName: String,
        challengeDarts: Int,
        challengeTimeSeconds: Long,
        character: ThrowCharacter,
        localScores: com.example.game.ModeHighScores,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val result = repository.submitVideoChallengeEntry(
                ring = ring,
                displayName = customDisplayName,
                character = character,
                youtubeUrlInput = youtubeUrlInput,
                venueType = venueType,
                venueName = venueName,
                challengeDarts = challengeDarts.toLong(),
                challengeTimeSeconds = challengeTimeSeconds,
                localScores = localScores
            )
            val failure = result.exceptionOrNull()
            if (failure != null) {
                _syncStatus.value = CloudSyncStatus.Error(
                    failure.localizedMessage ?: "Couldn't submit video challenge."
                )
            } else {
                _syncStatus.value = CloudSyncStatus.Synced
                onSuccess()
            }
        }
    }

    fun submitRecordedCircuitAttempt(
        ring: TargetRing,
        customDisplayName: String,
        youtubeUrlInput: String,
        venueType: ChallengeVenueType,
        venueName: String,
        attemptDarts: Int,
        attemptTimeSeconds: Long,
        character: ThrowCharacter,
        localScores: com.example.game.ModeHighScores,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val result = repository.submitRecordedCircuitAttempt(
                ring = ring,
                displayName = customDisplayName,
                character = character,
                youtubeUrlInput = youtubeUrlInput,
                venueType = venueType,
                venueName = venueName,
                attemptDarts = attemptDarts.toLong(),
                attemptTimeSeconds = attemptTimeSeconds,
                localScores = localScores
            )
            val failure = result.exceptionOrNull()
            if (failure != null) {
                val msg = failure.localizedMessage ?: "Couldn't submit recorded attempt."
                _syncStatus.value = CloudSyncStatus.Error(msg)
                onError(msg)
            } else {
                _syncStatus.value = CloudSyncStatus.Synced
                onSuccess()
            }
        }
    }

    fun withdrawMyScores() {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val result = repository.withdrawMyEntries()
            _syncStatus.value = if (result.isSuccess) {
                CloudSyncStatus.Idle
            } else {
                CloudSyncStatus.Error(
                    result.exceptionOrNull()?.localizedMessage ?: "Couldn't remove leaderboard entry."
                )
            }
        }
    }

    private companion object {
        const val TAG = "GlobalLeaderboardVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
