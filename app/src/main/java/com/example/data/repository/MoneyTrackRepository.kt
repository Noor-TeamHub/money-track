package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.backup.MoneyTrackBackup
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CurrencyOption
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.model.defaultStarterCategories
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class OwnerUserFullHistory(
    val profile: UserProfile,
    val transactions: List<Transaction>,
    val payments: List<Payment>,
    val personalTracks: List<PersonalTrack>,
    val budgets: List<Budget>,
    val categories: List<Category>,
    val settings: UserSettings,
)

class MoneyTrackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String): DocumentReference = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllRegisteredUsers(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveEpochMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePayments(userId: String): Flow<List<Payment>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/payments"
        emitAll(
            userDoc(userId).collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dueDay }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<Transaction>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/transactions"
        emitAll(
            userDoc(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Transaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateEpochMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalTracks(userId: String): Flow<List<PersonalTrack>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/personal_tracks"
        emitAll(
            userDoc(userId).collection("personal_tracks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PersonalTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<PersonalTrack> { it.done }.thenByDescending { it.savedCents })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCategories(userId: String): Flow<List<Category>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/categories"
        emitAll(
            userDoc(userId).collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBudgets(userId: String): Flow<List<Budget>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/budgets"
        emitAll(
            userDoc(userId).collection("budgets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Budget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/settings/${UserSettings.PREFERENCES_DOC_ID}"
        emitAll(
            userDoc(userId).collection("settings")
                .document(UserSettings.PREFERENCES_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialAccountDefaults(
        userId: String,
        email: String,
        displayName: String,
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = userDoc(uid)
            val userSnap = userRef.get().await()
            val cleanEmail = email.trim().take(120)
            val cleanName = displayName.trim().ifEmpty {
                cleanEmail.substringBefore("@").ifEmpty { "MoneyTrack User" }
            }.take(80)
            val nowMs = System.currentTimeMillis()

            if (!userSnap.exists()) {
                userRef.set(
                    userProfileCreateMap(
                        UserProfile(
                            email = cleanEmail,
                            displayName = cleanName,
                            banned = false,
                            banReason = "",
                            ownerNotes = "",
                            savingsGoalCents = 0L,
                            lastActiveEpochMs = nowMs,
                        )
                    )
                ).await()
            } else {
                val existing = userSnap.toObject(UserProfile::class.java)
                if (existing != null && !existing.banned) {
                    userRef.update(
                        mapOf(
                            "email" to cleanEmail.ifEmpty { existing.email },
                            "displayName" to cleanName.ifEmpty { existing.displayName },
                            "lastActiveEpochMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            val isBanned = userSnap.exists() && (userSnap.getBoolean("banned") == true)
            if (!isBanned) {
                val settingsSnap = userDoc(uid).collection("settings")
                    .document(UserSettings.PREFERENCES_DOC_ID)
                    .get()
                    .await()
                val categoriesSnap = userDoc(uid).collection("categories").limit(1).get().await()

                if (!settingsSnap.exists() && categoriesSnap.isEmpty) {
                    val batch = db.batch()
                    batch.set(
                        userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID),
                        settingsCreateMap(
                            UserSettings(
                                currencyCode = CurrencyOption.USD.code,
                                autoBackupReminderEnabled = true,
                                lastBackupEpochMs = 0L,
                                firstActivityEpochMs = nowMs,
                                reminderDaysInterval = 30L,
                            )
                        ),
                    )
                    defaultStarterCategories().forEach { cat ->
                        batch.set(
                            userDoc(uid).collection("categories").document(cat.id),
                            categoryCreateMap(cat),
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun syncUserProfileMetrics(
        userId: String,
        incomeCents: Long,
        expenseCents: Long,
        transactionCount: Int,
        paymentCount: Int,
        personalTrackCount: Int,
        personalSavedCents: Long,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = userDoc(uid).get().await()
            if (snap.exists() && snap.getBoolean("banned") != true) {
                userDoc(uid).update(
                    mapOf(
                        "totalIncomeCents" to incomeCents.coerceAtLeast(0L),
                        "totalExpenseCents" to expenseCents.coerceAtLeast(0L),
                        "transactionCount" to transactionCount.toLong().coerceAtLeast(0L),
                        "paymentCount" to paymentCount.toLong().coerceAtLeast(0L),
                        "personalTrackCount" to personalTrackCount.toLong().coerceAtLeast(0L),
                        "personalSavedCents" to personalSavedCents.coerceAtLeast(0L),
                        "lastActiveEpochMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSavingsGoal(userId: String, goalCents: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(goalCents >= 0L)
            userDoc(uid).update(
                mapOf(
                    "savingsGoalCents" to goalCents,
                    "lastActiveEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCategories(userId: String): Result<Unit> {
        val path = "users/$userId/categories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            defaultStarterCategories().forEach { cat ->
                batch.set(
                    userDoc(uid).collection("categories").document(cat.id),
                    categoryCreateMap(cat),
                )
            }
            val settingsRef = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
            if (!settingsRef.get().await().exists()) {
                batch.set(
                    settingsRef,
                    settingsCreateMap(UserSettings(firstActivityEpochMs = System.currentTimeMillis())),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePersonalTrack(userId: String, track: PersonalTrack, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || track.id.isBlank()) "pt_${UUID.randomUUID().toString().replace("-", "").take(16)}" else track.id
        val docPath = "users/$userId/personal_tracks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = track.title.trim()
            require(cleanTitle.length in 1..80) { "Track title must be 1 to 80 characters" }
            require(track.targetCents >= 0L) { "Target cannot be negative" }
            require(track.savedCents >= 0L) { "Saved amount cannot be negative" }
            val cleanNotes = track.notes.trim().take(300)

            val docRef = userDoc(uid).collection("personal_tracks").document(docId)
            if (isNew) {
                docRef.set(personalTrackCreateMap(track.copy(title = cleanTitle, notes = cleanNotes))).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "targetCents" to track.targetCents,
                        "savedCents" to track.savedCents,
                        "notes" to cleanNotes,
                        "done" to track.done,
                        "dueDateEpochMs" to track.dueDateEpochMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            ensureSettingsDocExists(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePersonalTrackDone(userId: String, trackId: String, done: Boolean): Result<Unit> {
        val docPath = "users/$userId/personal_tracks/$trackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("personal_tracks").document(trackId)
                .update(
                    mapOf(
                        "done" to done,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalTrack(userId: String, trackId: String): Result<Unit> {
        val docPath = "users/$userId/personal_tracks/$trackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("personal_tracks").document(trackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(userId: String, tx: Transaction, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || tx.id.isBlank()) "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}" else tx.id
        val docPath = "users/$userId/transactions/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = tx.title.trim()
            require(cleanTitle.length in 1..80) { "Title must be 1 to 80 characters" }
            require(tx.amountCents > 0L) { "Amount must be greater than zero" }
            require(tx.categoryId.isNotBlank()) { "Please select a category" }
            val cleanNotes = tx.notes.trim().take(300)

            val docRef = userDoc(uid).collection("transactions").document(docId)
            if (isNew) {
                docRef.set(transactionCreateMap(tx.copy(title = cleanTitle, notes = cleanNotes))).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "amountCents" to tx.amountCents,
                    "type" to tx.type,
                    "categoryId" to tx.categoryId,
                    "paymentMethod" to tx.paymentMethod,
                    "dateEpochMs" to tx.dateEpochMs,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!tx.linkedPaymentId.isNullOrBlank()) {
                    updateMap["linkedPaymentId"] = tx.linkedPaymentId
                }
                docRef.update(updateMap).await()
            }
            ensureSettingsDocExists(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(transactionId.isNotBlank()) { "Transaction ID required" }
            userDoc(uid).collection("transactions").document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePayment(userId: String, payment: Payment, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || payment.id.isBlank()) "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}" else payment.id
        val docPath = "users/$userId/payments/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = payment.title.trim()
            require(cleanTitle.length in 1..80) { "Payment title must be 1 to 80 characters" }
            require(payment.amountCents > 0L) { "Amount must be greater than zero" }
            require(payment.dueDay in 1L..31L) { "Due day must be between 1 and 31" }
            require(payment.categoryId.isNotBlank()) { "Please select a category" }
            val cleanNotes = payment.notes.trim().take(300)

            val docRef = userDoc(uid).collection("payments").document(docId)
            if (isNew) {
                docRef.set(paymentCreateMap(payment.copy(title = cleanTitle, notes = cleanNotes))).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "amountCents" to payment.amountCents,
                        "dueDay" to payment.dueDay,
                        "frequency" to payment.frequency,
                        "categoryId" to payment.categoryId,
                        "kind" to payment.kind,
                        "paid" to payment.paid,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            ensureSettingsDocExists(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePaymentPaid(userId: String, paymentId: String, paid: Boolean): Result<Unit> {
        val docPath = "users/$userId/payments/$paymentId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("payments").document(paymentId)
                .update(
                    mapOf(
                        "paid" to paid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(userId: String, paymentId: String): Result<Unit> {
        val docPath = "users/$userId/payments/$paymentId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("payments").document(paymentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(userId: String, category: Category, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || category.id.isBlank()) "cat_${UUID.randomUUID().toString().replace("-", "").take(16)}" else category.id
        val docPath = "users/$userId/categories/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = category.name.trim()
            require(cleanName.length in 1..40) { "Category name must be 1 to 40 characters" }

            val docRef = userDoc(uid).collection("categories").document(docId)
            if (isNew) {
                docRef.set(categoryCreateMap(category.copy(name = cleanName))).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "kind" to category.kind,
                        "iconKey" to category.iconKey,
                        "colorHex" to category.colorHex,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(userId: String, categoryId: String): Result<Unit> {
        val docPath = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBudget(userId: String, budget: Budget, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || budget.id.isBlank()) "bud_${UUID.randomUUID().toString().replace("-", "").take(16)}" else budget.id
        val docPath = "users/$userId/budgets/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(budget.limitCents > 0L) { "Budget limit must be greater than zero" }
            require(budget.categoryId.isNotBlank()) { "Please select a category" }
            require(budget.alertThresholdPct in 50L..100L) { "Alert threshold must be 50-100%" }

            val docRef = userDoc(uid).collection("budgets").document(docId)
            if (isNew) {
                docRef.set(budgetCreateMap(budget)).await()
            } else {
                docRef.update(
                    mapOf(
                        "categoryId" to budget.categoryId,
                        "limitCents" to budget.limitCents,
                        "period" to budget.period,
                        "alertThresholdPct" to budget.alertThresholdPct,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            ensureSettingsDocExists(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(userId: String, budgetId: String): Result<Unit> {
        val docPath = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("budgets").document(budgetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(userId: String, settings: UserSettings): Result<Unit> {
        val docPath = "users/$userId/settings/${UserSettings.PREFERENCES_DOC_ID}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "currencyCode" to settings.currencyCode,
                        "autoBackupReminderEnabled" to settings.autoBackupReminderEnabled,
                        "lastBackupEpochMs" to settings.lastBackupEpochMs,
                        "firstActivityEpochMs" to settings.firstActivityEpochMs,
                        "reminderDaysInterval" to settings.reminderDaysInterval,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(settingsCreateMap(settings)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordBackupCompleted(userId: String, timestampMs: Long): Result<Unit> {
        val docPath = "users/$userId/settings/${UserSettings.PREFERENCES_DOC_ID}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "lastBackupEpochMs" to timestampMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    settingsCreateMap(
                        UserSettings(
                            lastBackupEpochMs = timestampMs,
                            firstActivityEpochMs = timestampMs,
                        )
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replaceAllData(userId: String, backup: MoneyTrackBackup): Result<Unit> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val ops = mutableListOf<(WriteBatch) -> Unit>()

            val collectionsToClear = listOf("payments", "transactions", "personal_tracks", "categories", "budgets")
            for (col in collectionsToClear) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.forEach { doc ->
                    ops.add { batch -> batch.delete(doc.reference) }
                }
            }

            backup.categories.forEach { cat ->
                val ref = userDoc(uid).collection("categories").document(cat.id)
                val map = categoryCreateMap(cat)
                ops.add { batch -> batch.set(ref, map) }
            }
            backup.payments.forEach { pay ->
                val ref = userDoc(uid).collection("payments").document(pay.id)
                val map = paymentCreateMap(pay)
                ops.add { batch -> batch.set(ref, map) }
            }
            backup.transactions.forEach { tx ->
                val ref = userDoc(uid).collection("transactions").document(tx.id)
                val map = transactionCreateMap(tx)
                ops.add { batch -> batch.set(ref, map) }
            }
            backup.personalTracks.forEach { pt ->
                val ref = userDoc(uid).collection("personal_tracks").document(pt.id)
                val map = personalTrackCreateMap(pt)
                ops.add { batch -> batch.set(ref, map) }
            }
            backup.budgets.forEach { bud ->
                val ref = userDoc(uid).collection("budgets").document(bud.id)
                val map = budgetCreateMap(bud)
                ops.add { batch -> batch.set(ref, map) }
            }

            val settingsRef = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
            val settingsSnap = settingsRef.get().await()
            if (settingsSnap.exists()) {
                ops.add { batch ->
                    batch.update(
                        settingsRef,
                        mapOf(
                            "currencyCode" to backup.settings.currencyCode,
                            "autoBackupReminderEnabled" to backup.settings.autoBackupReminderEnabled,
                            "lastBackupEpochMs" to backup.settings.lastBackupEpochMs,
                            "firstActivityEpochMs" to backup.settings.firstActivityEpochMs,
                            "reminderDaysInterval" to backup.settings.reminderDaysInterval,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            } else {
                ops.add { batch -> batch.set(settingsRef, settingsCreateMap(backup.settings)) }
            }

            commitInBatches(ops)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllData(userId: String): Result<Unit> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ops = mutableListOf<(WriteBatch) -> Unit>()
            val collectionsToClear = listOf("payments", "transactions", "personal_tracks", "categories", "budgets")
            for (col in collectionsToClear) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.forEach { doc ->
                    ops.add { batch -> batch.delete(doc.reference) }
                }
            }
            val settingsRef = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
            if (settingsRef.get().await().exists()) {
                ops.add { batch -> batch.delete(settingsRef) }
            }
            commitInBatches(ops)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, basePath)
            Result.failure(e)
        }
    }

    // --- OWNER / ADMIN BACKEND OPERATIONS ---

    suspend fun ownerSetUserBanned(
        targetUserId: String,
        banned: Boolean,
        banReason: String,
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target User ID is required" }
            val cleanReason = if (banned) banReason.trim().take(200) else ""
            userDoc(targetUserId).update(
                mapOf(
                    "banned" to banned,
                    "banReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerSetupUserData(
        targetUserId: String,
        email: String,
        displayName: String,
        savingsGoalCents: Long,
        ownerNotes: String,
        seedCategoriesIfMissing: Boolean,
    ): Result<Unit> {
        val cleanUid = targetUserId.trim()
        val path = "users/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "User ID must contain only letters, digits, _ or -"
            }
            require(savingsGoalCents >= 0L) { "Savings goal cannot be negative" }
            val cleanEmail = email.trim().take(120)
            val cleanName = displayName.trim().take(80)
            val cleanNotes = ownerNotes.trim().take(300)

            val ref = userDoc(cleanUid)
            val snap = ref.get().await()
            val nowMs = System.currentTimeMillis()
            if (!snap.exists()) {
                ref.set(
                    userProfileCreateMap(
                        UserProfile(
                            email = cleanEmail,
                            displayName = cleanName,
                            banned = false,
                            banReason = "",
                            ownerNotes = cleanNotes,
                            savingsGoalCents = savingsGoalCents,
                            lastActiveEpochMs = nowMs,
                        )
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "savingsGoalCents" to savingsGoalCents,
                        "ownerNotes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (seedCategoriesIfMissing) {
                val catSnap = ref.collection("categories").limit(1).get().await()
                val settingsRef = ref.collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
                val settingsSnap = settingsRef.get().await()
                val batch = db.batch()
                var hasWrites = false
                if (catSnap.isEmpty) {
                    defaultStarterCategories().forEach { cat ->
                        batch.set(ref.collection("categories").document(cat.id), categoryCreateMap(cat))
                    }
                    hasWrites = true
                }
                if (!settingsSnap.exists()) {
                    batch.set(settingsRef, settingsCreateMap(UserSettings(firstActivityEpochMs = nowMs)))
                    hasWrites = true
                }
                if (hasWrites) batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerFetchUserFullHistory(targetUserId: String): Result<OwnerUserFullHistory> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val ref = userDoc(targetUserId)
            val profile = ref.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = targetUserId)

            val txList = ref.collection("transactions").get().await()
                .toObjects(Transaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.dateEpochMs }

            val paymentList = ref.collection("payments").get().await()
                .toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.dueDay }

            val trackList = ref.collection("personal_tracks").get().await()
                .toObjects(PersonalTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<PersonalTrack> { it.done }.thenByDescending { it.savedCents })

            val budgetList = ref.collection("budgets").get().await()
                .toObjects(Budget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val categoryList = ref.collection("categories").get().await()
                .toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }

            val settings = ref.collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
                .get().await()
                .toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserSettings()

            Result.success(
                OwnerUserFullHistory(
                    profile = profile,
                    transactions = txList,
                    payments = paymentList,
                    personalTracks = trackList,
                    budgets = budgetList,
                    categories = categoryList,
                    settings = settings,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ownerAddTransactionForUser(targetUserId: String, tx: Transaction): Result<Unit> {
        val docId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$targetUserId/transactions/$docId"
        return try {
            requireUserId()
            val cleanTitle = tx.title.trim()
            require(cleanTitle.length in 1..80)
            require(tx.amountCents > 0L)
            val catId = tx.categoryId.ifBlank { "cat_salary" }
            userDoc(targetUserId).collection("transactions").document(docId)
                .set(transactionCreateMap(tx.copy(title = cleanTitle, categoryId = catId)))
                .await()
            val isIncome = tx.type == EntryKind.INCOME.name
            userDoc(targetUserId).update(
                mapOf(
                    if (isIncome) "totalIncomeCents" to FieldValue.increment(tx.amountCents)
                    else "totalExpenseCents" to FieldValue.increment(tx.amountCents),
                    "transactionCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun commitInBatches(ops: List<(WriteBatch) -> Unit>) {
        if (ops.isEmpty()) return
        ops.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private suspend fun ensureSettingsDocExists(uid: String) {
        val ref = userDoc(uid).collection("settings").document(UserSettings.PREFERENCES_DOC_ID)
        if (!ref.get().await().exists()) {
            ref.set(
                settingsCreateMap(
                    UserSettings(firstActivityEpochMs = System.currentTimeMillis())
                )
            ).await()
        }
    }

    private fun userProfileCreateMap(u: UserProfile): Map<String, Any> = mapOf(
        "email" to u.email,
        "displayName" to u.displayName,
        "banned" to u.banned,
        "banReason" to u.banReason,
        "ownerNotes" to u.ownerNotes,
        "savingsGoalCents" to u.savingsGoalCents,
        "totalIncomeCents" to u.totalIncomeCents,
        "totalExpenseCents" to u.totalExpenseCents,
        "transactionCount" to u.transactionCount,
        "paymentCount" to u.paymentCount,
        "personalTrackCount" to u.personalTrackCount,
        "personalSavedCents" to u.personalSavedCents,
        "lastActiveEpochMs" to u.lastActiveEpochMs,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun personalTrackCreateMap(pt: PersonalTrack): Map<String, Any> = mapOf(
        "title" to pt.title,
        "targetCents" to pt.targetCents,
        "savedCents" to pt.savedCents,
        "notes" to pt.notes,
        "done" to pt.done,
        "dueDateEpochMs" to pt.dueDateEpochMs,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun paymentCreateMap(p: Payment): Map<String, Any> = mapOf(
        "title" to p.title,
        "amountCents" to p.amountCents,
        "dueDay" to p.dueDay,
        "frequency" to p.frequency,
        "categoryId" to p.categoryId,
        "kind" to p.kind,
        "paid" to p.paid,
        "notes" to p.notes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun transactionCreateMap(tx: Transaction): Map<String, Any> = mapOf(
        "title" to tx.title,
        "amountCents" to tx.amountCents,
        "type" to tx.type,
        "categoryId" to tx.categoryId,
        "paymentMethod" to tx.paymentMethod,
        "dateEpochMs" to tx.dateEpochMs,
        "notes" to tx.notes,
        "linkedPaymentId" to tx.linkedPaymentId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.mapValues { it.value!! }

    private fun categoryCreateMap(c: Category): Map<String, Any> = mapOf(
        "name" to c.name,
        "kind" to c.kind,
        "iconKey" to c.iconKey,
        "colorHex" to c.colorHex,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun budgetCreateMap(b: Budget): Map<String, Any> = mapOf(
        "categoryId" to b.categoryId,
        "limitCents" to b.limitCents,
        "period" to b.period,
        "alertThresholdPct" to b.alertThresholdPct,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun settingsCreateMap(s: UserSettings): Map<String, Any> = mapOf(
        "currencyCode" to s.currencyCode,
        "autoBackupReminderEnabled" to s.autoBackupReminderEnabled,
        "lastBackupEpochMs" to s.lastBackupEpochMs,
        "firstActivityEpochMs" to s.firstActivityEpochMs,
        "reminderDaysInterval" to s.reminderDaysInterval,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
