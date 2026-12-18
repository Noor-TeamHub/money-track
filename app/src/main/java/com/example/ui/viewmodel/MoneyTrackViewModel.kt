package com.example.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupParseResult
import com.example.data.backup.BackupPreview
import com.example.data.backup.MoneyTrackBackup
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.repository.MoneyTrackRepository
import com.example.ui.util.FormatUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

sealed interface RestoreFlowState {
    data object Idle : RestoreFlowState
    data object Parsing : RestoreFlowState
    data class PreviewConfirm(
        val backup: MoneyTrackBackup,
        val preview: BackupPreview,
    ) : RestoreFlowState
    data class ValidationError(val message: String) : RestoreFlowState
    data object Restoring : RestoreFlowState
}

enum class DeleteAllStage {
    NONE,
    ASK_BACKUP_FIRST,
    CONFIRM_PERMANENT_DELETE,
    BACKUP_DONE_CONFIRM_DELETE,
}

data class MoneyTrackUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val userProfile: UserProfile? = null,
    val isBanned: Boolean = false,
    val banReason: String = "",
    val savingsGoalCents: Long = 0L,
    val payments: List<Payment> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val personalTracks: List<PersonalTrack> = emptyList(),
    val personalSavedCents: Long = 0L,
    val categories: List<Category> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val hasSettingsDoc: Boolean = false,
    val showAutoBackupBanner: Boolean = false,
    val daysSinceLastBackup: Long? = null,
    val totalIncomeCents: Long = 0L,
    val totalExpenseCents: Long = 0L,
    val upcomingPaymentsCents: Long = 0L,
)

class MoneyTrackViewModel(
    private val repository: MoneyTrackRepository,
    private val currentUserId: String,
    private val userEmail: String = "",
    private val userDisplayName: String = "",
) : ViewModel() {

    private val _dismissedBanner = MutableStateFlow(false)
    private val _restoreState = MutableStateFlow<RestoreFlowState>(RestoreFlowState.Idle)
    val restoreState: StateFlow<RestoreFlowState> = _restoreState.asStateFlow()

    private val _deleteStage = MutableStateFlow(DeleteAllStage.NONE)
    val deleteStage: StateFlow<DeleteAllStage> = _deleteStage.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val _pendingDeleteAfterBackup = MutableStateFlow(false)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _notificationEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val notificationEvents = _notificationEvents.asSharedFlow()

    val uiState: StateFlow<MoneyTrackUiState> = combine(
        repository.observePayments(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observePersonalTracks(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeBudgets(currentUserId),
        repository.observeSettings(currentUserId),
        repository.observeUserProfile(currentUserId),
        _dismissedBanner,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val payments = arr[0] as List<Payment>
        @Suppress("UNCHECKED_CAST")
        val transactions = arr[1] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val personalTracks = arr[2] as List<PersonalTrack>
        @Suppress("UNCHECKED_CAST")
        val categories = arr[3] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val budgets = arr[4] as List<Budget>
        val settingsDoc = arr[5] as UserSettings?
        val userProfile = arr[6] as UserProfile?
        val dismissedBanner = arr[7] as Boolean

        val settings = settingsDoc ?: UserSettings()
        val nowMs = System.currentTimeMillis()
        val intervalDays = settings.reminderDaysInterval.coerceIn(7L, 90L)
        val daysSinceBackup = if (settings.lastBackupEpochMs > 0L) {
            FormatUtils.daysSince(settings.lastBackupEpochMs, nowMs)
        } else null

        val hasAnyUserData = payments.isNotEmpty() ||
            transactions.isNotEmpty() ||
            personalTracks.isNotEmpty() ||
            budgets.isNotEmpty()
        val daysSinceFirstActivity = if (settings.firstActivityEpochMs > 0L) {
            FormatUtils.daysSince(settings.firstActivityEpochMs, nowMs)
        } else 0L

        val overdueBackup = if (settings.lastBackupEpochMs > 0L) {
            (daysSinceBackup ?: 0L) >= intervalDays
        } else {
            hasAnyUserData || daysSinceFirstActivity >= intervalDays
        }

        val showBanner = settings.autoBackupReminderEnabled && overdueBackup && !dismissedBanner

        val incomeCents = transactions
            .filter { it.type == EntryKind.INCOME.name }
            .sumOf { it.amountCents }
        val expenseCents = transactions
            .filter { it.type == EntryKind.EXPENSE.name }
            .sumOf { it.amountCents }
        val upcomingBills = payments
            .filter { !it.paid && it.kind == EntryKind.EXPENSE.name }
            .sumOf { it.amountCents }
        val personalSaved = personalTracks.sumOf { it.savedCents }

        MoneyTrackUiState(
            isLoading = false,
            errorMessage = null,
            userProfile = userProfile,
            isBanned = userProfile?.banned == true,
            banReason = userProfile?.banReason.orEmpty(),
            savingsGoalCents = userProfile?.savingsGoalCents ?: 0L,
            payments = payments,
            transactions = transactions,
            personalTracks = personalTracks,
            personalSavedCents = personalSaved,
            categories = categories,
            budgets = budgets,
            settings = settings,
            hasSettingsDoc = settingsDoc != null,
            showAutoBackupBanner = showBanner,
            daysSinceLastBackup = daysSinceBackup,
            totalIncomeCents = incomeCents,
            totalExpenseCents = expenseCents,
            upcomingPaymentsCents = upcomingBills,
        )
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing MoneyTrack data", rootError)
            emit(
                MoneyTrackUiState(
                    isLoading = false,
                    errorMessage = rootError.localizedMessage ?: "Failed to load MoneyTrack data",
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MoneyTrackUiState(isLoading = true),
        )

    init {
        viewModelScope.launch {
            repository.ensureInitialAccountDefaults(
                userId = currentUserId,
                email = userEmail,
                displayName = userDisplayName,
            )
        }
        viewModelScope.launch {
            uiState.collect { state ->
                val profile = state.userProfile
                if (!state.isLoading && !state.isBanned && profile != null) {
                    val metricsChanged = profile.totalIncomeCents != state.totalIncomeCents ||
                        profile.totalExpenseCents != state.totalExpenseCents ||
                        profile.transactionCount != state.transactions.size.toLong() ||
                        profile.paymentCount != state.payments.size.toLong() ||
                        profile.personalTrackCount != state.personalTracks.size.toLong() ||
                        profile.personalSavedCents != state.personalSavedCents
                    if (metricsChanged) {
                        repository.syncUserProfileMetrics(
                            userId = currentUserId,
                            incomeCents = state.totalIncomeCents,
                            expenseCents = state.totalExpenseCents,
                            transactionCount = state.transactions.size,
                            paymentCount = state.payments.size,
                            personalTrackCount = state.personalTracks.size,
                            personalSavedCents = state.personalSavedCents,
                        )
                    }
                }
            }
        }
    }

    fun verifyOwnerPasscode(input: String): Boolean {
        val expectedHex = BuildConfig.OWNER_PASSCODE_SHA256.trim().lowercase()
        if (expectedHex.isEmpty()) return false
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val actualHex = digest.joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(
            actualHex.toByteArray(Charsets.UTF_8),
            expectedHex.toByteArray(Charsets.UTF_8),
        )
    }

    fun dismissBackupReminderBanner() {
        _dismissedBanner.value = true
    }

    fun saveTransaction(tx: Transaction, isNew: Boolean) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.saveTransaction(currentUserId, tx, isNew)
            _isBusyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (isNew) "Transaction added" else "Transaction updated")
                if (isNew) {
                    _notificationEvents.tryEmit("Money track saved: ${tx.title}")
                }
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save transaction")
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(currentUserId, id)
                .onSuccess { _snackbarEvents.tryEmit("Transaction deleted") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Delete failed") }
        }
    }

    fun savePayment(payment: Payment, isNew: Boolean) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.savePayment(currentUserId, payment, isNew)
            _isBusyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (isNew) "Scheduled payment added" else "Payment updated")
                if (isNew) {
                    _notificationEvents.tryEmit("Money track scheduled: ${payment.title}")
                }
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save payment")
            }
        }
    }

    fun togglePaymentPaid(payment: Payment) {
        val nextPaid = !payment.paid
        viewModelScope.launch {
            repository.togglePaymentPaid(currentUserId, payment.id, nextPaid)
                .onSuccess {
                    if (nextPaid) {
                        _notificationEvents.tryEmit("Payment task done: ${payment.title}")
                    }
                }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update payment status") }
        }
    }

    fun deletePayment(id: String) {
        viewModelScope.launch {
            repository.deletePayment(currentUserId, id)
                .onSuccess { _snackbarEvents.tryEmit("Payment removed") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Delete failed") }
        }
    }

    fun savePersonalTrack(track: PersonalTrack, isNew: Boolean) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val result = repository.savePersonalTrack(currentUserId, track, isNew)
            _isBusyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (isNew) "Personal track created" else "Personal track updated")
                if (isNew) {
                    _notificationEvents.tryEmit("Personal track created: ${track.title}")
                } else if (track.done) {
                    _notificationEvents.tryEmit("Personal task done: ${track.title}")
                }
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save personal track")
            }
        }
    }

    fun togglePersonalTrackDone(track: PersonalTrack) {
        val nextDone = !track.done
        viewModelScope.launch {
            repository.togglePersonalTrackDone(currentUserId, track.id, nextDone)
                .onSuccess {
                    if (nextDone) {
                        _snackbarEvents.tryEmit("Completed: ${track.title}")
                        _notificationEvents.tryEmit("Personal track done: ${track.title}")
                    }
                }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update track") }
        }
    }

    fun deletePersonalTrack(id: String) {
        viewModelScope.launch {
            repository.deletePersonalTrack(currentUserId, id)
                .onSuccess { _snackbarEvents.tryEmit("Personal track deleted") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Delete failed") }
        }
    }

    fun updateSavingsGoal(goalCents: Long) {
        viewModelScope.launch {
            repository.updateSavingsGoal(currentUserId, goalCents)
                .onSuccess {
                    _snackbarEvents.tryEmit("Savings goal updated")
                    _notificationEvents.tryEmit("Savings goal updated")
                }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to update savings goal") }
        }
    }

    fun saveCategory(category: Category, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveCategory(currentUserId, category, isNew)
                .onSuccess { _snackbarEvents.tryEmit(if (isNew) "Category created" else "Category updated") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save category") }
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(currentUserId, id)
                .onSuccess { _snackbarEvents.tryEmit("Category deleted") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Delete failed") }
        }
    }

    fun seedStarterCategories() {
        viewModelScope.launch {
            repository.seedStarterCategories(currentUserId)
                .onSuccess { _snackbarEvents.tryEmit("Starter categories added") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to add categories") }
        }
    }

    fun saveBudget(budget: Budget, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveBudget(currentUserId, budget, isNew)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (isNew) "Budget created" else "Budget updated")
                    if (isNew) {
                        _notificationEvents.tryEmit("Budget money track added")
                    }
                }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save budget") }
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(currentUserId, id)
                .onSuccess { _snackbarEvents.tryEmit("Budget deleted") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Delete failed") }
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(currentUserId, current.copy(currencyCode = code))
                .onSuccess { _snackbarEvents.tryEmit("Currency set to $code") }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to update currency") }
        }
    }

    fun setAutoBackupReminder(enabled: Boolean) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(currentUserId, current.copy(autoBackupReminderEnabled = enabled))
                .onSuccess {
                    if (enabled) _dismissedBanner.value = false
                    _snackbarEvents.tryEmit(
                        if (enabled) "30-day backup reminder enabled" else "30-day backup reminder paused"
                    )
                }
                .onFailure { e -> _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to update setting") }
        }
    }

    fun writeJsonBackupToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val nowMs = System.currentTimeMillis()
            val state = uiState.value
            val updatedSettings = state.settings.copy(lastBackupEpochMs = nowMs)
            val json = BackupManager.serializeBackupJson(
                payments = state.payments,
                transactions = state.transactions,
                personalTracks = state.personalTracks,
                categories = state.categories,
                budgets = state.budgets,
                settings = updatedSettings,
                exportedAtEpochMs = nowMs,
            )

            val writeResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open destination file for writing")
                }
            }

            if (writeResult.isSuccess) {
                repository.recordBackupCompleted(currentUserId, nowMs)
                _dismissedBanner.value = false
                _isBusyAction.value = false
                val fileName = BackupManager.buildBackupFileName(nowMs)
                _snackbarEvents.tryEmit("Backup saved: $fileName")
                if (_pendingDeleteAfterBackup.value) {
                    _pendingDeleteAfterBackup.value = false
                    _deleteStage.value = DeleteAllStage.BACKUP_DONE_CONFIRM_DELETE
                }
            } else {
                _isBusyAction.value = false
                _pendingDeleteAfterBackup.value = false
                _snackbarEvents.tryEmit(
                    writeResult.exceptionOrNull()?.localizedMessage ?: "Failed to write backup file"
                )
            }
        }
    }

    fun writeCsvExportToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusyAction.value = true
            val state = uiState.value
            val csv = BackupManager.generateCsvExport(
                transactions = state.transactions,
                payments = state.payments,
                categories = state.categories,
                currencyCode = state.settings.currencyCode,
            )
            val writeResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open CSV destination")
                }
            }
            _isBusyAction.value = false
            writeResult.onSuccess {
                _snackbarEvents.tryEmit("CSV export saved (${state.transactions.size} transactions, ${state.payments.size} payments)")
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to export CSV")
            }
        }
    }

    fun inspectRestoreUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _restoreState.value = RestoreFlowState.Parsing
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read the selected file")
                }
            }
            readResult.onFailure { e ->
                _restoreState.value = RestoreFlowState.ValidationError(
                    e.localizedMessage ?: "Could not open the selected backup file."
                )
                return@launch
            }

            val rawText = readResult.getOrThrow()
            when (val parsed = BackupManager.parseAndValidateBackupJson(rawText)) {
                is BackupParseResult.Invalid -> {
                    _restoreState.value = RestoreFlowState.ValidationError(parsed.errorMessage)
                }
                is BackupParseResult.Valid -> {
                    _restoreState.value = RestoreFlowState.PreviewConfirm(
                        backup = parsed.backup,
                        preview = parsed.preview,
                    )
                }
            }
        }
    }

    fun confirmRestore() {
        val current = _restoreState.value as? RestoreFlowState.PreviewConfirm ?: return
        viewModelScope.launch {
            _restoreState.value = RestoreFlowState.Restoring
            val result = repository.replaceAllData(currentUserId, current.backup)
            _restoreState.value = RestoreFlowState.Idle
            _dismissedBanner.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    "Restored ${current.preview.paymentCount} payments and ${current.preview.transactionCount} transactions"
                )
            }.onFailure { e ->
                _restoreState.value = RestoreFlowState.ValidationError(
                    "Restore failed while saving data: ${e.localizedMessage ?: "unknown error"}"
                )
            }
        }
    }

    fun dismissRestoreDialog() {
        _restoreState.value = RestoreFlowState.Idle
    }

    fun startDeleteAllFlow() {
        _pendingDeleteAfterBackup.value = false
        _deleteStage.value = DeleteAllStage.ASK_BACKUP_FIRST
    }

    fun markPendingDeleteAfterBackup() {
        _pendingDeleteAfterBackup.value = true
        _deleteStage.value = DeleteAllStage.NONE
    }

    fun cancelPendingDeleteAfterBackup() {
        _pendingDeleteAfterBackup.value = false
    }

    fun proceedToConfirmPermanentDelete() {
        _deleteStage.value = DeleteAllStage.CONFIRM_PERMANENT_DELETE
    }

    fun dismissDeleteDialog() {
        _pendingDeleteAfterBackup.value = false
        _deleteStage.value = DeleteAllStage.NONE
    }

    fun executeDeleteAllData() {
        viewModelScope.launch {
            _deleteStage.value = DeleteAllStage.NONE
            _isBusyAction.value = true
            val result = repository.deleteAllData(currentUserId)
            _isBusyAction.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("All MoneyTrack data deleted")
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to delete all data")
            }
        }
    }

    private companion object {
        const val TAG = "MoneyTrackVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
