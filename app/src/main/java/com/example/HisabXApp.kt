package com.example

import android.app.Application
import com.example.data.local.HisabXDatabase
import com.example.data.repository.BackupRepository
import com.example.data.repository.FinanceRepository

class HisabXApp : Application() {
    val database: HisabXDatabase by lazy { HisabXDatabase.getInstance(this) }
    val financeRepository: FinanceRepository by lazy { FinanceRepository(database) }
    val backupRepository: BackupRepository by lazy { BackupRepository(database) }
}
