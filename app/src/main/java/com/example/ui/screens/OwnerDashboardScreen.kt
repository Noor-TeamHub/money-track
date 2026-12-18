package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EntryKind
import com.example.data.model.UserProfile
import com.example.data.model.defaultStarterCategories
import com.example.data.repository.OwnerUserFullHistory
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PaymentItemCard
import com.example.ui.components.PersonalTrackCard
import com.example.ui.components.TransactionItemCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyNumericStyle
import com.example.ui.theme.WarningAmber
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.OwnerUsersState
import com.example.ui.viewmodel.OwnerViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    ownerViewModel: OwnerViewModel,
    onClose: () -> Unit,
) {
    val usersState by ownerViewModel.usersState.collectAsStateWithLifecycle()
    val selectedHistory by ownerViewModel.selectedUserHistory.collectAsStateWithLifecycle()
    val isLoadingHistory by ownerViewModel.isLoadingHistory.collectAsStateWithLifecycle()
    val isBusy by ownerViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        ownerViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler {
        if (selectedHistory != null) {
            ownerViewModel.clearSelectedUserHistory()
        } else {
            onClose()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var editingUserSetup by remember { mutableStateOf<Pair<UserProfile?, Boolean>>(null to false) }
    var banningUser by remember { mutableStateOf<UserProfile?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (selectedHistory != null) {
                                selectedHistory?.profile?.displayName?.ifBlank {
                                    selectedHistory?.profile?.email ?: "User History"
                                } ?: "User History"
                            } else {
                                "Owner Console"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (selectedHistory != null) {
                                ownerViewModel.clearSelectedUserHistory()
                            } else {
                                onClose()
                            }
                        },
                        modifier = Modifier.testTag("owner_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    if (selectedHistory == null) {
                        TextButton(
                            onClick = { editingUserSetup = null to true },
                            modifier = Modifier.testTag("owner_setup_user_button"),
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Set Up User")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (isBusy || isLoadingHistory) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val history = selectedHistory
            if (history != null) {
                OwnerUserHistoryInspector(
                    history = history,
                    onBanClick = { banningUser = history.profile },
                    onUnbanClick = {
                        ownerViewModel.setUserBanned(history.profile.id, banned = false, reason = "")
                    },
                    onEditSetupClick = { editingUserSetup = history.profile to true },
                    onAddTransactionForUser = { tx ->
                        ownerViewModel.addTransactionForUser(history.profile.id, tx)
                    },
                )
            } else {
                when (val state = usersState) {
                    OwnerUsersState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is OwnerUsersState.Error -> {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            EmptySectionCard(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "Unable to load users",
                                subtitle = state.message,
                                actionLabel = "Close",
                                onActionClick = onClose,
                            )
                        }
                    }
                    is OwnerUsersState.Success -> {
                        val users = state.users
                        val bannedCount = users.count { it.banned }
                        val activeCount = users.size - bannedCount
                        val q = searchQuery.trim().lowercase()
                        val filtered = users.filter { u ->
                            q.isEmpty() ||
                                u.displayName.lowercase().contains(q) ||
                                u.email.lowercase().contains(q) ||
                                u.id.lowercase().contains(q)
                        }

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            LazyColumn(
                                modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item(key = "owner_stats") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OwnerStatTile(
                                            label = "Registered",
                                            value = users.size.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                        OwnerStatTile(
                                            label = "Active",
                                            value = activeCount.toString(),
                                            accent = IncomeGreen,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OwnerStatTile(
                                            label = "Banned",
                                            value = bannedCount.toString(),
                                            accent = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                item(key = "owner_search") {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Search users by name, email, or ID") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("owner_search_input"),
                                    )
                                }

                                if (filtered.isEmpty()) {
                                    item(key = "owner_empty") {
                                        EmptySectionCard(
                                            icon = Icons.Rounded.PersonAdd,
                                            title = "No matching registered users",
                                            subtitle = "Users appear automatically when they sign in, or tap Set Up User to create/configure one.",
                                            actionLabel = "Set Up User",
                                            onActionClick = { editingUserSetup = null to true },
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { user ->
                                        OwnerUserCard(
                                            user = user,
                                            onViewHistoryClick = { ownerViewModel.loadUserHistory(user.id) },
                                            onEditSetupClick = { editingUserSetup = user to true },
                                            onToggleBanClick = {
                                                if (user.banned) {
                                                    ownerViewModel.setUserBanned(user.id, banned = false, reason = "")
                                                } else {
                                                    banningUser = user
                                                }
                                            },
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

    if (editingUserSetup.second) {
        OwnerUserSetupDialog(
            initial = editingUserSetup.first,
            onDismiss = { editingUserSetup = null to false },
            onSave = { uid, email, name, goalCents, notes, seed ->
                ownerViewModel.setupUser(
                    targetUserId = uid,
                    email = email,
                    displayName = name,
                    savingsGoalCents = goalCents,
                    ownerNotes = notes,
                    seedCategories = seed,
                )
                editingUserSetup = null to false
            },
        )
    }

    val targetBanUser = banningUser
    if (targetBanUser != null) {
        BanReasonDialog(
            user = targetBanUser,
            onDismiss = { banningUser = null },
            onConfirmBan = { reason ->
                ownerViewModel.setUserBanned(targetBanUser.id, banned = true, reason = reason)
                banningUser = null
            },
        )
    }
}

@Composable
private fun OwnerStatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.merge(MoneyNumericStyle),
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun OwnerUserCard(
    user: UserProfile,
    onViewHistoryClick: () -> Unit,
    onEditSetupClick: () -> Unit,
    onToggleBanClick: () -> Unit,
) {
    val netSavings = user.totalIncomeCents - user.totalExpenseCents
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("owner_user_card_${user.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName.ifBlank { user.email.ifBlank { user.id } },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (user.email.isNotBlank()) {
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "UID: ${user.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (user.banned) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = if (user.banned) "BANNED" else "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (user.banned) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Net Savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = FormatUtils.formatMoney(netSavings, "USD"),
                            style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                            color = if (netSavings >= 0L) IncomeGreen else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Personal Saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = FormatUtils.formatMoney(user.personalSavedCents, "USD"),
                            style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${user.transactionCount} tx • ${user.paymentCount} pay",
                            style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                        )
                    }
                }
            }

            if (user.banned && user.banReason.isNotBlank()) {
                Text(
                    text = "Ban reason: ${user.banReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (user.ownerNotes.isNotBlank()) {
                Text(
                    text = "Owner note: ${user.ownerNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Special button requested: view user's full money history & savings
            Button(
                onClick = onViewHistoryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("owner_view_history_button_${user.id}"),
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Money History & Savings", fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEditSetupClick,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Up Data")
                }
                Button(
                    onClick = onToggleBanClick,
                    colors = if (user.banned) {
                        ButtonDefaults.buttonColors(
                            containerColor = IncomeGreen,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("owner_ban_button_${user.id}"),
                ) {
                    Icon(
                        imageVector = if (user.banned) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (user.banned) "Unban" else "Ban User")
                }
            }
        }
    }
}

@Composable
private fun OwnerUserHistoryInspector(
    history: OwnerUserFullHistory,
    onBanClick: () -> Unit,
    onUnbanClick: () -> Unit,
    onEditSetupClick: () -> Unit,
    onAddTransactionForUser: (com.example.data.model.Transaction) -> Unit,
) {
    val currency = history.settings.currencyCode
    val categoryMap = history.categories.associateBy { it.id }
    val income = history.transactions.filter { it.type == EntryKind.INCOME.name }.sumOf { it.amountCents }
    val expense = history.transactions.filter { it.type == EntryKind.EXPENSE.name }.sumOf { it.amountCents }
    val netSavings = income - expense
    val personalSaved = history.personalTracks.sumOf { it.savedCents }
    val goalCents = history.profile.savingsGoalCents
    val totalSavingsCombined = (netSavings.coerceAtLeast(0L) + personalSaved)
    val goalProgress = if (goalCents > 0L) (totalSavingsCombined.toFloat() / goalCents.toFloat()).coerceIn(0f, 1f) else 0f

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddTxDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "inspector_savings_card") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Savings, contentDescription = null, tint = IncomeGreen)
                                    Text("Savings & Money Summary", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = if (history.profile.banned) "BANNED" else "ACTIVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (history.profile.banned) MaterialTheme.colorScheme.error else IncomeGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OwnerStatTile(
                                    label = "Income",
                                    value = FormatUtils.formatMoney(income, currency),
                                    accent = IncomeGreen,
                                    modifier = Modifier.weight(1f),
                                )
                                OwnerStatTile(
                                    label = "Expenses",
                                    value = FormatUtils.formatMoney(expense, currency),
                                    accent = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OwnerStatTile(
                                    label = "Net Balance",
                                    value = FormatUtils.formatMoney(netSavings, currency),
                                    accent = if (netSavings >= 0L) IncomeGreen else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                OwnerStatTile(
                                    label = "Personal Saved",
                                    value = FormatUtils.formatMoney(personalSaved, currency),
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (goalCents > 0L) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Savings Goal", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            text = "${FormatUtils.formatMoney(totalSavingsCombined, currency)} / ${FormatUtils.formatMoney(goalCents, currency)}",
                                            style = MaterialTheme.typography.labelMedium.merge(MoneyNumericStyle),
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { goalProgress },
                                        color = IncomeGreen,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxWidth().height(8.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { showAddTxDialog = true },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Entry")
                                }
                                OutlinedButton(
                                    onClick = onEditSetupClick,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Edit Setup")
                                }
                                OutlinedButton(
                                    onClick = { if (history.profile.banned) onUnbanClick() else onBanClick() },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(if (history.profile.banned) "Unban" else "Ban")
                                }
                            }
                        }
                    }
                }

                item(key = "inspector_tabs") {
                    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Transactions (${history.transactions.size})") },
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Personal (${history.personalTracks.size})") },
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Payments (${history.payments.size})") },
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            text = { Text("Budgets (${history.budgets.size})") },
                        )
                        Tab(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            text = { Text("Categories (${history.categories.size})") },
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (history.transactions.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.History,
                                    title = "No transactions yet",
                                    subtitle = "This user has not logged any income or expense transactions.",
                                )
                            }
                        } else {
                            items(history.transactions, key = { "insp_tx_${it.id}" }) { tx ->
                                TransactionItemCard(
                                    transaction = tx,
                                    category = categoryMap[tx.categoryId],
                                    currencyCode = currency,
                                    onClick = {},
                                )
                            }
                        }
                    }
                    1 -> {
                        if (history.personalTracks.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.Savings,
                                    title = "No personal tracks",
                                    subtitle = "This user has no personal savings tracks yet.",
                                )
                            }
                        } else {
                            items(history.personalTracks, key = { "insp_pt_${it.id}" }) { track ->
                                PersonalTrackCard(
                                    track = track,
                                    currencyCode = currency,
                                    onToggleDone = {},
                                    onClick = {},
                                )
                            }
                        }
                    }
                    2 -> {
                        if (history.payments.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.History,
                                    title = "No scheduled payments",
                                    subtitle = "No recurring bills or payments configured.",
                                )
                            }
                        } else {
                            items(history.payments, key = { "insp_pay_${it.id}" }) { pay ->
                                PaymentItemCard(
                                    payment = pay,
                                    category = categoryMap[pay.categoryId],
                                    currencyCode = currency,
                                    onTogglePaid = {},
                                    onClick = {},
                                )
                            }
                        }
                    }
                    3 -> {
                        if (history.budgets.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.History,
                                    title = "No budgets configured",
                                    subtitle = "No spending caps created.",
                                )
                            }
                        } else {
                            items(history.budgets, key = { "insp_bud_${it.id}" }) { budget ->
                                val spent = history.transactions
                                    .filter { it.categoryId == budget.categoryId && it.type == EntryKind.EXPENSE.name }
                                    .sumOf { it.amountCents }
                                BudgetProgressCard(
                                    budget = budget,
                                    category = categoryMap[budget.categoryId],
                                    spentCents = spent,
                                    currencyCode = currency,
                                    onClick = {},
                                )
                            }
                        }
                    }
                    4 -> {
                        if (history.categories.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.History,
                                    title = "No categories",
                                    subtitle = "Tap Edit Setup above to seed starter categories for this user.",
                                )
                            }
                        } else {
                            items(history.categories, key = { "insp_cat_${it.id}" }) { cat ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(cat.iconKey),
                                            contentDescription = null,
                                            tint = FormatUtils.parseColorHex(cat.colorHex),
                                        )
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(cat.kind, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTxDialog) {
        val cats = history.categories.ifEmpty { defaultStarterCategories() }
        com.example.ui.components.TransactionEditorDialog(
            initial = null,
            categories = cats,
            onDismiss = { showAddTxDialog = false },
            onSave = { tx, _ ->
                onAddTransactionForUser(tx)
                showAddTxDialog = false
            },
        )
    }
}

@Composable
private fun OwnerUserSetupDialog(
    initial: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (
        targetUserId: String,
        email: String,
        displayName: String,
        savingsGoalCents: Long,
        ownerNotes: String,
        seedCategories: Boolean,
    ) -> Unit,
) {
    val isEditing = initial != null
    var userId by remember { mutableStateOf(initial?.id ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var displayName by remember { mutableStateOf(initial?.displayName ?: "") }
    var goalText by remember {
        mutableStateOf(
            if (initial != null && initial.savingsGoalCents > 0L) {
                String.format(Locale.US, "%.2f", initial.savingsGoalCents / 100.0)
            } else ""
        )
    }
    var ownerNotes by remember { mutableStateOf(initial?.ownerNotes ?: "") }
    var seedCategories by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Set Up User Data" else "Register / Set Up User") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = userId,
                    onValueChange = { if (!isEditing) userId = it.trim() },
                    enabled = !isEditing,
                    label = { Text("User ID (UID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 80) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text("Savings Goal (e.g. 1000.00)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ownerNotes,
                    onValueChange = { if (it.length <= 300) ownerNotes = it },
                    label = { Text("Owner Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = seedCategories,
                        onCheckedChange = { seedCategories = it },
                    )
                    Text(
                        text = "Initialize starter categories & settings",
                        style = MaterialTheme.typography.bodySmall,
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
                    val cleanUid = userId.trim()
                    val goalCents = FormatUtils.parseNonNegativeDollarsToCents(goalText)
                    when {
                        !cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) -> {
                            validationError = "UID must be 1-128 letters, numbers, _ or -."
                        }
                        goalCents == null -> {
                            validationError = "Enter a valid savings goal amount."
                        }
                        else -> {
                            onSave(cleanUid, email.trim(), displayName.trim(), goalCents, ownerNotes.trim(), seedCategories)
                        }
                    }
                },
            ) {
                Text("Save Setup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun BanReasonDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onConfirmBan: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("Policy violation or owner restriction") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ban ${user.displayName.ifBlank { user.email.ifBlank { user.id } }}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Banned users will be blocked from reading or writing ledger data until unbanned.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it },
                    label = { Text("Reason") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBan(reason) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Confirm Ban")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
