package com.alsaeeddev.expensetracker.data

import android.content.Context
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.alsaeeddev.expensetracker.sync.ExpenseSyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val TAG = "ExpenseRepository"

interface ExpenseRepository {
    fun getAllExpensesStream(): Flow<List<Expense>>
    fun getExpenseStream(id: Int): Flow<Expense?>
    suspend fun insertExpense(expense: Expense)
    suspend fun deleteExpense(expense: Expense)
    suspend fun updateExpense(expense: Expense)
    suspend fun deleteExpenses(expenses: List<Expense>)
    suspend fun clearAllData()
    fun enqueueSyncWork()
    fun getIsSyncingStream(): Flow<Boolean>
}

// ─── Pure offline (no sync) — kept for tests or non-authenticated use ─────────
class OfflineExpenseRepository(private val expenseDao: ExpenseDao) : ExpenseRepository {
    override fun getAllExpensesStream(): Flow<List<Expense>> = expenseDao.getAllExpenses()
    override fun getExpenseStream(id: Int): Flow<Expense?> = expenseDao.getExpense(id)
    override suspend fun insertExpense(expense: Expense) = expenseDao.insert(expense)
    override suspend fun deleteExpense(expense: Expense) = expenseDao.delete(expense)
    override suspend fun updateExpense(expense: Expense) = expenseDao.update(expense)
    override suspend fun deleteExpenses(expenses: List<Expense>) {
        expenses.forEach { expenseDao.delete(it) }
    }
    override suspend fun clearAllData() = expenseDao.deleteAll()
    override fun enqueueSyncWork() { /* No-op */ }
    override fun getIsSyncingStream(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
}

// ─── Offline-first with Firestore sync ────────────────────────────────────────
/**
 * Every write goes to Room first (PENDING status), then a one-time
 * [ExpenseSyncWorker] is enqueued.  The UI always reads from Room.
 * Deleted rows are NEVER physically removed from Room here — only the
 * sync worker removes them after Firestore deletion succeeds.
 */
class SyncExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val context: Context
) : ExpenseRepository {

    override fun getIsSyncingStream(): Flow<Boolean> {
        return WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow("expense_periodic_sync")
            .map { infos ->
                infos.any { it.state == androidx.work.WorkInfo.State.RUNNING }
            }
    }

    /** Hide DELETED tombstones from the UI */
    override fun getAllExpensesStream(): Flow<List<Expense>> =
        expenseDao.getAllExpenses()   // DAO already filters out DELETED rows

    override fun getExpenseStream(id: Int): Flow<Expense?> = expenseDao.getExpense(id)

    override suspend fun insertExpense(expense: Expense) {
        val now = System.currentTimeMillis()
        // Generate a stable Firestore ID upfront so we can track it
        val firestoreId = "local_${expense.timestamp}_${expense.amount}"
        val toInsert = expense.copy(
            syncStatus  = SyncStatus.PENDING,
            lastUpdated = now,
            firestoreId = firestoreId
        )
        expenseDao.insert(toInsert)
        Log.d(TAG, "Inserted expense locally, enqueueing sync")
        enqueueSyncWork()
    }

    override suspend fun updateExpense(expense: Expense) {
        val updated = expense.copy(
            syncStatus  = SyncStatus.PENDING,
            lastUpdated = System.currentTimeMillis()
        )
        expenseDao.update(updated)
        Log.d(TAG, "Updated expense ${expense.id} locally, enqueueing sync")
        enqueueSyncWork()
    }


    override suspend fun deleteExpense(expense: Expense) {
        // Mark as DELETED — the sync worker will push the deletion to Firestore,
        // then physically delete the row from Room.
        val deleted = expense.copy(syncStatus = SyncStatus.DELETED)
        expenseDao.update(deleted)
        Log.d(TAG, "Marked expense ${expense.id} as DELETED, enqueueing sync")
        enqueueSyncWork()
    }

    override suspend fun deleteExpenses(expenses: List<Expense>) {
        if (expenses.isEmpty()) return
        expenses.forEach { expense ->
            val deleted = expense.copy(syncStatus = SyncStatus.DELETED)
            expenseDao.update(deleted)
        }
        Log.d(TAG, "Marked ${expenses.size} expenses as DELETED, enqueueing sync")
        enqueueSyncWork()
    }

    override suspend fun clearAllData() {
        expenseDao.deleteAll()
        Log.d(TAG, "Cleared all local room data")
    }

    override fun enqueueSyncWork() {
        Log.d(TAG, "Manual sync enqueued")
        val request = OneTimeWorkRequestBuilder<ExpenseSyncWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
