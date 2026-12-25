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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerCategory
import com.example.data.CustomerRecord
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentRecordStatus
import com.example.data.UiState
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess

@Composable
fun CustomersPaymentsScreen(
    customersState: UiState<List<CustomerRecord>>,
    paymentsState: UiState<List<PaymentRecord>>,
    ordersState: UiState<List<MeatOrder>>,
    strings: AppStrings,
    onRegisterCustomer: (String, String, String, String, String, String, String, CustomerCategory) -> Unit,
    onRecordPayment: (MeatOrder, PaymentMethod, String, Long, String) -> Unit,
    onVerifyPayment: (PaymentRecord, MeatOrder?, Boolean, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showAddCustomer by remember { mutableStateOf(false) }
    var showRecordPayment by remember { mutableStateOf(false) }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (tab == 0) showAddCustomer = true else showRecordPayment = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add entry")
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.totalCustomers) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (strings.isSw) "Malipo" else "Payments") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (customers.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = "No registered customers yet",
                                    message = "Tap + to register butcheries, hotels, restaurants, supermarkets, meat traders, institutions, or individuals.",
                                    icon = Icons.Default.Groups
                                )
                            }
                        } else {
                            items(customers, key = { it.id }) { c ->
                                val cat = CustomerCategory.fromRaw(c.category)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(c.fullName, style = MaterialTheme.typography.titleSmall)
                                            StatusPill(cat.labelEn, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                        }
                                        if (c.businessName.isNotBlank()) {
                                            Text(c.businessName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${c.phone} • ${c.district}, ${c.region}", style = MaterialTheme.typography.bodySmall)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "Balance: ${formatTzs(c.outstandingBalanceTzs)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            OutlinedButton(onClick = {
                                                val related = orders.filter { it.customerPhone == c.phone || it.customerName.equals(c.fullName, ignoreCase = true) }
                                                val pdf = ExportManager.generateBrandedPdf(
                                                    context = context,
                                                    fileName = "Statement_${c.fullName.replace(" ", "_")}.pdf",
                                                    title = "CUSTOMER STATEMENT",
                                                    subtitle = "${c.fullName} (${cat.labelEn})",
                                                    metaLines = listOf("Phone" to c.phone, "Business" to c.businessName.ifBlank { "-" }, "Address" to "${c.streetAddress}, ${c.district}, ${c.region}"),
                                                    headers = listOf("Order #", "Total", "Paid", "Status"),
                                                    rows = related.map { listOf(it.orderNumber, formatTzs(it.totalTzs), formatTzs(it.paidTzs), it.paymentStatus) },
                                                    footerTotals = listOf(
                                                        "Total Orders" to related.size.toString(),
                                                        "Outstanding" to formatTzs(related.sumOf { (it.totalTzs - it.paidTzs).coerceAtLeast(0L) })
                                                    )
                                                )
                                                ExportManager.shareFile(context, pdf, "application/pdf", "Customer Statement")
                                            }) {
                                                Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Statement")
                                            }
                                        }
                                    }
                                }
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
                }
            }
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(strings, onDismiss = { showAddCustomer = false }) { name, biz, phone, wa, reg, dist, street, cat ->
            onRegisterCustomer(name, biz, phone, wa, reg, dist, street, cat)
            showAddCustomer = false
        }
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

@Composable
private fun AddCustomerDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, CustomerCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var biz by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+255") }
    var wa by remember { mutableStateOf("+255") }
    var region by remember { mutableStateOf("Dar es Salaam") }
    var district by remember { mutableStateOf("Ilala") }
    var street by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(CustomerCategory.BUTCHERY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Customer") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(biz, { biz = it }, label = { Text("Business / Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    DropdownSelector(
                        "Category", cat.labelEn, CustomerCategory.entries.map { it.labelEn },
                        { lbl -> cat = CustomerCategory.entries.firstOrNull { it.labelEn == lbl } ?: CustomerCategory.INDIVIDUAL }
                    )
                }
                item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone (+255...)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(wa, { wa = it }, label = { Text("WhatsApp (+255...)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { TanzaniaLocationPicker(region, district, { region = it }, { district = it }, strings.isSw) }
                item { OutlinedTextField(street, { street = it }, label = { Text("Street Address") }, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, biz, phone, wa, region, district, street, cat) },
                enabled = name.isNotBlank() && phone.length >= 9
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
