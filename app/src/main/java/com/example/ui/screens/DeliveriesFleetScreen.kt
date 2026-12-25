package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.DeliveryRecord
import com.example.data.DeliveryStatus
import com.example.data.DriverRecord
import com.example.data.UiState
import com.example.data.VehicleRecord
import com.example.data.VehicleType
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@Composable
fun DeliveriesFleetScreen(
    deliveriesState: UiState<List<DeliveryRecord>>,
    driversState: UiState<List<DriverRecord>>,
    vehiclesState: UiState<List<VehicleRecord>>,
    strings: AppStrings,
    onAddDriver: (String, String, String) -> Unit,
    onAddVehicle: (String, VehicleType, Double) -> Unit,
    onUpdateDeliveryProof: (DeliveryRecord, DeliveryStatus, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    var showAddDriver by remember { mutableStateOf(false) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var proofDelivery by remember { mutableStateOf<DeliveryRecord?>(null) }

    val deliveries = (deliveriesState as? UiState.Success)?.data.orEmpty()
    val drivers = (driversState as? UiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (tab > 0) {
                FloatingActionButton(
                    onClick = { if (tab == 1) showAddDriver = true else showAddVehicle = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.Add, contentDescription = "Add") }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Deliveries") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Drivers") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Vehicles") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (deliveries.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = "No dispatches yet",
                                    message = "Assign drivers and vehicles to confirmed orders from the Orders screen.",
                                    icon = Icons.Default.LocalShipping
                                )
                            }
                        } else {
                            items(deliveries, key = { it.id }) { d ->
                                val st = DeliveryStatus.fromRaw(d.status)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(d.orderNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono))
                                            StatusPill(
                                                st.labelEn,
                                                if (st == DeliveryStatus.DELIVERED) StatusSuccess else StatusInfo,
                                                if (st == DeliveryStatus.DELIVERED) StatusSuccessBg else StatusInfoBg
                                            )
                                        }
                                        Text("${d.driverName} (${d.driverPhone}) • ${d.vehicleReg}", style = MaterialTheme.typography.bodySmall)
                                        Text("To: ${d.destinationAddress}, ${d.destinationDistrict}, ${d.destinationRegion}", style = MaterialTheme.typography.bodySmall)
                                        Text("Charge: ${formatTzs(d.deliveryChargeTzs)}", style = MaterialTheme.typography.labelSmall)
                                        if (d.recipientName.isNotBlank()) {
                                            Text("POD: ${d.recipientName} — ${d.proofOfDeliveryNote}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                                        }
                                        if (st != DeliveryStatus.DELIVERED) {
                                            OutlinedButton(onClick = { proofDelivery = d }) {
                                                Text("Record Proof of Delivery")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (drivers.isEmpty()) {
                            item {
                                EmptyStatePanel("No drivers registered", "Tap + to register delivery drivers (+255 phone).", Icons.Default.Person)
                            }
                        } else {
                            items(drivers, key = { it.id }) { drv ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(drv.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text("${drv.phone} • License: ${drv.licenseNumber.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(drv.status, StatusSuccess, StatusSuccessBg)
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (vehicles.isEmpty()) {
                            item {
                                EmptyStatePanel("No vehicles registered", "Tap + to add refrigerated vans, pickups, motorcycles, or trucks.", Icons.Default.DirectionsCar)
                            }
                        } else {
                            items(vehicles, key = { it.id }) { v ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(v.registrationNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono))
                                            Text("${VehicleType.fromRaw(v.vehicleType).labelEn} • ${formatKg(v.capacityKg)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(v.status, StatusInfo, StatusInfoBg)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDriver) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("+255") }
        var license by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDriver = false },
            title = { Text("Register Driver") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Driver Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone (+255...)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(license, { license = it }, label = { Text("License Number") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddDriver(name, phone, license); showAddDriver = false }, enabled = name.isNotBlank() && phone.length >= 9) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDriver = false }) { Text(strings.cancel) } }
        )
    }

    if (showAddVehicle) {
        var reg by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(VehicleType.REFRIGERATED_VAN) }
        var cap by remember { mutableStateOf("1000") }
        AlertDialog(
            onDismissRequest = { showAddVehicle = false },
            title = { Text("Register Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(reg, { reg = it }, label = { Text("Registration (e.g. T 123 ABC)") }, modifier = Modifier.fillMaxWidth())
                    DropdownSelector("Vehicle Type", type.labelEn, VehicleType.entries.map { it.labelEn }, { lbl -> type = VehicleType.entries.firstOrNull { it.labelEn == lbl } ?: VehicleType.PICKUP })
                    OutlinedTextField(cap, { cap = it }, label = { Text("Capacity (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddVehicle(reg, type, cap.toDoubleOrNull() ?: 500.0); showAddVehicle = false }, enabled = reg.isNotBlank()) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddVehicle = false }) { Text(strings.cancel) } }
        )
    }

    proofDelivery?.let { d ->
        var recipient by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { proofDelivery = null },
            title = { Text("Proof of Delivery • ${d.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(recipient, { recipient = it }, label = { Text("Recipient Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Delivery Condition / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateDeliveryProof(d, DeliveryStatus.DELIVERED, recipient, note)
                    proofDelivery = null
                }, enabled = recipient.isNotBlank()) { Text("Mark Delivered") }
            },
            dismissButton = { TextButton(onClick = { proofDelivery = null }) { Text(strings.cancel) } }
        )
    }
}
