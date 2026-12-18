package com.example.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.backup.BackupManager
import com.example.data.model.Budget
import com.example.data.model.Payment
import com.example.data.model.PersonalTrack
import com.example.data.model.Transaction
import com.example.data.repository.MoneyTrackRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.BudgetEditorDialog
import com.example.ui.components.CategoryEditorDialog
import com.example.ui.components.PaymentEditorDialog
import com.example.ui.components.PersonalTrackEditorDialog
import com.example.ui.components.SavingsGoalDialog
import com.example.ui.components.TransactionEditorDialog
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MoneyNumericStyle
import com.example.ui.util.FormatUtils
import com.example.ui.util.NotificationHelper
import com.example.ui.viewmodel.DeleteAllStage
import com.example.ui.viewmodel.MoneyTrackViewModel
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RestoreFlowState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_LEDGER = "ledger"
const val ROUTE_BUDGETS = "budgets"
const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopDestinations = listOf(
    NavDestinationItem(
        route = ROUTE_DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_dashboard",
    ),
    NavDestinationItem(
        route = ROUTE_LEDGER,
        labelRes = R.string.nav_ledger,
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_ledger",
    ),
    NavDestinationItem(
        route = ROUTE_BUDGETS,
        labelRes = R.string.nav_budgets,
        selectedIcon = Icons.Rounded.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTag = "nav_budgets",
    ),
    NavDestinationItem(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@Composable
private fun Modifier.detectThreeSecondHold(onTriggered: () -> Unit): Modifier {
    val currentOnTriggered by rememberUpdatedState(onTriggered)
    return pointerInput(Unit) {
        coroutineScope {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var active = true
                var triggered = false
                val timerJob = launch {
                    delay(3000L)
                    if (active) {
                        triggered = true
                        currentOnTriggered()
                    }
                }
                try {
                    while (active) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (triggered) {
                            event.changes.forEach { it.consume() }
                        }
                        if (event.changes.none { it.pressed }) {
                            active = false
                        }
                    }
                } finally {
                    active = false
                    timerJob.cancel()
                }
            }
        }
    }
}

@Composable
fun MoneyTrackAppRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            MoneyTrackAuthenticatedApp(
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
            )
        }
    }
}

@Composable
private fun MoneyTrackAuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MoneyTrackViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MoneyTrackViewModel(
                    repository = MoneyTrackRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail.orEmpty(),
                    userDisplayName = userDisplayName.orEmpty(),
                )
            }
        },
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(Unit) {
        NotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val restoreDialogState by viewModel.restoreState.collectAsStateWithLifecycle()
    val deleteStage by viewModel.deleteStage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusyAction.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.notificationEvents.collect { detailMessage ->
            NotificationHelper.notifyTrackCompleted(context, detailMessage)
        }
    }

    var showOwnerPasswordDialog by remember { mutableStateOf(false) }
    var showOwnerDashboard by remember { mutableStateOf(false) }
    var ownerPasswordInput by remember { mutableStateOf("") }
    var ownerPasswordError by remember { mutableStateOf<String?>(null) }

    if (showOwnerDashboard) {
        val ownerViewModel: OwnerViewModel = viewModel(
            key = "${currentUserId}_owner",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    OwnerViewModel(MoneyTrackRepository(db))
                }
            },
        )
        OwnerDashboardScreen(
            ownerViewModel = ownerViewModel,
            onClose = { showOwnerDashboard = false },
        )
        return
    }

    if (uiState.isBanned) {
        BannedAccountScreen(
            banReason = uiState.banReason,
            onSignOutClick = {
                signOut(credentialManager = credentialManager, scope = scope)
            },
        )
        return
    }

    // SAF launchers
    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.writeJsonBackupToUri(context.contentResolver, uri)
        } else {
            viewModel.cancelPendingDeleteAfterBackup()
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            viewModel.writeCsvExportToUri(context.contentResolver, uri)
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspectRestoreUri(context.contentResolver, uri)
        }
    }

    val launchJsonBackup = {
        jsonBackupLauncher.launch(BackupManager.buildBackupFileName())
    }
    val launchCsvExport = {
        csvExportLauncher.launch(BackupManager.buildCsvFileName())
    }
    val launchJsonRestore = {
        jsonRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    // Modal editor states
    var editingTransaction by remember { mutableStateOf<Pair<Transaction?, Boolean>>(null to false) }
    var editingPayment by remember { mutableStateOf<Pair<Payment?, Boolean>>(null to false) }
    var editingPersonalTrack by remember { mutableStateOf<Pair<PersonalTrack?, Boolean>>(null to false) }
    var editingBudget by remember { mutableStateOf<Pair<Budget?, Boolean>>(null to false) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var showSavingsGoalDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val triggerHiddenOwnerPrompt: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        ownerPasswordInput = ""
        ownerPasswordError = null
        showOwnerPasswordDialog = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val itemModifier = if (dest.route == ROUTE_SETTINGS) {
                                Modifier
                                    .detectThreeSecondHold(triggerHiddenOwnerPrompt)
                                    .testTag(dest.testTag)
                            } else {
                                Modifier.testTag(dest.testTag)
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = itemModifier,
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val itemModifier = if (dest.route == ROUTE_SETTINGS) {
                                Modifier
                                    .detectThreeSecondHold(triggerHiddenOwnerPrompt)
                                    .testTag(dest.testTag)
                            } else {
                                Modifier.testTag(dest.testTag)
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = itemModifier,
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (uiState.errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = uiState.errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_DASHBOARD,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable(ROUTE_DASHBOARD) {
                                DashboardScreen(
                                    uiState = uiState,
                                    onBackupNowClick = launchJsonBackup,
                                    onDismissBackupBanner = { viewModel.dismissBackupReminderBanner() },
                                    onAddTransactionClick = { editingTransaction = null to true },
                                    onAddPaymentClick = { editingPayment = null to true },
                                    onAddPersonalTrackClick = { editingPersonalTrack = null to true },
                                    onEditPersonalTrack = { pt -> editingPersonalTrack = pt to true },
                                    onTogglePersonalTrackDone = { pt -> viewModel.togglePersonalTrackDone(pt) },
                                    onEditSavingsGoalClick = { showSavingsGoalDialog = true },
                                    onEditTransaction = { tx -> editingTransaction = tx to true },
                                    onEditPayment = { p -> editingPayment = p to true },
                                    onTogglePaymentPaid = { p -> viewModel.togglePaymentPaid(p) },
                                    onEditBudget = { b -> editingBudget = b to true },
                                    onNavigateToLedger = { navigateToTab(ROUTE_LEDGER) },
                                    onNavigateToBudgets = { navigateToTab(ROUTE_BUDGETS) },
                                )
                            }
                            composable(ROUTE_LEDGER) {
                                LedgerScreen(
                                    uiState = uiState,
                                    onAddTransactionClick = { editingTransaction = null to true },
                                    onAddPaymentClick = { editingPayment = null to true },
                                    onAddPersonalTrackClick = { editingPersonalTrack = null to true },
                                    onEditTransaction = { tx -> editingTransaction = tx to true },
                                    onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx.id) },
                                    onEditPayment = { p -> editingPayment = p to true },
                                    onDeletePayment = { p -> viewModel.deletePayment(p.id) },
                                    onTogglePaymentPaid = { p -> viewModel.togglePaymentPaid(p) },
                                    onEditPersonalTrack = { pt -> editingPersonalTrack = pt to true },
                                    onDeletePersonalTrack = { pt -> viewModel.deletePersonalTrack(pt.id) },
                                    onTogglePersonalTrackDone = { pt -> viewModel.togglePersonalTrackDone(pt) },
                                    onExportCsvClick = launchCsvExport,
                                )
                            }
                            composable(ROUTE_BUDGETS) {
                                BudgetsScreen(
                                    uiState = uiState,
                                    onAddBudgetClick = { editingBudget = null to true },
                                    onEditBudget = { b -> editingBudget = b to true },
                                    onDeleteBudget = { b -> viewModel.deleteBudget(b.id) },
                                    onAddCategoryClick = { showCategoryEditor = true },
                                    onDeleteCategory = { c -> viewModel.deleteCategory(c.id) },
                                    onSeedStarterCategories = { viewModel.seedStarterCategories() },
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    userEmail = userEmail,
                                    onBackupJsonClick = launchJsonBackup,
                                    onRestoreJsonClick = launchJsonRestore,
                                    onExportCsvClick = launchCsvExport,
                                    onToggleAutoBackupReminder = { enabled ->
                                        viewModel.setAutoBackupReminder(enabled)
                                    },
                                    onSelectCurrency = { code -> viewModel.updateCurrency(code) },
                                    onDeleteAllDataClick = { viewModel.startDeleteAllFlow() },
                                    onSignOutClick = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Hidden passcode gate dialog (only appears after 3-second hold on Settings icon)
    if (showOwnerPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showOwnerPasswordDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text("Owner Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ownerPasswordInput,
                        onValueChange = {
                            ownerPasswordInput = it
                            ownerPasswordError = null
                        },
                        label = { Text("Access Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("owner_password_input"),
                    )
                    if (ownerPasswordError != null) {
                        Text(
                            text = ownerPasswordError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.verifyOwnerPasscode(ownerPasswordInput)) {
                            showOwnerPasswordDialog = false
                            ownerPasswordInput = ""
                            showOwnerDashboard = true
                        } else {
                            ownerPasswordError = "Incorrect password"
                        }
                    },
                    modifier = Modifier.testTag("owner_password_confirm_button"),
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOwnerPasswordDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // CRUD Modal Dialogs
    if (editingTransaction.second) {
        TransactionEditorDialog(
            initial = editingTransaction.first,
            categories = uiState.categories,
            onDismiss = { editingTransaction = null to false },
            onSave = { tx, isNew ->
                viewModel.saveTransaction(tx, isNew)
                editingTransaction = null to false
            },
        )
    }

    if (editingPayment.second) {
        PaymentEditorDialog(
            initial = editingPayment.first,
            categories = uiState.categories,
            onDismiss = { editingPayment = null to false },
            onSave = { payment, isNew ->
                viewModel.savePayment(payment, isNew)
                editingPayment = null to false
            },
        )
    }

    if (editingPersonalTrack.second) {
        PersonalTrackEditorDialog(
            initial = editingPersonalTrack.first,
            onDismiss = { editingPersonalTrack = null to false },
            onSave = { track, isNew ->
                viewModel.savePersonalTrack(track, isNew)
                editingPersonalTrack = null to false
            },
        )
    }

    if (showSavingsGoalDialog) {
        SavingsGoalDialog(
            currentGoalCents = uiState.savingsGoalCents,
            onDismiss = { showSavingsGoalDialog = false },
            onSave = { goalCents ->
                viewModel.updateSavingsGoal(goalCents)
                showSavingsGoalDialog = false
            },
        )
    }

    if (editingBudget.second) {
        BudgetEditorDialog(
            initial = editingBudget.first,
            categories = uiState.categories,
            onDismiss = { editingBudget = null to false },
            onSave = { budget, isNew ->
                viewModel.saveBudget(budget, isNew)
                editingBudget = null to false
            },
        )
    }

    if (showCategoryEditor) {
        CategoryEditorDialog(
            onDismiss = { showCategoryEditor = false },
            onSave = { cat ->
                viewModel.saveCategory(cat, isNew = true)
                showCategoryEditor = false
            },
        )
    }

    // Restore Preview, Error, and Loading Dialogs
    when (val rState = restoreDialogState) {
        RestoreFlowState.Idle -> Unit
        RestoreFlowState.Parsing, RestoreFlowState.Restoring -> {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        if (rState is RestoreFlowState.Parsing) "Validating Backup..."
                        else "Restoring Data..."
                    )
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Text(
                            if (rState is RestoreFlowState.Parsing) "Checking backup file integrity."
                            else "Replacing current MoneyTrack records."
                        )
                    }
                },
                confirmButton = {},
            )
        }
        is RestoreFlowState.ValidationError -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissRestoreDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = { Text("Invalid Backup File") },
                text = {
                    Text(
                        text = rState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("restore_error_message"),
                    )
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissRestoreDialog() }) {
                        Text("OK")
                    }
                },
            )
        }
        is RestoreFlowState.PreviewConfirm -> {
            val preview = rState.preview
            AlertDialog(
                onDismissRequest = { viewModel.dismissRestoreDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = { Text("Restore Backup?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "This backup was exported on ${FormatUtils.formatDateTime(preview.exportedAtEpochMs)} (${preview.currencyCode}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Payments: ${preview.paymentCount}",
                                    style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                                    modifier = Modifier.testTag("restore_preview_payments"),
                                )
                                Text(
                                    text = "Transactions: ${preview.transactionCount}",
                                    style = MaterialTheme.typography.titleSmall.merge(MoneyNumericStyle),
                                    modifier = Modifier.testTag("restore_preview_transactions"),
                                )
                                Text(
                                    text = "Personal Tracks: ${preview.personalTrackCount} • Categories: ${preview.categoryCount} • Budgets: ${preview.budgetCount}",
                                    style = MaterialTheme.typography.bodySmall.merge(MoneyNumericStyle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "Confirming will replace all of your current payments, transactions, personal tracks, categories, budgets, and settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmRestore() },
                        modifier = Modifier.testTag("confirm_restore_button"),
                    ) {
                        Text("Replace & Restore")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissRestoreDialog() }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }

    // Delete All Data ("Ask for a backup first") Dialog Flow
    when (deleteStage) {
        DeleteAllStage.NONE -> Unit
        DeleteAllStage.ASK_BACKUP_FIRST -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDeleteDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = { Text("Back up before deleting?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Deleting all data will permanently erase your payments, transactions, personal tracks, categories, budgets, and settings.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "We recommend saving a MoneyTrack JSON backup first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.markPendingDeleteAfterBackup()
                            launchJsonBackup()
                        },
                        modifier = Modifier.testTag("delete_flow_backup_first_button"),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup First")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.dismissDeleteDialog() }) {
                            Text("Cancel")
                        }
                        TextButton(
                            onClick = { viewModel.proceedToConfirmPermanentDelete() },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_without_backup_button"),
                        ) {
                            Text("Delete Anyway")
                        }
                    }
                },
            )
        }
        DeleteAllStage.BACKUP_DONE_CONFIRM_DELETE -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDeleteDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = { Text("Backup Saved — Delete All Data?") },
                text = {
                    Text(
                        text = "Your backup file is safe. Confirm if you want to permanently clear all current MoneyTrack data now.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.executeDeleteAllData() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.testTag("confirm_permanent_delete_button"),
                    ) {
                        Text("Delete All Data")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { viewModel.dismissDeleteDialog() }) {
                        Text("Keep Data")
                    }
                },
            )
        }
        DeleteAllStage.CONFIRM_PERMANENT_DELETE -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDeleteDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = { Text("Permanently Delete All Data?") },
                text = {
                    Text(
                        text = "This action cannot be undone without a backup file.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.executeDeleteAllData() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.testTag("confirm_permanent_delete_button"),
                    ) {
                        Text("Delete Everything", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDeleteDialog() }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun BannedAccountScreen(
    banReason: String,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    val supportEmail = stringResource(R.string.support_email)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = "Account Suspended",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = banReason.ifBlank { "Your access to MoneyTrack has been restricted by the administrator." },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:$supportEmail?subject=${Uri.encode("MoneyTrack Account Support")}"),
                        )
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Support Email", supportEmail))
                            Toast.makeText(context, "Copied support email: $supportEmail", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("banned_contact_support_button"),
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Support: $supportEmail")
                }
                Button(
                    onClick = onSignOutClick,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("banned_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}
