package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.CloudSyncRepository
import com.example.model.CloudProfileSnapshot
import com.example.model.LeaderboardBoardType
import com.example.model.LeaderboardEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Success(val syncedAtMillis: Long) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

sealed interface LeaderboardUiState {
    data object SignedOut : LeaderboardUiState
    data object Loading : LeaderboardUiState
    data class Success(val entries: List<LeaderboardEntry>) : LeaderboardUiState
    data class Error(val message: String) : LeaderboardUiState
}

class CloudSyncViewModel(
    private val repository: CloudSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _syncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val syncState: StateFlow<CloudSyncUiState> = _syncState.asStateFlow()

    private val _selectedBoard = MutableStateFlow(LeaderboardBoardType.SURVIVAL_BEST)
    val selectedBoard: StateFlow<LeaderboardBoardType> = _selectedBoard.asStateFlow()

    private val _leaderboardState = MutableStateFlow<LeaderboardUiState>(LeaderboardUiState.Loading)
    val leaderboardState: StateFlow<LeaderboardUiState> = _leaderboardState.asStateFlow()

    init {
        if (currentUserId.isNotBlank()) {
            loadBoard(_selectedBoard.value)
        } else {
            _leaderboardState.value = LeaderboardUiState.SignedOut
        }
    }

    fun selectBoard(board: LeaderboardBoardType) {
        _selectedBoard.value = board
        loadBoard(board)
    }

    fun loadBoard(board: LeaderboardBoardType = _selectedBoard.value) {
        if (currentUserId.isBlank()) {
            _leaderboardState.value = LeaderboardUiState.SignedOut
            return
        }
        viewModelScope.launch {
            _leaderboardState.value = LeaderboardUiState.Loading
            repository.fetchLeaderboard(board)
                .onSuccess { entries ->
                    _leaderboardState.value = LeaderboardUiState.Success(entries)
                }
                .onFailure { error ->
                    _leaderboardState.value = LeaderboardUiState.Error(
                        error.localizedMessage ?: "Failed to load leaderboard."
                    )
                }
        }
    }

    fun syncNow(
        localSnapshot: CloudProfileSnapshot,
        onMerged: suspend (CloudProfileSnapshot) -> Unit
    ) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            _syncState.value = CloudSyncUiState.Syncing
            repository.syncAndMergeProfile(localSnapshot)
                .onSuccess { merged ->
                    onMerged(merged)
                    _syncState.value = CloudSyncUiState.Success(System.currentTimeMillis())
                    loadBoard(_selectedBoard.value)
                }
                .onFailure { error ->
                    _syncState.value = CloudSyncUiState.Error(
                        error.localizedMessage ?: "Cloud sync failed."
                    )
                }
        }
    }
}
