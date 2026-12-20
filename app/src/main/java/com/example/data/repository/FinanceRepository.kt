package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

sealed class OpResult<out T> {
    data class Success<T>(val data: T) : OpResult<T>()
    data class Error(val messageBn: String) : OpResult<Nothing>()
}

class FinanceRepository(private val db: HisabXDatabase) {
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val personDao = db.personDao()
    private val debtDao = db.debtDao()
    private val debtPaymentDao = db.debtPaymentDao()
    private val budgetDao = db.budgetDao()
    private val settingDao = db.appSettingDao()

    val activeAccountsFlow: Flow<List<AccountEntity>> = accountDao.observeActiveAccounts()
    val allAccountsFlow: Flow<List<AccountEntity>> = accountDao.observeAllAccounts()
    val allCategoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val allTransactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allPeopleFlow: Flow<List<PersonEntity>> = personDao.observeAllPeople()
    val allDebtsFlow: Flow<List<DebtEntity>> = debtDao.observeAllDebts()
    val allPaymentsFlow: Flow<List<DebtPaymentEntity>> = debtPaymentDao.observeAllPayments()
    val allBudgetsFlow: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()
    val allSettingsFlow: Flow<List<AppSettingEntity>> = settingDao.observeAllSettings()

    /**
     * Authoritative wallet balance calculation from initial balance, transactions, transfers,
     * and wallet-linked debts/repayments. Transfers never change the combined total balance.
     */
    val accountBalancesFlow: Flow<List<AccountBalance>> = combine(
        activeAccountsFlow,
        allTransactionsFlow,
        allDebtsFlow,
        allPaymentsFlow
    ) { accounts, transactions, debts, payments ->
        val debtMap = debts.associateBy { it.id }
        accounts.map { account ->
            val id = account.id
            var bal = account.initialBalancePoisha
            for (tx in transactions) {
                when (tx.type) {
                    TransactionType.INCOME -> if (tx.accountId == id) bal += tx.amountPoisha
                    TransactionType.EXPENSE -> if (tx.accountId == id) bal -= tx.amountPoisha
                    TransactionType.TRANSFER -> {
                        if (tx.accountId == id) bal -= tx.amountPoisha
                        if (tx.toAccountId == id) bal += tx.amountPoisha
                    }
                }
            }
            for (debt in debts) {
                if (debt.accountId == id) {
                    if (debt.direction == DebtDirection.RECEIVABLE) {
                        bal -= debt.principalPoisha // Lent out from wallet
                    } else if (debt.direction == DebtDirection.PAYABLE) {
                        bal += debt.principalPoisha // Borrowed into wallet
                    }
                }
            }
            for (payment in payments) {
                if (payment.accountId == id) {
                    val parent = debtMap[payment.debtId] ?: continue
                    if (parent.direction == DebtDirection.RECEIVABLE) {
                        bal += payment.amountPoisha // Repayment received into wallet
                    } else if (parent.direction == DebtDirection.PAYABLE) {
                        bal -= payment.amountPoisha // Repayment paid out of wallet
                    }
                }
            }
            AccountBalance(account = account, balancePoisha = bal)
        }
    }

    val transactionsWithDetailsFlow: Flow<List<TransactionWithDetails>> = combine(
        allTransactionsFlow,
        allAccountsFlow,
        allCategoriesFlow
    ) { txs, accounts, categories ->
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        txs.map { tx ->
            val acc = accountMap[tx.accountId]
            val toAcc = tx.toAccountId?.let { accountMap[it] }
            val cat = tx.categoryId?.let { categoryMap[it] }
            TransactionWithDetails(
                transaction = tx,
                accountName = acc?.name ?: "অজানা অ্যাকাউন্ট",
                accountType = acc?.type ?: AccountType.CUSTOM,
                toAccountName = toAcc?.name,
                categoryName = cat?.name,
                categoryColorHex = cat?.colorHex,
                categoryIconKey = cat?.iconKey
            )
        }
    }

    val debtsWithDetailsFlow: Flow<List<DebtWithDetails>> = combine(
        allDebtsFlow,
        allPeopleFlow,
        allAccountsFlow,
        allPaymentsFlow
    ) { debts, people, accounts, payments ->
        val personMap = people.associateBy { it.id }
        val accountMap = accounts.associateBy { it.id }
        val paymentsByDebt = payments.groupBy { it.debtId }
        debts.mapNotNull { debt ->
            val person = personMap[debt.personId] ?: return@mapNotNull null
            DebtWithDetails(
                debt = debt,
                person = person,
                accountName = debt.accountId?.let { accountMap[it]?.name },
                payments = paymentsByDebt[debt.id].orEmpty().sortedByDescending { it.date }
            )
        }
    }

    suspend fun ensureDefaultsSeeded() {
        HisabXDatabase.seedDefaults(db)
    }

    // ---- Accounts ----
    suspend fun addAccount(
        name: String,
        type: String,
        initialBalancePoisha: Long,
        colorHex: String,
        iconKey: String
    ): OpResult<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return OpResult.Error("অ্যাকাউন্টের নাম লিখুন")
        if (accountDao.getByNameIgnoreCase(trimmed) != null) {
            return OpResult.Error("এই নামে ইতোমধ্যে একটি অ্যাকাউন্ট রয়েছে")
        }
        val id = accountDao.insert(
            AccountEntity(
                name = trimmed,
                type = type,
                initialBalancePoisha = initialBalancePoisha,
                colorHex = colorHex,
                iconKey = iconKey
            )
        )
        return OpResult.Success(id)
    }

    suspend fun updateAccount(
        account: AccountEntity,
        name: String,
        type: String,
        initialBalancePoisha: Long,
        colorHex: String,
        iconKey: String
    ): OpResult<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return OpResult.Error("অ্যাকাউন্টের নাম লিখুন")
        val existing = accountDao.getByNameIgnoreCase(trimmed)
        if (existing != null && existing.id != account.id) {
            return OpResult.Error("এই নামে ইতোমধ্যে অন্য একটি অ্যাকাউন্ট রয়েছে")
        }
        accountDao.update(
            account.copy(
                name = trimmed,
                type = type,
                initialBalancePoisha = initialBalancePoisha,
                colorHex = colorHex,
                iconKey = iconKey
            )
        )
        return OpResult.Success(Unit)
    }

    suspend fun deleteAccount(account: AccountEntity): OpResult<Unit> {
        val activeCount = accountDao.getAllAccountsOnce().count { !it.isArchived }
        if (activeCount <= 1) {
            return OpResult.Error("অ্যাপ ব্যবহারের জন্য অন্তত একটি ওয়ালেট থাকতে হবে")
        }
        val txCount = accountDao.countTransactionsForAccount(account.id)
        val debtCount = accountDao.countDebtsForAccount(account.id)
        val payCount = accountDao.countPaymentsForAccount(account.id)
        if (txCount > 0 || debtCount > 0 || payCount > 0) {
            return OpResult.Error("এই অ্যাকাউন্টে লেনদেন বা ধার-দেনা থাকায় মুছে ফেলা যাবে না")
        }
        accountDao.delete(account)
        return OpResult.Success(Unit)
    }

    // ---- Categories ----
    suspend fun addCategory(
        name: String,
        type: String,
        colorHex: String,
        iconKey: String
    ): OpResult<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return OpResult.Error("ক্যাটাগরির নাম লিখুন")
        if (categoryDao.getByNameAndType(trimmed, type) != null) {
            return OpResult.Error("এই নামে ইতোমধ্যে একটি ক্যাটাগরি রয়েছে")
        }
        return OpResult.Success(
            categoryDao.insert(
                CategoryEntity(
                    name = trimmed,
                    type = type,
                    colorHex = colorHex,
                    iconKey = iconKey
                )
            )
        )
    }

    suspend fun updateCategory(
        category: CategoryEntity,
        name: String,
        colorHex: String,
        iconKey: String
    ): OpResult<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return OpResult.Error("ক্যাটাগরির নাম লিখুন")
        val existing = categoryDao.getByNameAndType(trimmed, category.type)
        if (existing != null && existing.id != category.id) {
            return OpResult.Error("এই নামে ইতোমধ্যে অন্য একটি ক্যাটাগরি রয়েছে")
        }
        categoryDao.update(
            category.copy(name = trimmed, colorHex = colorHex, iconKey = iconKey)
        )
        return OpResult.Success(Unit)
    }

    suspend fun deleteCategory(category: CategoryEntity): OpResult<Unit> {
        categoryDao.delete(category)
        return OpResult.Success(Unit)
    }

    // ---- Transactions & Transfers ----
    suspend fun addTransaction(
        type: String,
        amountPoisha: Long,
        accountId: Long,
        toAccountId: Long? = null,
        categoryId: Long? = null,
        note: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): OpResult<Long> {
        if (amountPoisha <= 0L) return OpResult.Error("সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)")
        if (accountDao.getById(accountId) == null) return OpResult.Error("সঠিক অ্যাকাউন্ট নির্বাচন করুন")
        if (type == TransactionType.TRANSFER) {
            if (toAccountId == null || toAccountId == accountId) {
                return OpResult.Error("উৎস ও গন্তব্য অ্যাকাউন্ট ভিন্ন হতে হবে")
            }
            if (accountDao.getById(toAccountId) == null) {
                return OpResult.Error("গন্তব্য অ্যাকাউন্ট পাওয়া যায়নি")
            }
        } else {
            if (categoryId == null) return OpResult.Error("একটি ক্যাটাগরি নির্বাচন করুন")
        }
        // Prevent accidental duplicate double-tap within 10 seconds with identical fields
        val duplicate = transactionDao.findPotentialDuplicate(type, amountPoisha, accountId, timestamp, note)
        if (duplicate != null &&
            kotlin.math.abs(duplicate.timestamp - timestamp) < 10_000L &&
            duplicate.toAccountId == toAccountId &&
            duplicate.categoryId == categoryId
        ) {
            return OpResult.Error("একই লেনদেন কিছুক্ষণ আগে যোগ করা হয়েছে")
        }
        val id = transactionDao.insert(
            TransactionEntity(
                type = type,
                amountPoisha = amountPoisha,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                note = note.trim(),
                timestamp = timestamp
            )
        )
        return OpResult.Success(id)
    }

    suspend fun updateTransaction(
        existing: TransactionEntity,
        type: String,
        amountPoisha: Long,
        accountId: Long,
        toAccountId: Long? = null,
        categoryId: Long? = null,
        note: String = "",
        timestamp: Long = existing.timestamp
    ): OpResult<Unit> {
        if (amountPoisha <= 0L) return OpResult.Error("সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)")
        if (type == TransactionType.TRANSFER && (toAccountId == null || toAccountId == accountId)) {
            return OpResult.Error("উৎস ও গন্তব্য অ্যাকাউন্ট ভিন্ন হতে হবে")
        }
        if (type != TransactionType.TRANSFER && categoryId == null) {
            return OpResult.Error("একটি ক্যাটাগরি নির্বাচন করুন")
        }
        transactionDao.update(
            existing.copy(
                type = type,
                amountPoisha = amountPoisha,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                note = note.trim(),
                timestamp = timestamp,
                updatedAt = System.currentTimeMillis()
            )
        )
        return OpResult.Success(Unit)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity): OpResult<Unit> {
        transactionDao.delete(transaction)
        return OpResult.Success(Unit)
    }

    // ---- Debts & Partial Repayments ----
    suspend fun addDebt(
        personName: String,
        phone: String,
        direction: String,
        principalPoisha: Long,
        accountId: Long?,
        date: Long,
        dueDate: Long?,
        note: String
    ): OpResult<Long> {
        val trimmedName = personName.trim()
        val trimmedPhone = phone.trim()
        if (trimmedName.isEmpty()) return OpResult.Error("ব্যক্তির নাম লেখা আবশ্যক")
        if (principalPoisha <= 0L) return OpResult.Error("সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)")

        return db.withTransaction {
            val existingPerson = personDao.getByNameAndPhone(trimmedName, trimmedPhone)
            val personId = existingPerson?.id ?: personDao.insert(
                PersonEntity(
                    name = trimmedName,
                    phone = trimmedPhone
                )
            )
            val debtId = debtDao.insert(
                DebtEntity(
                    personId = personId,
                    direction = direction,
                    principalPoisha = principalPoisha,
                    paidPoisha = 0L,
                    accountId = accountId,
                    date = date,
                    dueDate = dueDate,
                    note = note.trim(),
                    status = DebtStatus.ACTIVE
                )
            )
            OpResult.Success(debtId)
        }
    }

    suspend fun updateDebt(
        debt: DebtEntity,
        person: PersonEntity,
        personName: String,
        phone: String,
        principalPoisha: Long,
        accountId: Long?,
        date: Long,
        dueDate: Long?,
        note: String
    ): OpResult<Unit> {
        val trimmedName = personName.trim()
        if (trimmedName.isEmpty()) return OpResult.Error("ব্যক্তির নাম লেখা আবশ্যক")
        if (principalPoisha <= 0L) return OpResult.Error("সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)")

        return db.withTransaction {
            val paid = debtPaymentDao.sumPaymentsForDebt(debt.id)
            if (principalPoisha < paid) {
                return@withTransaction OpResult.Error("মূল পরিমাণ ইতোমধ্যে পরিশোধিত টাকার চেয়ে কম হতে পারবে না")
            }
            personDao.update(person.copy(name = trimmedName, phone = phone.trim()))
            val status = if (paid >= principalPoisha) DebtStatus.SETTLED else DebtStatus.ACTIVE
            debtDao.update(
                debt.copy(
                    principalPoisha = principalPoisha,
                    paidPoisha = paid,
                    accountId = accountId,
                    date = date,
                    dueDate = dueDate,
                    note = note.trim(),
                    status = status,
                    updatedAt = System.currentTimeMillis()
                )
            )
            OpResult.Success(Unit)
        }
    }

    suspend fun addDebtPayment(
        debtId: Long,
        amountPoisha: Long,
        accountId: Long?,
        date: Long,
        note: String
    ): OpResult<Unit> {
        if (amountPoisha <= 0L) return OpResult.Error("সঠিক পরিশোধের পরিমাণ লিখুন (০ এর বেশি)")
        return db.withTransaction {
            val debt = debtDao.getById(debtId)
                ?: return@withTransaction OpResult.Error("ধারের তথ্য পাওয়া যায়নি")
            val currentPaid = debtPaymentDao.sumPaymentsForDebt(debtId)
            val remaining = (debt.principalPoisha - currentPaid).coerceAtLeast(0L)
            if (amountPoisha > remaining) {
                return@withTransaction OpResult.Error("পরিশোধের পরিমাণ বাকি টাকার চেয়ে বেশি হতে পারবে না")
            }
            debtPaymentDao.insert(
                DebtPaymentEntity(
                    debtId = debtId,
                    amountPoisha = amountPoisha,
                    accountId = accountId,
                    date = date,
                    note = note.trim()
                )
            )
            val newPaid = currentPaid + amountPoisha
            val newStatus = if (newPaid >= debt.principalPoisha) DebtStatus.SETTLED else DebtStatus.ACTIVE
            debtDao.update(
                debt.copy(
                    paidPoisha = newPaid,
                    status = newStatus,
                    updatedAt = System.currentTimeMillis()
                )
            )
            OpResult.Success(Unit)
        }
    }

    suspend fun deleteDebtPayment(payment: DebtPaymentEntity): OpResult<Unit> {
        return db.withTransaction {
            val debt = debtDao.getById(payment.debtId)
                ?: return@withTransaction OpResult.Error("ধারের তথ্য পাওয়া যায়নি")
            debtPaymentDao.delete(payment)
            val newPaid = debtPaymentDao.sumPaymentsForDebt(debt.id)
            val newStatus = if (newPaid >= debt.principalPoisha) DebtStatus.SETTLED else DebtStatus.ACTIVE
            debtDao.update(
                debt.copy(
                    paidPoisha = newPaid,
                    status = newStatus,
                    updatedAt = System.currentTimeMillis()
                )
            )
            OpResult.Success(Unit)
        }
    }

    suspend fun deleteDebt(debt: DebtEntity): OpResult<Unit> {
        // CASCADE deletes child debt_payments automatically while preserving person record
        debtDao.delete(debt)
        return OpResult.Success(Unit)
    }

    // ---- Budgets ----
    suspend fun upsertBudget(
        categoryId: Long,
        yearMonth: String,
        limitPoisha: Long,
        note: String = ""
    ): OpResult<Unit> {
        if (limitPoisha <= 0L) return OpResult.Error("সঠিক বাজেটের পরিমাণ লিখুন (০ এর বেশি)")
        val existing = budgetDao.getByCategoryAndMonth(categoryId, yearMonth)
        if (existing != null) {
            budgetDao.update(
                existing.copy(
                    limitPoisha = limitPoisha,
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            budgetDao.insert(
                BudgetEntity(
                    uuid = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    yearMonth = yearMonth,
                    limitPoisha = limitPoisha,
                    note = note.trim()
                )
            )
        }
        return OpResult.Success(Unit)
    }

    suspend fun deleteBudget(budget: BudgetEntity): OpResult<Unit> {
        budgetDao.delete(budget)
        return OpResult.Success(Unit)
    }

    // ---- Settings ----
    suspend fun setSetting(key: String, value: String) {
        settingDao.upsert(AppSettingEntity(key = key, value = value, updatedAt = System.currentTimeMillis()))
    }

    suspend fun getSetting(key: String): String? = settingDao.getValue(key)
}
