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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.AuditLog
import com.example.data.CustomerRecord
import com.example.data.DeliveryRecord
import com.example.data.ExpenseRecord
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.MeatProduct
import com.example.data.OrderStatus
import com.example.data.PaymentRecord
import com.example.data.SalesPeriod
import com.example.data.SalesReportEngine
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.data.toSalesRecordInput

@Composable
fun ReportsStaffScreen(
    productsState: UiState<List<MeatProduct>>,
    ordersState: UiState<List<MeatOrder>>,
    customersState: UiState<List<CustomerRecord>>,
    paymentsState: UiState<List<PaymentRecord>>,
    deliveriesState: UiState<List<DeliveryRecord>>,
    expensesState: UiState<List<ExpenseRecord>>,
    usersState: UiState<List<UserProfile>>,
    auditLogsState: UiState<List<AuditLog>>,
    currentRole: UserRole,
    strings: AppStrings,
    onUpdateUserRole: (UserProfile, UserRole) -> Unit,
    onSaveReportSnapshot: (String, String, Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val deliveries = (deliveriesState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    val validOrders = remember(orders) { orders.filter { it.status != OrderStatus.CANCELLED.name } }
    val salesRecords = remember(orders) { orders.map { it.toSalesRecordInput() } }
    val totalSales = validOrders.sumOf { it.totalTzs }
    val totalExpenses = expenses.sumOf { it.amountTzs }

    val operationalReports = listOf(
        "Customer Report",
        "Product & Price Report",
        "Stock Report",
        "Payment Report",
        "Outstanding Debt Report",
        "Delivery Report",
        "Profit & Loss Report"
    )

    fun buildReport(type: String): Triple<List<String>, List<List<String>>, List<Pair<String, String>>> {
        return when (type) {
            "Customer Report" -> Triple(
                listOf("Name", "Category", "Phone", "Location"),
                customers.map { listOf(it.fullName, it.category, it.phone, "${it.district}, ${it.region}") },
                listOf("Total Customers" to customers.size.toString())
            )
            "Product & Price Report" -> Triple(
                listOf("Product", "Category", "Wholesale", "Retail"),
                products.map { listOf(it.name, it.category, formatTzs(it.wholesalePriceTzs), formatTzs(it.retailPriceTzs)) },
                listOf("Catalog Size" to products.size.toString())
            )
            "Stock Report" -> Triple(
                listOf("Product", "Available", "Min Level", "Status"),
                products.map { listOf(it.name, formatKg(it.stockKg), formatKg(it.minStockKg), it.status) },
                listOf("Total Stock" to formatKg(products.sumOf { it.stockKg }))
            )
            "Payment Report" -> Triple(
                listOf("Order #", "Method", "Ref", "Amount"),
                payments.map { listOf(it.orderNumber, it.method, it.reference, formatTzs(it.amountTzs)) },
                listOf("Verified Total" to formatTzs(payments.filter { it.status == "CONFIRMED" }.sumOf { it.amountTzs }))
            )
            "Outstanding Debt Report" -> {
                val indebted = validOrders.filter { it.totalTzs > it.paidTzs }
                Triple(
                    listOf("Order #", "Customer", "Paid", "Due"),
                    indebted.map { listOf(it.orderNumber, it.customerName, formatTzs(it.paidTzs), formatTzs(it.totalTzs - it.paidTzs)) },
                    listOf("Total Debt" to formatTzs(indebted.sumOf { it.totalTzs - it.paidTzs }))
                )
            }
            "Delivery Report" -> Triple(
                listOf("Order #", "Driver", "Vehicle", "Status"),
                deliveries.map { listOf(it.orderNumber, it.driverName, it.vehicleReg, it.status) },
                listOf("Total Dispatches" to deliveries.size.toString())
            )
            else -> Triple(
                listOf("Metric", "Category", "Amount"),
                listOf(
                    listOf("Sales Revenue", "Orders", formatTzs(totalSales)),
                    listOf("Operational Expenses", "Expenses", formatTzs(totalExpenses))
                ) + expenses.map { listOf(it.description, it.category, formatTzs(it.amountTzs)) },
                listOf("Total Revenue" to formatTzs(totalSales), "Total Expenses" to formatTzs(totalExpenses), "Net Profit" to formatTzs(totalSales - totalExpenses))
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text(if (strings.isSw) "Ripoti" else "Reports") },
                modifier = Modifier.testTag("reports_tab_reports")
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text(if (strings.isSw) "Wafanyakazi" else "Staff") },
                modifier = Modifier.testTag("reports_tab_staff")
            )
            Tab(
                selected = tab == 2,
                onClick = { tab = 2 },
                text = { Text(if (strings.isSw) "Ukaguzi" else "Audit") },
                modifier = Modifier.testTag("reports_tab_audit")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    item {
                        SalesReportDashboardCard(
                            records = salesRecords,
                            isSw = strings.isSw,
                            sourceLabelEn = "Live Firestore Orders",
                            sourceLabelSw = "Oda za Moja kwa Moja (Firestore)",
                            testTagPrefix = "admin_sales_report",
                            onSaveSnapshot = { summary ->
                                onSaveReportSnapshot(
                                    summary.period.reportTitleEn,
                                    summary.rangeLabelEn,
                                    summary.totalSalesTzs,
                                    totalExpenses
                                )
                            }
                        )
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (strings.isSw) "Kituo cha Hifadhi & Uhamishaji" else "Backup & Full Export Center",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (strings.isSw) "Ripoti zote zinatengenezwa kutokana na kumbukumbu halisi za Firestore." else "All reports are generated from live Firestore records — zero fake metrics.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val annual = SalesReportEngine.buildSummary(salesRecords, SalesPeriod.ANNUAL)
                                            val pdf = ExportManager.generateBrandedPdf(
                                                context = context,
                                                fileName = "Dalkash_All_Sales_Pack.pdf",
                                                title = "ANNUAL SALES & BUSINESS PACK",
                                                subtitle = annual.rangeLabelEn,
                                                metaLines = listOf(
                                                    "Orders" to annual.orderCount.toString(),
                                                    "Products" to products.size.toString(),
                                                    "Customers" to customers.size.toString()
                                                ),
                                                headers = SalesReportEngine.exportHeaders(strings.isSw),
                                                rows = SalesReportEngine.exportRows(annual),
                                                footerTotals = SalesReportEngine.exportTotals(annual, strings.isSw) +
                                                    listOf("Total Expenses" to formatTzs(totalExpenses), "Net Profit" to formatTzs(annual.totalSalesTzs - totalExpenses))
                                            )
                                            ExportManager.shareFile(context, pdf, "application/pdf", "Dalkash Sales Pack PDF")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("reports_full_pdf_backup")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Full PDF")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val csv = ExportManager.generateExcelCsv(
                                                context = context,
                                                fileName = "Dalkash_Full_Backup.csv",
                                                headers = listOf("Entity", "Name / Order", "Amount / Qty", "Status"),
                                                rows = products.map { listOf("PRODUCT", it.name, formatKg(it.stockKg), it.status) } +
                                                    orders.map { listOf("ORDER", it.orderNumber, formatTzs(it.totalTzs), it.status) } +
                                                    expenses.map { listOf("EXPENSE", it.description, formatTzs(it.amountTzs), it.category) } +
                                                    customers.map { listOf("CUSTOMER", it.fullName, it.phone, it.category) },
                                                summaryTotals = listOf(
                                                    "Total Sales" to formatTzs(totalSales),
                                                    "Total Expenses" to formatTzs(totalExpenses),
                                                    "Net Profit" to formatTzs(totalSales - totalExpenses)
                                                )
                                            )
                                            ExportManager.shareFile(context, csv, "text/csv", "Dalkash Business Backup")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("reports_full_excel_backup")
                                    ) {
                                        Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Full Excel")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionHeader(if (strings.isSw) "Ripoti za Biashara" else "Operational Reports")
                    }
                    items(operationalReports) { rType ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(rType, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val (h, r, totals) = buildReport(rType)
                                            val pdf = ExportManager.generateBrandedPdf(
                                                context, "${rType.replace(" ", "_")}.pdf", rType.uppercase(),
                                                "Business Intelligence Report", emptyList(), h, r, totals
                                            )
                                            ExportManager.shareFile(context, pdf, "application/pdf", rType)
                                        },
                                        modifier = Modifier.weight(1f).testTag("report_pdf_${rType.lowercase().replace(" ", "_").replace("&", "and")}")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val (h, r, totals) = buildReport(rType)
                                            val csv = ExportManager.generateExcelCsv(context, "${rType.replace(" ", "_")}.csv", h, r, totals)
                                            ExportManager.shareFile(context, csv, "text/csv", "$rType Excel")
                                        },
                                        modifier = Modifier.weight(1f).testTag("report_excel_${rType.lowercase().replace(" ", "_").replace("&", "and")}")
                                    ) {
                                        Icon(Icons.Default.TableChart, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Excel")
                                    }
                                    OutlinedButton(onClick = {
                                        val (h, r, totals) = buildReport(rType)
                                        val pdf = ExportManager.generateBrandedPdf(
                                            context, "${rType.replace(" ", "_")}.pdf", rType.uppercase(),
                                            "Print Copy", emptyList(), h, r, totals
                                        )
                                        ExportManager.printPdfFile(context, pdf, rType)
                                    }) {
                                        Icon(Icons.Default.Print, contentDescription = strings.print, modifier = Modifier.size(15.dp))
                                    }
                                    OutlinedButton(onClick = {
                                        onSaveReportSnapshot(rType, "Snapshot", totalSales, totalExpenses)
                                    }) {
                                        Icon(Icons.Default.CloudDone, contentDescription = "Save Snapshot", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (!currentRole.isAdminRole()) {
                        item {
                            EmptyStatePanel(
                                title = "Restricted Access",
                                message = "Only Super Administrators and Business Managers can assign staff roles.",
                                icon = Icons.Default.Security
                            )
                        }
                    } else {
                        items(users, key = { it.userId }) { u ->
                            val r = UserRole.fromRaw(u.role)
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
                                        Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        StatusPill(if (strings.isSw) r.labelSw else r.labelEn, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                    }
                                    OutlinedButton(onClick = { editingUser = u }) { Text("Role") }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (logs.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "No audit logs",
                                message = if (currentRole.isAdminRole()) "Critical operations are logged here automatically." else "Audit logs are visible to administrators only.",
                                icon = Icons.Default.Security
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${log.action} • ${log.entityType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                    val ts = log.createdAt?.toDate()?.time?.let { formatDateTime(it) }.orEmpty()
                                    Text("${log.actorName} • $ts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var selectedRole by remember { mutableStateOf(UserRole.fromRaw(target.role)) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Assign Role • ${target.fullName}") },
            text = {
                DropdownSelector(
                    label = "User Role",
                    selected = selectedRole.labelEn,
                    options = UserRole.entries.map { it.labelEn },
                    onSelect = { lbl -> selectedRole = UserRole.entries.firstOrNull { it.labelEn == lbl } ?: UserRole.CUSTOMER }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateUserRole(target, selectedRole)
                    editingUser = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text(strings.cancel) } }
        )
    }
}
