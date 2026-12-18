package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EntryKind
import com.example.data.model.Payment
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PaymentItemCard
import com.example.ui.components.PersonalTrackCard
import com.example.ui.components.TransactionItemCard
import com.example.ui.viewmodel.MoneyTrackUiState

@Composable
fun LedgerScreen(
    uiState: MoneyTrackUiState,
    onAddTransactionClick: () -> Unit,
    onAddPaymentClick: () -> Unit,
    onAddPersonalTrackClick: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onEditPayment: (Payment) -> Unit,
    onDeletePayment: (Payment) -> Unit,
    onTogglePaymentPaid: (Payment) -> Unit,
    onEditPersonalTrack: (PersonalTrack) -> Unit,
    onDeletePersonalTrack: (PersonalTrack) -> Unit,
    onTogglePersonalTrackDone: (PersonalTrack) -> Unit,
    onExportCsvClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<EntryKind?>(null) }
    var personalDoneFilter by remember { mutableStateOf<Boolean?>(null) }
    val categoryMap = uiState.categories.associateBy { it.id }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> onAddTransactionClick()
                        1 -> onAddPaymentClick()
                        else -> onAddPersonalTrackClick()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("ledger_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = when (selectedTab) {
                        0 -> "Add transaction"
                        1 -> "Add payment"
                        else -> "Add personal track"
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ledger",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        modifier = Modifier.testTag("ledger_export_csv_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV")
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                "Tx (${uiState.transactions.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("ledger_tab_transactions"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "Pay (${uiState.payments.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("ledger_tab_payments"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                "Personal (${uiState.personalTracks.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("ledger_tab_personal"),
                    )
                }

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by title or notes") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (selectedTab != 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = kindFilter == null,
                                onClick = { kindFilter = null },
                                label = { Text("All") },
                            )
                            FilterChip(
                                selected = kindFilter == EntryKind.EXPENSE,
                                onClick = { kindFilter = EntryKind.EXPENSE },
                                label = { Text("Expenses") },
                            )
                            FilterChip(
                                selected = kindFilter == EntryKind.INCOME,
                                onClick = { kindFilter = EntryKind.INCOME },
                                label = { Text("Income") },
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = personalDoneFilter == null,
                                onClick = { personalDoneFilter = null },
                                label = { Text("All") },
                            )
                            FilterChip(
                                selected = personalDoneFilter == false,
                                onClick = { personalDoneFilter = false },
                                label = { Text("Active") },
                            )
                            FilterChip(
                                selected = personalDoneFilter == true,
                                onClick = { personalDoneFilter = true },
                                label = { Text("Done") },
                            )
                        }
                    }
                }

                val q = searchQuery.trim().lowercase()
                when (selectedTab) {
                    0 -> {
                        val filtered = uiState.transactions.filter { tx ->
                            (kindFilter == null || tx.type == kindFilter?.name) &&
                                (q.isEmpty() || tx.title.lowercase().contains(q) || tx.notes.lowercase().contains(q))
                        }
                        if (filtered.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptySectionCard(
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    title = "No matching transactions",
                                    subtitle = "Tap + to log a transaction or clear your filters.",
                                    actionLabel = "Add Transaction",
                                    onActionClick = onAddTransactionClick,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(filtered, key = { it.id }) { tx ->
                                    TransactionItemCard(
                                        transaction = tx,
                                        category = categoryMap[tx.categoryId],
                                        currencyCode = uiState.settings.currencyCode,
                                        onClick = { onEditTransaction(tx) },
                                        onDelete = { onDeleteTransaction(tx) },
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        val filteredPayments = uiState.payments.filter { p ->
                            (kindFilter == null || p.kind == kindFilter?.name) &&
                                (q.isEmpty() || p.title.lowercase().contains(q) || p.notes.lowercase().contains(q))
                        }
                        if (filteredPayments.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptySectionCard(
                                    icon = Icons.Rounded.Schedule,
                                    title = "No scheduled payments",
                                    subtitle = "Add bills, rent, or recurring income here.",
                                    actionLabel = "Add Payment",
                                    onActionClick = onAddPaymentClick,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(filteredPayments, key = { it.id }) { payment ->
                                    PaymentItemCard(
                                        payment = payment,
                                        category = categoryMap[payment.categoryId],
                                        currencyCode = uiState.settings.currencyCode,
                                        onTogglePaid = { onTogglePaymentPaid(payment) },
                                        onClick = { onEditPayment(payment) },
                                        onDelete = { onDeletePayment(payment) },
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val filteredTracks = uiState.personalTracks.filter { pt ->
                            (personalDoneFilter == null || pt.done == personalDoneFilter) &&
                                (q.isEmpty() || pt.title.lowercase().contains(q) || pt.notes.lowercase().contains(q))
                        }
                        if (filteredTracks.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptySectionCard(
                                    icon = Icons.Rounded.Savings,
                                    title = "No personal tracks",
                                    subtitle = "Create personal savings goals or tasks. Completing one plays the coin ringtone!",
                                    actionLabel = "Add Personal Track",
                                    onActionClick = onAddPersonalTrackClick,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(filteredTracks, key = { it.id }) { track ->
                                    PersonalTrackCard(
                                        track = track,
                                        currencyCode = uiState.settings.currencyCode,
                                        onToggleDone = { onTogglePersonalTrackDone(track) },
                                        onClick = { onEditPersonalTrack(track) },
                                        onDelete = { onDeletePersonalTrack(track) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
