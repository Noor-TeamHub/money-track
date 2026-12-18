package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Budget
import com.example.data.model.BudgetPeriod
import com.example.data.model.Category
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PaymentFrequency
import com.example.data.model.PaymentMethod
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyNumericStyle
import com.example.ui.theme.WarningAmber
import com.example.ui.util.FormatUtils
import java.util.Locale
import kotlin.math.roundToInt

fun categoryIcon(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "housing" -> Icons.Rounded.Home
    "groceries" -> Icons.Rounded.ShoppingCart
    "dining" -> Icons.Rounded.Restaurant
    "transport" -> Icons.Rounded.DirectionsCar
    "utilities" -> Icons.Rounded.Bolt
    "health" -> Icons.Rounded.Favorite
    "salary" -> Icons.Rounded.Work
    "bank" -> Icons.Rounded.AccountBalance
    else -> Icons.Rounded.Category
}

@Composable
fun AutoBackupReminderBanner(
    visible: Boolean,
    daysSinceLastBackup: Long?,
    onBackupNowClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, modifier = modifier) {
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_backup_reminder_banner"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Time for a backup",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        val bodyText = if (daysSinceLastBackup != null) {
                            "You haven't backed up in $daysSinceLastBackup days. Download a JSON snapshot to protect your ledger."
                        } else {
                            "You haven't created a backup yet. Download a MoneyTrack JSON file so you never lose your records."
                        }
                        Text(
                            text = bodyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
                        )
                    }
                    IconButton(
                        onClick = onDismissClick,
                        modifier = Modifier.testTag("dismiss_backup_banner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss backup reminder",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onBackupNowClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        modifier = Modifier.testTag("banner_backup_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backup Now")
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionItemCard(
    transaction: Transaction,
    category: Category?,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isIncome = transaction.type == EntryKind.INCOME.name
    val catColor = FormatUtils.parseColorHex(
        category?.colorHex ?: "#0E4839",
        fallback = MaterialTheme.colorScheme.primary,
    )
    val amountColor = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurface
    val displayAmount = if (isIncome) transaction.amountCents else -transaction.amountCents

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("transaction_card_${transaction.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon(category?.iconKey ?: "other"),
                    contentDescription = null,
                    tint = catColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${category?.name ?: "Uncategorized"} • ${PaymentMethod.fromRaw(transaction.paymentMethod).label} • ${FormatUtils.formatShortDate(transaction.dateEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = FormatUtils.formatMoney(displayAmount, currencyCode, showPlusSign = isIncome),
                style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                fontWeight = FontWeight.SemiBold,
                color = amountColor,
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete transaction",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentItemCard(
    payment: Payment,
    category: Category?,
    currencyCode: String,
    onTogglePaid: () -> Unit,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val catColor = FormatUtils.parseColorHex(
        category?.colorHex ?: "#0E4839",
        fallback = MaterialTheme.colorScheme.primary,
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("payment_card_${payment.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconButton(
                onClick = onTogglePaid,
                modifier = Modifier.testTag("toggle_payment_paid_${payment.id}"),
            ) {
                Icon(
                    imageVector = if (payment.paid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (payment.paid) "Mark unpaid" else "Mark paid",
                    tint = if (payment.paid) IncomeGreen else catColor,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = payment.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Day ${payment.dueDay} • ${PaymentFrequency.fromRaw(payment.frequency).label} • ${category?.name ?: "General"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatMoney(payment.amountCents, currencyCode),
                    style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                    fontWeight = FontWeight.SemiBold,
                    color = if (payment.paid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (payment.paid) "Paid" else "Due",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (payment.paid) IncomeGreen else WarningAmber,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete payment",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressCard(
    budget: Budget,
    category: Category?,
    spentCents: Long,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val progress = if (budget.limitCents > 0L) (spentCents.toFloat() / budget.limitCents.toFloat()) else 0f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val pct = (progress * 100f).roundToInt()
    val statusColor = when {
        pct >= 100 -> MaterialTheme.colorScheme.error
        pct >= budget.alertThresholdPct -> WarningAmber
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("budget_card_${budget.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = categoryIcon(category?.iconKey ?: "other"),
                        contentDescription = null,
                        tint = statusColor,
                    )
                    Column {
                        Text(
                            text = category?.name ?: "Category",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${BudgetPeriod.fromRaw(budget.period).label} • Alert at ${budget.alertThresholdPct}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelLarge.merge(MoneyNumericStyle),
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete budget",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { clampedProgress },
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Spent ${FormatUtils.formatMoney(spentCents, currencyCode)}",
                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Cap ${FormatUtils.formatMoney(budget.limitCents, currencyCode)}",
                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun EmptySectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    initial: Transaction?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Transaction, isNew: Boolean) -> Unit,
) {
    val isNew = initial == null
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            if (initial != null && initial.amountCents > 0L)
                String.format(Locale.US, "%.2f", initial.amountCents / 100.0)
            else ""
        )
    }
    var kind by remember { mutableStateOf(EntryKind.fromRaw(initial?.type)) }
    var method by remember { mutableStateOf(PaymentMethod.fromRaw(initial?.paymentMethod)) }
    var selectedCategoryId by remember {
        mutableStateOf(
            initial?.categoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id.orEmpty()
        )
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "New Transaction" else "Edit Transaction") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntryKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Title / Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input"),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    leadingIcon = { Icon(Icons.Rounded.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
                )
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) },
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                if (categories.isEmpty()) {
                    Text(
                        text = "No categories yet. Add a category in Budgets first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cents = FormatUtils.parseDollarsToCents(amountText)
                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a title."
                        cents == null -> validationError = "Enter a valid positive amount."
                        selectedCategoryId.isBlank() -> validationError = "Select a category."
                        else -> {
                            onSave(
                                Transaction(
                                    id = initial?.id ?: "",
                                    title = cleanTitle,
                                    amountCents = cents,
                                    type = kind.name,
                                    categoryId = selectedCategoryId,
                                    paymentMethod = method.name,
                                    dateEpochMs = initial?.dateEpochMs ?: System.currentTimeMillis(),
                                    notes = notes.trim(),
                                    linkedPaymentId = initial?.linkedPaymentId,
                                ),
                                isNew,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_tx_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentEditorDialog(
    initial: Payment?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Payment, isNew: Boolean) -> Unit,
) {
    val isNew = initial == null
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            if (initial != null && initial.amountCents > 0L)
                String.format(Locale.US, "%.2f", initial.amountCents / 100.0)
            else ""
        )
    }
    var dueDayText by remember { mutableStateOf((initial?.dueDay ?: 1L).toString()) }
    var frequency by remember { mutableStateOf(PaymentFrequency.fromRaw(initial?.frequency)) }
    var kind by remember { mutableStateOf(EntryKind.fromRaw(initial?.kind)) }
    var selectedCategoryId by remember {
        mutableStateOf(
            initial?.categoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id.orEmpty()
        )
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Schedule Payment" else "Edit Payment") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntryKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Payment Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("payment_amount_input"),
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { if (it.length <= 2) dueDayText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Due Day (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("payment_due_day_input"),
                    )
                }
                Text("Frequency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentFrequency.entries.forEach { f ->
                        FilterChip(
                            selected = frequency == f,
                            onClick = { frequency = f },
                            label = { Text(f.label) },
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                if (categories.isEmpty()) {
                    Text(
                        text = "No categories yet. Add one in Budgets first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cents = FormatUtils.parseDollarsToCents(amountText)
                    val dueDay = dueDayText.toLongOrNull()
                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a payment name."
                        cents == null -> validationError = "Enter a valid positive amount."
                        dueDay == null || dueDay !in 1L..31L -> validationError = "Due day must be between 1 and 31."
                        selectedCategoryId.isBlank() -> validationError = "Select a category."
                        else -> {
                            onSave(
                                Payment(
                                    id = initial?.id ?: "",
                                    title = cleanTitle,
                                    amountCents = cents,
                                    dueDay = dueDay,
                                    frequency = frequency.name,
                                    categoryId = selectedCategoryId,
                                    kind = kind.name,
                                    paid = initial?.paid ?: false,
                                    notes = notes.trim(),
                                ),
                                isNew,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_payment_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorDialog(
    initial: Budget?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Budget, isNew: Boolean) -> Unit,
) {
    val isNew = initial == null
    val expenseCategories = remember(categories) {
        categories.filter { it.kind == EntryKind.EXPENSE.name }.ifEmpty { categories }
    }
    var selectedCategoryId by remember {
        mutableStateOf(
            initial?.categoryId?.takeIf { id -> expenseCategories.any { it.id == id } }
                ?: expenseCategories.firstOrNull()?.id.orEmpty()
        )
    }
    var limitText by remember {
        mutableStateOf(
            if (initial != null && initial.limitCents > 0L)
                String.format(Locale.US, "%.2f", initial.limitCents / 100.0)
            else ""
        )
    }
    var period by remember { mutableStateOf(BudgetPeriod.fromRaw(initial?.period)) }
    var threshold by remember { mutableFloatStateOf((initial?.alertThresholdPct ?: 80L).toFloat()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Set Category Budget" else "Edit Budget") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Category", style = MaterialTheme.typography.labelMedium)
                if (expenseCategories.isEmpty()) {
                    Text(
                        text = "Add a category first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Budget Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("budget_limit_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudgetPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.label) },
                        )
                    }
                }
                Text(
                    text = "Alert threshold: ${threshold.roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = threshold,
                    onValueChange = { threshold = it },
                    valueRange = 50f..100f,
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limitCents = FormatUtils.parseDollarsToCents(limitText)
                    when {
                        selectedCategoryId.isBlank() -> validationError = "Select a category."
                        limitCents == null -> validationError = "Enter a valid positive budget limit."
                        else -> {
                            onSave(
                                Budget(
                                    id = initial?.id ?: "",
                                    categoryId = selectedCategoryId,
                                    limitCents = limitCents,
                                    period = period.name,
                                    alertThresholdPct = threshold.roundToInt().toLong().coerceIn(50L, 100L),
                                ),
                                isNew,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_budget_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(EntryKind.EXPENSE) }
    var iconKey by remember { mutableStateOf("groceries") }
    var colorHex by remember { mutableStateOf("#0E4839") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val iconChoices = listOf("groceries", "housing", "dining", "transport", "utilities", "health", "salary", "other")
    val colorChoices = listOf("#0E4839", "#2D6A5B", "#8E5F00", "#2F5D8A", "#6B4E8A", "#B34B3C")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Category") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntryKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
                )
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    iconChoices.forEach { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(categoryIcon(key), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(key.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        val c = FormatUtils.parseColorHex(hex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (colorHex == hex) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        validationError = "Please enter a category name."
                    } else {
                        onSave(
                            Category(
                                name = clean,
                                kind = kind.name,
                                iconKey = iconKey,
                                colorHex = colorHex,
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_category_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PersonalTrackCard(
    track: PersonalTrack,
    currencyCode: String,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hasTarget = track.targetCents > 0L
    val progress = if (hasTarget) {
        (track.savedCents.toFloat() / track.targetCents.toFloat()).coerceIn(0f, 1f)
    } else if (track.done) 1f else 0f

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("personal_track_card_${track.id}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier.testTag("toggle_personal_track_${track.id}"),
                ) {
                    Icon(
                        imageVector = if (track.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (track.done) "Mark task incomplete" else "Mark task done",
                        tint = if (track.done) IncomeGreen else MaterialTheme.colorScheme.primary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        textDecoration = if (track.done) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (track.notes.isNotBlank()) {
                        Text(
                            text = track.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = if (track.done) "Completed" else "In progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (track.done) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FormatUtils.formatMoney(track.savedCents, currencyCode),
                        style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                        fontWeight = FontWeight.SemiBold,
                        color = if (track.done) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                    )
                    if (hasTarget) {
                        Text(
                            text = "of ${FormatUtils.formatMoney(track.targetCents, currencyCode)}",
                            style = MaterialTheme.typography.labelSmall.merge(MoneyNumericStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete personal track",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (hasTarget) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (track.done) IncomeGreen else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                )
            }
        }
    }
}

@Composable
fun PersonalTrackEditorDialog(
    initial: PersonalTrack?,
    onDismiss: () -> Unit,
    onSave: (PersonalTrack, isNew: Boolean) -> Unit,
) {
    val isNew = initial == null
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var targetText by remember {
        mutableStateOf(
            if (initial != null && initial.targetCents > 0L)
                String.format(Locale.US, "%.2f", initial.targetCents / 100.0)
            else ""
        )
    }
    var savedText by remember {
        mutableStateOf(
            if (initial != null && initial.savedCents > 0L)
                String.format(Locale.US, "%.2f", initial.savedCents / 100.0)
            else ""
        )
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var done by remember { mutableStateOf(initial?.done ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(if (isNew) "New Personal Track" else "Edit Personal Track") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Track / Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_track_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = savedText,
                        onValueChange = { savedText = it },
                        label = { Text("Saved") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("personal_track_saved_input"),
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("Target Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("personal_track_target_input"),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Mark task done",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Switch(
                        checked = done,
                        onCheckedChange = { done = it },
                        modifier = Modifier.testTag("personal_track_done_switch"),
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val savedCents = FormatUtils.parseNonNegativeDollarsToCents(savedText)
                    val targetCents = FormatUtils.parseNonNegativeDollarsToCents(targetText)
                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a title."
                        savedCents == null -> validationError = "Enter a valid saved amount."
                        targetCents == null -> validationError = "Enter a valid target amount."
                        else -> {
                            onSave(
                                PersonalTrack(
                                    id = initial?.id ?: "",
                                    title = cleanTitle,
                                    targetCents = targetCents,
                                    savedCents = savedCents,
                                    notes = notes.trim(),
                                    done = done,
                                    dueDateEpochMs = initial?.dueDateEpochMs ?: 0L,
                                ),
                                isNew,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_personal_track_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun SavingsGoalDialog(
    currentGoalCents: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var goalText by remember {
        mutableStateOf(
            if (currentGoalCents > 0L) String.format(Locale.US, "%.2f", currentGoalCents / 100.0) else ""
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = IncomeGreen,
            )
        },
        title = { Text("Personal Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set a target savings milestone to track your overall progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text("Savings Goal Amount") },
                    leadingIcon = { Icon(Icons.Rounded.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("savings_goal_input"),
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = FormatUtils.parseNonNegativeDollarsToCents(goalText)
                    if (cents == null) {
                        validationError = "Enter a valid non-negative goal amount."
                    } else {
                        onSave(cents)
                    }
                },
                modifier = Modifier.testTag("save_savings_goal_button"),
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

