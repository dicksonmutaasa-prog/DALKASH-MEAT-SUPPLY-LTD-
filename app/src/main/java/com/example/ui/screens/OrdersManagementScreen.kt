package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.DriverRecord
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.VehicleRecord
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono

@Composable
fun OrdersManagementScreen(
    ordersState: UiState<List<MeatOrder>>,
    driversState: UiState<List<DriverRecord>>,
    vehiclesState: UiState<List<VehicleRecord>>,
    strings: AppStrings,
    onLoadItems: suspend (MeatOrder) -> List<OrderItem>,
    onUpdateStatus: (MeatOrder, OrderStatus) -> Unit,
    onAssignDelivery: (MeatOrder, DriverRecord, VehicleRecord, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedOrder by remember { mutableStateOf<MeatOrder?>(null) }
    var dispatchOrder by remember { mutableStateOf<MeatOrder?>(null) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val drivers = (driversState as? UiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()

    val filtered = orders.filter { statusFilter == "ALL" || it.status == statusFilter }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = statusFilter == "ALL", onClick = { statusFilter = "ALL" }, label = { Text("${strings.all} (${orders.size})") })
            OrderStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st.name,
                    onClick = { statusFilter = st.name },
                    label = { Text(if (strings.isSw) st.labelSw else st.labelEn) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = if (strings.isSw) "Hakuna oda" else "No matching orders",
                        message = if (strings.isSw) "Oda zitaonekana hapa wateja wanapoweka." else "Customer orders matching this status will show up here.",
                        icon = Icons.Default.ReceiptLong
                    )
                }
            } else {
                items(filtered, key = { it.id }) { order ->
                    OrderSummaryCard(order, strings.isSw, onClick = { selectedOrder = order })
                }
            }
        }
    }

    selectedOrder?.let { order ->
        AdminOrderDialog(
            order = order,
            strings = strings,
            onLoadItems = onLoadItems,
            onDismiss = { selectedOrder = null },
            onUpdateStatus = { st ->
                onUpdateStatus(order, st)
                selectedOrder = null
            },
            onOpenDispatch = {
                selectedOrder = null
                dispatchOrder = order
            }
        )
    }

    dispatchOrder?.let { order ->
        AssignDeliveryDialog(
            order = order,
            drivers = drivers,
            vehicles = vehicles,
            strings = strings,
            onDismiss = { dispatchOrder = null },
            onAssign = { drv, veh, fee ->
                onAssignDelivery(order, drv, veh, fee)
                dispatchOrder = null
            }
        )
    }
}

@Composable
private fun AdminOrderDialog(
    order: MeatOrder,
    strings: AppStrings,
    onLoadItems: suspend (MeatOrder) -> List<OrderItem>,
    onDismiss: () -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onOpenDispatch: () -> Unit
) {
    val context = LocalContext.current
    var items by remember(order.id) { mutableStateOf<List<OrderItem>>(emptyList()) }
    var targetStatus by remember(order.id) { mutableStateOf(OrderStatus.fromRaw(order.status)) }
    LaunchedEffect(order.id) { items = onLoadItems(order) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                Text("${order.fulfillmentType} • ${order.district}, ${order.region} ${order.streetAddress}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderStatusBadge(order.status, strings.isSw)
                    PaymentStatusBadge(order.paymentStatus, strings.isSw)
                }
                if (order.stockDeducted) {
                    Text("Stock deducted automatically from inventory.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                    Text("Total / Paid", style = MaterialTheme.typography.labelMedium)
                    Text("${formatTzs(order.totalTzs)} / ${formatTzs(order.paidTzs)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                }
                DropdownSelector(
                    label = if (strings.isSw) "Badili Hali ya Oda" else "Change Order Status",
                    selected = targetStatus.labelEn,
                    options = OrderStatus.entries.map { it.labelEn },
                    onSelect = { lbl -> targetStatus = OrderStatus.entries.firstOrNull { it.labelEn == lbl } ?: OrderStatus.PENDING }
                )
                Button(
                    onClick = { onUpdateStatus(targetStatus) },
                    enabled = targetStatus.name != order.status,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (strings.isSw) "Sasisha Hali (Punguza Stoo)" else "Update Status")
                }
                OutlinedButton(onClick = onOpenDispatch, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.LocalShipping, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings.isSw) "Panga Dereva & Gari" else "Assign Driver & Dispatch")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val file = ExportManager.generateBrandedPdf(
                            context = context,
                            fileName = "Invoice_${order.orderNumber}.pdf",
                            title = "TAX INVOICE / DISPATCH NOTE",
                            subtitle = "Order ${order.orderNumber}",
                            metaLines = listOf("Customer" to order.customerName, "Phone" to order.customerPhone, "Location" to "${order.district}, ${order.region}"),
                            headers = listOf("Item", "Qty (kg)", "Rate", "Total"),
                            rows = items.map { listOf(it.productName, formatKg(it.quantityKg), formatTzs(it.pricePerKgTzs), formatTzs(it.lineTotalTzs)) },
                            footerTotals = listOf("TOTAL" to formatTzs(order.totalTzs), "Paid" to formatTzs(order.paidTzs))
                        )
                        ExportManager.shareFile(context, file, "application/pdf", "Invoice ${order.orderNumber}")
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    OutlinedButton(onClick = {
                        ExportManager.shareTextWhatsApp(
                            context,
                            "DALKASH MEAT SUPPLY\nOrder: ${order.orderNumber}\nStatus: ${order.status}\nTotal: ${formatTzs(order.totalTzs)}\nLocation: ${order.district}, ${order.region}",
                            order.customerPhone
                        )
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WA")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close) } }
    )
}

@Composable
private fun AssignDeliveryDialog(
    order: MeatOrder,
    drivers: List<DriverRecord>,
    vehicles: List<VehicleRecord>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAssign: (DriverRecord, VehicleRecord, Long) -> Unit
) {
    var selectedDriver by remember { mutableStateOf(drivers.firstOrNull()) }
    var selectedVehicle by remember { mutableStateOf(vehicles.firstOrNull()) }
    var chargeText by remember { mutableStateOf(order.deliveryFeeTzs.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dispatch • ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (drivers.isEmpty() || vehicles.isEmpty()) {
                    Text(
                        "Register at least one driver and one vehicle under Deliveries & Fleet before dispatching.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    DropdownSelector(
                        label = "Driver",
                        selected = selectedDriver?.fullName.orEmpty(),
                        options = drivers.map { it.fullName },
                        onSelect = { name -> selectedDriver = drivers.firstOrNull { it.fullName == name } }
                    )
                    DropdownSelector(
                        label = "Vehicle",
                        selected = selectedVehicle?.registrationNumber.orEmpty(),
                        options = vehicles.map { it.registrationNumber },
                        onSelect = { reg -> selectedVehicle = vehicles.firstOrNull { it.registrationNumber == reg } }
                    )
                    OutlinedTextField(
                        value = chargeText,
                        onValueChange = { chargeText = it.filter(Char::isDigit) },
                        label = { Text("Delivery Charge (TZS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = selectedDriver
                    val v = selectedVehicle
                    if (d != null && v != null) onAssign(d, v, chargeText.toLongOrNull() ?: 0L)
                },
                enabled = selectedDriver != null && selectedVehicle != null
            ) { Text("Dispatch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
