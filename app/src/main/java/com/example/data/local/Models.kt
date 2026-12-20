package com.example.data.local

import androidx.room.ColumnInfo
import com.squareup.moshi.JsonClass

data class AccountBalance(
    val account: AccountEntity,
    val balancePoisha: Long
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val accountName: String,
    val accountType: String,
    val toAccountName: String?,
    val categoryName: String?,
    val categoryColorHex: String?,
    val categoryIconKey: String?
)

data class DebtWithDetails(
    val debt: DebtEntity,
    val person: PersonEntity,
    val accountName: String?,
    val payments: List<DebtPaymentEntity>
) {
    val remainingPoisha: Long get() = debt.remainingPoisha
    val progress: Float
        get() = if (debt.principalPoisha <= 0L) 1f
        else (debt.paidPoisha.toDouble() / debt.principalPoisha.toDouble()).toFloat().coerceIn(0f, 1f)
}

data class BudgetProgress(
    val budget: BudgetEntity,
    val category: CategoryEntity,
    val spentPoisha: Long
) {
    val remainingPoisha: Long get() = budget.limitPoisha - spentPoisha
    val isExceeded: Boolean get() = spentPoisha > budget.limitPoisha
    val ratio: Float
        get() = if (budget.limitPoisha <= 0L) 0f
        else (spentPoisha.toDouble() / budget.limitPoisha.toDouble()).toFloat()
}

data class CategoryTotal(
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "color_hex") val colorHex: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "total_poisha") val totalPoisha: Long
)

data class MonthlyBarPoint(
    val label: String,
    val incomePoisha: Long,
    val expensePoisha: Long
)

// Backup DTOs serialized with Moshi (KSP codegen, no reflection required)
@JsonClass(generateAdapter = true)
data class HisabXBackup(
    val appName: String = "HisabX",
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val people: List<BackupPerson> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val debts: List<BackupDebt> = emptyList(),
    val debtPayments: List<BackupDebtPayment> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val settings: List<BackupSetting> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupAccount(
    val uuid: String,
    val name: String,
    val type: String,
    val initialBalancePoisha: Long,
    val colorHex: String,
    val iconKey: String,
    val isArchived: Boolean = false,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupCategory(
    val uuid: String,
    val name: String,
    val type: String,
    val colorHex: String,
    val iconKey: String,
    val isDefault: Boolean = false,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupPerson(
    val uuid: String,
    val name: String,
    val phone: String = "",
    val note: String = "",
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupTransaction(
    val uuid: String,
    val type: String,
    val amountPoisha: Long,
    val accountUuid: String,
    val toAccountUuid: String? = null,
    val categoryUuid: String? = null,
    val note: String = "",
    val timestamp: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupDebt(
    val uuid: String,
    val personUuid: String,
    val direction: String,
    val principalPoisha: Long,
    val paidPoisha: Long,
    val accountUuid: String? = null,
    val date: Long,
    val dueDate: Long? = null,
    val note: String = "",
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupDebtPayment(
    val uuid: String,
    val debtUuid: String,
    val amountPoisha: Long,
    val accountUuid: String? = null,
    val date: Long,
    val note: String = "",
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupBudget(
    val uuid: String,
    val categoryUuid: String,
    val yearMonth: String,
    val limitPoisha: Long,
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupSetting(
    val key: String,
    val value: String,
    val updatedAt: Long
)

data class BackupPreview(
    val exportedAt: Long,
    val accountCount: Int,
    val categoryCount: Int,
    val personCount: Int,
    val transactionCount: Int,
    val debtCount: Int,
    val paymentCount: Int,
    val budgetCount: Int,
    val rawJson: String,
    val backup: HisabXBackup
)

data class RestoreSummary(
    val accountsImported: Int,
    val categoriesImported: Int,
    val peopleImported: Int,
    val transactionsImported: Int,
    val debtsImported: Int,
    val paymentsImported: Int,
    val budgetsImported: Int,
    val skippedDuplicates: Int
)
