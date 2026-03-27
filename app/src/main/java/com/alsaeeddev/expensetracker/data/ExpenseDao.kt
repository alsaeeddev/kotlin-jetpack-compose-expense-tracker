package com.alsaeeddev.expensetracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense)

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    /** All non-deleted expenses for UI display */
    @Query("SELECT * FROM expenses WHERE syncStatus != 'DELETED' ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun getExpense(id: Int): Flow<Expense>

    /** Records that still need to be pushed to Firestore */
    @Query("SELECT * FROM expenses WHERE syncStatus IN ('PENDING', 'DELETED')")
    suspend fun getUnsyncedExpenses(): List<Expense>

    /** Find local record by its Firestore document ID */
    @Query("SELECT * FROM expenses WHERE firestoreId = :firestoreId LIMIT 1")
    suspend fun getExpenseByFirestoreId(firestoreId: String): Expense?

    /** Upsert from remote — used when merging Firestore data into Room */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFromRemote(expense: Expense)

    /** Clears all local data on sign out */
    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
