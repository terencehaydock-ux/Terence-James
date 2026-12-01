package com.example.multiplayer

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.BullRule
import com.example.game.SweepDirection
import com.example.game.TargetRing
import com.example.game.ThrowCharacter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Auth-scoped ViewModel (keyed by signed-in user UID) that manages online multiplayer room
 * creation, room code joining, open lobby browsing, and live two-player race synchronization.
 */
class MultiplayerViewModel(
    private val repository: MultiplayerRepository,
    val currentUserId: String,
    val displayName: String
) : ViewModel() {

    val openRoomsState: StateFlow<RoomListUiState> = repository.observeOpenRooms()
        .map<List<MatchRoom>, RoomListUiState> { RoomListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing open rooms", rootError)
            emit(RoomListUiState.Error(rootError.message ?: "Could not load open rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RoomListUiState.Loading
        )

    private val _activeRoom = MutableStateFlow<MatchRoom?>(null)
    val activeRoom: StateFlow<MatchRoom?> = _activeRoom.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var roomObserverJob: Job? = null
    private var lastSyncedSignature: String? = null

    fun clearError() {
        _errorMessage.value = null
    }

    fun hostNewRoom(
        character: ThrowCharacter,
        targetRing: TargetRing,
        bullRule: BullRule,
        sweepDirection: SweepDirection,
        onRoomCreated: (MatchRoom) -> Unit
    ) {
        if (_isBusy.value) return
        _isBusy.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = repository.createRoom(
                hostName = displayName,
                hostCharacter = character,
                targetRing = targetRing,
                bullRule = bullRule,
                sweepDirection = sweepDirection
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { code ->
                    lastSyncedSignature = null
                    subscribeToRoom(code, onFirstSnapshot = onRoomCreated)
                },
                onFailure = { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to create room."
                }
            )
        }
    }

    fun joinRoomByCode(
        rawCode: String,
        character: ThrowCharacter,
        onRoomJoined: (MatchRoom) -> Unit
    ) {
        if (_isBusy.value) return
        _isBusy.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = repository.joinRoom(
                rawRoomCode = rawCode,
                guestName = displayName,
                guestCharacter = character
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { room ->
                    lastSyncedSignature = null
                    _activeRoom.value = room
                    onRoomJoined(room)
                    subscribeToRoom(room.roomCode)
                },
                onFailure = { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to join room."
                }
            )
        }
    }

    private fun subscribeToRoom(
        roomCode: String,
        onFirstSnapshot: ((MatchRoom) -> Unit)? = null
    ) {
        roomObserverJob?.cancel()
        var notifiedFirst = false
        roomObserverJob = viewModelScope.launch {
            repository.observeRoom(roomCode)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing active room $roomCode", rootError)
                    _errorMessage.value = rootError.message ?: "Connection to room lost."
                }
                .collect { room ->
                    _activeRoom.value = room
                    if (room != null && !notifiedFirst) {
                        notifiedFirst = true
                        onFirstSnapshot?.invoke(room)
                    }
                }
        }
    }

    fun syncLocalProgress(
        stageIndex: Int,
        clearedCount: Int,
        totalDarts: Int,
        completedLines: Int,
        isFinished: Boolean
    ) {
        val room = _activeRoom.value ?: return
        if (room.status != MatchRoom.STATUS_IN_PROGRESS) return
        val isHost = room.hostId == currentUserId
        if (!isHost && room.guestId != currentUserId) return

        val signature = "${room.roomCode}|$stageIndex|$clearedCount|$totalDarts|$completedLines|$isFinished"
        if (signature == lastSyncedSignature) return
        lastSyncedSignature = signature

        viewModelScope.launch {
            repository.updatePlayerProgress(
                roomCode = room.roomCode,
                isHost = isHost,
                playerName = displayName,
                stageIndex = stageIndex,
                clearedCount = clearedCount,
                totalDarts = totalDarts,
                completedLines = completedLines,
                isFinished = isFinished
            )
        }
    }

    fun leaveActiveRoom() {
        val current = _activeRoom.value
        roomObserverJob?.cancel()
        roomObserverJob = null
        _activeRoom.value = null
        lastSyncedSignature = null
        if (current != null && current.hostId == currentUserId && current.status == MatchRoom.STATUS_WAITING) {
            viewModelScope.launch {
                repository.deleteHostRoomIfOwned(current.roomCode)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        roomObserverJob?.cancel()
    }

    private companion object {
        const val TAG = "MultiplayerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
