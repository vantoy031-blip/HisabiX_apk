package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.DebtDirection
import com.example.data.local.DebtWithDetails
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.navigation.HisabXBottomBar
import com.example.ui.navigation.HisabXNavRail
import com.example.ui.navigation.HisabXRoutes
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXViewModel
import com.example.ui.viewmodel.HisabXViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HisabXApp
        setContent {
            HisabXTheme {
                val vm: HisabXViewModel = viewModel(
                    factory = HisabXViewModelFactory(app.financeRepository, app.backupRepository)
                )
                HisabXRootApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun HisabXRootApp(viewModel: HisabXViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }

    // Global modal sheet states so quick actions work seamlessly from any screen
    var txSheetOpen by remember { mutableStateOf(false) }
    var txSheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var txSheetError by remember { mutableStateOf<String?>(null) }

    var debtSheetOpen by remember { mutableStateOf(false) }
    var debtSheetDirection by remember { mutableStateOf(DebtDirection.RECEIVABLE) }
    var editingDebt by remember { mutableStateOf<DebtWithDetails?>(null) }
    var debtSheetError by remember { mutableStateOf<String?>(null) }
    var detailDebtId by remember { mutableStateOf<Long?>(null) }
    var detailDebtError by remember { mutableStateOf<String?>(null) }

    var preferredDebtTab by remember { mutableStateOf(DebtDirection.RECEIVABLE) }

    // Observe feedback messages into Snackbar
    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.clearFeedback()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSubScreen = currentRoute in listOf(
        HisabXRoutes.ROUTE_WALLETS,
        HisabXRoutes.ROUTE_BUDGETS,
        HisabXRoutes.ROUTE_CATEGORIES,
        HisabXRoutes.ROUTE_ABOUT
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSurface)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = BackgroundSurface,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (uiState.isErrorFeedback) DangerRed else TextPrimary,
                        contentColor = CardWhite
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && !isSubScreen) {
                    HisabXBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { navigateTopLevel(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    HisabXNavRail(
                        currentRoute = currentRoute,
                        onNavigate = { navigateTopLevel(it) }
                    )
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = HisabXRoutes.ROUTE_HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        composable(HisabXRoutes.ROUTE_HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onQuickAddTransaction = { type ->
                                    editingTransaction = null
                                    txSheetInitialType = type
                                    txSheetOpen = true
                                },
                                onQuickAddDebt = { direction ->
                                    editingDebt = null
                                    debtSheetDirection = direction
                                    debtSheetOpen = true
                                },
                                onTransactionClick = { item ->
                                    editingTransaction = item.transaction
                                    txSheetInitialType = item.transaction.type
                                    txSheetOpen = true
                                },
                                onSeeAllTransactions = { navigateTopLevel(HisabXRoutes.ROUTE_TRANSACTIONS) },
                                onSeeDebts = { dir ->
                                    if (dir != null) preferredDebtTab = dir
                                    navigateTopLevel(HisabXRoutes.ROUTE_DEBTS)
                                },
                                onSeeWallets = { navController.navigate(HisabXRoutes.ROUTE_WALLETS) },
                                onSeeReports = { navigateTopLevel(HisabXRoutes.ROUTE_REPORTS) }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_TRANSACTIONS) {
                            TransactionsScreen(
                                uiState = uiState,
                                onAddClick = { type ->
                                    editingTransaction = null
                                    txSheetInitialType = type
                                    txSheetOpen = true
                                },
                                onItemClick = { item ->
                                    editingTransaction = item.transaction
                                    txSheetInitialType = item.transaction.type
                                    txSheetOpen = true
                                }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_DEBTS) {
                            DebtsScreen(
                                uiState = uiState,
                                initialDirection = preferredDebtTab,
                                onAddDebtClick = { direction ->
                                    editingDebt = null
                                    debtSheetDirection = direction
                                    debtSheetOpen = true
                                },
                                onDebtClick = { item -> detailDebtId = item.debt.id }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_REPORTS) {
                            ReportsScreen(
                                uiState = uiState,
                                onOpenBudgets = { navController.navigate(HisabXRoutes.ROUTE_BUDGETS) }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onOpenWallets = { navController.navigate(HisabXRoutes.ROUTE_WALLETS) },
                                onOpenBudgets = { navController.navigate(HisabXRoutes.ROUTE_BUDGETS) },
                                onOpenCategories = { navController.navigate(HisabXRoutes.ROUTE_CATEGORIES) },
                                onOpenAbout = { navController.navigate(HisabXRoutes.ROUTE_ABOUT) },
                                onToggleBengaliDigits = { viewModel.setUseBengaliDigits(it) },
                                onGenerateBackupJson = { viewModel.generateBackupJson() },
                                onBackupExported = { viewModel.notifyBackupExported() },
                                onBackupError = { viewModel.notifyBackupError(it) },
                                onImportJsonLoaded = { viewModel.parseBackupForPreview(it) },
                                onConfirmRestore = { replace -> viewModel.confirmRestore(replace) },
                                onDismissBackupPreview = { viewModel.dismissBackupPreview() }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_ABOUT) {
                            AboutHisabXScreen(
                                useBengaliDigits = uiState.useBengaliDigits,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_WALLETS) {
                            WalletsScreen(
                                uiState = uiState,
                                onSaveAccount = { existing, name, type, initBal, colorHex, iconKey ->
                                    viewModel.saveAccount(existing, name, type, initBal, colorHex, iconKey) {}
                                },
                                onDeleteAccount = { viewModel.deleteAccount(it) },
                                onTransferClick = {
                                    editingTransaction = null
                                    txSheetInitialType = TransactionType.TRANSFER
                                    txSheetOpen = true
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_BUDGETS) {
                            BudgetsScreen(
                                uiState = uiState,
                                onSaveBudget = { catId, ym, limit, note ->
                                    viewModel.saveBudget(catId, ym, limit, note) {}
                                },
                                onDeleteBudget = { viewModel.deleteBudget(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(HisabXRoutes.ROUTE_CATEGORIES) {
                            CategoriesScreen(
                                uiState = uiState,
                                onSaveCategory = { existing, name, type, colorHex, iconKey ->
                                    viewModel.saveCategory(existing, name, type, colorHex, iconKey) {}
                                },
                                onDeleteCategory = { viewModel.deleteCategory(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add/Edit Transaction Sheet
    if (txSheetOpen) {
        TransactionEditorSheet(
            initialType = txSheetInitialType,
            existing = editingTransaction,
            accounts = uiState.accounts,
            categories = uiState.categories,
            useBengaliDigits = uiState.useBengaliDigits,
            externalError = txSheetError,
            onClearExternalError = { txSheetError = null },
            onSave = { type, amount, accId, toAccId, catId, note, ts ->
                txSheetError = null
                viewModel.saveTransaction(editingTransaction, type, amount, accId, toAccId, catId, note, ts) { err ->
                    if (err == null) {
                        txSheetOpen = false
                        editingTransaction = null
                    } else {
                        txSheetError = err
                    }
                }
            },
            onDelete = editingTransaction?.let { tx ->
                {
                    viewModel.deleteTransaction(tx)
                    txSheetOpen = false
                    editingTransaction = null
                    txSheetError = null
                }
            },
            onDismiss = {
                txSheetOpen = false
                editingTransaction = null
                txSheetError = null
            }
        )
    }

    // Add/Edit Debt Sheet
    if (debtSheetOpen) {
        DebtEditorSheet(
            initialDirection = debtSheetDirection,
            existing = editingDebt,
            accounts = uiState.accounts,
            people = uiState.people,
            useBengaliDigits = uiState.useBengaliDigits,
            externalError = debtSheetError,
            onSave = { name, phone, direction, principal, accId, date, dueDate, note ->
                debtSheetError = null
                viewModel.saveDebt(editingDebt, name, phone, direction, principal, accId, date, dueDate, note) { err ->
                    if (err == null) {
                        debtSheetOpen = false
                        editingDebt = null
                    } else {
                        debtSheetError = err
                    }
                }
            },
            onDismiss = {
                debtSheetOpen = false
                editingDebt = null
                debtSheetError = null
            }
        )
    }

    // Debt Detail + Partial Repayment Sheet (live-bound to uiState.debts by ID)
    val liveDetailDebt = detailDebtId?.let { id -> uiState.debts.find { it.debt.id == id } }
    if (liveDetailDebt != null) {
        DebtDetailSheet(
            item = liveDetailDebt,
            accounts = uiState.accounts,
            useBengaliDigits = uiState.useBengaliDigits,
            externalError = detailDebtError,
            onAddPayment = { amount, accId, date, note ->
                detailDebtError = null
                viewModel.addDebtPayment(liveDetailDebt.debt.id, amount, accId, date, note) { err ->
                    detailDebtError = err
                }
            },
            onDeletePayment = {
                detailDebtError = null
                viewModel.deleteDebtPayment(it)
            },
            onEditDebt = {
                editingDebt = liveDetailDebt
                debtSheetDirection = liveDetailDebt.debt.direction
                detailDebtId = null
                detailDebtError = null
                debtSheetOpen = true
            },
            onDeleteDebt = {
                viewModel.deleteDebt(liveDetailDebt.debt)
                detailDebtId = null
                detailDebtError = null
            },
            onDismiss = {
                detailDebtId = null
                detailDebtError = null
            }
        )
    }
}
