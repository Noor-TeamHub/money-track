package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EntryKind(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income");

    companion object {
        fun fromRaw(raw: String?): EntryKind =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class PaymentFrequency(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    YEARLY("Yearly"),
    ONE_TIME("One-time");

    companion object {
        fun fromRaw(raw: String?): PaymentFrequency =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class PaymentMethod(val label: String) {
    CARD("Card"),
    CASH("Cash"),
    BANK("Bank"),
    TRANSFER("Transfer"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CARD
    }
}

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly");

    companion object {
        fun fromRaw(raw: String?): BudgetPeriod =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class CurrencyOption(val code: String, val symbol: String, val displayName: String) {
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)"),
    CAD("CAD", "C$", "Canadian Dollar (C$)"),
    AUD("AUD", "A$", "Australian Dollar (A$)"),
    INR("INR", "₹", "Indian Rupee (₹)"),
    JPY("JPY", "¥", "Japanese Yen (¥)");

    companion object {
        fun fromCode(code: String?): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: USD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val banned: Boolean = false,
    val banReason: String = "",
    val ownerNotes: String = "",
    val savingsGoalCents: Long = 0L,
    val totalIncomeCents: Long = 0L,
    val totalExpenseCents: Long = 0L,
    val transactionCount: Long = 0L,
    val paymentCount: Long = 0L,
    val personalTrackCount: Long = 0L,
    val personalSavedCents: Long = 0L,
    val lastActiveEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PersonalTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val targetCents: Long = 0L,
    val savedCents: Long = 0L,
    val notes: String = "",
    val done: Boolean = false,
    val dueDateEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val title: String = "",
    val amountCents: Long = 0L,
    val dueDay: Long = 1L,
    val frequency: String = PaymentFrequency.MONTHLY.name,
    val categoryId: String = "",
    val kind: String = EntryKind.EXPENSE.name,
    val paid: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Transaction(
    @DocumentId val id: String = "",
    val title: String = "",
    val amountCents: Long = 0L,
    val type: String = EntryKind.EXPENSE.name,
    val categoryId: String = "",
    val paymentMethod: String = PaymentMethod.CARD.name,
    val dateEpochMs: Long = 0L,
    val notes: String = "",
    val linkedPaymentId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val kind: String = EntryKind.EXPENSE.name,
    val iconKey: String = "other",
    val colorHex: String = "#0E4839",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Budget(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val limitCents: Long = 0L,
    val period: String = BudgetPeriod.MONTHLY.name,
    val alertThresholdPct: Long = 80L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = PREFERENCES_DOC_ID,
    val currencyCode: String = CurrencyOption.USD.code,
    val autoBackupReminderEnabled: Boolean = true,
    val lastBackupEpochMs: Long = 0L,
    val firstActivityEpochMs: Long = 0L,
    val reminderDaysInterval: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val PREFERENCES_DOC_ID = "preferences"
    }
}

fun defaultStarterCategories(): List<Category> = listOf(
    Category(id = "cat_housing", name = "Housing", kind = EntryKind.EXPENSE.name, iconKey = "housing", colorHex = "#0E4839"),
    Category(id = "cat_groceries", name = "Groceries", kind = EntryKind.EXPENSE.name, iconKey = "groceries", colorHex = "#2D6A5B"),
    Category(id = "cat_dining", name = "Dining", kind = EntryKind.EXPENSE.name, iconKey = "dining", colorHex = "#8E5F00"),
    Category(id = "cat_transport", name = "Transport", kind = EntryKind.EXPENSE.name, iconKey = "transport", colorHex = "#2F5D8A"),
    Category(id = "cat_utilities", name = "Utilities", kind = EntryKind.EXPENSE.name, iconKey = "utilities", colorHex = "#6B4E8A"),
    Category(id = "cat_health", name = "Health", kind = EntryKind.EXPENSE.name, iconKey = "health", colorHex = "#B34B3C"),
    Category(id = "cat_salary", name = "Salary", kind = EntryKind.INCOME.name, iconKey = "salary", colorHex = "#13734D"),
    Category(id = "cat_freelance", name = "Freelance", kind = EntryKind.INCOME.name, iconKey = "other", colorHex = "#1C7C6B"),
)
