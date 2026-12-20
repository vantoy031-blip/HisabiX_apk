package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

object AccountType {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val BKASH = "BKASH"
    const val NAGAD = "NAGAD"
    const val CUSTOM = "CUSTOM"

    val ALL = listOf(CASH, BANK, BKASH, NAGAD, CUSTOM)

    fun labelBn(type: String): String = when (type) {
        CASH -> "নগদ টাকা"
        BANK -> "ব্যাংক"
        BKASH -> "বিকাশ"
        NAGAD -> "নগদ"
        else -> "কাস্টম"
    }
}

object TransactionType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER = "TRANSFER"

    fun labelBn(type: String): String = when (type) {
        INCOME -> "আয়"
        EXPENSE -> "ব্যয়"
        TRANSFER -> "স্থানান্তর"
        else -> type
    }
}

object DebtDirection {
    const val RECEIVABLE = "RECEIVABLE" // আমি পাবো (Lent money)
    const val PAYABLE = "PAYABLE"       // আমি দেবো (Borrowed money)
}

object DebtStatus {
    const val ACTIVE = "ACTIVE"
    const val SETTLED = "SETTLED"
}

object SettingKeys {
    const val USE_BENGALI_DIGITS = "use_bengali_digits"
    const val DEFAULT_ACCOUNT_ID = "default_account_id"
    const val LAST_BACKUP_TIME = "last_backup_time"
    const val USER_DISPLAY_NAME = "user_display_name"
}

@Entity(
    tableName = "accounts",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["name"], unique = true)
    ]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String,
    @ColumnInfo(name = "initial_balance_poisha") val initialBalancePoisha: Long = 0L,
    @ColumnInfo(name = "color_hex") val colorHex: String = "#087F68",
    @ColumnInfo(name = "icon_key") val iconKey: String = "wallet",
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["name", "type"], unique = true),
        Index(value = ["type"])
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String, // INCOME or EXPENSE
    @ColumnInfo(name = "color_hex") val colorHex: String = "#087F68",
    @ColumnInfo(name = "icon_key") val iconKey: String = "category",
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["to_account_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["account_id"]),
        Index(value = ["to_account_id"]),
        Index(value = ["category_id"]),
        Index(value = ["timestamp"]),
        Index(value = ["type"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val type: String, // INCOME, EXPENSE, TRANSFER
    @ColumnInfo(name = "amount_poisha") val amountPoisha: Long,
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "to_account_id") val toAccountId: Long? = null,
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "people",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["name"])
    ]
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["person_id"]),
        Index(value = ["account_id"]),
        Index(value = ["direction"]),
        Index(value = ["status"]),
        Index(value = ["due_date"])
    ]
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "person_id") val personId: Long,
    val direction: String, // RECEIVABLE or PAYABLE
    @ColumnInfo(name = "principal_poisha") val principalPoisha: Long,
    @ColumnInfo(name = "paid_poisha") val paidPoisha: Long = 0L,
    @ColumnInfo(name = "account_id") val accountId: Long? = null,
    val date: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "due_date") val dueDate: Long? = null,
    val note: String = "",
    val status: String = DebtStatus.ACTIVE,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
) {
    val remainingPoisha: Long
        get() = (principalPoisha - paidPoisha).coerceAtLeast(0L)
}

@Entity(
    tableName = "debt_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["debt_id"]),
        Index(value = ["account_id"]),
        Index(value = ["date"])
    ]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "debt_id") val debtId: Long,
    @ColumnInfo(name = "amount_poisha") val amountPoisha: Long,
    @ColumnInfo(name = "account_id") val accountId: Long? = null,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["category_id", "year_month"], unique = true),
        Index(value = ["year_month"])
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "year_month") val yearMonth: String, // YYYY-MM
    @ColumnInfo(name = "limit_poisha") val limitPoisha: Long,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
