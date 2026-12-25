package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.CartLine
import com.example.data.CustomerCategory
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.TanzaniaData
import com.example.data.UserProfile
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@Composable
fun CustomerCartScreen(
    cart: List<CartLine>,
    priceTier: String,
    profile: UserProfile?,
    busy: Boolean,
    lastOrder: MeatOrder?,
    strings: AppStrings,
    onUpdateKg: (String, Double) -> Unit,
    onRemove: (String) -> Unit,
    onSubmitOrder: (
        customerName: String,
        phone: String,
        category: CustomerCategory,
        fulfillment: String,
        region: String,
        district: String,
        street: String,
        deliveryFee: Long,
        notes: String
    ) -> Unit,
    onClearLastOrder: () -> Unit,
    onGoToOrders: () -> Unit,
    onBrowseShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wholesale = priceTier == "WHOLESALE"

    var name by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty().ifBlank { "+255" }) }
    var category by remember(profile?.customerCategory) { mutableStateOf(CustomerCategory.fromRaw(profile?.customerCategory)) }
    var fulfillment by remember { mutableStateOf("DELIVERY") }
    var region by remember(profile?.region) { mutableStateOf(profile?.region?.ifBlank { "Dar es Salaam" } ?: "Dar es Salaam") }
    var district by remember(profile?.district) { mutableStateOf(profile?.district?.ifBlank { "Ilala" } ?: "Ilala") }
    var street by remember(profile?.streetAddress) { mutableStateOf(profile?.streetAddress.orEmpty()) }
    var notes by remember { mutableStateOf("") }

    val deliveryFee = if (fulfillment == "DELIVERY") {
        if (region == "Dar es Salaam") 10000L else 25000L
    } else 0L
    val subtotal = cart.sumOf { it.lineTotalTzs(wholesale) }
    val grandTotal = subtotal + deliveryFee
    val totalKg = cart.sumOf { it.quantityKg }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lastOrder != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusSuccessBg),
                    border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = StatusSuccess)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (strings.isSw) "Oda Imepokelewa!" else "Order Submitted!",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusSuccess
                            )
                        }
                        Text(
                            "${lastOrder.orderNumber} • ${formatKg(lastOrder.totalKg)} • ${formatTzs(lastOrder.totalTzs)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                        )
                        Text(
                            strings.paymentNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onClearLastOrder(); onGoToOrders() }) {
                                Text(strings.navMyOrders)
                            }
                            OutlinedButton(onClick = {
                                ExportManager.shareTextWhatsApp(
                                    context,
                                    "DALKASH MEAT SUPPLY\nOrder: ${lastOrder.orderNumber}\nCustomer: ${lastOrder.customerName}\nWeight: ${formatKg(lastOrder.totalKg)}\nTotal: ${formatTzs(lastOrder.totalTzs)}\nLocation: ${lastOrder.district}, ${lastOrder.region}\nStatus: PENDING"
                                )
                            }) {
                                Text(strings.shareWhatsapp)
                            }
                        }
                    }
                }
            }
        }

        if (cart.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = strings.cartEmpty,
                    message = strings.browseMeatHint,
                    icon = Icons.Default.ShoppingCart,
                    actionLabel = strings.navShop,
                    onAction = onBrowseShop
                )
            }
        } else {
            item {
                SectionHeader("${strings.navCart} (${cart.size})")
            }
            items(cart, key = { it.product.id }) { line ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductPhoto(
                            imageKey = line.product.imageKey,
                            contentDescription = line.product.name,
                            modifier = Modifier.size(60.dp).clip(MaterialTheme.shapes.small)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (strings.isSw && line.product.nameSw.isNotBlank()) line.product.nameSw else line.product.name,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "${formatTzs(line.unitPriceTzs(wholesale))}/kg • ${formatTzs(line.lineTotalTzs(wholesale))}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateKg(line.product.id, line.quantityKg - 1.0) }) {
                                    Icon(Icons.Default.Remove, "Decrease kg", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    formatKg(line.quantityKg),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono)
                                )
                                IconButton(onClick = { onUpdateKg(line.product.id, line.quantityKg + 1.0) }) {
                                    Icon(Icons.Default.Add, "Increase kg", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        IconButton(onClick = { onRemove(line.product.id) }) {
                            Icon(Icons.Default.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (strings.isSw) "Taarifa za Mteja & Usafirishaji" else "Customer & Delivery Details",
                            style = MaterialTheme.typography.titleMedium
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = fulfillment == "DELIVERY",
                                onClick = { fulfillment = "DELIVERY" },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text(strings.delivery) }
                            SegmentedButton(
                                selected = fulfillment == "COLLECTION",
                                onClick = { fulfillment = "COLLECTION" },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text(strings.collection) }
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (strings.isSw) "Jina la Mteja / Biashara" else "Customer / Business Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(if (strings.isSw) "Simu (+255...)" else "Phone (+255...)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            isError = phone.length > 6 && !TanzaniaData.isValidTzPhone(phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
                        )
                        DropdownSelector(
                            label = if (strings.isSw) "Kundi la Mteja" else "Customer Category",
                            selected = if (strings.isSw) category.labelSw else category.labelEn,
                            options = CustomerCategory.entries.map { if (strings.isSw) it.labelSw else it.labelEn },
                            onSelect = { label ->
                                category = CustomerCategory.entries.firstOrNull {
                                    it.labelEn == label || it.labelSw == label
                                } ?: CustomerCategory.INDIVIDUAL
                            }
                        )
                        if (fulfillment == "DELIVERY") {
                            TanzaniaLocationPicker(
                                region = region,
                                district = district,
                                onRegionChange = { region = it },
                                onDistrictChange = { district = it },
                                isSw = strings.isSw
                            )
                            OutlinedTextField(
                                value = street,
                                onValueChange = { street = it },
                                label = { Text(if (strings.isSw) "Mtaa / Anwani ya Usafirishaji" else "Street & Delivery Address") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(if (strings.isSw) "Maelekezo ya Ziada" else "Order Notes (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SummaryRow(strings.subtotal + " (${formatKg(totalKg)})", formatTzs(subtotal))
                        SummaryRow(strings.deliveryFee, formatTzs(deliveryFee))
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.total, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                formatTzs(grandTotal),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                strings.paymentNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onSubmitOrder(name, phone, category, fulfillment, region, district, street, deliveryFee, notes)
                            },
                            enabled = !busy && name.isNotBlank() && phone.length >= 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_order_button")
                        ) {
                            Text(if (busy) strings.loading else "${strings.placeOrder} • ${formatTzs(grandTotal)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
    }
}
