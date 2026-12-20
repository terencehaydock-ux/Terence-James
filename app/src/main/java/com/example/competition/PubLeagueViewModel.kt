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
 * Auth-scoped ViewModel instantiated ONLY when signed in with Google (keyed by uid).
 * Streams live national pub squad submissions from Firestore and handles validated submissions.
 */
class PubLeagueViewModel(
    private val repository: PubLeagueRepository,
    val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    val doublesSubmissions: StateFlow<PubLeagueUiState> =
        observeRingSubmissions(TargetRing.DOUBLES)

    val treblesSubmissions: StateFlow<PubLeagueUiState> =
        observeRingSubmissions(TargetRing.TREBLES)

    private val _actionStatus = MutableStateFlow<PubLeagueActionStatus>(PubLeagueActionStatus.Idle)
    val actionStatus: StateFlow<PubLeagueActionStatus> = _actionStatus.asStateFlow()

    private fun observeRingSubmissions(ring: TargetRing): StateFlow<PubLeagueUiState> =
        repository.observeNationalSubmissions(ring)
            .map<List<PubLeagueSubmission>, PubLeagueUiState> { PubLeagueUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing ${ring.name} pub league submissions", rootError)
                emit(PubLeagueUiState.Error(rootError.message ?: "Could not load National Pub League."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = PubLeagueUiState.Loading
            )

    fun submitPubRun(
        ring: TargetRing,
        displayName: String,
        character: ThrowCharacter,
        pubName: String,
        town: String,
        region: PubLeagueRegion,
        timeSeconds: Long,
        darts: Long,
        youtubeUrlInput: String = "",
        onSuccess: (PubLeagueSubmission) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionStatus.value = PubLeagueActionStatus.Submitting
            val effectiveName = displayName.trim().ifBlank { defaultDisplayName }
            val result = repository.submitPubSquadRun(
                ring = ring,
                displayName = effectiveName,
                character = character,
                pubName = pubName,
                town = town,
                region = region,
                timeSeconds = timeSeconds,
                darts = darts,
                youtubeUrlInput = youtubeUrlInput,
                keepBestIfFaster = false
            )
            result.fold(
                onSuccess = { submission ->
                    _actionStatus.value = PubLeagueActionStatus.Success(
                        "Synced ${submission.pubName} live to the National Pub League!"
                    )
                    onSuccess(submission)
                },
                onFailure = { error ->
                    _actionStatus.value = PubLeagueActionStatus.Error(
                        error.localizedMessage ?: "Couldn't submit pub squad run right now."
                    )
                }
            )
        }
    }

    fun syncLocalRecordsToPubLeague(
        records: HighScoreRecords,
        character: ThrowCharacter,
        pubName: String,
        locationHint: String = "",
        displayNameOverride: String? = null
    ) {
        if (pubName.isBlank()) return
        val effectiveName = displayNameOverride?.trim()?.takeIf { it.isNotEmpty() } ?: defaultDisplayName
        viewModelScope.launch {
            repository.syncAutoPubBest(
                ring = TargetRing.DOUBLES,
                localScores = records.doubles,
                displayName = effectiveName,
                character = character,
                pubName = pubName,
                locationHint = locationHint
            )
            repository.syncAutoPubBest(
                ring = TargetRing.TREBLES,
                localScores = records.trebles,
                displayName = effectiveName,
                character = character,
                pubName = pubName,
                locationHint = locationHint
            )
        }
    }

    fun withdrawMySubmission(ring: TargetRing) {
        viewModelScope.launch {
            _actionStatus.value = PubLeagueActionStatus.Submitting
            val result = repository.withdrawMySubmission(ring)
            _actionStatus.value = result.fold(
                onSuccess = {
                    PubLeagueActionStatus.Success("Removed your pub submission from this league table.")
                },
                onFailure = { error ->
                    PubLeagueActionStatus.Error(
                        error.localizedMessage ?: "Couldn't remove pub submission right now."
                    )
                }
            )
        }
    }

    fun clearActionStatus() {
        _actionStatus.value = PubLeagueActionStatus.Idle
    }

    private companion object {
        const val TAG = "PubLeagueVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
