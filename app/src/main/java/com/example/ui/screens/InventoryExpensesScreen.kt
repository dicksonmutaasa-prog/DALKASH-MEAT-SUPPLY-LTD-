package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.InventoryRecord
import com.example.data.MeatOrder
import com.example.data.MeatProduct
import com.example.data.MeatSpecies
import com.example.data.OrderStatus
import com.example.data.StockAlertEngine
import com.example.data.StockHealth
import com.example.data.StockMovement
import com.example.data.StockMovementType
import com.example.data.UiState
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess

@Composable
fun InventoryExpensesScreen(
    productsState: UiState<List<MeatProduct>>,
    inventoryState: UiState<List<InventoryRecord>>,
    movementsState: UiState<List<StockMovement>>,
    expensesState: UiState<List<ExpenseRecord>>,
    ordersState: UiState<List<MeatOrder>>,
    strings: AppStrings,
    onRecordMovement: (MeatProduct, StockMovementType, Double, String, Boolean) -> Unit,
    onRecordExpense: (ExpenseCategory, String, Long, String, String) -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var preselectedProduct by remember { mutableStateOf<MeatProduct?>(null) }
    var selectedSpecies by remember { mutableStateOf(MeatSpecies.ALL) }
    var showExpenseDialog by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()
    val movements = (movementsState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val stockSummary = remember(products) { StockAlertEngine.summarizeWarehouse(products) }
    val productsById = remember(products) { products.associateBy { it.id } }

    val revenue = orders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.totalTzs }
    val meatCosts = expenses.filter { it.category == ExpenseCategory.MEAT_PURCHASE.name }.sumOf { it.amountTzs }
    val totalExpenses = expenses.sumOf { it.amountTzs }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (tab <= 1) showMoveDialog = true else showExpenseDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Record entry")
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (strings.isSw) "Stoo" else "Balances") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (strings.isSw) "Mienendo" else "Movements") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (strings.isSw) "Gharama" else "Expenses") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (products.isNotEmpty()) {
                            item {
                                WarehouseLowStockBanner(
                                    summary = stockSummary,
                                    products = products,
                                    selectedSpecies = selectedSpecies,
                                    isSw = strings.isSw,
                                    onSelectSpecies = { selectedSpecies = it },
                                    onNotifyResult = onShowMessage
                                )
                            }
                            val filteredAlerts = stockSummary.alertProducts.filter { p ->
                                selectedSpecies == MeatSpecies.ALL || StockAlertEngine.classifySpecies(p) == selectedSpecies
                            }
                            if (filteredAlerts.isNotEmpty()) {
                                item {
                                    SectionHeader(
                                        if (strings.isSw) "Bidhaa Zinazohitaji Kuongezwa" else "Low & Out-of-Stock Cuts"
                                    )
                                }
                                items(filteredAlerts, key = { "alert_${it.id}" }) { p ->
                                    LowStockCutAlertCard(
                                        product = p,
                                        isSw = strings.isSw,
                                        onRestock = {
                                            preselectedProduct = p
                                            showMoveDialog = true
                                        }
                                    )
                                }
                            }
                        }

                        val filteredInventory = inventory.filter { inv ->
                            if (selectedSpecies == MeatSpecies.ALL) true
                            else {
                                val matched = productsById[inv.productId]
                                val species = if (matched != null) StockAlertEngine.classifySpecies(matched)
                                else StockAlertEngine.classifySpecies(inv.productName)
                                species == selectedSpecies
                            }
                        }

                        if (inventory.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = if (strings.isSw) "Hakuna kumbukumbu za stoo" else "No inventory records yet",
                                    message = if (strings.isSw) "Ongeza bidhaa za nyama au rekodi stoo mpya." else "Add meat products or record stock movements to build your ledger.",
                                    icon = Icons.Default.Inventory2
                                )
                            }
                        } else if (filteredInventory.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = if (strings.isSw) "Hakuna bidhaa za aina hii" else "No warehouse items in this category",
                                    message = if (strings.isSw) "Chagua 'Zote' kuona nyama zote ghalani." else "Select 'All' to view every beef, goat, and lamb cut in stock.",
                                    icon = Icons.Default.Inventory2
                                )
                            }
                        } else {
                            item {
                                SectionHeader(
                                    if (strings.isSw) "Salio la Stoo Ghalani" else "Warehouse Stock Ledger"
                                )
                            }
                            items(filteredInventory, key = { it.id }) { inv ->
                                val matched = productsById[inv.productId]
                                val species = if (matched != null) StockAlertEngine.classifySpecies(matched)
                                else StockAlertEngine.classifySpecies(inv.productName)
                                val currentKg = matched?.stockKg ?: inv.closingKg
                                val minKg = matched?.minStockKg ?: 20.0
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(inv.productName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Text(
                                                "Closing: ${formatKg(inv.closingKg)}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        StockLevelBar(
                                            stockKg = currentKg,
                                            minStockKg = minKg,
                                            isSw = strings.isSw,
                                            showSpecies = species
                                        )
                                        Text(
                                            "Open: ${formatKg(inv.openingKg)} • In: ${formatKg(inv.receivedKg)} • Sold: ${formatKg(inv.soldKg)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                                        )
                                        Text(
                                            "Transfer: ${formatKg(inv.transferredKg)} • Adj: ${formatKg(inv.adjustedKg)} • Dmg: ${formatKg(inv.damagedKg)} • Waste: ${formatKg(inv.wastageKg)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (movements.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = "No stock movements",
                                    message = "Every stock receipt, sale deduction, transfer, damage or wastage is logged here."
                                )
                            }
                        } else {
                            items(movements, key = { it.id }) { m ->
                                val t = StockMovementType.fromRaw(m.type)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${m.productName} • ${t.labelEn}", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                formatKg(m.quantityKg),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                                color = if (m.newStockKg >= m.previousStockKg) StatusSuccess else StatusDanger
                                            )
                                        }
                                        Text(
                                            "${formatKg(m.previousStockKg)} → ${formatKg(m.newStockKg)} • ${m.recordedByName}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                                        )
                                        if (m.notes.isNotBlank()) Text(m.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        m.createdAt?.toDate()?.time?.let {
                                            Text(formatDateTime(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Real-Time Profit & Loss (TZS)", style = MaterialTheme.typography.titleSmall)
                                    Text("Sales Revenue: ${formatTzs(revenue)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                    Text("Meat Purchases: ${formatTzs(meatCosts)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                    Text("Gross Profit: ${formatTzs(revenue - meatCosts)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = StatusSuccess)
                                    Text("All Expenses: ${formatTzs(totalExpenses)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = StatusDanger)
                                    Text(
                                        "Net Profit: ${formatTzs(revenue - totalExpenses)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                        color = if (revenue - totalExpenses >= 0) StatusSuccess else StatusDanger
                                    )
                                }
                            }
                        }
                        if (expenses.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = "No expenses recorded",
                                    message = "Tap + to record meat purchasing, transport, fuel, packaging, payroll, electricity, or water costs.",
                                    icon = Icons.Default.MoneyOff
                                )
                            }
                        } else {
                            items(expenses, key = { it.id }) { ex ->
                                val cat = ExpenseCategory.fromRaw(ex.category)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        Modifier.padding(14.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cat.labelEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            Text(ex.description, style = MaterialTheme.typography.titleSmall)
                                            val meta = listOfNotNull(
                                                ex.vendorName.takeIf { it.isNotBlank() },
                                                ex.receiptRef.takeIf { it.isNotBlank() }?.let { "Ref: $it" }
                                            ).joinToString(" • ")
                                            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            formatTzs(ex.amountTzs),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                            color = StatusDanger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoveDialog) {
        RecordStockMovementDialog(
            products = products,
            initialProduct = preselectedProduct,
            strings = strings,
            onDismiss = {
                showMoveDialog = false
                preselectedProduct = null
            },
            onSubmit = { p, type, kg, note, adds ->
                onRecordMovement(p, type, kg, note, adds)
                showMoveDialog = false
                preselectedProduct = null
            }
        )
    }
    if (showExpenseDialog) {
        RecordExpenseDialog(
            strings = strings,
            onDismiss = { showExpenseDialog = false },
            onSubmit = { cat, desc, amt, vendor, ref ->
                onRecordExpense(cat, desc, amt, vendor, ref)
                showExpenseDialog = false
            }
        )
    }
}

@Composable
private fun RecordStockMovementDialog(
    products: List<MeatProduct>,
    initialProduct: MeatProduct?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (MeatProduct, StockMovementType, Double, String, Boolean) -> Unit
) {
    var selectedProduct by remember(initialProduct) { mutableStateOf(initialProduct ?: products.firstOrNull()) }
    var type by remember { mutableStateOf(StockMovementType.RECEIVED) }
    var kgText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var adjAdds by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Stock Movement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (products.isEmpty()) {
                    Text("Add at least one meat product first.", color = MaterialTheme.colorScheme.error)
                } else {
                    DropdownSelector(
                        label = "Product",
                        selected = selectedProduct?.name.orEmpty(),
                        options = products.map { it.name },
                        onSelect = { name -> selectedProduct = products.firstOrNull { it.name == name } }
                    )
                    DropdownSelector(
                        label = "Movement Type",
                        selected = type.labelEn,
                        options = StockMovementType.entries.map { it.labelEn },
                        onSelect = { lbl -> type = StockMovementType.entries.firstOrNull { it.labelEn == lbl } ?: StockMovementType.RECEIVED }
                    )
                    if (type == StockMovementType.ADJUSTMENT) {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            SegmentedButton(selected = adjAdds, onClick = { adjAdds = true }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Add (+)") }
                            SegmentedButton(selected = !adjAdds, onClick = { adjAdds = false }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Subtract (-)") }
                        }
                    }
                    OutlinedTextField(kgText, { kgText = it }, label = { Text("Quantity (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Reason / Batch Notes") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedProduct
                    val kg = kgText.toDoubleOrNull() ?: 0.0
                    if (p != null && kg > 0.0) onSubmit(p, type, kg, notes, adjAdds)
                },
                enabled = selectedProduct != null && (kgText.toDoubleOrNull() ?: 0.0) > 0.0
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun RecordExpenseDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (ExpenseCategory, String, Long, String, String) -> Unit
) {
    var category by remember { mutableStateOf(ExpenseCategory.MEAT_PURCHASE) }
    var desc by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var vendor by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Business Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownSelector(
                    label = "Category",
                    selected = category.labelEn,
                    options = ExpenseCategory.entries.map { it.labelEn },
                    onSelect = { lbl -> category = ExpenseCategory.entries.firstOrNull { it.labelEn == lbl } ?: ExpenseCategory.OTHER }
                )
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Amount (TZS)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(vendor, { vendor = it }, label = { Text("Supplier / Vendor (Optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ref, { ref = it }, label = { Text("Receipt / Voucher Ref (Optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, desc, amount.toLongOrNull() ?: 0L, vendor, ref) },
                enabled = desc.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
