package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.ExportManager
import com.example.data.MEAT_CATEGORIES
import com.example.data.MeatProduct
import com.example.data.PriceHistory
import com.example.data.ProductStatus
import com.example.data.UiState
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono

@Composable
fun ProductsPricesScreen(
    productsState: UiState<List<MeatProduct>>,
    priceHistoryState: UiState<List<PriceHistory>>,
    strings: AppStrings,
    onAddProduct: (
        name: String, nameSw: String, category: String, description: String,
        imageKey: String, wholesale: Long, retail: Long, stockKg: Double, minStockKg: Double
    ) -> Unit,
    onUpdateProduct: (
        product: MeatProduct, name: String, nameSw: String, category: String,
        description: String, imageKey: String, minStockKg: Double, status: ProductStatus?
    ) -> Unit,
    onUpdatePrices: (MeatProduct, Long, Long, String) -> Unit,
    onLoadDemoCatalog: () -> Unit,
    onAddAdditionalFour: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<MeatProduct?>(null) }
    var pricingProduct by remember { mutableStateOf<MeatProduct?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val history = (priceHistoryState as? UiState.Success)?.data.orEmpty()

    fun buildPriceListPdf() = ExportManager.generateBrandedPdf(
        context = context,
        fileName = "Dalkash_Price_List.pdf",
        title = "CURRENT MEAT PRICE LIST (TZS / KG)",
        subtitle = "Wholesale & Retail Price Schedule",
        metaLines = listOf("Total Products" to products.size.toString(), "Currency" to "Tanzanian Shillings (TZS)"),
        headers = listOf("Product", "Category", "Wholesale/kg", "Retail/kg", "Stock (kg)"),
        rows = products.map {
            listOf(it.name, it.category, formatTzs(it.wholesalePriceTzs), formatTzs(it.retailPriceTzs), formatKg(it.stockKg))
        }
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (tab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add product")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.navProducts) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (strings.isSw) "Bei" else "Prices") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (strings.isSw) "Historia" else "History") })
            }

            if (tab == 1 && products.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        ExportManager.shareFile(context, buildPriceListPdf(), "application/pdf", "Dalkash Price List PDF")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    OutlinedButton(onClick = {
                        val csv = ExportManager.generateExcelCsv(
                            context = context,
                            fileName = "Dalkash_Price_List.csv",
                            headers = listOf("Product", "Category", "Wholesale TZS/kg", "Retail TZS/kg", "Stock kg", "Min Stock kg", "Status"),
                            rows = products.map {
                                listOf(it.name, it.category, it.wholesalePriceTzs.toString(), it.retailPriceTzs.toString(), it.stockKg.toString(), it.minStockKg.toString(), it.status)
                            }
                        )
                        ExportManager.shareFile(context, csv, "text/csv", "Dalkash Price List Excel")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.TableChart, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Excel")
                    }
                    OutlinedButton(onClick = {
                        ExportManager.printPdfFile(context, buildPriceListPdf(), "Dalkash_Price_List")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.print)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (products.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = if (strings.isSw) "Hakuna bidhaa" else "Catalog is empty",
                                    message = if (strings.isSw) "Ongeza nyama mpya au pakia [DEMO] kuanza." else "Tap + to register a meat product or load a clearly marked [DEMO] catalog.",
                                    actionLabel = if (strings.isSw) "Pakia Orodha ya [DEMO]" else "Load [DEMO] Catalog",
                                    onAction = onLoadDemoCatalog
                                )
                            }
                        } else {
                            val requiredNames = setOf("beef intestine", "nundu – beef nundu", "beef leg", "lamb tail")
                            val existingNames = products.map { it.name.trim().lowercase() }.toSet()
                            val missingCount = requiredNames.count { it !in existingNames }
                            if (missingCount > 0) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    if (strings.isSw) "Bidhaa 4 Mpya Zipo Tayari" else "4 Specialty Cuts Available",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    if (strings.isSw) "Utumbo, Nundu, Mguu & Mkia wa Kondoo (bila kufuta zilizopo)."
                                                    else "Beef Intestine, NUNDU, Beef Leg & Lamb Tail (keeps existing products).",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = onAddAdditionalFour,
                                                modifier = Modifier.testTag("add_four_specialty_button")
                                            ) {
                                                Text(if (strings.isSw) "Ongeza ($missingCount)" else "Add ($missingCount)")
                                            }
                                        }
                                    }
                                }
                            }
                            items(products, key = { it.id }) { p ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { editingProduct = p },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ProductPhoto(p.imageKey, p.name, Modifier.size(64.dp).clip(MaterialTheme.shapes.small))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(p.name, style = MaterialTheme.typography.titleSmall)
                                            if (p.nameSw.isNotBlank()) {
                                                Text(p.nameSw, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            Text(p.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                "W: ${formatTzs(p.wholesalePriceTzs)} • R: ${formatTzs(p.retailPriceTzs)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(formatKg(p.stockKg), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                                                ProductStatusBadge(p.status, strings.isSw)
                                            }
                                        }
                                        IconButton(onClick = { editingProduct = p }) {
                                            Icon(Icons.Default.Edit, "Edit")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        items(products, key = { it.id }) { p ->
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
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text("Wholesale: ${formatTzs(p.wholesalePriceTzs)} / kg", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                        Text("Retail: ${formatTzs(p.retailPriceTzs)} / kg", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                    }
                                    OutlinedButton(onClick = { pricingProduct = p }) {
                                        Text(if (strings.isSw) "Badili Bei" else "Update")
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (history.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = if (strings.isSw) "Hakuna historia ya bei" else "No price changes yet",
                                    message = if (strings.isSw) "Mabadiliko yote ya bei yanahifadhiwa hapa." else "Every price update creates an immutable audit record here.",
                                    icon = Icons.Default.History
                                )
                            }
                        } else {
                            items(history, key = { it.id }) { h ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(h.productName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Wholesale: ${formatTzs(h.previousWholesaleTzs)} → ${formatTzs(h.wholesalePriceTzs)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                                        )
                                        Text(
                                            "Retail: ${formatTzs(h.previousRetailTzs)} → ${formatTzs(h.retailPriceTzs)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                                        )
                                        Text(
                                            "${h.reason} • ${h.changedByName.ifBlank { "Staff" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        h.createdAt?.toDate()?.time?.let {
                                            Text(formatDateTime(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ProductFormDialog(
            title = if (strings.isSw) "Ongeza Bidhaa Mpya" else "Register Meat Product",
            existing = null,
            strings = strings,
            onDismiss = { showAddDialog = false },
            onSave = { name, nameSw, cat, desc, img, w, r, stock, minStock, _ ->
                onAddProduct(name, nameSw, cat, desc, img, w, r, stock, minStock)
                showAddDialog = false
            }
        )
    }
    editingProduct?.let { prod ->
        ProductFormDialog(
            title = if (strings.isSw) "Hariri Bidhaa" else "Edit Product Details",
            existing = prod,
            strings = strings,
            onDismiss = { editingProduct = null },
            onSave = { name, nameSw, cat, desc, img, _, _, _, minStock, status ->
                onUpdateProduct(prod, name, nameSw, cat, desc, img, minStock, status)
                editingProduct = null
            }
        )
    }
    pricingProduct?.let { prod ->
        UpdatePriceDialog(
            product = prod,
            strings = strings,
            onDismiss = { pricingProduct = null },
            onSave = { w, r, reason ->
                onUpdatePrices(prod, w, r, reason)
                pricingProduct = null
            }
        )
    }
}

@Composable
private fun ProductFormDialog(
    title: String,
    existing: MeatProduct?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long, Long, Double, Double, ProductStatus?) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var nameSw by remember { mutableStateOf(existing?.nameSw.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Beef Cuts") }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var imageKey by remember { mutableStateOf(existing?.imageKey ?: "steak") }
    var wholesaleText by remember { mutableStateOf(existing?.wholesalePriceTzs?.toString() ?: "") }
    var retailText by remember { mutableStateOf(existing?.retailPriceTzs?.toString() ?: "") }
    var stockText by remember { mutableStateOf(existing?.stockKg?.toString() ?: "0") }
    var minStockText by remember { mutableStateOf(existing?.minStockKg?.toString() ?: "20") }
    var selectedStatus by remember { mutableStateOf(existing?.let { ProductStatus.fromRaw(it.status) }) }

    val photoStyles = listOf(
        "steak", "brisket_ribs", "minced_offal", "hero_beef",
        "beef_intestine", "beef_nundu", "beef_leg", "lamb_tail"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(name, { name = it }, label = { Text("Product Name (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(nameSw, { nameSw = it }, label = { Text("Jina (Kiswahili)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { DropdownSelector("Category", category, MEAT_CATEGORIES, { category = it }) }
                item { DropdownSelector("Photo Style", imageKey, photoStyles, { imageKey = it }) }
                item { OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth()) }
                if (existing == null) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(wholesaleText, { wholesaleText = it.filter(Char::isDigit) }, label = { Text("Wholesale TZS") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(retailText, { retailText = it.filter(Char::isDigit) }, label = { Text("Retail TZS") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedTextField(stockText, { stockText = it }, label = { Text("Opening Stock (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    item {
                        DropdownSelector(
                            label = if (strings.isSw) "Hali ya Upatikanaji" else "Availability Status",
                            selected = selectedStatus?.let { if (strings.isSw) it.labelSw else it.labelEn } ?: ProductStatus.ACTIVE.labelEn,
                            options = ProductStatus.entries.map { if (strings.isSw) it.labelSw else it.labelEn },
                            onSelect = { label ->
                                selectedStatus = ProductStatus.entries.firstOrNull {
                                    it.labelEn == label || it.labelSw == label
                                }
                            }
                        )
                    }
                }
                item {
                    OutlinedTextField(minStockText, { minStockText = it }, label = { Text("Minimum Stock Alert (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name, nameSw, category, desc, imageKey,
                        wholesaleText.toLongOrNull() ?: 0L,
                        retailText.toLongOrNull() ?: 0L,
                        stockText.toDoubleOrNull() ?: 0.0,
                        minStockText.toDoubleOrNull() ?: 0.0,
                        selectedStatus
                    )
                },
                enabled = name.isNotBlank()
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun UpdatePriceDialog(
    product: MeatProduct,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Long, Long, String) -> Unit
) {
    var wholesale by remember { mutableStateOf(product.wholesalePriceTzs.toString()) }
    var retail by remember { mutableStateOf(product.retailPriceTzs.toString()) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Prices • ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(wholesale, { wholesale = it.filter(Char::isDigit) }, label = { Text("Wholesale TZS / kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(retail, { retail = it.filter(Char::isDigit) }, label = { Text("Retail TZS / kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason for Change") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(wholesale.toLongOrNull() ?: 0L, retail.toLongOrNull() ?: 0L, reason) },
                enabled = (wholesale.toLongOrNull() ?: -1L) >= 0L && (retail.toLongOrNull() ?: -1L) >= 0L
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
