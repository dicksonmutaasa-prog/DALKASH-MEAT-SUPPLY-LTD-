package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerRecord
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.MeatOrder
import com.example.data.MeatProduct
import com.example.data.OrderStatus
import com.example.data.ProductStatus
import com.example.data.UiState
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimeGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    productsState: UiState<List<MeatProduct>>,
    ordersState: UiState<List<MeatOrder>>,
    customersState: UiState<List<CustomerRecord>>,
    expensesState: UiState<List<ExpenseRecord>>,
    strings: AppStrings,
    onNavigateProducts: () -> Unit,
    onNavigateOrders: () -> Unit,
    onLoadDemoCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()

    val validOrders = remember(orders) { orders.filter { it.status != OrderStatus.CANCELLED.name } }

    val nowCal = Calendar.getInstance()
    val todayYear = nowCal.get(Calendar.YEAR)
    val todayDay = nowCal.get(Calendar.DAY_OF_YEAR)
    val todayMonth = nowCal.get(Calendar.MONTH)

    val dailySales = validOrders.filter {
        val d = it.createdAt?.toDate() ?: return@filter false
        val c = Calendar.getInstance().apply { time = d }
        c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDay
    }.sumOf { it.totalTzs }

    val monthlySales = validOrders.filter {
        val d = it.createdAt?.toDate() ?: return@filter false
        val c = Calendar.getInstance().apply { time = d }
        c.get(Calendar.YEAR) == todayYear && c.get(Calendar.MONTH) == todayMonth
    }.sumOf { it.totalTzs }

    val annualSales = validOrders.filter {
        val d = it.createdAt?.toDate() ?: return@filter false
        val c = Calendar.getInstance().apply { time = d }
        c.get(Calendar.YEAR) == todayYear
    }.sumOf { it.totalTzs }

    val pendingCount = orders.count { it.status == OrderStatus.PENDING.name }
    val completedCount = orders.count { it.status == OrderStatus.DELIVERED.name }
    val availableKg = products.sumOf { it.stockKg }
    val totalExpenses = expenses.sumOf { it.amountTzs }
    val meatPurchaseCost = expenses.filter { it.category == ExpenseCategory.MEAT_PURCHASE.name }.sumOf { it.amountTzs }
    val totalRevenueAll = validOrders.sumOf { it.totalTzs }
    val grossProfit = totalRevenueAll - meatPurchaseCost
    val netProfit = totalRevenueAll - totalExpenses
    val outstandingDebt = validOrders.sumOf { (it.totalTzs - it.paidTzs).coerceAtLeast(0L) }

    val lowStockItems = products.filter {
        it.status == ProductStatus.LOW_STOCK.name || it.status == ProductStatus.OUT_OF_STOCK.name
    }

    // 7-day sales bar chart computed from real orders
    val salesBars = remember(validOrders) {
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val y = cal.get(Calendar.YEAR)
            val d = cal.get(Calendar.DAY_OF_YEAR)
            val total = validOrders.filter { o ->
                val od = o.createdAt?.toDate() ?: return@filter false
                val oc = Calendar.getInstance().apply { time = od }
                oc.get(Calendar.YEAR) == y && oc.get(Calendar.DAY_OF_YEAR) == d
            }.sumOf { it.totalTzs }
            dayFmt.format(cal.time) to total
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Executive Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(Charcoal, CrimsonDark, CrimsonPrimary)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "DALKASH MEAT SUPPLY",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        if (strings.isSw) "Muhtasari wa Mauzo, Stoo & Fedha (TZS)" else "Live Executive Overview • Sales, Stock & Finance (TZS)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.grossProfit, style = MaterialTheme.typography.labelSmall, color = PrimeGold)
                            Text(
                                formatTzs(grossProfit),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.netProfit, style = MaterialTheme.typography.labelSmall, color = PrimeGold)
                            Text(
                                formatTzs(netProfit),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Row if empty catalog
        if (products.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    border = BorderStroke(1.dp, PrimeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (strings.isSw) "Anza na Orodha ya Nyama" else "Set Up Your Meat Catalog",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            if (strings.isSw)
                                "Mfumo hauna mauzo ya uongo. Ongeza bidhaa zako halisi au pakia orodha ya mfano [DEMO]."
                            else
                                "No fake sales, customers, or stock are seeded. Add real products or optionally load clearly marked [DEMO] meat cuts.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onNavigateProducts) { Text(strings.navProducts) }
                            OutlinedButton(onClick = onLoadDemoCatalog) {
                                Text(if (strings.isSw) "Pakia [DEMO]" else "Load [DEMO]")
                            }
                        }
                    }
                }
            }
        }

        // Sales KPIs
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(strings.dailySales, formatTzs(dailySales), Icons.Default.TrendingUp, StatusSuccess, modifier = Modifier.weight(1f))
                KpiMetricCard(strings.monthlySales, formatTzs(monthlySales), Icons.Default.AccountBalanceWallet, CrimsonPrimary, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(strings.annualSales, formatTzs(annualSales), Icons.Default.TrendingUp, StatusInfo, modifier = Modifier.weight(1f))
                KpiMetricCard(strings.availableStock, formatKg(availableKg), Icons.Default.Inventory, PrimeGold, subtitle = "${products.size} items", modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(strings.totalCustomers, customers.size.toString(), Icons.Default.Groups, StatusInfo, modifier = Modifier.weight(1f))
                KpiMetricCard(strings.totalOrders, orders.size.toString(), Icons.Default.ReceiptLong, Charcoal, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(strings.pendingOrders, pendingCount.toString(), Icons.Default.PendingActions, StatusWarning, modifier = Modifier.weight(1f))
                KpiMetricCard(strings.completedOrders, completedCount.toString(), Icons.Default.CheckCircle, StatusSuccess, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(strings.totalExpenses, formatTzs(totalExpenses), Icons.Default.MoneyOff, StatusDanger, modifier = Modifier.weight(1f))
                KpiMetricCard(strings.outstandingPayments, formatTzs(outstandingDebt), Icons.Default.WarningAmber, StatusWarning, modifier = Modifier.weight(1f))
            }
        }

        // Revenue Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        if (strings.isSw) "Chati ya Mauzo (Siku 7 zilizopita)" else "7-Day Sales Revenue (TZS)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    RevenueBarChart(bars = salesBars, barColor = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Low stock alerts
        if (lowStockItems.isNotEmpty()) {
            item {
                SectionHeader(if (strings.isSw) "Tahadhari za Stoo Ndogo" else "Low Stock Alerts (${lowStockItems.size})")
            }
            items(lowStockItems, key = { it.id }) { p ->
                Surface(
                    color = StatusWarningBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.WarningAmber, null, tint = StatusWarning)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(p.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${formatKg(p.stockKg)} / min ${formatKg(p.minStockKg)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = StatusWarning
                                )
                            }
                        }
                        ProductStatusBadge(p.status, strings.isSw)
                    }
                }
            }
        }

        // Recent orders preview
        item {
            SectionHeader(
                title = if (strings.isSw) "Oda za Hivi Karibuni" else "Recent Orders",
                trailing = {
                    OutlinedButton(onClick = onNavigateOrders) { Text(strings.all) }
                }
            )
        }
        if (orders.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (strings.isSw) "Hakuna oda bado" else "No orders recorded yet",
                    message = if (strings.isSw) "Oda za wateja zitaonekana hapa moja kwa moja." else "Customer orders placed through the portal will appear live here."
                )
            }
        } else {
            items(orders.take(5), key = { it.id }) { o ->
                OrderSummaryCard(o, strings.isSw, onClick = onNavigateOrders)
            }
        }
    }
}
