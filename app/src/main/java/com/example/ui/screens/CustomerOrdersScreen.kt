package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.MeatOrder
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.UiState
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusSuccess

@Composable
fun CustomerOrdersScreen(
    ordersState: UiState<List<MeatOrder>>,
    strings: AppStrings,
    onLoadItems: suspend (MeatOrder) -> List<OrderItem>,
    onSubmitPaymentRef: (MeatOrder, PaymentMethod, String, Long, String) -> Unit,
    onCancelOrder: (MeatOrder) -> Unit,
    onReorder: (MeatOrder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedOrder by remember { mutableStateOf<MeatOrder?>(null) }
    var paymentOrder by remember { mutableStateOf<MeatOrder?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(strings.navMyOrders) }

        when (ordersState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStatePanel("Error", ordersState.message)
            }
            is UiState.Success -> {
                if (ordersState.data.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = if (strings.isSw) "Bado huna oda" else "No orders yet",
                            message = if (strings.isSw) "Oda zako zote na risiti zitaonekana hapa." else "Your submitted orders, tracking timeline, and PDF receipts will appear here.",
                            icon = Icons.Default.ReceiptLong
                        )
                    }
                } else {
                    item {
                        QuickReorderSection(
                            orders = ordersState.data,
                            isSw = strings.isSw,
                            showFilters = true,
                            onReorder = onReorder
                        )
                    }
                    items(ordersState.data, key = { it.id }) { order ->
                        OrderSummaryCard(
                            order = order,
                            isSw = strings.isSw,
                            onClick = { selectedOrder = order },
                            onReorder = if (order.status != OrderStatus.CANCELLED.name) {
                                { onReorder(order) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    selectedOrder?.let { order ->
        OrderDetailDialog(
            order = order,
            strings = strings,
            onLoadItems = onLoadItems,
            onDismiss = { selectedOrder = null },
            onRecordPayment = {
                selectedOrder = null
                paymentOrder = order
            },
            onCancel = {
                onCancelOrder(order)
                selectedOrder = null
            },
            onReorder = {
                selectedOrder = null
                onReorder(order)
            }
        )
    }

    paymentOrder?.let { order ->
        SubmitPaymentDialog(
            order = order,
            strings = strings,
            onDismiss = { paymentOrder = null },
            onSubmit = { method, ref, amount, notes ->
                onSubmitPaymentRef(order, method, ref, amount, notes)
                paymentOrder = null
            }
        )
    }
}

@Composable
fun OrderSummaryCard(
    order: MeatOrder,
    isSw: Boolean,
    onClick: () -> Unit,
    onReorder: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(order.orderNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                OrderStatusBadge(order.status, isSw)
            }
            Text(
                "${order.customerName} • ${order.district}, ${order.region}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatKg(order.totalKg)} • ${formatTzs(order.totalTzs)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold)
                )
                PaymentStatusBadge(order.paymentStatus, isSw)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ts = order.createdAt?.toDate()?.time
                Text(
                    text = if (ts != null) formatDateTime(ts) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onReorder != null) {
                    TextButton(
                        onClick = onReorder,
                        modifier = Modifier.testTag("order_card_reorder_${order.id}")
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSw) "Agiza Tena" else "Reorder")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderDetailDialog(
    order: MeatOrder,
    strings: AppStrings,
    onLoadItems: suspend (MeatOrder) -> List<OrderItem>,
    onDismiss: () -> Unit,
    onRecordPayment: () -> Unit,
    onCancel: () -> Unit,
    onReorder: () -> Unit
) {
    val context = LocalContext.current
    var items by remember(order.id) { mutableStateOf<List<OrderItem>>(emptyList()) }
    LaunchedEffect(order.id) { items = onLoadItems(order) }

    val timeline = listOf(
        OrderStatus.PENDING,
        OrderStatus.CONFIRMED,
        OrderStatus.PROCESSING,
        if (order.fulfillmentType == "COLLECTION") OrderStatus.READY_FOR_COLLECTION else OrderStatus.DISPATCHED,
        OrderStatus.DELIVERED
    )
    val currIdx = timeline.indexOfFirst { it.name == order.status }
    val balance = (order.totalTzs - order.paidTzs).coerceAtLeast(0L)

    fun buildPdf() = ExportManager.generateBrandedPdf(
        context = context,
        fileName = "Receipt_${order.orderNumber}.pdf",
        title = "ORDER RECEIPT / INVOICE",
        subtitle = "Order ${order.orderNumber}  •  Status: ${order.status}",
        metaLines = listOf(
            "Customer" to order.customerName,
            "Phone" to order.customerPhone,
            "Fulfillment" to "${order.fulfillmentType} (${order.district}, ${order.region})",
            "Payment Status" to order.paymentStatus,
            "Driver / Vehicle" to "${order.assignedDriverName.ifBlank { "-" }} / ${order.assignedVehicleReg.ifBlank { "-" }}"
        ),
        headers = listOf("Product", "Qty (kg)", "Rate/kg", "Line Total"),
        rows = items.map {
            listOf(it.productName, formatKg(it.quantityKg), formatTzs(it.pricePerKgTzs), formatTzs(it.lineTotalTzs))
        }.ifEmpty {
            listOf(listOf("Order Items", formatKg(order.totalKg), "-", formatTzs(order.subtotalTzs)))
        },
        footerTotals = listOf(
            "Subtotal" to formatTzs(order.subtotalTzs),
            "Delivery Fee" to formatTzs(order.deliveryFeeTzs),
            "TOTAL" to formatTzs(order.totalTzs),
            "Paid (Verified)" to formatTzs(order.paidTzs),
            "Balance Due" to formatTzs(balance)
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderStatusBadge(order.status, strings.isSw)
                    PaymentStatusBadge(order.paymentStatus, strings.isSw)
                }
                if (order.status != OrderStatus.CANCELLED.name) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        timeline.forEachIndexed { idx, step ->
                            val reached = currIdx >= idx
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (reached) StatusSuccess else MaterialTheme.colorScheme.outlineVariant)
                                )
                                Text(
                                    step.labelEn.take(7),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()
                items.forEach { it ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${it.productName} (${formatKg(it.quantityKg)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(formatTzs(it.lineTotalTzs), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.total, style = MaterialTheme.typography.titleSmall)
                    Text(formatTzs(order.totalTzs), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (strings.isSw) "Deni lililobaki" else "Balance Due", style = MaterialTheme.typography.bodySmall)
                    Text(formatTzs(balance), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val file = buildPdf()
                        ExportManager.shareFile(context, file, "application/pdf", "Receipt ${order.orderNumber}")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    OutlinedButton(onClick = {
                        val file = buildPdf()
                        ExportManager.printPdfFile(context, file, "Receipt_${order.orderNumber}")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.print)
                    }
                }
                OutlinedButton(
                    onClick = {
                        ExportManager.shareTextWhatsApp(
                            context,
                            "DALKASH MEAT SUPPLY\nOrder: ${order.orderNumber}\nStatus: ${order.status}\nTotal: ${formatTzs(order.totalTzs)}\nPaid: ${formatTzs(order.paidTzs)}\nBalance: ${formatTzs(balance)}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.shareWhatsapp)
                }
                if (order.status != OrderStatus.CANCELLED.name) {
                    OutlinedButton(
                        onClick = onReorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_detail_reorder_${order.id}")
                    ) {
                        Icon(Icons.Default.Replay, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isSw) "Agiza Tena Oda Hii" else "Reorder This Order")
                    }
                }
                if (balance > 0L && order.status != OrderStatus.CANCELLED.name) {
                    Button(onClick = onRecordPayment, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Payment, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isSw) "Wasilisha Kumbukumbu ya Malipo" else "Submit Payment Reference")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close) } },
        dismissButton = {
            if (order.status == OrderStatus.PENDING.name) {
                TextButton(onClick = onCancel) {
                    Text(if (strings.isSw) "Ghairi Oda" else "Cancel Order", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

@Composable
fun SubmitPaymentDialog(
    order: MeatOrder,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (PaymentMethod, String, Long, String) -> Unit
) {
    val balance = (order.totalTzs - order.paidTzs).coerceAtLeast(0L)
    var method by remember { mutableStateOf(PaymentMethod.MPESA) }
    var reference by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf(balance.toString()) }
    var notes by remember { mutableStateOf("") }
    val amount = amountText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (strings.isSw) "Wasilisha Malipo • ${order.orderNumber}" else "Submit Payment • ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.paymentNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DropdownSelector(
                    label = if (strings.isSw) "Njia ya Malipo" else "Payment Method",
                    selected = method.labelEn,
                    options = PaymentMethod.entries.map { it.labelEn },
                    onSelect = { lbl -> method = PaymentMethod.entries.firstOrNull { it.labelEn == lbl } ?: PaymentMethod.MPESA }
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text(if (strings.isSw) "Namba ya Kumbukumbu / Risiti" else "Transaction Reference ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (strings.isSw) "Kiasi (TZS)" else "Amount (TZS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (strings.isSw) "Maelezo" else "Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(method, reference, amount, notes) },
                enabled = reference.isNotBlank() && amount > 0L
            ) {
                Text(if (strings.isSw) "Wasilisha Uhakiki" else "Submit for Verification")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
