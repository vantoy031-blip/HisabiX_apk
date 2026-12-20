package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        PersonEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        BudgetEntity::class,
        AppSettingEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HisabXDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun personDao(): PersonDao
    abstract fun debtDao(): DebtDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun budgetDao(): BudgetDao
    abstract fun appSettingDao(): AppSettingDao

    companion object {
        private const val DB_NAME = "hisabx_offline.db"

        /**
         * Example explicit schema migration (v1 -> v2) adding the optional `note` column to budgets
         * and ensuring UUID indexes exist so user financial records are safely preserved on upgrade.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add note column to budgets if upgrading from v1
                try {
                    db.execSQL("ALTER TABLE budgets ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                    // Column already exists
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_due_date ON debts(due_date)")
            }
        }

        @Volatile
        private var INSTANCE: HisabXDatabase? = null

        fun getInstance(context: Context): HisabXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabXDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { seedDefaults(it) }
                }
            }
        }

        private val seedMutex = Mutex()

        /**
         * Seeds ONLY structural defaults (zero-balance wallets & Bengali categories).
         * Never seeds fake balances, demo transactions, or fake debts.
         * Guarded by a Mutex so Room onCreate callback and ViewModel init cannot race.
         */
        suspend fun seedDefaults(database: HisabXDatabase) = seedMutex.withLock {
            val accountDao = database.accountDao()
            if (accountDao.getAllAccountsOnce().isEmpty()) {
                val now = System.currentTimeMillis()
                val starterAccounts = listOf(
                    AccountEntity(name = "নগদ টাকা", type = AccountType.CASH, initialBalancePoisha = 0L, colorHex = "#087F68", iconKey = "payments", createdAt = now),
                    AccountEntity(name = "ব্যাংক অ্যাকাউন্ট", type = AccountType.BANK, initialBalancePoisha = 0L, colorHex = "#3E6B89", iconKey = "account_balance", createdAt = now),
                    AccountEntity(name = "বিকাশ", type = AccountType.BKASH, initialBalancePoisha = 0L, colorHex = "#C2185B", iconKey = "phone_android", createdAt = now),
                    AccountEntity(name = "নগদ", type = AccountType.NAGAD, initialBalancePoisha = 0L, colorHex = "#E65100", iconKey = "account_balance_wallet", createdAt = now)
                )
                starterAccounts.forEach { runCatching { accountDao.insert(it) } }
            }

            val categoryDao = database.categoryDao()
            if (categoryDao.getAllOnce().isEmpty()) {
                val now = System.currentTimeMillis()
                val incomeCategories = listOf(
                    CategoryEntity(name = "বেতন", type = TransactionType.INCOME, colorHex = "#15966C", iconKey = "work", isDefault = true, createdAt = now),
                    CategoryEntity(name = "ব্যবসা", type = TransactionType.INCOME, colorHex = "#087F68", iconKey = "store", isDefault = true, createdAt = now),
                    CategoryEntity(name = "ফ্রিল্যান্সিং", type = TransactionType.INCOME, colorHex = "#2B8A9E", iconKey = "laptop", isDefault = true, createdAt = now),
                    CategoryEntity(name = "উপহার", type = TransactionType.INCOME, colorHex = "#6B5B95", iconKey = "card_giftcard", isDefault = true, createdAt = now),
                    CategoryEntity(name = "বোনাস", type = TransactionType.INCOME, colorHex = "#0B8A72", iconKey = "trending_up", isDefault = true, createdAt = now),
                    CategoryEntity(name = "অন্যান্য আয়", type = TransactionType.INCOME, colorHex = "#5D7A6E", iconKey = "add_circle", isDefault = true, createdAt = now)
                )
                val expenseCategories = listOf(
                    CategoryEntity(name = "বাজার", type = TransactionType.EXPENSE, colorHex = "#DC625B", iconKey = "shopping_basket", isDefault = true, createdAt = now),
                    CategoryEntity(name = "খাবার", type = TransactionType.EXPENSE, colorHex = "#D97706", iconKey = "restaurant", isDefault = true, createdAt = now),
                    CategoryEntity(name = "যাতায়াত", type = TransactionType.EXPENSE, colorHex = "#3E6B89", iconKey = "directions_bus", isDefault = true, createdAt = now),
                    CategoryEntity(name = "বাসা ভাড়া", type = TransactionType.EXPENSE, colorHex = "#6B5B95", iconKey = "home", isDefault = true, createdAt = now),
                    CategoryEntity(name = "বিল ও ইউটিলিটি", type = TransactionType.EXPENSE, colorHex = "#2B8A9E", iconKey = "receipt_long", isDefault = true, createdAt = now),
                    CategoryEntity(name = "স্বাস্থ্য", type = TransactionType.EXPENSE, colorHex = "#C0567B", iconKey = "medical_services", isDefault = true, createdAt = now),
                    CategoryEntity(name = "শিক্ষা", type = TransactionType.EXPENSE, colorHex = "#087F68", iconKey = "school", isDefault = true, createdAt = now),
                    CategoryEntity(name = "কেনাকাটা", type = TransactionType.EXPENSE, colorHex = "#A36A3A", iconKey = "shopping_bag", isDefault = true, createdAt = now),
                    CategoryEntity(name = "মোবাইল ও ইন্টারনেট", type = TransactionType.EXPENSE, colorHex = "#3E6B89", iconKey = "wifi", isDefault = true, createdAt = now),
                    CategoryEntity(name = "বিনোদন", type = TransactionType.EXPENSE, colorHex = "#C2185B", iconKey = "movie", isDefault = true, createdAt = now),
                    CategoryEntity(name = "অন্যান্য ব্যয়", type = TransactionType.EXPENSE, colorHex = "#71817C", iconKey = "category", isDefault = true, createdAt = now)
                )
                (incomeCategories + expenseCategories).forEach { runCatching { categoryDao.insert(it) } }
            }

            val settingDao = database.appSettingDao()
            if (settingDao.getValue(SettingKeys.USE_BENGALI_DIGITS) == null) {
                settingDao.upsert(AppSettingEntity(SettingKeys.USE_BENGALI_DIGITS, "true"))
            }
        }
    }
}
