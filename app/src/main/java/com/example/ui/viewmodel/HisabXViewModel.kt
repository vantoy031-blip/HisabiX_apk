package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.BackupRepository
import com.example.data.repository.FinanceRepository
import com.example.data.repository.OpResult
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardSummary(
    val totalBalancePoisha: Long = 0L,
    val totalIncomePoisha: Long = 0L,
    val totalExpensePoisha: Long = 0L,
    val totalReceivablePoisha: Long = 0L,
    val totalPayablePoisha: Long = 0L,
    val thisMonthIncomePoisha: Long = 0L,
    val thisMonthExpensePoisha: Long = 0L,
    val last6MonthsBars: List<MonthlyBarPoint> = emptyList()
)

data class HisabXUiState(
    val isLoaded: Boolean = false,
    val useBengaliDigits: Boolean = true,
    val lastBackupTime: Long = 0L,
    val accounts: List<AccountEntity> = emptyList(),
    val accountBalances: List<AccountBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionWithDetails> = emptyList(),
    val people: List<PersonEntity> = emptyList(),
    val debts: List<DebtWithDetails> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(),
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
    val backupPreview: BackupPreview? = null
)

class HisabXViewModel(
    private val financeRepo: FinanceRepository,
    private val backupRepo: BackupRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    private val _isLoaded = MutableStateFlow(false)

    private val coreDataFlow = combine(
        financeRepo.activeAccountsFlow,
        financeRepo.accountBalancesFlow,
        financeRepo.allCategoriesFlow,
        financeRepo.transactionsWithDetailsFlow,
        financeRepo.debtsWithDetailsFlow
    ) { accounts, balances, categories, transactions, debts ->
        CoreBundle(accounts, balances, categories, transactions, debts)
    }

    private val extraDataFlow = combine(
        financeRepo.allPeopleFlow,
        financeRepo.allBudgetsFlow,
        financeRepo.allSettingsFlow,
        _feedback,
        _backupPreview
    ) { people, budgets, settings, feedback, preview ->
        ExtraBundle(people, budgets, settings, feedback, preview)
    }

    val uiState: StateFlow<HisabXUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        _isLoaded
    ) { core, extra, loaded ->
        val settingsMap = extra.settings.associate { it.key to it.value }
        val useBnDigits = settingsMap[SettingKeys.USE_BENGALI_DIGITS]?.toBooleanStrictOrNull() ?: true
        val lastBackup = settingsMap[SettingKeys.LAST_BACKUP_TIME]?.toLongOrNull() ?: 0L

        val summary = computeDashboardSummary(
            balances = core.balances,
            transactions = core.transactions,
            debts = core.debts,
            useBengaliDigits = useBnDigits
        )

        HisabXUiState(
            isLoaded = loaded,
            useBengaliDigits = useBnDigits,
            lastBackupTime = lastBackup,
            accounts = core.accounts,
            accountBalances = core.balances,
            categories = core.categories,
            transactions = core.transactions,
            people = extra.people,
            debts = core.debts,
            budgets = extra.budgets,
            dashboard = summary,
            feedbackMessage = extra.feedback?.first,
            isErrorFeedback = extra.feedback?.second ?: false,
            backupPreview = extra.backupPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HisabXUiState()
    )

    init {
        viewModelScope.launch {
            financeRepo.ensureDefaultsSeeded()
            _isLoaded.value = true
        }
    }

    private fun computeDashboardSummary(
        balances: List<AccountBalance>,
        transactions: List<TransactionWithDetails>,
        debts: List<DebtWithDetails>,
        useBengaliDigits: Boolean
    ): DashboardSummary {
        val totalBalance = balances.sumOf { it.balancePoisha }
        var totalIncome = 0L
        var totalExpense = 0L
        val currentYm = DateTimeUtils.currentYearMonth()
        val (monthStart, monthEnd) = DateTimeUtils.yearMonthToRange(currentYm)
        var thisMonthIncome = 0L
        var thisMonthExpense = 0L

        // Build last 6 months buckets
        val months = (5 downTo 0).map { offset ->
            DateTimeUtils.shiftYearMonth(currentYm, -offset)
        }
        val monthIncomeMap = months.associateWith { 0L }.toMutableMap()
        val monthExpenseMap = months.associateWith { 0L }.toMutableMap()

        for (item in transactions) {
            val tx = item.transaction
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncome += tx.amountPoisha
                    if (tx.timestamp in monthStart..monthEnd) {
                        thisMonthIncome += tx.amountPoisha
                    }
                    val ym = DateTimeUtils.toYearMonth(tx.timestamp)
                    if (ym in monthIncomeMap) {
                        monthIncomeMap[ym] = (monthIncomeMap[ym] ?: 0L) + tx.amountPoisha
                    }
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amountPoisha
                    if (tx.timestamp in monthStart..monthEnd) {
                        thisMonthExpense += tx.amountPoisha
                    }
                    val ym = DateTimeUtils.toYearMonth(tx.timestamp)
                    if (ym in monthExpenseMap) {
                        monthExpenseMap[ym] = (monthExpenseMap[ym] ?: 0L) + tx.amountPoisha
                    }
                }
            }
        }

        val totalReceivable = debts
            .filter { it.debt.direction == DebtDirection.RECEIVABLE && it.debt.status == DebtStatus.ACTIVE }
            .sumOf { it.remainingPoisha }

        val totalPayable = debts
            .filter { it.debt.direction == DebtDirection.PAYABLE && it.debt.status == DebtStatus.ACTIVE }
            .sumOf { it.remainingPoisha }

        val bars = months.map { ym ->
            val monthIdx = (ym.substringAfter("-").toIntOrNull() ?: 1) - 1
            val label = DateTimeUtils.formatMonthShortBn(monthIdx)
            MonthlyBarPoint(
                label = label,
                incomePoisha = monthIncomeMap[ym] ?: 0L,
                expensePoisha = monthExpenseMap[ym] ?: 0L
            )
        }

        return DashboardSummary(
            totalBalancePoisha = totalBalance,
            totalIncomePoisha = totalIncome,
            totalExpensePoisha = totalExpense,
            totalReceivablePoisha = totalReceivable,
            totalPayablePoisha = totalPayable,
            thisMonthIncomePoisha = thisMonthIncome,
            thisMonthExpensePoisha = thisMonthExpense,
            last6MonthsBars = bars
        )
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun showSuccess(msg: String) {
        _feedback.value = msg to false
    }

    private fun showError(msg: String) {
        _feedback.value = msg to true
    }

    // ---- Transactions ----
    fun saveTransaction(
        existing: TransactionEntity?,
        type: String,
        amountPoisha: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        timestamp: Long,
        onComplete: (errorBn: String?) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (existing == null) {
                financeRepo.addTransaction(type, amountPoisha, accountId, toAccountId, categoryId, note, timestamp)
            } else {
                financeRepo.updateTransaction(existing, type, amountPoisha, accountId, toAccountId, categoryId, note, timestamp)
            }
            when (result) {
                is OpResult.Success -> {
                    showSuccess(if (existing == null) "লেনদেন সংরক্ষিত হয়েছে" else "লেনদেন হালনাগাদ হয়েছে")
                    onComplete(null)
                }
                is OpResult.Error -> {
                    onComplete(result.messageBn)
                }
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteTransaction(tx)) {
                is OpResult.Success -> showSuccess("লেনদেন মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    // ---- Debts ----
    fun saveDebt(
        existing: DebtWithDetails?,
        personName: String,
        phone: String,
        direction: String,
        principalPoisha: Long,
        accountId: Long?,
        date: Long,
        dueDate: Long?,
        note: String,
        onComplete: (errorBn: String?) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (existing == null) {
                financeRepo.addDebt(personName, phone, direction, principalPoisha, accountId, date, dueDate, note)
            } else {
                financeRepo.updateDebt(existing.debt, existing.person, personName, phone, principalPoisha, accountId, date, dueDate, note)
            }
            when (result) {
                is OpResult.Success -> {
                    showSuccess(if (existing == null) "ধারের হিসাব সংরক্ষিত হয়েছে" else "ধারের তথ্য হালনাগাদ হয়েছে")
                    onComplete(null)
                }
                is OpResult.Error -> {
                    onComplete(result.messageBn)
                }
            }
        }
    }

    fun addDebtPayment(
        debtId: Long,
        amountPoisha: Long,
        accountId: Long?,
        date: Long,
        note: String,
        onComplete: (errorBn: String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = financeRepo.addDebtPayment(debtId, amountPoisha, accountId, date, note)) {
                is OpResult.Success -> {
                    showSuccess("পরিশোধের হিসাব যুক্ত হয়েছে")
                    onComplete(null)
                }
                is OpResult.Error -> {
                    onComplete(res.messageBn)
                }
            }
        }
    }

    fun deleteDebtPayment(payment: DebtPaymentEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteDebtPayment(payment)) {
                is OpResult.Success -> showSuccess("পরিশোধের এন্ট্রি মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteDebt(debt)) {
                is OpResult.Success -> showSuccess("ধারের হিসাব মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    // ---- Accounts / Wallets ----
    fun saveAccount(
        existing: AccountEntity?,
        name: String,
        type: String,
        initialBalancePoisha: Long,
        colorHex: String,
        iconKey: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (existing == null) {
                financeRepo.addAccount(name, type, initialBalancePoisha, colorHex, iconKey)
            } else {
                financeRepo.updateAccount(existing, name, type, initialBalancePoisha, colorHex, iconKey)
            }
            when (result) {
                is OpResult.Success -> {
                    showSuccess(if (existing == null) "নতুন ওয়ালেট যুক্ত হয়েছে" else "ওয়ালেট হালনাগাদ হয়েছে")
                    onComplete(true)
                }
                is OpResult.Error -> {
                    showError(result.messageBn)
                    onComplete(false)
                }
            }
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteAccount(account)) {
                is OpResult.Success -> showSuccess("ওয়ালেট মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    // ---- Categories ----
    fun saveCategory(
        existing: CategoryEntity?,
        name: String,
        type: String,
        colorHex: String,
        iconKey: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (existing == null) {
                financeRepo.addCategory(name, type, colorHex, iconKey)
            } else {
                financeRepo.updateCategory(existing, name, colorHex, iconKey)
            }
            when (result) {
                is OpResult.Success -> {
                    showSuccess(if (existing == null) "নতুন ক্যাটাগরি যুক্ত হয়েছে" else "ক্যাটাগরি হালনাগাদ হয়েছে")
                    onComplete(true)
                }
                is OpResult.Error -> {
                    showError(result.messageBn)
                    onComplete(false)
                }
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteCategory(category)) {
                is OpResult.Success -> showSuccess("ক্যাটাগরি মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    // ---- Budgets ----
    fun saveBudget(
        categoryId: Long,
        yearMonth: String,
        limitPoisha: Long,
        note: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = financeRepo.upsertBudget(categoryId, yearMonth, limitPoisha, note)) {
                is OpResult.Success -> {
                    showSuccess("বাজেট সংরক্ষিত হয়েছে")
                    onComplete(true)
                }
                is OpResult.Error -> {
                    showError(res.messageBn)
                    onComplete(false)
                }
            }
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            when (val res = financeRepo.deleteBudget(budget)) {
                is OpResult.Success -> showSuccess("বাজেট মুছে ফেলা হয়েছে")
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    // ---- Settings ----
    fun setUseBengaliDigits(enabled: Boolean) {
        viewModelScope.launch {
            financeRepo.setSetting(SettingKeys.USE_BENGALI_DIGITS, enabled.toString())
        }
    }

    // ---- Backup & Restore ----
    suspend fun generateBackupJson(): String {
        val json = backupRepo.exportToJson()
        financeRepo.setSetting(SettingKeys.LAST_BACKUP_TIME, System.currentTimeMillis().toString())
        return json
    }

    fun notifyBackupExported() {
        showSuccess("ব্যাকআপ ফাইল সফলভাবে সংরক্ষিত হয়েছে")
    }

    fun notifyBackupError(message: String) {
        showError(message)
    }

    fun parseBackupForPreview(rawJson: String) {
        when (val res = backupRepo.validateAndParse(rawJson)) {
            is OpResult.Success -> _backupPreview.value = res.data
            is OpResult.Error -> showError(res.messageBn)
        }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val preview = _backupPreview.value ?: return
        viewModelScope.launch {
            _backupPreview.value = null
            when (val res = backupRepo.restore(preview.backup, replaceExisting)) {
                is OpResult.Success -> {
                    val s = res.data
                    val totalAdded = s.accountsImported + s.categoriesImported + s.peopleImported +
                        s.transactionsImported + s.debtsImported + s.paymentsImported + s.budgetsImported
                    val useBn = uiState.value.useBengaliDigits
                    val addedStr = com.example.util.MoneyFormatter.formatCount(totalAdded, useBn)
                    val skippedStr = com.example.util.MoneyFormatter.formatCount(s.skippedDuplicates, useBn)
                    showSuccess(
                        "রিস্টোর সম্পন্ন: $addedStr টি তথ্য যুক্ত হয়েছে (ডুপ্লিকেট বাদ: $skippedStr)"
                    )
                }
                is OpResult.Error -> showError(res.messageBn)
            }
        }
    }

    private data class CoreBundle(
        val accounts: List<AccountEntity>,
        val balances: List<AccountBalance>,
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionWithDetails>,
        val debts: List<DebtWithDetails>
    )

    private data class ExtraBundle(
        val people: List<PersonEntity>,
        val budgets: List<BudgetEntity>,
        val settings: List<AppSettingEntity>,
        val feedback: Pair<String, Boolean>?,
        val backupPreview: BackupPreview?
    )
}

class HisabXViewModelFactory(
    private val financeRepo: FinanceRepository,
    private val backupRepo: BackupRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HisabXViewModel::class.java)) {
            return HisabXViewModel(financeRepo, backupRepo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
