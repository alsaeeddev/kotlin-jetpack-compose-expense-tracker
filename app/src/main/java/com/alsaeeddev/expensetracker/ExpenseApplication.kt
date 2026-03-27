package com.alsaeeddev.expensetracker

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.alsaeeddev.expensetracker.auth.AuthRepository
import com.alsaeeddev.expensetracker.data.ExpenseDatabase
import com.alsaeeddev.expensetracker.data.ExpenseRepository
import com.alsaeeddev.expensetracker.data.SyncExpenseRepository
import com.alsaeeddev.expensetracker.sync.ExpenseSyncWorker
import java.util.concurrent.TimeUnit

class ExpenseApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppDataContainer(this)
        schedulePeriodicSync()
    }

    fun schedulePeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicSyncRequest =
            PeriodicWorkRequestBuilder<ExpenseSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "expense_periodic_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicSyncRequest
        )
    }
}

interface AppContainer {
    val expenseRepository: ExpenseRepository
    val authRepository: AuthRepository
    val expenseDatabase: ExpenseDatabase
}

class AppDataContainer(private val context: android.content.Context) : AppContainer {
    override val expenseDatabase: ExpenseDatabase by lazy {
        ExpenseDatabase.getDatabase(context)
    }
    override val expenseRepository: ExpenseRepository by lazy {
        SyncExpenseRepository(expenseDatabase.expenseDao(), context)
    }
    override val authRepository: AuthRepository by lazy {
        AuthRepository()
    }
}
