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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerCategory
import com.example.data.CustomerDirectoryEngine
import com.example.data.CustomerDirectoryEntry
import com.example.data.CustomerRecord
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentRecordStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.formatTzs
import com.example.data.toDirectoryEntry
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess

@Composable
fun CustomersPaymentsScreen(
    customersState: UiState<List<CustomerRecord>>,
    paymentsState: UiState<List<PaymentRecord>>,
    ordersState: UiState<List<MeatOrder>>,
    currentRole: UserRole,
    strings: AppStrings,
    onRegisterCustomer: (String, String, String, String, String, String, String, CustomerCategory) -> Unit,
    onUpdateCustomer: (CustomerRecord, String, String, String, String, String, String, String, CustomerCategory) -> Unit,
    onDeleteCustomer: (CustomerRecord) -> Unit,
    onRecordPayment: (MeatOrder, PaymentMethod, String, Long, String) -> Unit,
    onVerifyPayment: (PaymentRecord, MeatOrder?, Boolean, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showAddCustomer by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerRecord?>(null) }
    var deletingCustomer by remember { mutableStateOf<CustomerRecord?>(null) }
    var showRecordPayment by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var wholesaleOnly by remember { mutableStateOf(false) }
    var districtFilter by remember { mutableStateOf(CustomerDirectoryEngine.DISTRICT_ALL) }
    var categoryFilter by remember { mutableStateOf<CustomerCategory?>(null) }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val isAdmin = currentRole.isAdminRole()

    val customerById = remember(customers) { customers.associateBy { it.id } }
    val allEntries = remember(customers) { customers.map { it.toDirectoryEntry() } }
    val summary = remember(allEntries) { CustomerDirectoryEngine.summarize(allEntries) }
    val filteredEntries = remember(allEntries, searchQuery, wholesaleOnly, districtFilter, categoryFilter) {
        CustomerDirectoryEngine.filter(
            entries = allEntries,
            query = searchQuery,
            wholesaleOnly = wholesaleOnly,
            districtFilter = districtFilter,
            categoryFilter = categoryFilter
        )
    }
    val hasActiveFilters = searchQuery.isNotBlank() || wholesaleOnly ||
        districtFilter != CustomerDirectoryEngine.DISTRICT_ALL || categoryFilter != null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (tab < 2) {
                FloatingActionButton(
                    onClick = { if (tab == 0) showAddCustomer = true else showRecordPayment = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add entry")
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.totalCustomers) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (strings.isSw) "Malipo" else "Payments") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (strings.isSw) "Ufuatiliaji" else "Tracker") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        item {
                            CustomerDirectoryHeaderCard(
                                summary = summary,
                                filteredEntries = filteredEntries,
                                showOutstandingBalance = true,
                                isSw = strings.isSw,
                                testTagPrefix = "admin_dir",
                                onAddClick = { showAddCustomer = true },
                                onDistrictShortcut = { d ->
                                    districtFilter = if (districtFilter.equals(d, ignoreCase = true)) {
                                        CustomerDirectoryEngine.DISTRICT_ALL
                                    } else d
                                }
                            )
                        }
                        item {
                            CustomerDirectoryFilterBar(
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                wholesaleOnly = wholesaleOnly,
                                onToggleWholesaleOnly = { wholesaleOnly = !wholesaleOnly },
                                districtFilter = districtFilter,
                                onDistrictFilterChange = { districtFilter = it },
                                categoryFilter = categoryFilter,
                                onCategoryFilterChange = { categoryFilter = it },
                                isSw = strings.isSw,
                                testTagPrefix = "admin_dir"
                            )
                        }
                        if (filteredEntries.isEmpty()) {
                            item {
                                BuyerDirectoryEmptyState(
                                    hasActiveFilters = hasActiveFilters,
                                    isSw = strings.isSw,
                                    onClearFilters = {
                                        searchQuery = ""
                                        wholesaleOnly = false
                                        districtFilter = CustomerDirectoryEngine.DISTRICT_ALL
                                        categoryFilter = null
                                    },
                                    onAddFirst = { showAddCustomer = true }
                                )
                            }
                        } else {
                            items(filteredEntries, key = { it.id }) { entry ->
                                val record = customerById[entry.id]
                                val cat = entry.parsedCategory
                                BuyerDirectoryCard(
                                    entry = entry,
                                    isSw = strings.isSw,
                                    canEdit = record != null,
                                    canDelete = isAdmin && record != null,
                                    testTagPrefix = "admin_dir",
                                    onEdit = { editingCustomer = record },
                                    onDelete = { deletingCustomer = record },
                                    onStatementPdf = if (record != null) {
                                        {
                                            val related = orders.filter {
                                                it.customerPhone == record.phone ||
                                                    it.customerName.equals(record.fullName, ignoreCase = true)
                                            }
                                            val pdf = ExportManager.generateBrandedPdf(
                                                context = context,
                                                fileName = "Statement_${record.fullName.replace(" ", "_")}.pdf",
                                                title = "CUSTOMER STATEMENT",
                                                subtitle = "${record.fullName} (${cat.labelEn})",
                                                metaLines = listOf(
                                                    "Phone" to record.phone,
                                                    "Business" to record.businessName.ifBlank { "-" },
                                                    "Address" to entry.formattedAddress
                                                ),
                                                headers = listOf("Order #", "Total", "Paid", "Status"),
                                                rows = related.map {
                                                    listOf(it.orderNumber, formatTzs(it.totalTzs), formatTzs(it.paidTzs), it.paymentStatus)
                                                },
                                                footerTotals = listOf(
                                                    "Total Orders" to related.size.toString(),
                                                    "Outstanding" to formatTzs(related.sumOf { (it.totalTzs - it.paidTzs).coerceAtLeast(0L) })
                                                )
                                            )
                                            ExportManager.shareFile(context, pdf, "application/pdf", "Customer Statement")
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                    1 -> {
                        item {
                            Text(
                                strings.paymentNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (payments.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = "No payment records yet",
                                    message = "Record M-Pesa, Airtel Money, Tigo Pesa, HaloPesa, bank transfers, or cash receipts for verification.",
                                    icon = Icons.Default.Payment
                                )
                            }
                        } else {
                            items(payments, key = { it.id }) { pay ->
                                val linkedOrder = orders.firstOrNull { it.id == pay.orderId }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(pay.orderNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono))
                                            PaymentRecordBadge(pay.status, strings.isSw)
                                        }
                                        Text("${pay.customerName} • ${PaymentMethod.fromRaw(pay.method).labelEn}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${formatTzs(pay.amountTzs)} • Ref: ${pay.reference}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                                        )
                                        Text("Balance after: ${formatTzs(pay.balanceAfterTzs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (pay.status == PaymentRecordStatus.PENDING_VERIFICATION.name) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onVerifyPayment(pay, linkedOrder, true, "Confirmed by provider/accountant") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Confirm")
                                                }
                                                OutlinedButton(
                                                    onClick = { onVerifyPayment(pay, linkedOrder, false, "Reference could not be verified") },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Close, null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Reject", color = StatusDanger)
                                                }
                                            }
                                        } else {
                                            OutlinedButton(onClick = {
                                                val pdf = ExportManager.generateBrandedPdf(
                                                    context = context,
                                                    fileName = "Payment_${pay.orderNumber}_${pay.reference.take(10)}.pdf",
                                                    title = "PAYMENT RECEIPT",
                                                    subtitle = "Status: ${pay.status}",
                                                    metaLines = listOf("Order" to pay.orderNumber, "Customer" to pay.customerName, "Method" to pay.method, "Reference" to pay.reference),
                                                    headers = listOf("Item", "Method", "Amount", "Balance After"),
                                                    rows = listOf(listOf(pay.orderNumber, pay.method, formatTzs(pay.amountTzs), formatTzs(pay.balanceAfterTzs)))
                                                )
                                                ExportManager.shareFile(context, pdf, "application/pdf", "Payment Receipt")
                                            }) {
                                                Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Receipt PDF")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val orderRefs = orders
                            .filter { it.status != "CANCELLED" }
                            .sortedByDescending { it.totalTzs > it.paidTzs }
                            .take(6)
                            .map { it.orderNumber to (it.totalTzs - it.paidTzs).coerceAtLeast(it.totalTzs) }
                        item {
                            MobileMoneyTrackerSection(
                                availableOrderRefs = orderRefs,
                                isSw = strings.isSw,
                                testTagPrefix = "admin_mm_tracker"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomer) {
        AddEditBuyerDialog(
            strings = strings,
            existing = null,
            onDismiss = { showAddCustomer = false }
        ) { name, biz, phone, wa, reg, dist, street, cat ->
            onRegisterCustomer(name, biz, phone, wa, reg, dist, street, cat)
            showAddCustomer = false
        }
    }
    editingCustomer?.let { target ->
        AddEditBuyerDialog(
            strings = strings,
            existing = target.toDirectoryEntry(),
            onDismiss = { editingCustomer = null }
        ) { name, biz, phone, wa, reg, dist, street, cat ->
            onUpdateCustomer(target, name, biz, phone, wa, reg, dist, street, cat)
            editingCustomer = null
        }
    }
    deletingCustomer?.let { target ->
        ConfirmDeleteBuyerDialog(
            entry = target.toDirectoryEntry(),
            isSw = strings.isSw,
            onDismiss = { deletingCustomer = null },
            onConfirm = {
                onDeleteCustomer(target)
                deletingCustomer = null
            }
        )
    }
    if (showRecordPayment) {
        val unpaidOrders = orders.filter { it.totalTzs > it.paidTzs }
        if (unpaidOrders.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showRecordPayment = false },
                title = { Text("No unpaid orders") },
                text = { Text("All current orders are already paid or no orders exist yet.") },
                confirmButton = { TextButton(onClick = { showRecordPayment = false }) { Text(strings.close) } }
            )
        } else {
            var selectedOrder by remember { mutableStateOf(unpaidOrders.first()) }
            SubmitPaymentDialog(
                order = selectedOrder,
                strings = strings,
                onDismiss = { showRecordPayment = false },
                onSubmit = { m, ref, amt, notes ->
                    onRecordPayment(selectedOrder, m, ref, amt, notes)
                    showRecordPayment = false
                }
            )
        }
    }
}
