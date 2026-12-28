package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.MEAT_CATEGORIES
import com.example.data.MeatOrder
import com.example.data.MeatProduct
import com.example.data.ProductStatus
import com.example.data.UiState
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimeGold

@Composable
fun CustomerShopScreen(
    productsState: UiState<List<MeatProduct>>,
    priceTier: String,
    isStaff: Boolean,
    strings: AppStrings,
    onPriceTierChange: (String) -> Unit,
    onAddToCart: (MeatProduct, Double) -> Unit,
    onLoadDemoCatalog: () -> Unit,
    ordersState: UiState<List<MeatOrder>> = UiState.Loading,
    onReorder: (MeatOrder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedProduct by remember { mutableStateOf<MeatProduct?>(null) }

    val wholesale = priceTier == "WHOLESALE"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                ProductPhoto(
                    imageKey = "hero_beef",
                    contentDescription = "Fresh beef banner",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Charcoal.copy(alpha = 0.92f),
                                0.55f to CrimsonDark.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = PrimeGold,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (strings.isSw) "DAR ES SALAAM & MIKOA" else "DAR ES SALAAM & TANZANIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = Charcoal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "DALKASH MEAT SUPPLY",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (strings.isSw)
                                "Nyama safi ya ng'ombe • Jumla & Rejareja kwa kilo"
                            else
                                "Fresh beef carcasses, prime cuts & offal priced per kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Price tier switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !wholesale,
                    onClick = { onPriceTierChange("RETAIL") },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("tier_retail_button")
                ) {
                    Text(strings.retail)
                }
                SegmentedButton(
                    selected = wholesale,
                    onClick = { onPriceTierChange("WHOLESALE") },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("tier_wholesale_button")
                ) {
                    Text(strings.wholesale)
                }
            }
        }

        // Quick Reorder History (prioritizes Dar es Salaam wholesale/retail orders)
        val pastOrders = (ordersState as? UiState.Success)?.data.orEmpty()
        if (pastOrders.isNotEmpty()) {
            item {
                QuickReorderSection(
                    orders = pastOrders,
                    isSw = strings.isSw,
                    showFilters = false,
                    titleOverride = if (strings.isSw) {
                        "Agiza Tena Haraka • Dar es Salaam"
                    } else {
                        "Quick Reorder • Regular Customers"
                    },
                    onReorder = onReorder
                )
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_search_input")
            )
        }

        // Category chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { selectedCategory = "ALL" },
                    label = { Text(strings.all) }
                )
                MEAT_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStatePanel(
                    title = if (strings.isSw) "Hitilafu ya kupakia bidhaa" else "Could not load catalog",
                    message = productsState.message,
                    icon = Icons.Default.Refresh
                )
            }
            is UiState.Success -> {
                val filtered = productsState.data.filter { p ->
                    p.status != ProductStatus.INACTIVE.name &&
                        (selectedCategory == "ALL" || p.category == selectedCategory) &&
                        (query.isBlank() ||
                            p.name.contains(query, ignoreCase = true) ||
                            p.nameSw.contains(query, ignoreCase = true) ||
                            p.category.contains(query, ignoreCase = true))
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = if (strings.isSw) "Hakuna bidhaa kwa sasa" else "No meat products yet",
                            message = if (isStaff) {
                                if (strings.isSw)
                                    "Ongeza bidhaa halisi kwenye sehemu ya Bidhaa, au pakia orodha ya mfano [DEMO] kuanza haraka."
                                else
                                    "Add your real meat inventory under Products, or optionally load a clearly labeled [DEMO] catalog to test ordering."
                            } else {
                                if (strings.isSw) "Duka linasasishwa na timu ya Dalkash." else "The catalog is being stocked by the Dalkash team."
                            },
                            icon = Icons.Default.Storefront,
                            actionLabel = if (isStaff && productsState.data.isEmpty()) {
                                if (strings.isSw) "Pakia Orodha ya [DEMO]" else "Load [DEMO] Catalog"
                            } else null,
                            onAction = if (isStaff && productsState.data.isEmpty()) onLoadDemoCatalog else null
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { product ->
                        ProductCatalogCard(
                            product = product,
                            wholesale = wholesale,
                            isSw = strings.isSw,
                            onTap = { selectedProduct = product }
                        )
                    }
                }
            }
        }
    }

    selectedProduct?.let { prod ->
        AddWeightDialog(
            product = prod,
            wholesale = wholesale,
            strings = strings,
            onDismiss = { selectedProduct = null },
            onConfirm = { kg ->
                onAddToCart(prod, kg)
                selectedProduct = null
            }
        )
    }
}

@Composable
private fun ProductCatalogCard(
    product: MeatProduct,
    wholesale: Boolean,
    isSw: Boolean,
    onTap: () -> Unit
) {
    val displayPrice = if (wholesale) product.wholesalePriceTzs else product.retailPriceTzs
    val title = if (isSw && product.nameSw.isNotBlank()) product.nameSw else product.name
    val outOfStock = product.stockKg <= 0.0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !outOfStock, onClick = onTap)
            .testTag("product_card_${product.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductPhoto(
                imageKey = product.imageKey,
                contentDescription = title,
                modifier = Modifier
                    .size(92.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = product.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (product.demoFlag) {
                        StatusPill("DEMO", Charcoal, PrimeGold.copy(alpha = 0.35f))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.description.isNotBlank()) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${formatTzs(displayPrice)} / kg",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSw) "Stoo: ${formatKg(product.stockKg)}" else "Stock: ${formatKg(product.stockKg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (outOfStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StockHealthBadge(
                                health = com.example.data.StockAlertEngine.evaluateHealth(product),
                                isSw = isSw
                            )
                        }
                    }
                    Surface(
                        color = if (outOfStock) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AddShoppingCart,
                                contentDescription = "Add to cart",
                                tint = if (outOfStock) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddWeightDialog(
    product: MeatProduct,
    wholesale: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var kgText by remember { mutableStateOf("5") }
    val kg = kgText.toDoubleOrNull() ?: 0.0
    val unitPrice = if (wholesale) product.wholesalePriceTzs else product.retailPriceTzs
    val totalCost = (kg * unitPrice).toLong()
    val valid = kg > 0.0 && kg <= product.stockKg + 0.001

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (strings.isSw && product.nameSw.isNotBlank()) product.nameSw else product.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProductPhoto(
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
                Text(
                    "${if (wholesale) strings.wholesale else strings.retail}: ${formatTzs(unitPrice)} / kg",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    if (strings.isSw) "Stoo iliyopo: ${formatKg(product.stockKg)}"
                    else "Available stock: ${formatKg(product.stockKg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = kgText,
                    onValueChange = { kgText = it },
                    label = { Text(if (strings.isSw) "Uzito (kg)" else "Quantity (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = kgText.isNotEmpty() && !valid,
                    supportingText = if (kg > product.stockKg + 0.001) {
                        { Text(if (strings.isSw) "Inazidi stoo iliyopo" else "Exceeds available stock") }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("quantity_kg_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1", "5", "10", "25").forEach { preset ->
                        FilterChip(
                            selected = kgText == preset,
                            onClick = { kgText = preset },
                            label = { Text("${preset}kg") }
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.total, style = MaterialTheme.typography.titleSmall)
                        Text(
                            formatTzs(totalCost),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(kg) },
                enabled = valid,
                modifier = Modifier.testTag("confirm_add_to_cart_button")
            ) {
                Text(strings.addToCart)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
