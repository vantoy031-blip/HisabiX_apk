package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class BackupRepository(private val db: HisabXDatabase) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val backupAdapter = moshi.adapter(HisabXBackup::class.java).indent("  ")

    suspend fun exportToJson(): String {
        val accounts = db.accountDao().getAllAccountsOnce()
        val categories = db.categoryDao().getAllOnce()
        val people = db.personDao().getAllOnce()
        val transactions = db.transactionDao().getAllOnce()
        val debts = db.debtDao().getAllOnce()
        val payments = db.debtPaymentDao().getAllOnce()
        val budgets = db.budgetDao().getAllOnce()
        val settings = db.appSettingDao().getAllOnce()

        val accountUuidById = accounts.associate { it.id to it.uuid }
        val categoryUuidById = categories.associate { it.id to it.uuid }
        val personUuidById = people.associate { it.id to it.uuid }
        val debtUuidById = debts.associate { it.id to it.uuid }

        val backup = HisabXBackup(
            appName = "HisabX",
            schemaVersion = 2,
            exportedAt = System.currentTimeMillis(),
            accounts = accounts.map {
                BackupAccount(it.uuid, it.name, it.type, it.initialBalancePoisha, it.colorHex, it.iconKey, it.isArchived, it.createdAt)
            },
            categories = categories.map {
                BackupCategory(it.uuid, it.name, it.type, it.colorHex, it.iconKey, it.isDefault, it.createdAt)
            },
            people = people.map {
                BackupPerson(it.uuid, it.name, it.phone, it.note, it.createdAt)
            },
            transactions = transactions.mapNotNull { tx ->
                val accUuid = accountUuidById[tx.accountId] ?: return@mapNotNull null
                BackupTransaction(
                    uuid = tx.uuid,
                    type = tx.type,
                    amountPoisha = tx.amountPoisha,
                    accountUuid = accUuid,
                    toAccountUuid = tx.toAccountId?.let { accountUuidById[it] },
                    categoryUuid = tx.categoryId?.let { categoryUuidById[it] },
                    note = tx.note,
                    timestamp = tx.timestamp,
                    createdAt = tx.createdAt,
                    updatedAt = tx.updatedAt
                )
            },
            debts = debts.mapNotNull { d ->
                val personUuid = personUuidById[d.personId] ?: return@mapNotNull null
                BackupDebt(
                    uuid = d.uuid,
                    personUuid = personUuid,
                    direction = d.direction,
                    principalPoisha = d.principalPoisha,
                    paidPoisha = d.paidPoisha,
                    accountUuid = d.accountId?.let { accountUuidById[it] },
                    date = d.date,
                    dueDate = d.dueDate,
                    note = d.note,
                    status = d.status,
                    createdAt = d.createdAt,
                    updatedAt = d.updatedAt
                )
            },
            debtPayments = payments.mapNotNull { p ->
                val debtUuid = debtUuidById[p.debtId] ?: return@mapNotNull null
                BackupDebtPayment(
                    uuid = p.uuid,
                    debtUuid = debtUuid,
                    amountPoisha = p.amountPoisha,
                    accountUuid = p.accountId?.let { accountUuidById[it] },
                    date = p.date,
                    note = p.note,
                    createdAt = p.createdAt
                )
            },
            budgets = budgets.mapNotNull { b ->
                val catUuid = categoryUuidById[b.categoryId] ?: return@mapNotNull null
                BackupBudget(
                    uuid = b.uuid,
                    categoryUuid = catUuid,
                    yearMonth = b.yearMonth,
                    limitPoisha = b.limitPoisha,
                    note = b.note,
                    createdAt = b.createdAt,
                    updatedAt = b.updatedAt
                )
            },
            settings = settings.map {
                BackupSetting(it.key, it.value, it.updatedAt)
            }
        )
        return backupAdapter.toJson(backup)
    }

    fun validateAndParse(json: String): OpResult<BackupPreview> {
        if (json.isBlank()) return OpResult.Error("ব্যাকআপ ফাইলটি খালি")
        val backup = try {
            backupAdapter.fromJson(json)
        } catch (_: Exception) {
            return OpResult.Error("অবৈধ ব্যাকআপ ফাইল ফরম্যাট (JSON পড়া যায়নি)")
        } ?: return OpResult.Error("ব্যাকআপ ফাইলটি পড়া যায়নি")

        if (backup.appName != "HisabX") {
            return OpResult.Error("এটি HisabX-এর বৈধ ব্যাকআপ ফাইল নয়")
        }
        if (backup.schemaVersion < 1 || backup.schemaVersion > 2) {
            return OpResult.Error("অসমর্থিত ব্যাকআপ ভার্সন: ${backup.schemaVersion}")
        }
        val validTxTypes = setOf(TransactionType.INCOME, TransactionType.EXPENSE, TransactionType.TRANSFER)
        val validDirections = setOf(DebtDirection.RECEIVABLE, DebtDirection.PAYABLE)
        val yearMonthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")

        val accountUuids = backup.accounts.map { it.uuid }.toSet()
        val categoryUuids = backup.categories.map { it.uuid }.toSet()
        if (backup.accounts.isEmpty()) {
            return OpResult.Error("ব্যাকআপে কোনো অ্যাকাউন্টের তথ্য নেই")
        }
        for (tx in backup.transactions) {
            if (tx.amountPoisha <= 0L) return OpResult.Error("ব্যাকআপে অবৈধ লেনদেনের পরিমাণ পাওয়া গেছে")
            if (tx.type !in validTxTypes) return OpResult.Error("ব্যাকআপে অজানা লেনদেনের ধরন পাওয়া গেছে")
            if (tx.accountUuid !in accountUuids) return OpResult.Error("ব্যাকআপে অনুপস্থিত অ্যাকাউন্ট রেফারেন্স রয়েছে")
            if (tx.type == TransactionType.TRANSFER && (tx.toAccountUuid == null || tx.toAccountUuid !in accountUuids || tx.toAccountUuid == tx.accountUuid)) {
                return OpResult.Error("ব্যাকআপে অবৈধ স্থানান্তর অ্যাকাউন্ট রয়েছে")
            }
            if (tx.categoryUuid != null && tx.categoryUuid !in categoryUuids) {
                return OpResult.Error("ব্যাকআপে অনুপস্থিত ক্যাটাগরি রেফারেন্স রয়েছে")
            }
        }
        val personUuids = backup.people.map { it.uuid }.toSet()
        for (d in backup.debts) {
            if (d.principalPoisha <= 0L || d.paidPoisha < 0L || d.paidPoisha > d.principalPoisha) {
                return OpResult.Error("ব্যাকআপে অবৈধ ধারের হিসাব পাওয়া গেছে")
            }
            if (d.direction !in validDirections) return OpResult.Error("ব্যাকআপে অজানা ধারের ধরন পাওয়া গেছে")
            if (d.personUuid !in personUuids) return OpResult.Error("ব্যাকআপে অনুপস্থিত ব্যক্তির তথ্য রয়েছে")
            if (d.accountUuid != null && d.accountUuid !in accountUuids) {
                return OpResult.Error("ব্যাকআপে অনুপস্থিত ধারের ওয়ালেট রেফারেন্স রয়েছে")
            }
        }
        val debtUuids = backup.debts.map { it.uuid }.toSet()
        for (p in backup.debtPayments) {
            if (p.amountPoisha <= 0L) return OpResult.Error("ব্যাকআপে অবৈধ পরিশোধের পরিমাণ পাওয়া গেছে")
            if (p.debtUuid !in debtUuids) return OpResult.Error("ব্যাকআপে অনুপস্থিত ধারের রেফারেন্স রয়েছে")
            if (p.accountUuid != null && p.accountUuid !in accountUuids) {
                return OpResult.Error("ব্যাকআপে অনুপস্থিত পরিশোধের ওয়ালেট রেফারেন্স রয়েছে")
            }
        }
        for (b in backup.budgets) {
            if (b.limitPoisha <= 0L) return OpResult.Error("ব্যাকআপে অবৈধ বাজেটের পরিমাণ পাওয়া গেছে")
            if (b.categoryUuid !in categoryUuids) return OpResult.Error("ব্যাকআপে অনুপস্থিত বাজেট ক্যাটাগরি রয়েছে")
            if (!yearMonthRegex.matches(b.yearMonth)) return OpResult.Error("ব্যাকআপে অবৈধ বাজেট মাসের ফরম্যাট রয়েছে")
        }

        return OpResult.Success(
            BackupPreview(
                exportedAt = backup.exportedAt,
                accountCount = backup.accounts.size,
                categoryCount = backup.categories.size,
                personCount = backup.people.size,
                transactionCount = backup.transactions.size,
                debtCount = backup.debts.size,
                paymentCount = backup.debtPayments.size,
                budgetCount = backup.budgets.size,
                rawJson = json,
                backup = backup
            )
        )
    }

    /**
     * Restores a validated backup atomically.
     * - If replaceExisting == false (Merge): preserves existing rows and skips duplicates by UUID or natural key.
     * - If replaceExisting == true: clears existing tables and replaces with backup inside a single SQLite transaction.
     */
    suspend fun restore(backup: HisabXBackup, replaceExisting: Boolean): OpResult<RestoreSummary> {
        return try {
            val summary = db.withTransaction {
                if (replaceExisting) {
                    db.debtPaymentDao().deleteAll()
                    db.debtDao().deleteAll()
                    db.transactionDao().deleteAll()
                    db.budgetDao().deleteAll()
                    db.personDao().deleteAll()
                    db.categoryDao().deleteAll()
                    db.accountDao().deleteAll()
                    db.appSettingDao().deleteAll()
                }

                var accImported = 0
                var catImported = 0
                var peopleImported = 0
                var txImported = 0
                var debtImported = 0
                var payImported = 0
                var budgetImported = 0
                var skipped = 0

                val accountIdByUuid = mutableMapOf<String, Long>()
                val categoryIdByUuid = mutableMapOf<String, Long>()
                val personIdByUuid = mutableMapOf<String, Long>()
                val debtIdByUuid = mutableMapOf<String, Long>()

                for (a in backup.accounts) {
                    val existing = db.accountDao().getByUuid(a.uuid) ?: db.accountDao().getByNameIgnoreCase(a.name)
                    if (existing != null) {
                        accountIdByUuid[a.uuid] = existing.id
                        skipped++
                    } else {
                        val id = db.accountDao().insert(
                            AccountEntity(
                                uuid = a.uuid,
                                name = a.name,
                                type = a.type,
                                initialBalancePoisha = a.initialBalancePoisha,
                                colorHex = a.colorHex,
                                iconKey = a.iconKey,
                                isArchived = a.isArchived,
                                createdAt = a.createdAt
                            )
                        )
                        accountIdByUuid[a.uuid] = id
                        accImported++
                    }
                }

                for (c in backup.categories) {
                    val existing = db.categoryDao().getByUuid(c.uuid) ?: db.categoryDao().getByNameAndType(c.name, c.type)
                    if (existing != null) {
                        categoryIdByUuid[c.uuid] = existing.id
                        skipped++
                    } else {
                        val id = db.categoryDao().insert(
                            CategoryEntity(
                                uuid = c.uuid,
                                name = c.name,
                                type = c.type,
                                colorHex = c.colorHex,
                                iconKey = c.iconKey,
                                isDefault = c.isDefault,
                                createdAt = c.createdAt
                            )
                        )
                        categoryIdByUuid[c.uuid] = id
                        catImported++
                    }
                }

                for (p in backup.people) {
                    val existing = db.personDao().getByUuid(p.uuid) ?: db.personDao().getByNameAndPhone(p.name, p.phone)
                    if (existing != null) {
                        personIdByUuid[p.uuid] = existing.id
                        skipped++
                    } else {
                        val id = db.personDao().insert(
                            PersonEntity(
                                uuid = p.uuid,
                                name = p.name,
                                phone = p.phone,
                                note = p.note,
                                createdAt = p.createdAt
                            )
                        )
                        personIdByUuid[p.uuid] = id
                        peopleImported++
                    }
                }

                for (tx in backup.transactions) {
                    if (db.transactionDao().getByUuid(tx.uuid) != null) {
                        skipped++
                        continue
                    }
                    val accountId = accountIdByUuid[tx.accountUuid] ?: continue
                    val toAccountId = tx.toAccountUuid?.let { accountIdByUuid[it] }
                    val categoryId = tx.categoryUuid?.let { categoryIdByUuid[it] }
                    db.transactionDao().insert(
                        TransactionEntity(
                            uuid = tx.uuid,
                            type = tx.type,
                            amountPoisha = tx.amountPoisha,
                            accountId = accountId,
                            toAccountId = toAccountId,
                            categoryId = categoryId,
                            note = tx.note,
                            timestamp = tx.timestamp,
                            createdAt = tx.createdAt,
                            updatedAt = tx.updatedAt
                        )
                    )
                    txImported++
                }

                for (d in backup.debts) {
                    val existing = db.debtDao().getByUuid(d.uuid)
                    if (existing != null) {
                        debtIdByUuid[d.uuid] = existing.id
                        skipped++
                        continue
                    }
                    val personId = personIdByUuid[d.personUuid] ?: continue
                    val accountId = d.accountUuid?.let { accountIdByUuid[it] }
                    val id = db.debtDao().insert(
                        DebtEntity(
                            uuid = d.uuid,
                            personId = personId,
                            direction = d.direction,
                            principalPoisha = d.principalPoisha,
                            paidPoisha = 0L, // Recalculated accurately from payments below
                            accountId = accountId,
                            date = d.date,
                            dueDate = d.dueDate,
                            note = d.note,
                            status = DebtStatus.ACTIVE,
                            createdAt = d.createdAt,
                            updatedAt = d.updatedAt
                        )
                    )
                    debtIdByUuid[d.uuid] = id
                    debtImported++
                }

                val affectedDebtIds = mutableSetOf<Long>()
                for (pay in backup.debtPayments) {
                    if (db.debtPaymentDao().getByUuid(pay.uuid) != null) {
                        skipped++
                        continue
                    }
                    val debtId = debtIdByUuid[pay.debtUuid] ?: continue
                    val accountId = pay.accountUuid?.let { accountIdByUuid[it] }
                    db.debtPaymentDao().insert(
                        DebtPaymentEntity(
                            uuid = pay.uuid,
                            debtId = debtId,
                            amountPoisha = pay.amountPoisha,
                            accountId = accountId,
                            date = pay.date,
                            note = pay.note,
                            createdAt = pay.createdAt
                        )
                    )
                    affectedDebtIds.add(debtId)
                    payImported++
                }

                // Reconcile paidPoisha & status strictly from persisted payment rows
                for (debtId in affectedDebtIds) {
                    val debt = db.debtDao().getById(debtId) ?: continue
                    val sumPaid = db.debtPaymentDao().sumPaymentsForDebt(debtId).coerceAtMost(debt.principalPoisha)
                    val status = if (sumPaid >= debt.principalPoisha) DebtStatus.SETTLED else DebtStatus.ACTIVE
                    db.debtDao().update(debt.copy(paidPoisha = sumPaid, status = status))
                }

                for (b in backup.budgets) {
                    val catId = categoryIdByUuid[b.categoryUuid] ?: continue
                    if (db.budgetDao().getByUuid(b.uuid) != null || db.budgetDao().getByCategoryAndMonth(catId, b.yearMonth) != null) {
                        skipped++
                        continue
                    }
                    db.budgetDao().insert(
                        BudgetEntity(
                            uuid = b.uuid,
                            categoryId = catId,
                            yearMonth = b.yearMonth,
                            limitPoisha = b.limitPoisha,
                            note = b.note,
                            createdAt = b.createdAt,
                            updatedAt = b.updatedAt
                        )
                    )
                    budgetImported++
                }

                for (s in backup.settings) {
                    db.appSettingDao().upsert(AppSettingEntity(s.key, s.value, s.updatedAt))
                }
                db.appSettingDao().upsert(
                    AppSettingEntity(SettingKeys.LAST_BACKUP_TIME, System.currentTimeMillis().toString())
                )

                RestoreSummary(
                    accountsImported = accImported,
                    categoriesImported = catImported,
                    peopleImported = peopleImported,
                    transactionsImported = txImported,
                    debtsImported = debtImported,
                    paymentsImported = payImported,
                    budgetsImported = budgetImported,
                    skippedDuplicates = skipped
                )
            }
            OpResult.Success(summary)
        } catch (e: Exception) {
            OpResult.Error("রিস্টোর ব্যর্থ হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }
}
