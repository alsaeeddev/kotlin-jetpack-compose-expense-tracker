package com.alsaeeddev.expensetracker.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreExpenseDS"

/**
 * Thin wrapper around Firestore for expense documents.
 * All methods are suspend functions and throw on failure —
 * callers (SyncRepository / Worker) are responsible for handling exceptions.
 *
 * Firestore path: users/{uid}/expenses/{firestoreId}
 */
class FirestoreExpenseDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userExpensesRef(uid: String) =
        firestore.collection("users").document(uid).collection("expenses")

    /** Create or overwrite a Firestore expense document */
    suspend fun upsert(uid: String, expense: Expense) {
        val docId = expense.firestoreId.ifBlank { expense.id.toString() }
        val data = mapOf(
            "localId"     to expense.id,
            "amount"      to expense.amount,
            "description" to expense.description,
            "category"    to expense.category,
            "timestamp"   to expense.timestamp,
            "lastUpdated" to expense.lastUpdated
        )
        userExpensesRef(uid).document(docId).set(data).await()
        Log.d(TAG, "Upserted expense $docId for uid $uid")
    }

    /** Delete a Firestore expense document */
    suspend fun delete(uid: String, firestoreId: String) {
        if (firestoreId.isBlank()) return
        userExpensesRef(uid).document(firestoreId).delete().await()
        Log.d(TAG, "Deleted expense $firestoreId for uid $uid")
    }

    /**
     * Fetch all expenses for a user from Firestore.
     * Returns an empty list on error rather than throwing,
     * so the sync worker can still continue processing PENDING items.
     */
    suspend fun fetchAll(uid: String): List<RemoteExpense> {
        return try {
            val snapshot = userExpensesRef(uid).get().await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    RemoteExpense(
                        firestoreId  = doc.id,
                        localId      = (doc.getLong("localId") ?: 0L).toInt(),
                        amount       = doc.getDouble("amount") ?: 0.0,
                        description  = doc.getString("description") ?: "",
                        category     = doc.getString("category") ?: "",
                        timestamp    = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                        lastUpdated  = doc.getLong("lastUpdated") ?: 0L
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping malformed doc ${doc.id}", e)
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "fetchAll failed for uid $uid", e)
            emptyList()
        }
    }
}

/** Lightweight projection for data coming down from Firestore */
data class RemoteExpense(
    val firestoreId: String,
    val localId: Int,
    val amount: Double,
    val description: String,
    val category: String,
    val timestamp: Long,
    val lastUpdated: Long
)
