package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InventoryItem
import com.example.data.StockTransaction
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.AppTheme
import com.example.viewmodel.InventoryViewModel
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.Context
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: InventoryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()
            MyApplicationTheme(themeMode = currentTheme) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_scaffold"),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    StockSaathiApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun StockSaathiApp(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Stock List, 1 = Stock History, 2 = Daily Report
    
    // UI states for Dialogs
    var showAddItemDialog by remember { mutableStateOf(false) }
    var selectedItemForTransaction by remember { mutableStateOf<InventoryItem?>(null) }
    var transactionType by remember { mutableStateOf("IN") } // "IN" or "OUT"
    var showDeleteItemConfirm by remember { mutableStateOf<InventoryItem?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Header (bilingual billing/management accent)
        AppHeader(onThemeClick = { showThemeDialog = true })

        // Tab bar switcher (bilingual labels)
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.shadow(2.dp)
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                modifier = Modifier.testTag("tab_home"),
                icon = { Icon(Icons.Default.Warehouse, contentDescription = "Home") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Stocks", fontWeight = FontWeight.Bold)
                        Text("सामान लिस्ट", fontSize = 10.sp)
                    }
                }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                modifier = Modifier.testTag("tab_history"),
                icon = { Icon(Icons.Default.History, contentDescription = "History") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("History", fontWeight = FontWeight.Bold)
                        Text("लेन-देन", fontSize = 10.sp)
                    }
                }
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                modifier = Modifier.testTag("tab_report"),
                icon = { Icon(Icons.Default.Assessment, contentDescription = "Report") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Daily Report", fontWeight = FontWeight.Bold)
                        Text("दैनिक रिपोर्ट", fontSize = 10.sp)
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                0 -> {
                    StockDashboardScreen(
                        viewModel = viewModel,
                        onAddStockClick = { item ->
                            transactionType = "IN"
                            selectedItemForTransaction = item
                        },
                        onReduceStockClick = { item ->
                            transactionType = "OUT"
                            selectedItemForTransaction = item
                        },
                        onDeleteItemClick = { item ->
                            showDeleteItemConfirm = item
                        },
                        onAddItemTrigger = { showAddItemDialog = true }
                    )
                }
                1 -> {
                    StockHistoryScreen(viewModel = viewModel)
                }
                2 -> {
                    DailyReportScreen(viewModel = viewModel)
                }
            }
        }
    }

    // Dialog: Add Item
    if (showAddItemDialog) {
        AddItemDialog(
            onDismiss = { showAddItemDialog = false },
            onConfirm = { name, unit, minStr, initialStr ->
                val minStock = minStr.toDoubleOrNull() ?: 0.0
                val initialStock = initialStr.toDoubleOrNull() ?: 0.0
                viewModel.addItem(name, unit, minStock, initialStock)
                showAddItemDialog = false
            }
        )
    }

    // Dialog: Record stock IN / OUT
    selectedItemForTransaction?.let { item ->
        StockTransactionDialog(
            item = item,
            suggestedType = transactionType,
            onDismiss = { selectedItemForTransaction = null },
            onConfirm = { quantity, isIN ->
                viewModel.recordStockTransaction(
                    itemId = item.id,
                    type = if (isIN) "IN" else "OUT",
                    quantity = quantity
                )
                selectedItemForTransaction = null
            }
        )
    }

    // Confirm deletion dialog
    showDeleteItemConfirm?.let { item ->
        AlertDialog(
            onDismissRequest = { showDeleteItemConfirm = null },
            title = {
                Text(
                    text = "Delete Item? / सामान हटाएं?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text("Are you sure you want to delete \"${item.name}\"? This will delete this item from the warehouse inventory.\n\nक्या आप सचमुच \"${item.name}\" को हटाना चाहते हैं?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteItem(item)
                        showDeleteItemConfirm = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete / हटाएं", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteItemConfirm = null }) {
                    Text("Cancel / रद्द करें")
                }
            }
        )
    }

    if (showThemeDialog) {
        val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()
        ThemeSelectionDialog(
            currentTheme = currentTheme,
            onThemeSelect = { theme ->
                viewModel.updateTheme(theme)
            },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
fun AppHeader(onThemeClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.RestaurantMenu,
                    contentDescription = "App Icon",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "StockSaathi",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Restaurant Inventory Management • रेस्टोरेंट किचन स्टॉक",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            IconButton(
                onClick = onThemeClick,
                modifier = Modifier.testTag("theme_selector_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "Select Color Theme",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
fun StockDashboardScreen(
    viewModel: InventoryViewModel,
    onAddStockClick: (InventoryItem) -> Unit,
    onReduceStockClick: (InventoryItem) -> Unit,
    onDeleteItemClick: (InventoryItem) -> Unit,
    onAddItemTrigger: () -> Unit
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val rawItems by viewModel.items.collectAsStateWithLifecycle() // unmodified list for metrics
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val lowStockOnly by viewModel.filterLowStockOnly.collectAsStateWithLifecycle()

    // Key statistics (Quick metric header cards)
    val totalItems = rawItems.size
    val lowStockCount = rawItems.count { it.currentStock < it.minStock }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Stats Overview cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Items / कुल सामान", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    Text("$totalItems", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            val alertCardBg = if (lowStockCount > 0) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant
            val alertBorder = if (lowStockCount > 0) Color(0xFFEF5350) else Color.Transparent

            Card(
                colors = CardDefaults.cardColors(containerColor = alertCardBg),
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, alertBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Low Stock / कम स्टॉक", 
                        fontSize = 11.sp, 
                        color = if (lowStockCount > 0) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$lowStockCount", 
                            fontSize = 22.sp, 
                            fontWeight = FontWeight.Bold, 
                            color = if (lowStockCount > 0) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (lowStockCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.Warning, contentDescription = "Alert", tint = Color(0xFFD32F2F), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Search and Filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchItems(it) },
                placeholder = { Text("Search item... / सामान ढूंढें...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchItems("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_field"),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(12.dp)
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Filter low stock toggle button
            IconButton(
                onClick = { viewModel.setLowStockFilter(!lowStockOnly) },
                modifier = Modifier
                    .background(
                        if (lowStockOnly) MaterialTheme.colorScheme.error.copy(alpha = 0.15f) 
                        else MaterialTheme.colorScheme.surface, 
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        if (lowStockOnly) MaterialTheme.colorScheme.error 
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        RoundedCornerShape(12.dp)
                    )
                    .size(48.dp)
                    .testTag("filter_low_stock_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Alert filter",
                    tint = if (lowStockOnly) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                )
            }
        }

        // Category/Type Filter Chips Row
        val categories = listOf(
            "All" to "All / सभी",
            "kg" to "kg / किग्रा",
            "litre" to "litre / लीटर",
            "packet" to "packet / पैकेट",
            "piece" to "piece / पीस",
            "bag" to "bag / बोरी"
        )
        
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories.size) { index ->
                val (uKey, uLabel) = categories[index]
                val isSelected = selectedCategory == uKey
                
                val chipBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                val chipContentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                val chipBorderColor = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = chipBg,
                    border = BorderStroke(1.dp, chipBorderColor),
                    tonalElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier
                        .clickable { viewModel.selectCategory(uKey) }
                        .testTag("category_chip_$uKey")
                ) {
                    Text(
                        text = uLabel,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = chipContentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Low stock filter active label
        if (lowStockOnly) {
            Surface(
                color = Color(0xFFFFEBEE),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Showing only low stock items / केवल कम स्टॉक वाले",
                        fontSize = 12.sp,
                        color = Color(0xFFC62828),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Clear / हटाएँ",
                        fontSize = 12.sp,
                        color = Color(0xFFC62828),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.setLowStockFilter(false) }
                    )
                }
            }
        }

        // Master List container
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        Icons.Default.Inventory,
                        contentDescription = "Empty stock",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No stock items found",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "कोई सामान नहीं मिला। नया सामान जोड़ने के लिए नीचे दिए गए बटन को दबाएं।",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onAddItemTrigger,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_item_empty_state_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item / नया सामान")
                    }
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.id }) { item ->
                        InventoryItemCard(
                            item = item,
                            onAddStockClick = { onAddStockClick(item) },
                            onReduceStockClick = { onReduceStockClick(item) },
                            onDeleteClick = { onDeleteItemClick(item) }
                        )
                    }
                }

                // Add Item FAB floating on container
                LargeFloatingActionButton(
                    onClick = onAddItemTrigger,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp, end = 8.dp)
                        .shadow(4.dp, CircleShape)
                        .testTag("add_item_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Item")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Add Item\nनया सामान",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryItemCard(
    item: InventoryItem,
    onAddStockClick: () -> Unit,
    onReduceStockClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isLowStock = item.currentStock < item.minStock
    val cardBg = if (isLowStock) Color(0xFFFFECEE) else MaterialTheme.colorScheme.surface
    val borderStrokeColor = if (isLowStock) Color(0xFFFFA4A2) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val alertIndicatorColor = Color(0xFFEF5350)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderStrokeColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("item_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Title and Delete Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowStock) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Unit: ${item.unit} / इकाई: ${getHindiUnit(item.unit)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_item_btn_${item.id}")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Stock progress indicators and calculations
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Stock values
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatStockValue(item.currentStock),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isLowStock) alertIndicatorColor else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.unit,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Text(
                        text = "Current Stock / अभी का स्टॉक",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                // Minimum Stock Limit Warning Tag
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isLowStock) alertIndicatorColor.copy(alpha = 0.15f) 
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isLowStock) Icons.Default.Warning else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (isLowStock) alertIndicatorColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Min: ${formatStockValue(item.minStock)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLowStock) alertIndicatorColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Min limit / न्यूनतम सीमा",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            // Low Stock alert bar inside card
            if (isLowStock) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = alertIndicatorColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = alertIndicatorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Below min limit! Reorder / स्टॉक बहुत कम है!",
                            fontSize = 11.sp,
                            color = alertIndicatorColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transaction actions (Stock IN / Stock OUT)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Stock IN (Aaya)
                Button(
                    onClick = onAddStockClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("in_btn_${item.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32) // Soft deep green
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.TrendingUp, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Stock IN", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("स्टॉक आया (+)", fontSize = 9.sp, fontWeight = FontWeight.Normal)
                    }
                }

                // Stock OUT (Gaya)
                Button(
                    onClick = onReduceStockClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("out_btn_${item.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF6C00) // Deep warm amber
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.TrendingDown, contentDescription = "Reduce", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Stock OUT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("स्टॉक गया (-)", fontSize = 9.sp, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
fun StockHistoryScreen(viewModel: InventoryViewModel) {
    val txs by viewModel.transactions.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    "All Transaction Logs / लेन-देन इतिहास",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    "Showing standard stock history / कुल इतिहास",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }

        if (txs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.HistoryToggleOff,
                        contentDescription = "No logs",
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No transaction logs found",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        "रसीदों और लेन-देन का इतिहास यहाँ दिखाई देगा।",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(txs, key = { it.id }) { tx ->
                    TransactionRowCard(tx = tx)
                }
            }
        }
    }
}

@Composable
fun TransactionRowCard(tx: StockTransaction) {
    val isIN = tx.transactionType == "IN"
    val colorBg = if (isIN) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
    val indicatorColor = if (isIN) Color(0xFF2E7D32) else Color(0xFFE65100)
    val icon = if (isIN) Icons.Default.TrendingUp else Icons.Default.TrendingDown

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini colored badge reflecting type
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(colorBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon, 
                    contentDescription = null, 
                    tint = indicatorColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = tx.itemName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Transaction Type Tag
                    Text(
                        text = if (isIN) "STOCK IN (आया)" else "STOCK OUT (गया)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = indicatorColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Format Date
                    Text(
                        text = formatDate(tx.date),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${if (isIN) "+" else "-"}${formatStockValue(tx.quantity)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = indicatorColor
                )
                Text(
                    text = tx.unit,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun DailyReportScreen(viewModel: InventoryViewModel) {
    val selectedMillis by viewModel.selectedReportDate.collectAsStateWithLifecycle()
    val dailyTxs by viewModel.dailyTransactions.collectAsStateWithLifecycle()
    
    var showExportDialog by remember { mutableStateOf(false) }

    // Calculate totals
    var totalIn = 0.0
    var totalOut = 0.0
    
    // Group totals by item and unit for comprehensive reporting
    val summaryItemsIn = mutableMapOf<String, Pair<Double, String>>()
    val summaryItemsOut = mutableMapOf<String, Pair<Double, String>>()

    for (tx in dailyTxs) {
        if (tx.transactionType == "IN") {
            totalIn += tx.quantity
            val current = summaryItemsIn[tx.itemName] ?: Pair(0.0, tx.unit)
            summaryItemsIn[tx.itemName] = Pair(current.first + tx.quantity, tx.unit)
        } else {
            totalOut += tx.quantity
            val current = summaryItemsOut[tx.itemName] ?: Pair(0.0, tx.unit)
            summaryItemsOut[tx.itemName] = Pair(current.first + tx.quantity, tx.unit)
        }
    }

    if (showExportDialog) {
        ExportReportDialog(
            selectedMillis = selectedMillis,
            summaryItemsIn = summaryItemsIn,
            summaryItemsOut = summaryItemsOut,
            totalIn = totalIn,
            totalOut = totalOut,
            onDismiss = { showExportDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Date Picker/Nav Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val prev = selectedMillis - (24 * 3600 * 1000)
                        viewModel.updateSelectedReportDate(prev)
                    }
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Day")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Report Date / रिपोर्ट तिथि", 
                        fontSize = 11.sp, 
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        formatReportDate(selectedMillis),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        val next = selectedMillis + (24 * 3600 * 1000)
                        viewModel.updateSelectedReportDate(next)
                    }
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next Day")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Large KPI Metrics (Aggregate Volume)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                border = BorderStroke(1.dp, Color(0xFFA5D6A7))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Total IN / कुल आया", fontSize = 11.sp, color = Color(0xFF1B5E20))
                    }
                    Text(
                        text = "${summaryItemsIn.size} Products",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                    Text(
                        text = "${formatStockValue(totalIn)} unit equivalents",
                        fontSize = 11.sp,
                        color = Color(0xFF1B5E20).copy(alpha = 0.7f)
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                border = BorderStroke(1.dp, Color(0xFFFFCC80))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Total OUT / कुल गया", fontSize = 11.sp, color = Color(0xFFE65100))
                    }
                    Text(
                        text = "${summaryItemsOut.size} Products",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100)
                    )
                    Text(
                        text = "${formatStockValue(totalOut)} unit equivalents",
                        fontSize = 11.sp,
                        color = Color(0xFFE65100).copy(alpha = 0.7f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Itemized summaries
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Summary Sheet / दैनिक विवरण",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (dailyTxs.isNotEmpty()) {
                FilledTonalButton(
                    onClick = { showExportDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("open_export_dialog_btn"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export Report",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export / साझा करें", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (dailyTxs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        Icons.Default.Assessment,
                        contentDescription = "No data",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No entries logged for this date",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        "इस तारीख को कोई लेनदेन नहीं हुआ है।",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Products Received Section
                if (summaryItemsIn.isNotEmpty()) {
                    item {
                        ListHeaderTag(title = "PRODUCTS RECEIVED (सामान आया स्टॉक)", isIN = true)
                    }
                    items(summaryItemsIn.toList()) { (name, info) ->
                        ReportItemRow(name = name, quantity = info.first, unit = info.second, isIN = true)
                    }
                }

                // Products Utilized Section
                if (summaryItemsOut.isNotEmpty()) {
                    item {
                        ListHeaderTag(title = "PRODUCTS DISPATCHED (सामान इस्तेमाल हुआ)", isIN = false)
                    }
                    items(summaryItemsOut.toList()) { (name, info) ->
                        ReportItemRow(name = name, quantity = info.first, unit = info.second, isIN = false)
                    }
                }
            }
        }
    }
}

@Composable
fun ListHeaderTag(title: String, isIN: Boolean) {
    Surface(
        color = if (isIN) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isIN) Color(0xFF1B5E20) else Color(0xFFE65100),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ReportItemRow(name: String, quantity: Double, unit: String, isIN: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isIN) Icons.Default.AddCircleOutline else Icons.Default.RemoveCircleOutline,
                contentDescription = null,
                tint = if (isIN) Color(0xFF2E7D32) else Color(0xFFE65100),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = "${formatStockValue(quantity)} $unit",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (isIN) Color(0xFF2E7D32) else Color(0xFFE65100)
        )
    }
}

// Helpers for Units matching Hindi transliteration
fun getHindiUnit(unit: String): String {
    return when (unit.lowercase()) {
        "kg" -> "किलो"
        "litre" -> "लीटर"
        "packet" -> "पैकेट"
        "piece" -> "पीस"
        "bag" -> "बोरी"
        else -> unit
    }
}

fun formatStockValue(value: Double): String {
    return if (value % 1 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}

fun formatDate(epochMillis: Long): String {
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

fun formatReportDate(epochMillis: Long): String {
    val date = Date(epochMillis)
    val formatter = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())
    
    // Check if date is today
    val today = Calendar.getInstance()
    val compare = Calendar.getInstance()
    compare.time = date
    
    val isToday = today.get(Calendar.YEAR) == compare.get(Calendar.YEAR) &&
                  today.get(Calendar.DAY_OF_YEAR) == compare.get(Calendar.DAY_OF_YEAR)
                  
    return if (isToday) "Today (आज) • ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)}"
    else formatter.format(date)
}


// DIALOGS

@Composable
fun AddItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, unit: String, minStock: String, initialStock: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var minStock by remember { mutableStateOf("") }
    var initialStock by remember { mutableStateOf("") }

    val units = listOf("kg", "litre", "packet", "piece")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Add Stock Item / नया सामान जोड़ें",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Item Name
                Text("Item Name / सामान का नाम", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Tomato / Paneer / धनिया") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp)
                        .testTag("input_item_name"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Select Unit (Chips)
                Text("Select Unit / इकाई चुनें", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    units.forEach { u ->
                        val selected = unit == u
                        val chipBg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        val chipBorder = if (selected) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        val chipText = if (selected) Color.White else MaterialTheme.colorScheme.onSurface

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(8.dp))
                                .clickable { unit = u }
                                .testTag("unit_chip_$u"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(u, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = chipText)
                                Text(getHindiUnit(u), fontSize = 9.sp, color = chipText.copy(alpha = 0.8f))
                            }
                        }
                    }
                }

                // Minimum Alert Threshold (Transliteration support)
                Text("Alert Alert Level / चेतावनी सीमा (Min)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = minStock,
                    onValueChange = { minStock = it },
                    placeholder = { Text("e.g. 5.0 (Red warning if below this)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp)
                        .testTag("input_item_min_stock"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Initial Stock Level
                Text("Initial Stock / शुरुवाती स्टॉक (Optional)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = initialStock,
                    onValueChange = { initialStock = it },
                    placeholder = { Text("e.g. 10.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                        .testTag("input_item_initial_stock"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Submit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel / रद्द करें")
                    }

                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onConfirm(name, unit, minStock, initialStock)
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_item_dialog_submit"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add / जोड़ें")
                    }
                }
            }
        }
    }
}

@Composable
fun StockTransactionDialog(
    item: InventoryItem,
    suggestedType: String,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Double, isIN: Boolean) -> Unit
) {
    var quantityInput by remember { mutableStateOf("") }
    var isInSelected by remember { mutableStateOf(suggestedType == "IN") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                // Header details
                Text(
                    text = "Record Tx / स्टॉक अपडेट करें",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Mode Selector Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Stock IN (Aaya) Toggle Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isInSelected) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (isInSelected) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { isInSelected = true }
                            .testTag("tx_mode_in"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("STOCK IN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isInSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text("स्टॉक आया (+)", fontSize = 9.sp, color = if (isInSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }

                    // Stock OUT (Gaya) Toggle Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isInSelected) Color(0xFFEF6C00) else MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (!isInSelected) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { isInSelected = false }
                            .testTag("tx_mode_out"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("STOCK OUT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (!isInSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text("स्टॉक गया (-)", fontSize = 9.sp, color = if (!isInSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }

                // Current and Target Previews
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Current Stock / अभी का", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text("${formatStockValue(item.currentStock)} ${item.unit}", fontWeight = FontWeight.Bold)
                        }
                        
                        val enteredQty = quantityInput.toDoubleOrNull() ?: 0.0
                        val projectedQty = if (isInSelected) item.currentStock + enteredQty else item.currentStock - enteredQty
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Projected Stock / नया अनुमानित", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(
                                text = "${formatStockValue(projectedQty)} ${item.unit}", 
                                fontWeight = FontWeight.Bold,
                                color = if (projectedQty < item.minStock) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Quantity Input
                Text("Quantity / मात्रा (${item.unit})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = quantityInput,
                    onValueChange = { quantityInput = it },
                    placeholder = { Text("Enter quantity / मात्रा लिखें...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                        .testTag("input_tx_quantity"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Dialog Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel / रद्द करें")
                    }

                    Button(
                        onClick = {
                            val qty = quantityInput.toDoubleOrNull() ?: 0.0
                            if (qty > 0.0) {
                                onConfirm(qty, isInSelected)
                            }
                        },
                        enabled = (quantityInput.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_dialog_submit"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Record / दर्ज करें")
                    }
                }
            }
        }
    }
}

@Composable
fun ExportReportDialog(
    selectedMillis: Long,
    summaryItemsIn: Map<String, Pair<Double, String>>,
    summaryItemsOut: Map<String, Pair<Double, String>>,
    totalIn: Double,
    totalOut: Double,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val formattedDateStr = formatReportDate(selectedMillis)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Report Preview / पूर्वावलोकन",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Paper Receipt Preview
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 350.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Brand Receipt Header
                        Text(
                            text = "StockSaathi",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color(0xFF1B5E20)
                        )
                        Text(
                            text = "DAILY REPORT / दैनिक विवरण",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = formattedDateStr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.DarkGray,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )

                        // Dotted border simulator
                        DashedDivider()

                        // Metrics Summary Panel
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Stock IN", fontSize = 10.sp, color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
                                    Text("${summaryItemsIn.size} Products", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B5E20))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color(0xFFFFF3E0), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Stock OUT", fontSize = 10.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                                    Text("${summaryItemsOut.size} Products", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE65100))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        DashedDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        // Items Received Details
                        if (summaryItemsIn.isNotEmpty()) {
                            Text(
                                text = "📥 RECEIVED / आया (+)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = Color(0xFF1B5E20),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            summaryItemsIn.forEach { (name, info) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, fontSize = 12.sp, color = Color.Black)
                                    Text(
                                        "${formatStockValue(info.first)} ${info.second}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Items Dispatched Details
                        if (summaryItemsOut.isNotEmpty()) {
                            Text(
                                text = "📤 DISPATCHED / गया (-)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = Color(0xFFE65100),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            summaryItemsOut.forEach { (name, info) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, fontSize = 12.sp, color = Color.Black)
                                    Text(
                                        "${formatStockValue(info.first)} ${info.second}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        DashedDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Generated by StockSaathi App",
                            fontSize = 9.sp,
                            color = Color.LightGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            shareReportAsText(
                                context = context,
                                dateStr = formattedDateStr,
                                totalIn = totalIn,
                                totalOut = totalOut,
                                itemsIn = summaryItemsIn,
                                itemsOut = summaryItemsOut
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_text_btn"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share / भेजें", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            printDailyReport(
                                context = context,
                                dateStr = formattedDateStr,
                                totalIn = totalIn,
                                totalOut = totalOut,
                                itemsIn = summaryItemsIn,
                                itemsOut = summaryItemsOut
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_pdf_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print / प्रिंट", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DashedDivider() {
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        drawLine(
            color = Color.LightGray,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            pathEffect = pathEffect,
            strokeWidth = 2f
        )
    }
}

fun printDailyReport(
    context: android.content.Context,
    dateStr: String,
    totalIn: Double,
    totalOut: Double,
    itemsIn: Map<String, Pair<Double, String>>,
    itemsOut: Map<String, Pair<Double, String>>
) {
    var tablesHtml = ""

    if (itemsIn.isNotEmpty()) {
        tablesHtml += """
            <h2 class="section-title title-in">Stock In / सामान आया (+)</h2>
            <table>
                <thead>
                    <tr>
                        <th>Product / सामान</th>
                        <th style="text-align: right;">Quantity / मात्रा</th>
                    </tr>
                </thead>
                <tbody>
        """
        for ((name, pair) in itemsIn) {
            val qtyStr = formatStockValue(pair.first)
            val unitStr = pair.second
            tablesHtml += """
                    <tr>
                        <td>$name</td>
                        <td class="qty" style="color: #2e7d32;">+$qtyStr $unitStr</td>
                    </tr>
            """
        }
        tablesHtml += """
                </tbody>
            </table>
        """
    }

    if (itemsOut.isNotEmpty()) {
        tablesHtml += """
            <h2 class="section-title title-out">Stock Out / सामान गया (-)</h2>
            <table>
                <thead>
                    <tr>
                        <th>Product / सामान</th>
                        <th style="text-align: right;">Quantity / मात्रा</th>
                    </tr>
                </thead>
                <tbody>
        """
        for ((name, pair) in itemsOut) {
            val qtyStr = formatStockValue(pair.first)
            val unitStr = pair.second
            tablesHtml += """
                    <tr>
                        <td>$name</td>
                        <td class="qty" style="color: #e65100;">-$qtyStr $unitStr</td>
                    </tr>
            """
        }
        tablesHtml += """
                </tbody>
            </table>
        """
    }

    val generationTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <title>Daily Report</title>
            <style>
                body {
                    font-family: 'Helvetica Neue', Arial, sans-serif;
                    margin: 20px;
                    color: #333;
                }
                .header {
                    text-align: center;
                    border-bottom: 2px dashed #ccc;
                    padding-bottom: 12px;
                    margin-bottom: 20px;
                }
                .app-title {
                    font-size: 26px;
                    font-weight: bold;
                    color: #1b5e20;
                    margin: 0;
                    letter-spacing: 1px;
                }
                .subtitle {
                    font-size: 13px;
                    color: #666;
                    margin: 4px 0 0 0;
                }
                .date {
                    font-size: 16px;
                    font-weight: bold;
                    margin-top: 10px;
                    color: #333;
                }
                .metrics {
                    display: flex;
                    justify-content: space-between;
                    margin-bottom: 20px;
                    gap: 15px;
                }
                .metric-card {
                    flex: 1;
                    padding: 12px;
                    border-radius: 8px;
                    text-align: center;
                    border: 1px solid #ddd;
                }
                .metric-in {
                    background-color: #e8f5e9;
                    border-color: #a5d6a7;
                    color: #1b5e20;
                }
                .metric-out {
                    background-color: #fff3e0;
                    border-color: #ffcc80;
                    color: #e65100;
                }
                .metric-value {
                    font-size: 20px;
                    font-weight: bold;
                    margin-top: 5px;
                }
                .section-title {
                    font-size: 15px;
                    font-weight: bold;
                    margin: 20px 0 10px 0;
                    padding-bottom: 5px;
                    border-bottom: 1px solid #eee;
                }
                .title-in {
                    color: #2e7d32;
                }
                .title-out {
                    color: #e65100;
                }
                table {
                    width: 100%;
                    border-collapse: collapse;
                    margin-bottom: 20px;
                }
                th, td {
                    text-align: left;
                    padding: 8px;
                    border-bottom: 1px solid #eee;
                    font-size: 14px;
                }
                th {
                    font-weight: bold;
                    font-size: 12px;
                    text-transform: uppercase;
                    color: #888;
                    background-color: #fcfcfc;
                }
                td.qty {
                    text-align: right;
                    font-weight: bold;
                }
                .footer {
                    margin-top: 40px;
                    text-align: center;
                    font-size: 11px;
                    color: #999;
                    border-top: 1px dashed #eee;
                    padding-top: 15px;
                }
            </style>
        </head>
        <body>
            <div class="header">
                <h1 class="app-title">StockSaathi</h1>
                <p class="subtitle">Daily Inventory Summary / दैनिक वस्तु सूची पत्र</p>
                <div class="date">$dateStr</div>
            </div>

            <div class="metrics">
                <div class="metric-card metric-in">
                    <strong>Total IN / कुल आया</strong>
                    <div class="metric-value">${itemsIn.size} Items</div>
                    <small>${formatStockValue(totalIn)} unit equivalents</small>
                </div>
                <div class="metric-card metric-out">
                    <strong>Total OUT / कुल गया</strong>
                    <div class="metric-value">${itemsOut.size} Items</div>
                    <small>${formatStockValue(totalOut)} unit equivalents</small>
                </div>
            </div>

            $tablesHtml

            <div class="footer">
                Generated by StockSaathi on $generationTime<br>
                Thank you for keeping your stock tracked with StockSaathi!
            </div>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(android.content.Context.PRINT_SERVICE) as PrintManager
            val jobName = "StockSaathi_Report_${dateStr.replace(" ", "_")}"
            val printAdapter = webView.createPrintDocumentAdapter(jobName)
            printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
}

fun shareReportAsText(
    context: android.content.Context,
    dateStr: String,
    totalIn: Double,
    totalOut: Double,
    itemsIn: Map<String, Pair<Double, String>>,
    itemsOut: Map<String, Pair<Double, String>>
) {
    val sb = java.lang.StringBuilder()
    sb.append("📋 *StockSaathi - Daily Inventory Summary / दैनिक विवरण*\n")
    sb.append("📅 *Date / तिथि:* $dateStr\n\n")

    if (itemsIn.isNotEmpty()) {
        sb.append("📥 *STOCK IN / सामान आया (+)*\n")
        sb.append("-----------------------------\n")
        for ((name, pair) in itemsIn) {
            val qtyStr = formatStockValue(pair.first)
            val unitStr = pair.second
            sb.append("• *${name}*: $qtyStr $unitStr\n")
        }
        sb.append("\n")
    }

    if (itemsOut.isNotEmpty()) {
        sb.append("📤 *STOCK OUT / सामान गया (-)*\n")
        sb.append("-----------------------------\n")
        for ((name, pair) in itemsOut) {
            val qtyStr = formatStockValue(pair.first)
            val unitStr = pair.second
            sb.append("• *${name}*: $qtyStr $unitStr\n")
        }
        sb.append("\n")
    }

    sb.append("=============================\n")
    sb.append("📊 *KPI OVERVIEW / संक्षिप्त विवरण*\n")
    sb.append("- Received Products (सामान आया): ${itemsIn.size}\n")
    sb.append("- Dispatched Products (सामान गया): ${itemsOut.size}\n")
    sb.append("- Volume In: ${formatStockValue(totalIn)}\n")
    sb.append("- Volume Out: ${formatStockValue(totalOut)}\n\n")
    sb.append("Generated via *StockSaathi App* 🚀")

    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, sb.toString())
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Share Daily Summary")
    context.startActivity(shareIntent)
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: AppTheme,
    onThemeSelect: (AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Theme / रंग थीम",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val themes = listOf(
                        Triple(AppTheme.GREEN, "Forest Green / वन हरा (Default)", listOf(Color(0xFF1E6F3A), Color(0xFF45A26B), Color(0xFFE2F3E7))),
                        Triple(AppTheme.BLUE, "Ocean Blue / समुद्री नीला", listOf(Color(0xFF0F52BA), Color(0xFF3B82F6), Color(0xFFE0F2FE))),
                        Triple(AppTheme.ORANGE, "Sunset Orange / सूर्यास्त नारंगी", listOf(Color(0xFFD35400), Color(0xFFE67E22), Color(0xFFFDF2E9))),
                        Triple(AppTheme.PURPLE, "Royal Amethyst / शाही बैंगनी", listOf(Color(0xFF6F3096), Color(0xFF9B59B6), Color(0xFFF5EEF8)))
                    )
                    
                    themes.forEach { (themeCode, name, colors) ->
                        val isSelected = currentTheme == themeCode
                        val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        val borderWidth = if (isSelected) 2.dp else 1.dp
                        val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                        
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(borderWidth, borderColor),
                            colors = CardDefaults.cardColors(containerColor = containerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeSelect(themeCode)
                                }
                                .testTag("theme_option_${themeCode.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    val desc = when(themeCode) {
                                        AppTheme.GREEN -> "Reliable forest vibes • पारंपरिक रसोई हरा"
                                        AppTheme.BLUE -> "Calm and professional • शांत समुद्री नीला"
                                        AppTheme.ORANGE -> "Vibrant and energetic • आधुनिक नारंगी"
                                        AppTheme.PURPLE -> "Creative and luxurious • शाही बैंगनी रंग"
                                    }
                                    Text(
                                        text = desc,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    colors.forEach { col ->
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(0.5.dp, Color.Gray.copy(alpha = 0.3f), CircleShape)
                                        )
                                    }
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_close_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Apply / लागू करें", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

