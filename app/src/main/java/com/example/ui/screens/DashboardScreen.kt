package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Budget
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.ui.components.AutoBackupReminderBanner
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PaymentItemCard
import com.example.ui.components.PersonalTrackCard
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyNumericStyle
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.MoneyTrackUiState

@Composable
fun DashboardScreen(
    uiState: MoneyTrackUiState,
    onBackupNowClick: () -> Unit,
    onDismissBackupBanner: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onAddPaymentClick: () -> Unit,
    onAddPersonalTrackClick: () -> Unit,
    onEditPersonalTrack: (PersonalTrack) -> Unit,
    onTogglePersonalTrackDone: (PersonalTrack) -> Unit,
    onEditSavingsGoalClick: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onEditPayment: (Payment) -> Unit,
    onTogglePaymentPaid: (Payment) -> Unit,
    onEditBudget: (Budget) -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoryMap = uiState.categories.associateBy { it.id }
    val netBalance = uiState.totalIncomeCents - uiState.totalExpenseCents
    val currencyCode = uiState.settings.currencyCode

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Compact Brand Header with uploaded photo logo
            item(key = "brand_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_logo),
                                contentDescription = "MoneyTrack logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column {
                            Text(
                                text = "MoneyTrack",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            val greeting = uiState.userProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: "Personal Ledger"
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onAddPersonalTrackClick,
                        modifier = Modifier.height(48.dp).testTag("dashboard_add_personal_track_button"),
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Personal Track")
                    }
                }
            }

            // Optional 30-day Auto-Backup Reminder Banner
            item(key = "backup_banner") {
                AutoBackupReminderBanner(
                    visible = uiState.showAutoBackupBanner,
                    daysSinceLastBackup = uiState.daysSinceLastBackup,
                    onBackupNowClick = onBackupNowClick,
                    onDismissClick = onDismissBackupBanner,
                )
            }

            // Editorial Balance Hero Card
            item(key = "hero_balance") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vault_header_1797343329546),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xE60A382C),
                                            Color(0xCC0E4839),
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Net Balance",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFC8EFE0),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = FormatUtils.formatMoney(netBalance, currencyCode),
                                        style = MaterialTheme.typography.displaySmall.merge(MoneyNumericStyle),
                                        color = Color.White,
                                        modifier = Modifier.testTag("dashboard_net_balance"),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = Color(0xFFFFE0A6),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = currencyCode,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HeroStatChip(
                                    label = "Income",
                                    value = FormatUtils.formatMoney(uiState.totalIncomeCents, currencyCode),
                                    icon = Icons.Rounded.ArrowDownward,
                                    accentColor = Color(0xFF7AD9BA),
                                    modifier = Modifier.weight(1f),
                                )
                                HeroStatChip(
                                    label = "Spent",
                                    value = FormatUtils.formatMoney(uiState.totalExpenseCents, currencyCode),
                                    icon = Icons.Rounded.ArrowUpward,
                                    accentColor = Color(0xFFFFCA75),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onAddTransactionClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFE0A6),
                                        contentColor = Color(0xFF2E1C00),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_add_tx_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Transaction", fontWeight = FontWeight.SemiBold)
                                }
                                FilledTonalButton(
                                    onClick = onAddPaymentClick,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_add_payment_button"),
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Payment")
                                }
                            }
                        }
                    }
                }
            }

            // Personal Savings & Tracks Section
            item(key = "personal_tracks_header") {
                SectionHeader(
                    title = "Personal Tracks & Savings",
                    subtitle = "Saved: ${FormatUtils.formatMoney(uiState.personalSavedCents, currencyCode)}",
                    actionLabel = "Goal",
                    onActionClick = onEditSavingsGoalClick,
                )
            }

            if (uiState.savingsGoalCents > 0L) {
                item(key = "savings_goal_card") {
                    val totalSavings = netBalance.coerceAtLeast(0L) + uiState.personalSavedCents
                    val progress = (totalSavings.toFloat() / uiState.savingsGoalCents.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Savings Milestone", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = onEditSavingsGoalClick) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit Goal")
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = IncomeGreen,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Saved ${FormatUtils.formatMoney(totalSavings, currencyCode)}",
                                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                                    color = IncomeGreen,
                                )
                                Text(
                                    text = "Goal ${FormatUtils.formatMoney(uiState.savingsGoalCents, currencyCode)}",
                                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.personalTracks.isEmpty()) {
                item(key = "personal_tracks_empty") {
                    EmptySectionCard(
                        icon = Icons.Rounded.Savings,
                        title = "No personal tracks yet",
                        subtitle = "Track personal savings goals or money tasks and celebrate when done.",
                        actionLabel = "Create Personal Track",
                        onActionClick = onAddPersonalTrackClick,
                    )
                }
            } else {
                items(uiState.personalTracks.take(3), key = { "dash_pt_${it.id}" }) { track ->
                    PersonalTrackCard(
                        track = track,
                        currencyCode = currencyCode,
                        onToggleDone = { onTogglePersonalTrackDone(track) },
                        onClick = { onEditPersonalTrack(track) },
                    )
                }
            }

            // Upcoming Scheduled Payments Section
            item(key = "payments_header") {
                SectionHeader(
                    title = "Scheduled Payments",
                    subtitle = if (uiState.upcomingPaymentsCents > 0L) {
                        "Due: ${FormatUtils.formatMoney(uiState.upcomingPaymentsCents, currencyCode)}"
                    } else null,
                    actionLabel = "See all",
                    onActionClick = onNavigateToLedger,
                )
            }

            if (uiState.payments.isEmpty()) {
                item(key = "payments_empty") {
                    EmptySectionCard(
                        icon = Icons.Rounded.Schedule,
                        title = "No scheduled payments",
                        subtitle = "Track recurring bills, rent, or subscriptions with due dates.",
                        actionLabel = "Add Payment",
                        onActionClick = onAddPaymentClick,
                    )
                }
            } else {
                items(uiState.payments.take(3), key = { "dash_pay_${it.id}" }) { payment ->
                    PaymentItemCard(
                        payment = payment,
                        category = categoryMap[payment.categoryId],
                        currencyCode = currencyCode,
                        onTogglePaid = { onTogglePaymentPaid(payment) },
                        onClick = { onEditPayment(payment) },
                    )
                }
            }

            // Budgets Snapshot
            item(key = "budgets_header") {
                SectionHeader(
                    title = "Budgets",
                    subtitle = null,
                    actionLabel = "Manage",
                    onActionClick = onNavigateToBudgets,
                )
            }

            if (uiState.budgets.isEmpty()) {
                item(key = "budgets_empty") {
                    EmptySectionCard(
                        icon = Icons.Rounded.PieChart,
                        title = "No active budgets",
                        subtitle = "Set monthly or weekly spending caps per category.",
                        actionLabel = "Create Budget",
                        onActionClick = onNavigateToBudgets,
                    )
                }
            } else {
                items(uiState.budgets.take(3), key = { "dash_bud_${it.id}" }) { budget ->
                    val spent = uiState.transactions
                        .filter { it.categoryId == budget.categoryId && it.type == EntryKind.EXPENSE.name }
                        .sumOf { it.amountCents }
                    BudgetProgressCard(
                        budget = budget,
                        category = categoryMap[budget.categoryId],
                        spentCents = spent,
                        currencyCode = currencyCode,
                        onClick = { onEditBudget(budget) },
                    )
                }
            }

            // Recent Transactions
            item(key = "tx_header") {
                SectionHeader(
                    title = "Recent Transactions",
                    subtitle = null,
                    actionLabel = "Full ledger",
                    onActionClick = onNavigateToLedger,
                )
            }

            if (uiState.transactions.isEmpty()) {
                item(key = "tx_empty") {
                    EmptySectionCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No transactions recorded",
                        subtitle = "Log your first expense or income entry to start tracking.",
                        actionLabel = "Add Transaction",
                        onActionClick = onAddTransactionClick,
                    )
                }
            } else {
                items(uiState.transactions.take(5), key = { "dash_tx_${it.id}" }) { tx ->
                    TransactionItemCard(
                        transaction = tx,
                        category = categoryMap[tx.categoryId],
                        currencyCode = currencyCode,
                        onClick = { onEditTransaction(tx) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroStatChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String?,
    actionLabel: String,
    onActionClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onActionClick) {
            Text(actionLabel)
        }
    }
}
