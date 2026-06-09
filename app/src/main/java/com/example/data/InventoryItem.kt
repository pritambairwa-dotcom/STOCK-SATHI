package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,         // Item Name (English & Hindi, e.g. "Paneer / पनीर")
    val unit: String,         // Unit ("kg" / "litre" / "packet")
    val minStock: Double,     // Alert threshold
    val currentStock: Double = 0.0 // Cached stock count
)
