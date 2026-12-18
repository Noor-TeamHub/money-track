package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Transaction
import com.example.data.model.UserProfile
import com.example.data.repository.MoneyTrackRepository
import com.example.data.repository.OwnerUserFullHistory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface OwnerUsersState {
    data object Loading : OwnerUsersState
    data class Success(val users: List<UserProfile>) : OwnerUsersState
    data class Error(val message: String) : OwnerUsersState
}

class OwnerViewModel(
    private val repository: MoneyTrackRepository,
) : ViewModel() {

    val usersState: StateFlow<OwnerUsersState> = repository.observeAllRegisteredUsers()
        .map<List<UserProfile>, OwnerUsersState> { users -> OwnerUsersState.Success(users) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Failed to load registered users", root)
            emit(OwnerUsersState.Error(root.localizedMessage ?: "Permission denied or unable to load users"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = OwnerUsersState.Loading,
        )

    private val _selectedUserHistory = MutableStateFlow<OwnerUserFullHistory?>(null)
    val selectedUserHistory: StateFlow<OwnerUserFullHistory?> = _selectedUserHistory.asStateFlow()

    private val _isLoadingHistory = MutableStateFlow(false)
    val isLoadingHistory: StateFlow<Boolean> = _isLoadingHistory.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    fun setupUser(
        targetUserId: String,
        email: String,
        displayName: String,
        savingsGoalCents: Long,
        ownerNotes: String,
        seedCategories: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.ownerSetupUserData(
                targetUserId = targetUserId,
                email = email,
                displayName = displayName,
                savingsGoalCents = savingsGoalCents,
                ownerNotes = ownerNotes,
                seedCategoriesIfMissing = seedCategories,
            )
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("User data saved for $targetUserId")
                if (_selectedUserHistory.value?.profile?.id == targetUserId.trim()) {
                    loadUserHistory(targetUserId.trim())
                }
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to set up user data")
            }
        }
    }

    fun setUserBanned(
        targetUserId: String,
        banned: Boolean,
        reason: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.ownerSetUserBanned(targetUserId, banned, reason)
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(if (banned) "User banned" else "User unbanned")
                if (_selectedUserHistory.value?.profile?.id == targetUserId) {
                    loadUserHistory(targetUserId)
                }
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to update user ban status")
            }
        }
    }

    fun loadUserHistory(targetUserId: String) {
        viewModelScope.launch {
            _isLoadingHistory.value = true
            val res = repository.ownerFetchUserFullHistory(targetUserId)
            _isLoadingHistory.value = false
            res.onSuccess { history ->
                _selectedUserHistory.value = history
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to load user money history")
            }
        }
    }

    fun clearSelectedUserHistory() {
        _selectedUserHistory.value = null
    }

    fun addTransactionForUser(targetUserId: String, tx: Transaction) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.ownerAddTransactionForUser(targetUserId, tx)
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Added money entry for user")
                loadUserHistory(targetUserId)
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to add transaction for user")
            }
        }
    }

    private companion object {
        const val TAG = "OwnerViewModel"
    }
}
