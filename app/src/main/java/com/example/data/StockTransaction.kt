package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_transactions")
data class StockTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemId: Int,
    val itemName: String,           // Cached name at time of transaction
    val transactionType: String,      // "IN" or "OUT"
    val quantity: Double,
    val date: Long,                 // Epoch millis timestamp
    val unit: String                // Captured unit, e.g. "kg"
)
