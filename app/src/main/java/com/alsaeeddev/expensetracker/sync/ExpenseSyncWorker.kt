package com.alsaeeddev.expensetracker.sync

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.WorkerParameters
import com.alsaeeddev.expensetracker.ExpenseApplication
import com.alsaeeddev.expensetracker.data.FirestoreExpenseDataSource
import com.alsaeeddev.expensetracker.data.SyncStatus
import com.google.firebase.auth.FirebaseAuth

private const val TAG = "ExpenseSyncWorker"

/**
 * Background worker that syncs Room ↔ Firestore.
 *
 * Steps:
 * 1. Bail early if the user isn't signed in — WorkManager won't retry.
 * 2. Push all PENDING records to Firestore, mark them SYNCED.
 * 3. Push deletions: delete from Firestore, then physically remove from Room.
 * 4. Fetch all Firestore docs and merge into Room (last-updated wins).
 *
 * Returns [Result.retry()] on network failure (WorkManager applies exponential back-off).
 */
class ExpenseSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        val NETWORK_CONSTRAINT = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Log.w(TAG, "No authenticated user — skipping sync")
            return Result.success()  // Not a failure; just nothing to do
        }

        val app = applicationContext as ExpenseApplication
        val dao = app.container.expenseDatabase.expenseDao()
        val remote = FirestoreExpenseDataSource()

        return try {
            val unsynced = dao.getUnsyncedExpenses()
            Log.d(TAG, "Syncing ${unsynced.size} unsynced records for uid=$uid")

            for (expense in unsynced) {
                when (expense.syncStatus) {
                    SyncStatus.PENDING -> {
                        remote.upsert(uid, expense)
                        dao.update(expense.copy(syncStatus = SyncStatus.SYNCED))
                        Log.d(TAG, "Uploaded expense ${expense.id}")
                    }
                    SyncStatus.DELETED -> {
                        if (expense.firestoreId.isNotBlank()) {
                            remote.delete(uid, expense.firestoreId)
                        }
                        dao.delete(expense)
                        Log.d(TAG, "Deleted expense ${expense.id} from Room + Firestore")
                    }
                    SyncStatus.SYNCED -> { /* nothing */ }
                }
            }

            // Pull from Firestore and merge into Room (remote wins if newer)
            val remoteExpenses = remote.fetchAll(uid)
            for (remoteExpense in remoteExpenses) {
                val local = dao.getExpenseByFirestoreId(remoteExpense.firestoreId)
                if (local == null || remoteExpense.lastUpdated > local.lastUpdated) {
                    val mergedExpense = com.alsaeeddev.expensetracker.data.Expense(
                        id          = local?.id ?: 0,
                        amount      = remoteExpense.amount,
                        description = remoteExpense.description,
                        category    = remoteExpense.category,
                        timestamp   = remoteExpense.timestamp,
                        syncStatus  = SyncStatus.SYNCED,
                        lastUpdated = remoteExpense.lastUpdated,
                        firestoreId = remoteExpense.firestoreId
                    )
                    dao.upsertFromRemote(mergedExpense)
                    Log.d(TAG, "Merged remote expense ${remoteExpense.firestoreId}")
                }
            }

            Log.d(TAG, "Sync complete for uid=$uid")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Sync failed — will retry", e)
            Result.retry()
        }
    }
}
