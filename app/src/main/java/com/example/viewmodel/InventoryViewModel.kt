package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InventoryDatabase
import com.example.data.InventoryItem
import com.example.data.InventoryRepository
import com.example.data.StockTransaction
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: InventoryRepository
    private val sharedPrefs = application.getSharedPreferences("stocksaathi_prefs", android.content.Context.MODE_PRIVATE)
    val appTheme = MutableStateFlow(
        try {
            AppTheme.valueOf(sharedPrefs.getString("app_theme", AppTheme.GREEN.name) ?: AppTheme.GREEN.name)
        } catch (e: Exception) {
            AppTheme.GREEN
        }
    )

    fun updateTheme(theme: AppTheme) {
        sharedPrefs.edit().putString("app_theme", theme.name).apply()
        appTheme.value = theme
    }

    init {
        val database = InventoryDatabase.getDatabase(application)
        repository = InventoryRepository(database.inventoryDao)
    }

    // State controllers for filtering other than database level
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All")
    val filterLowStockOnly = MutableStateFlow(false)
    val selectedReportDate = MutableStateFlow<Long>(System.currentTimeMillis())

    // Combine for real-time reactivity of search, category/type and low-stock filter
    val items: StateFlow<List<InventoryItem>> = repository.allItems
        .combine(searchQuery) { list, query ->
            if (query.isBlank()) {
                list
            } else {
                list.filter {
                    it.name.contains(query, ignoreCase = true) || it.unit.contains(query, ignoreCase = true)
                }
            }
        }
        .combine(selectedCategory) { list, category ->
            if (category == "All") {
                list
            } else {
                list.filter { it.unit.equals(category, ignoreCase = true) }
            }
        }
        .combine(filterLowStockOnly) { list, lowStockOnly ->
            if (lowStockOnly) {
                list.filter { it.currentStock < it.minStock }
            } else {
                list
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val transactions: StateFlow<List<StockTransaction>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered transactions for the selected day in reports
    val dailyTransactions: StateFlow<List<StockTransaction>> = repository.allTransactions
        .combine(selectedReportDate) { list, epochMillis ->
            val (startOfDay, endOfDay) = getDayRange(epochMillis)
            list.filter { it.date in startOfDay..endOfDay }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addItem(name: String, unit: String, minStock: Double, initialStock: Double = 0.0) {
        viewModelScope.launch {
            val item = InventoryItem(
                name = name.trim(),
                unit = unit.trim(),
                minStock = minStock,
                currentStock = initialStock
            )
            val insertId = repository.insertItem(item)
            
            // If they specified an initial stock, create an IN transaction for it
            if (initialStock > 0.0 && insertId > 0) {
                repository.recordTransaction(
                    itemId = insertId.toInt(),
                    type = "IN",
                    quantity = initialStock,
                    date = System.currentTimeMillis()
                )
            }
        }
    }

    fun deleteItem(item: InventoryItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }

    fun recordStockTransaction(itemId: Int, type: String, quantity: Double, dateMillis: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            repository.recordTransaction(
                itemId = itemId,
                type = type,
                quantity = quantity,
                date = dateMillis
            )
        }
    }

    fun updateSelectedReportDate(dateMillis: Long) {
        selectedReportDate.value = dateMillis
    }

    fun searchItems(query: String) {
        searchQuery.value = query
    }

    fun selectCategory(category: String) {
        selectedCategory.value = category
    }

    fun setLowStockFilter(lowStock: Boolean) {
        filterLowStockOnly.value = lowStock
    }

    private fun getDayRange(epochMillis: Long): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        
        // Start of Day
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis

        // End of Day
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val end = calendar.timeInMillis

        return Pair(start, end)
    }
}
