package com.alsaeeddev.expensetracker.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SyncStatus {
    PENDING,   // Needs to be uploaded/updated in Firestore
    SYNCED,    // Successfully synced
    DELETED    // Marked for deletion in Firestore
}

@Entity(tableName = "expenses",
    indices = [Index(value = ["firestoreId"], unique = true)])
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val amount: Double,
    val description: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val lastUpdated: Long = System.currentTimeMillis(),
    val firestoreId: String = ""
)
