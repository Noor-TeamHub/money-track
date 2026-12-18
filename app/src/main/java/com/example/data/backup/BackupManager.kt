package com.example.data.backup

import com.example.data.model.Budget
import com.example.data.model.BudgetPeriod
import com.example.data.model.Category
import com.example.data.model.CurrencyOption
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PaymentFrequency
import com.example.data.model.PaymentMethod
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.data.model.UserSettings
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MoneyTrackBackup(
    val schemaVersion: Int,
    val exportedAtEpochMs: Long,
    val payments: List<Payment>,
    val transactions: List<Transaction>,
    val personalTracks: List<PersonalTrack>,
    val categories: List<Category>,
    val budgets: List<Budget>,
    val settings: UserSettings,
)

data class BackupPreview(
    val paymentCount: Int,
    val transactionCount: Int,
    val personalTrackCount: Int,
    val categoryCount: Int,
    val budgetCount: Int,
    val exportedAtEpochMs: Long,
    val currencyCode: String,
)

sealed interface BackupParseResult {
    data class Valid(
        val backup: MoneyTrackBackup,
        val preview: BackupPreview,
    ) : BackupParseResult

    data class Invalid(val errorMessage: String) : BackupParseResult
}

object BackupManager {

    const val CURRENT_SCHEMA_VERSION = 1
    private const val APP_SIGNATURE = "MoneyTrack"
    private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    private const val MAX_AMOUNT_CENTS = 100_000_000_000L
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6,8}$")

    fun buildBackupFileName(epochMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return "MoneyTrack-backup-${formatter.format(Date(epochMs))}.json"
    }

    fun buildCsvFileName(epochMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return "MoneyTrack-export-${formatter.format(Date(epochMs))}.csv"
    }

    fun serializeBackupJson(
        payments: List<Payment>,
        transactions: List<Transaction>,
        personalTracks: List<PersonalTrack> = emptyList(),
        categories: List<Category>,
        budgets: List<Budget>,
        settings: UserSettings,
        exportedAtEpochMs: Long = System.currentTimeMillis(),
    ): String {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)

        val paymentsArr = JSONArray().apply {
            payments.forEach { p ->
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("amountCents", p.amountCents)
                        put("dueDay", p.dueDay)
                        put("frequency", p.frequency)
                        put("categoryId", p.categoryId)
                        put("kind", p.kind)
                        put("paid", p.paid)
                        put("notes", p.notes)
                    }
                )
            }
        }

        val transactionsArr = JSONArray().apply {
            transactions.forEach { tx ->
                put(
                    JSONObject().apply {
                        put("id", tx.id)
                        put("title", tx.title)
                        put("amountCents", tx.amountCents)
                        put("type", tx.type)
                        put("categoryId", tx.categoryId)
                        put("paymentMethod", tx.paymentMethod)
                        put("dateEpochMs", tx.dateEpochMs)
                        put("notes", tx.notes)
                        if (!tx.linkedPaymentId.isNullOrBlank()) {
                            put("linkedPaymentId", tx.linkedPaymentId)
                        }
                    }
                )
            }
        }

        val personalTracksArr = JSONArray().apply {
            personalTracks.forEach { pt ->
                put(
                    JSONObject().apply {
                        put("id", pt.id)
                        put("title", pt.title)
                        put("targetCents", pt.targetCents)
                        put("savedCents", pt.savedCents)
                        put("notes", pt.notes)
                        put("done", pt.done)
                        put("dueDateEpochMs", pt.dueDateEpochMs)
                    }
                )
            }
        }

        val categoriesArr = JSONArray().apply {
            categories.forEach { c ->
                put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("kind", c.kind)
                        put("iconKey", c.iconKey)
                        put("colorHex", c.colorHex)
                    }
                )
            }
        }

        val budgetsArr = JSONArray().apply {
            budgets.forEach { b ->
                put(
                    JSONObject().apply {
                        put("id", b.id)
                        put("categoryId", b.categoryId)
                        put("limitCents", b.limitCents)
                        put("period", b.period)
                        put("alertThresholdPct", b.alertThresholdPct)
                    }
                )
            }
        }

        val settingsObj = JSONObject().apply {
            put("currencyCode", settings.currencyCode)
            put("autoBackupReminderEnabled", settings.autoBackupReminderEnabled)
            put("lastBackupEpochMs", settings.lastBackupEpochMs)
            put("firstActivityEpochMs", settings.firstActivityEpochMs)
            put("reminderDaysInterval", settings.reminderDaysInterval)
        }

        val dataObj = JSONObject().apply {
            put("payments", paymentsArr)
            put("transactions", transactionsArr)
            put("personalTracks", personalTracksArr)
            put("categories", categoriesArr)
            put("budgets", budgetsArr)
            put("settings", settingsObj)
        }

        val root = JSONObject().apply {
            put("app", APP_SIGNATURE)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("exportedAtEpochMs", exportedAtEpochMs)
            put("exportedAtIso", isoFormatter.format(Date(exportedAtEpochMs)))
            put("data", dataObj)
        }

        return root.toString(2)
    }

    fun parseAndValidateBackupJson(rawText: String): BackupParseResult {
        if (rawText.isBlank()) {
            return BackupParseResult.Invalid("Backup file is empty.")
        }
        if (rawText.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return BackupParseResult.Invalid("Backup file exceeds the 10 MB size limit.")
        }

        val root = try {
            JSONObject(rawText)
        } catch (e: JSONException) {
            return BackupParseResult.Invalid("Corrupted file: invalid JSON format (${e.message ?: "parse error"}).".take(180))
        }

        val appName = root.optString("app", "")
        if (appName != APP_SIGNATURE) {
            return BackupParseResult.Invalid("Unrecognized backup file: missing MoneyTrack signature.")
        }

        if (!root.has("schemaVersion") || root.opt("schemaVersion") !is Int) {
            return BackupParseResult.Invalid("Invalid backup file: missing or invalid 'schemaVersion'.")
        }
        val schemaVersion = root.getInt("schemaVersion")
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Invalid("Unsupported backup schema version ($schemaVersion). Expected version $CURRENT_SCHEMA_VERSION.")
        }

        val exportedAtEpochMs = root.optLong("exportedAtEpochMs", 0L)
        if (exportedAtEpochMs <= 0L) {
            return BackupParseResult.Invalid("Invalid backup file: missing or invalid export timestamp.")
        }

        val dataObj = root.optJSONObject("data")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing required 'data' section.")

        val categoriesArr = dataObj.optJSONArray("categories")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing 'categories' list.")
        val paymentsArr = dataObj.optJSONArray("payments")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing 'payments' list.")
        val transactionsArr = dataObj.optJSONArray("transactions")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing 'transactions' list.")
        val budgetsArr = dataObj.optJSONArray("budgets")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing 'budgets' list.")
        val settingsObj = dataObj.optJSONObject("settings")
            ?: return BackupParseResult.Invalid("Corrupted backup: missing 'settings' object.")

        val personalTracksArr = if (dataObj.has("personalTracks") && !dataObj.isNull("personalTracks")) {
            dataObj.optJSONArray("personalTracks")
                ?: return BackupParseResult.Invalid("Corrupted backup: 'personalTracks' must be an array.")
        } else {
            JSONArray()
        }

        val categories = mutableListOf<Category>()
        val seenCategoryIds = mutableSetOf<String>()
        for (i in 0 until categoriesArr.length()) {
            val item = categoriesArr.optJSONObject(i)
                ?: return BackupParseResult.Invalid("Corrupted category entry at index $i.")
            val id = item.optString("id", "")
            if (!isValidId(id) || !seenCategoryIds.add(id)) {
                return BackupParseResult.Invalid("Category at index $i has an invalid or duplicate ID.")
            }
            val name = item.optString("name", "").trim()
            if (name.isEmpty() || name.length > 40) {
                return BackupParseResult.Invalid("Category '$id' has an invalid name (must be 1-40 characters).")
            }
            val kind = item.optString("kind", "")
            if (EntryKind.entries.none { it.name == kind }) {
                return BackupParseResult.Invalid("Category '$name' has an invalid kind '$kind'.")
            }
            val iconKey = item.optString("iconKey", "")
            if (iconKey.isEmpty() || iconKey.length > 32) {
                return BackupParseResult.Invalid("Category '$name' has an invalid icon key.")
            }
            val colorHex = item.optString("colorHex", "")
            if (!HEX_COLOR_REGEX.matches(colorHex)) {
                return BackupParseResult.Invalid("Category '$name' has an invalid color hex '$colorHex'.")
            }
            categories.add(
                Category(
                    id = id,
                    name = name,
                    kind = kind,
                    iconKey = iconKey,
                    colorHex = colorHex,
                )
            )
        }

        val payments = mutableListOf<Payment>()
        val seenPaymentIds = mutableSetOf<String>()
        for (i in 0 until paymentsArr.length()) {
            val item = paymentsArr.optJSONObject(i)
                ?: return BackupParseResult.Invalid("Corrupted payment entry at index $i.")
            val id = item.optString("id", "")
            if (!isValidId(id) || !seenPaymentIds.add(id)) {
                return BackupParseResult.Invalid("Payment at index $i has an invalid or duplicate ID.")
            }
            val title = item.optString("title", "").trim()
            if (title.isEmpty() || title.length > 80) {
                return BackupParseResult.Invalid("Payment '$id' has an invalid title (must be 1-80 characters).")
            }
            val amountCents = parsePositiveLong(item, "amountCents")
                ?: return BackupParseResult.Invalid("Payment '$title' has an invalid amount.")
            if (amountCents > MAX_AMOUNT_CENTS) {
                return BackupParseResult.Invalid("Payment '$title' amount exceeds supported bounds.")
            }
            val dueDay = parseLong(item, "dueDay")
                ?: return BackupParseResult.Invalid("Payment '$title' has an invalid due day.")
            if (dueDay !in 1L..31L) {
                return BackupParseResult.Invalid("Payment '$title' due day must be between 1 and 31.")
            }
            val frequency = item.optString("frequency", "")
            if (PaymentFrequency.entries.none { it.name == frequency }) {
                return BackupParseResult.Invalid("Payment '$title' has an invalid frequency '$frequency'.")
            }
            val categoryId = item.optString("categoryId", "")
            if (!isValidId(categoryId)) {
                return BackupParseResult.Invalid("Payment '$title' has an invalid category reference.")
            }
            val kind = item.optString("kind", "")
            if (EntryKind.entries.none { it.name == kind }) {
                return BackupParseResult.Invalid("Payment '$title' has an invalid kind '$kind'.")
            }
            if (!item.has("paid") || item.opt("paid") !is Boolean) {
                return BackupParseResult.Invalid("Payment '$title' is missing a valid 'paid' flag.")
            }
            val paid = item.getBoolean("paid")
            val notes = item.optString("notes", "")
            if (notes.length > 300) {
                return BackupParseResult.Invalid("Payment '$title' notes exceed 300 characters.")
            }
            payments.add(
                Payment(
                    id = id,
                    title = title,
                    amountCents = amountCents,
                    dueDay = dueDay,
                    frequency = frequency,
                    categoryId = categoryId,
                    kind = kind,
                    paid = paid,
                    notes = notes,
                )
            )
        }

        val transactions = mutableListOf<Transaction>()
        val seenTransactionIds = mutableSetOf<String>()
        for (i in 0 until transactionsArr.length()) {
            val item = transactionsArr.optJSONObject(i)
                ?: return BackupParseResult.Invalid("Corrupted transaction entry at index $i.")
            val id = item.optString("id", "")
            if (!isValidId(id) || !seenTransactionIds.add(id)) {
                return BackupParseResult.Invalid("Transaction at index $i has an invalid or duplicate ID.")
            }
            val title = item.optString("title", "").trim()
            if (title.isEmpty() || title.length > 80) {
                return BackupParseResult.Invalid("Transaction '$id' has an invalid title (must be 1-80 characters).")
            }
            val amountCents = parsePositiveLong(item, "amountCents")
                ?: return BackupParseResult.Invalid("Transaction '$title' has an invalid amount.")
            if (amountCents > MAX_AMOUNT_CENTS) {
                return BackupParseResult.Invalid("Transaction '$title' amount exceeds supported bounds.")
            }
            val type = item.optString("type", "")
            if (EntryKind.entries.none { it.name == type }) {
                return BackupParseResult.Invalid("Transaction '$title' has an invalid type '$type'.")
            }
            val categoryId = item.optString("categoryId", "")
            if (!isValidId(categoryId)) {
                return BackupParseResult.Invalid("Transaction '$title' has an invalid category reference.")
            }
            val paymentMethod = item.optString("paymentMethod", "")
            if (PaymentMethod.entries.none { it.name == paymentMethod }) {
                return BackupParseResult.Invalid("Transaction '$title' has an invalid payment method '$paymentMethod'.")
            }
            val dateEpochMs = parseLong(item, "dateEpochMs")
                ?: return BackupParseResult.Invalid("Transaction '$title' has an invalid date.")
            if (dateEpochMs < 0L) {
                return BackupParseResult.Invalid("Transaction '$title' has a negative date timestamp.")
            }
            val notes = item.optString("notes", "")
            if (notes.length > 300) {
                return BackupParseResult.Invalid("Transaction '$title' notes exceed 300 characters.")
            }
            val linkedPaymentId = if (item.has("linkedPaymentId") && !item.isNull("linkedPaymentId")) {
                val rawLinked = item.optString("linkedPaymentId", "")
                if (rawLinked.isBlank()) null
                else if (!isValidId(rawLinked)) {
                    return BackupParseResult.Invalid("Transaction '$title' has an invalid linkedPaymentId.")
                } else rawLinked
            } else null

            transactions.add(
                Transaction(
                    id = id,
                    title = title,
                    amountCents = amountCents,
                    type = type,
                    categoryId = categoryId,
                    paymentMethod = paymentMethod,
                    dateEpochMs = dateEpochMs,
                    notes = notes,
                    linkedPaymentId = linkedPaymentId,
                )
            )
        }

        val personalTracks = mutableListOf<PersonalTrack>()
        val seenTrackIds = mutableSetOf<String>()
        for (i in 0 until personalTracksArr.length()) {
            val item = personalTracksArr.optJSONObject(i)
                ?: return BackupParseResult.Invalid("Corrupted personal track entry at index $i.")
            val id = item.optString("id", "")
            if (!isValidId(id) || !seenTrackIds.add(id)) {
                return BackupParseResult.Invalid("Personal track at index $i has an invalid or duplicate ID.")
            }
            val title = item.optString("title", "").trim()
            if (title.isEmpty() || title.length > 80) {
                return BackupParseResult.Invalid("Personal track '$id' has an invalid title.")
            }
            val targetCents = parseLong(item, "targetCents")?.takeIf { it in 0L..MAX_AMOUNT_CENTS }
                ?: return BackupParseResult.Invalid("Personal track '$title' has an invalid target amount.")
            val savedCents = parseLong(item, "savedCents")?.takeIf { it in 0L..MAX_AMOUNT_CENTS }
                ?: return BackupParseResult.Invalid("Personal track '$title' has an invalid saved amount.")
            if (!item.has("done") || item.opt("done") !is Boolean) {
                return BackupParseResult.Invalid("Personal track '$title' is missing a valid 'done' flag.")
            }
            val done = item.getBoolean("done")
            val notes = item.optString("notes", "")
            if (notes.length > 300) {
                return BackupParseResult.Invalid("Personal track '$title' notes exceed 300 characters.")
            }
            val dueDateEpochMs = parseLong(item, "dueDateEpochMs")?.takeIf { it >= 0L } ?: 0L
            personalTracks.add(
                PersonalTrack(
                    id = id,
                    title = title,
                    targetCents = targetCents,
                    savedCents = savedCents,
                    notes = notes,
                    done = done,
                    dueDateEpochMs = dueDateEpochMs,
                )
            )
        }

        val budgets = mutableListOf<Budget>()
        val seenBudgetIds = mutableSetOf<String>()
        for (i in 0 until budgetsArr.length()) {
            val item = budgetsArr.optJSONObject(i)
                ?: return BackupParseResult.Invalid("Corrupted budget entry at index $i.")
            val id = item.optString("id", "")
            if (!isValidId(id) || !seenBudgetIds.add(id)) {
                return BackupParseResult.Invalid("Budget at index $i has an invalid or duplicate ID.")
            }
            val categoryId = item.optString("categoryId", "")
            if (!isValidId(categoryId)) {
                return BackupParseResult.Invalid("Budget '$id' has an invalid category reference.")
            }
            val limitCents = parsePositiveLong(item, "limitCents")
                ?: return BackupParseResult.Invalid("Budget '$id' has an invalid limit amount.")
            if (limitCents > MAX_AMOUNT_CENTS) {
                return BackupParseResult.Invalid("Budget '$id' limit exceeds supported bounds.")
            }
            val period = item.optString("period", "")
            if (BudgetPeriod.entries.none { it.name == period }) {
                return BackupParseResult.Invalid("Budget '$id' has an invalid period '$period'.")
            }
            val alertThresholdPct = parseLong(item, "alertThresholdPct")
                ?: return BackupParseResult.Invalid("Budget '$id' has an invalid alert threshold.")
            if (alertThresholdPct !in 50L..100L) {
                return BackupParseResult.Invalid("Budget '$id' alert threshold must be between 50% and 100%.")
            }
            budgets.add(
                Budget(
                    id = id,
                    categoryId = categoryId,
                    limitCents = limitCents,
                    period = period,
                    alertThresholdPct = alertThresholdPct,
                )
            )
        }

        val currencyCode = settingsObj.optString("currencyCode", "")
        if (CurrencyOption.entries.none { it.code == currencyCode }) {
            return BackupParseResult.Invalid("Settings contain an unsupported currency code '$currencyCode'.")
        }
        if (!settingsObj.has("autoBackupReminderEnabled") || settingsObj.opt("autoBackupReminderEnabled") !is Boolean) {
            return BackupParseResult.Invalid("Settings are missing 'autoBackupReminderEnabled'.")
        }
        val autoBackupReminderEnabled = settingsObj.getBoolean("autoBackupReminderEnabled")
        val lastBackupEpochMs = parseLong(settingsObj, "lastBackupEpochMs")?.takeIf { it >= 0L }
            ?: return BackupParseResult.Invalid("Settings contain an invalid 'lastBackupEpochMs'.")
        val firstActivityEpochMs = parseLong(settingsObj, "firstActivityEpochMs")?.takeIf { it >= 0L }
            ?: return BackupParseResult.Invalid("Settings contain an invalid 'firstActivityEpochMs'.")
        val reminderDaysInterval = parseLong(settingsObj, "reminderDaysInterval")
            ?.takeIf { it in 7L..90L }
            ?: return BackupParseResult.Invalid("Settings 'reminderDaysInterval' must be between 7 and 90 days.")

        val settings = UserSettings(
            id = UserSettings.PREFERENCES_DOC_ID,
            currencyCode = currencyCode,
            autoBackupReminderEnabled = autoBackupReminderEnabled,
            lastBackupEpochMs = lastBackupEpochMs,
            firstActivityEpochMs = firstActivityEpochMs,
            reminderDaysInterval = reminderDaysInterval,
        )

        val backup = MoneyTrackBackup(
            schemaVersion = schemaVersion,
            exportedAtEpochMs = exportedAtEpochMs,
            payments = payments,
            transactions = transactions,
            personalTracks = personalTracks,
            categories = categories,
            budgets = budgets,
            settings = settings,
        )

        return BackupParseResult.Valid(
            backup = backup,
            preview = BackupPreview(
                paymentCount = payments.size,
                transactionCount = transactions.size,
                personalTrackCount = personalTracks.size,
                categoryCount = categories.size,
                budgetCount = budgets.size,
                exportedAtEpochMs = exportedAtEpochMs,
                currencyCode = currencyCode,
            ),
        )
    }

    fun generateCsvExport(
        transactions: List<Transaction>,
        payments: List<Payment>,
        categories: List<Category>,
        currencyCode: String,
    ): String {
        val categoryMap = categories.associateBy { it.id }
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("RecordType,ID,Title,Amount,Currency,Category,Kind,MethodOrFrequency,DateOrDueDay,Status,Notes")

        transactions.sortedByDescending { it.dateEpochMs }.forEach { tx ->
            val catName = categoryMap[tx.categoryId]?.name ?: tx.categoryId
            val amountStr = String.format(Locale.US, "%.2f", tx.amountCents / 100.0)
            val dateStr = dateFormat.format(Date(tx.dateEpochMs))
            sb.appendLine(
                listOf(
                    "Transaction",
                    tx.id,
                    tx.title,
                    amountStr,
                    currencyCode,
                    catName,
                    tx.type,
                    tx.paymentMethod,
                    dateStr,
                    "Recorded",
                    tx.notes,
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        payments.sortedBy { it.dueDay }.forEach { payment ->
            val catName = categoryMap[payment.categoryId]?.name ?: payment.categoryId
            val amountStr = String.format(Locale.US, "%.2f", payment.amountCents / 100.0)
            val status = if (payment.paid) "Paid" else "Upcoming"
            sb.appendLine(
                listOf(
                    "ScheduledPayment",
                    payment.id,
                    payment.title,
                    amountStr,
                    currencyCode,
                    catName,
                    payment.kind,
                    payment.frequency,
                    "Day ${payment.dueDay}",
                    status,
                    payment.notes,
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val needsQuoting = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        val sanitized = raw.replace("\"", "\"\"")
        return if (needsQuoting) "\"$sanitized\"" else sanitized
    }

    private fun isValidId(id: String): Boolean =
        id.length in 1..128 && ID_REGEX.matches(id)

    private fun parseLong(obj: JSONObject, key: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.opt(key)
        return when (value) {
            is Int -> value.toLong()
            is Long -> value
            is Number -> value.toLong()
            else -> null
        }
    }

    private fun parsePositiveLong(obj: JSONObject, key: String): Long? {
        val parsed = parseLong(obj, key) ?: return null
        return if (parsed > 0L) parsed else null
    }
}
