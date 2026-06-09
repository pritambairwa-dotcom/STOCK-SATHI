package com.example.data

import kotlinx.coroutines.flow.Flow

class InventoryRepository(private val inventoryDao: InventoryDao) {
    val allItems: Flow<List<InventoryItem>> = inventoryDao.getAllItems()
    val allTransactions: Flow<List<StockTransaction>> = inventoryDao.getAllTransactions()

    suspend fun insertItem(item: InventoryItem): Long {
        return inventoryDao.insertItem(item)
    }

    suspend fun deleteItem(item: InventoryItem) {
        inventoryDao.deleteItem(item)
    }

    suspend fun updateItem(item: InventoryItem) {
        inventoryDao.updateItem(item)
    }

    suspend fun getItemById(id: Int): InventoryItem? {
        return inventoryDao.getItemById(id)
    }

    suspend fun recordTransaction(
        itemId: Int,
        type: String, // "IN" or "OUT"
        quantity: Double,
        date: Long
    ): Boolean {
        val item = inventoryDao.getItemById(itemId) ?: return false
        
        val updatedStock = if (type == "IN") {
            item.currentStock + quantity
        } else {
            // OUT. Allow negative stock or cap at 0 depends on restaurant preference.
            // Let's allow negative in case inventory logging forgot a batch, but keep it tracked.
            item.currentStock - quantity
        }

        val updatedItem = item.copy(currentStock = updatedStock)
        inventoryDao.updateItem(updatedItem)

        val tx = StockTransaction(
            itemId = itemId,
            itemName = item.name,
            transactionType = type,
            quantity = quantity,
            date = date,
            unit = item.unit
        )
        inventoryDao.insertTransaction(tx)
        return true
    }

    fun getTransactionsForDay(startOfDay: Long, endOfDay: Long): Flow<List<StockTransaction>> {
        return inventoryDao.getTransactionsBetween(startOfDay, endOfDay)
    }
}
