package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.data.repository.BackupRepository
import com.example.data.repository.FinanceRepository
import com.example.data.repository.OpResult
import com.example.util.MoneyFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HisabXFinanceTest {

    private lateinit var db: HisabXDatabase
    private lateinit var financeRepo: FinanceRepository
    private lateinit var backupRepo: BackupRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HisabXDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        financeRepo = FinanceRepository(db)
        backupRepo = BackupRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `money formatter parses Bengali and English BDT into exact Poisha`() {
        assertEquals(125050L, MoneyFormatter.parseTakaToPoisha("১,২৫০.৫০"))
        assertEquals(50000L, MoneyFormatter.parseTakaToPoisha("500"))
        assertEquals(105L, MoneyFormatter.parseTakaToPoisha("1.05"))
        assertNull(MoneyFormatter.parseTakaToPoisha("0"))
        assertNull(MoneyFormatter.parseTakaToPoisha("-50"))
        assertNull(MoneyFormatter.parseTakaToPoisha("abc"))
        assertEquals(0L, MoneyFormatter.parseTakaToPoisha("০", allowZero = true))

        // Bangladeshi / South Asian comma grouping
        assertEquals("৳১,২৫,০০০", MoneyFormatter.formatPoisha(12_500_000L))
        assertEquals("৳৫০০.৫০", MoneyFormatter.formatPoisha(50_050L))
        assertEquals("-৳২৫০", MoneyFormatter.formatPoisha(-25_000L))
        assertEquals("+৳1,000", MoneyFormatter.formatPoisha(100_000L, showSign = true, useBengaliDigits = false))
    }

    @Test
    fun `account transfer preserves combined balance and keeps balances independent`() = runBlocking {
        financeRepo.ensureDefaultsSeeded()
        val accounts = financeRepo.activeAccountsFlow.first()
        val cash = accounts.first { it.type == AccountType.CASH }
        val bkash = accounts.first { it.type == AccountType.BKASH }
        val incomeCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.INCOME }
        val expenseCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.EXPENSE }

        // Add income 10,000 BDT to Cash
        val r1 = financeRepo.addTransaction(TransactionType.INCOME, 1_000_000L, cash.id, categoryId = incomeCat.id, note = "Salary")
        assertTrue(r1 is OpResult.Success)

        // Expense 1,500 BDT from Cash
        val r2 = financeRepo.addTransaction(TransactionType.EXPENSE, 150_000L, cash.id, categoryId = expenseCat.id, note = "Groceries")
        assertTrue(r2 is OpResult.Success)

        // Transfer 3,000 BDT from Cash to bKash
        val r3 = financeRepo.addTransaction(TransactionType.TRANSFER, 300_000L, cash.id, toAccountId = bkash.id, note = "Cash in")
        assertTrue(r3 is OpResult.Success)

        // Disallow self-transfer
        val bad = financeRepo.addTransaction(TransactionType.TRANSFER, 10_000L, cash.id, toAccountId = cash.id)
        assertTrue(bad is OpResult.Error)

        val balances = financeRepo.accountBalancesFlow.first().associate { it.account.id to it.balancePoisha }
        assertEquals(550_000L, balances[cash.id])   // 10000 - 1500 - 3000 = 5500
        assertEquals(300_000L, balances[bkash.id])  // 3000
        assertEquals(850_000L, balances.values.sum()) // Total invariant: 10000 - 1500 = 8500
    }

    @Test
    fun `partial debt repayments preserve original debt, prevent overpay, and handle deletion`() = runBlocking {
        financeRepo.ensureDefaultsSeeded()
        val cash = financeRepo.activeAccountsFlow.first().first { it.type == AccountType.CASH }

        // Add opening cash 5,000 BDT
        val incomeCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.INCOME }
        financeRepo.addTransaction(TransactionType.INCOME, 500_000L, cash.id, categoryId = incomeCat.id, note = "Opening")

        // Lend 2,000 BDT to Karim from Cash
        val addRes = financeRepo.addDebt(
            personName = "করিম",
            phone = "01700000000",
            direction = DebtDirection.RECEIVABLE,
            principalPoisha = 200_000L,
            accountId = cash.id,
            date = System.currentTimeMillis(),
            dueDate = null,
            note = "জরুরি প্রয়োজনে"
        )
        assertTrue(addRes is OpResult.Success)
        val debtId = (addRes as OpResult.Success).data

        // Cash should now be 3,000 BDT
        assertEquals(300_000L, financeRepo.accountBalancesFlow.first().first { it.account.id == cash.id }.balancePoisha)

        // Partial repayment 750 BDT into Cash
        val p1 = financeRepo.addDebtPayment(debtId, 75_000L, cash.id, System.currentTimeMillis(), "১ম কিস্তি")
        assertTrue(p1 is OpResult.Success)

        var debt = financeRepo.debtsWithDetailsFlow.first().first { it.debt.id == debtId }
        assertEquals(DebtStatus.ACTIVE, debt.debt.status)
        assertEquals(200_000L, debt.debt.principalPoisha) // Original principal never altered
        assertEquals(75_000L, debt.debt.paidPoisha)
        assertEquals(125_000L, debt.remainingPoisha)
        assertEquals(375_000L, financeRepo.accountBalancesFlow.first().first { it.account.id == cash.id }.balancePoisha)

        // Overpayment rejected (1,300 > remaining 1,250)
        val over = financeRepo.addDebtPayment(debtId, 130_000L, cash.id, System.currentTimeMillis(), "Too much")
        assertTrue(over is OpResult.Error)

        // Final payment 1,250 BDT settles debt while keeping original record & history
        val p2 = financeRepo.addDebtPayment(debtId, 125_000L, cash.id, System.currentTimeMillis(), "শেষ কিস্তি")
        assertTrue(p2 is OpResult.Success)

        debt = financeRepo.debtsWithDetailsFlow.first().first { it.debt.id == debtId }
        assertEquals(DebtStatus.SETTLED, debt.debt.status)
        assertEquals(0L, debt.remainingPoisha)
        assertEquals(2, debt.payments.size)
        assertEquals(500_000L, financeRepo.accountBalancesFlow.first().first { it.account.id == cash.id }.balancePoisha)

        // Deleting one repayment reopens debt as ACTIVE with exact remaining amount
        val latestPayment = debt.payments.first { it.amountPoisha == 125_000L }
        financeRepo.deleteDebtPayment(latestPayment)
        debt = financeRepo.debtsWithDetailsFlow.first().first { it.debt.id == debtId }
        assertEquals(DebtStatus.ACTIVE, debt.debt.status)
        assertEquals(125_000L, debt.remainingPoisha)
    }

    @Test
    fun `backup export validates schema and prevents duplicates on merge import`() = runBlocking {
        financeRepo.ensureDefaultsSeeded()
        val cash = financeRepo.activeAccountsFlow.first().first { it.type == AccountType.CASH }
        val incCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.INCOME }
        val expCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.EXPENSE }

        financeRepo.addTransaction(TransactionType.INCOME, 800_000L, cash.id, categoryId = incCat.id, note = "Bonus")
        financeRepo.addDebt("রহিম", "01811111111", DebtDirection.PAYABLE, 100_000L, null, System.currentTimeMillis(), null, "বাকি")
        financeRepo.upsertBudget(expCat.id, "2026-12", 500_000L, "মাসিক বাজার")

        val json = backupRepo.exportToJson()
        assertTrue(json.contains("\"appName\": \"HisabX\""))

        // Reject malformed or foreign backup
        assertTrue(backupRepo.validateAndParse("{\"appName\":\"OtherApp\"}") is OpResult.Error)
        assertTrue(backupRepo.validateAndParse("not-json") is OpResult.Error)

        val previewRes = backupRepo.validateAndParse(json)
        assertTrue(previewRes is OpResult.Success)
        val preview = (previewRes as OpResult.Success).data
        assertEquals(1, preview.transactionCount)
        assertEquals(1, preview.debtCount)
        assertEquals(1, preview.budgetCount)

        // Merge into existing DB must skip ALL duplicates
        val mergeRes = backupRepo.restore(preview.backup, replaceExisting = false)
        assertTrue(mergeRes is OpResult.Success)
        val mergeSummary = (mergeRes as OpResult.Success).data
        assertEquals(0, mergeSummary.transactionsImported)
        assertEquals(0, mergeSummary.debtsImported)
        assertEquals(0, mergeSummary.budgetsImported)
        assertTrue(mergeSummary.skippedDuplicates >= 3)

        // Replace-All cleanly restores exact records
        val replaceRes = backupRepo.restore(preview.backup, replaceExisting = true)
        assertTrue(replaceRes is OpResult.Success)
        assertEquals(1, financeRepo.allTransactionsFlow.first().size)
        assertEquals(1, financeRepo.allDebtsFlow.first().size)
        assertEquals(1, financeRepo.allBudgetsFlow.first().size)
    }

    @Test
    fun `prevent duplicate accidental transaction submission within 60 seconds`() = runBlocking {
        financeRepo.ensureDefaultsSeeded()
        val cash = financeRepo.activeAccountsFlow.first().first { it.type == AccountType.CASH }
        val expCat = financeRepo.allCategoriesFlow.first().first { it.type == TransactionType.EXPENSE }
        val now = System.currentTimeMillis()

        val first = financeRepo.addTransaction(TransactionType.EXPENSE, 50_000L, cash.id, categoryId = expCat.id, note = "Lunch", timestamp = now)
        val dup = financeRepo.addTransaction(TransactionType.EXPENSE, 50_000L, cash.id, categoryId = expCat.id, note = "Lunch", timestamp = now + 5_000L)

        assertTrue(first is OpResult.Success)
        assertTrue(dup is OpResult.Error)
    }

    @Test
    fun `firstGrapheme preserves Bengali vowel signs and month labels are complete`() {
        assertEquals("মো", MoneyFormatter.firstGrapheme("মো: লাকিবুল হাসান জয়"))
        assertEquals("ক", MoneyFormatter.firstGrapheme("করিম"))
        assertEquals("?", MoneyFormatter.firstGrapheme("   "))
        for (m in 0..11) {
            val label = com.example.util.DateTimeUtils.formatMonthTinyBn(m)
            assertTrue("Expected non-blank label for month $m", label.isNotBlank())
        }
    }

    @Test
    fun `cannot delete the last remaining active wallet`() = runBlocking {
        val id = (financeRepo.addAccount("একমাত্র ওয়ালেট", AccountType.CASH, 0L, "#087F68", "payments") as OpResult.Success).data
        val acc = financeRepo.activeAccountsFlow.first().first { it.id == id }
        val res = financeRepo.deleteAccount(acc)
        assertTrue(res is OpResult.Error)
    }

    @Test
    fun `backup rejects empty accounts list and invalid budget yearMonth`() {
        val emptyAccJson = """{"appName":"HisabX","schemaVersion":2,"exportedAt":1,"accounts":[],"categories":[],"people":[],"transactions":[],"debts":[],"debtPayments":[],"budgets":[],"settings":[]}"""
        assertTrue(backupRepo.validateAndParse(emptyAccJson) is OpResult.Error)

        val badBudgetJson = """{"appName":"HisabX","schemaVersion":2,"exportedAt":1,"accounts":[{"uuid":"a1","name":"Cash","type":"CASH","initialBalancePoisha":0,"colorHex":"#087F68","iconKey":"payments","createdAt":1}],"categories":[{"uuid":"c1","name":"Food","type":"EXPENSE","colorHex":"#DC625B","iconKey":"restaurant","createdAt":1}],"people":[],"transactions":[],"debts":[],"debtPayments":[],"budgets":[{"uuid":"b1","categoryUuid":"c1","yearMonth":"2026-13","limitPoisha":50000,"createdAt":1,"updatedAt":1}],"settings":[]}"""
        assertTrue(backupRepo.validateAndParse(badBudgetJson) is OpResult.Error)
    }
}
