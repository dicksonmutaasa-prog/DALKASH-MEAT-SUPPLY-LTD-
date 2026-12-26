package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.CartLine
import com.example.data.CustomerCategory
import com.example.data.ExportManager
import com.example.data.MeatOrder
import com.example.data.PaymentMethod
import com.example.data.TanzaniaData
import com.example.data.UserProfile
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@OptIn(ExperimentalLayoutApi::class)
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
    var selectedArea by remember(region, district) {
        mutableStateOf(
            if (region == "Dar es Salaam") TanzaniaData.areasForDarDistrict(district).firstOrNull().orEmpty()
            else ""
        )
    }
    var street by remember(profile?.streetAddress) { mutableStateOf(profile?.streetAddress.orEmpty()) }
    var deliveryWindowIdx by remember { mutableIntStateOf(0) }
    var preferredPayment by remember { mutableStateOf(PaymentMethod.MPESA) }
    var notes by remember { mutableStateOf("") }

    val isDar = region == "Dar es Salaam"
    val darAreas = remember(region, district) {
        if (isDar) TanzaniaData.areasForDarDistrict(district) else emptyList()
    }
    val feeQuote = remember(region, district, selectedArea) {
        TanzaniaData.deliveryFeeQuote(region, district, selectedArea)
    }
    val deliveryFee = if (fulfillment == "DELIVERY") feeQuote.feeTzs else 0L
    val subtotal = cart.sumOf { it.lineTotalTzs(wholesale) }
    val grandTotal = subtotal + deliveryFee
    val totalKg = cart.sumOf { it.quantityKg }
    val phoneValid = TanzaniaData.isValidTzPhone(phone)
    val addressValid = fulfillment == "COLLECTION" || selectedArea.isNotBlank() || street.isNotBlank()
    val deliveryWindowLabel = remember(deliveryWindowIdx, strings.isSw) {
        val pair = TanzaniaData.deliveryWindows[deliveryWindowIdx]
        if (strings.isSw) pair.second else pair.first
    }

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
                            "${lastOrder.streetAddress.ifBlank { lastOrder.district }}, ${lastOrder.region}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            strings.paymentNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onClearLastOrder(); onGoToOrders() },
                                modifier = Modifier.testTag("last_order_view_button")
                            ) {
                                Text(strings.navMyOrders)
                            }
                            OutlinedButton(
                                onClick = {
                                    ExportManager.shareTextWhatsApp(
                                        context,
                                        "DALKASH MEAT SUPPLY\nOrder: ${lastOrder.orderNumber}\nCustomer: ${lastOrder.customerName}\nWeight: ${formatKg(lastOrder.totalKg)}\nTotal: ${formatTzs(lastOrder.totalTzs)}\nLocation: ${lastOrder.streetAddress.ifBlank { lastOrder.district }}, ${lastOrder.district}, ${lastOrder.region}\nStatus: PENDING"
                                    )
                                },
                                modifier = Modifier.testTag("last_order_whatsapp_button")
                            ) {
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
                SectionHeader(
                    if (strings.isSw) "1. ${strings.navCart} (${cart.size})" else "1. ${strings.navCart} (${cart.size})",
                    trailing = {
                        Text(
                            if (wholesale) strings.wholesale else strings.retail,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
            items(cart, key = { it.product.id }) { line ->
                val atMax = line.quantityKg >= line.product.stockKg - 0.001
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProductPhoto(
                                imageKey = line.product.imageKey,
                                contentDescription = line.product.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(MaterialTheme.shapes.small)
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
                                Text(
                                    (if (strings.isSw) "Stoo: " else "Max stock: ") + formatKg(line.product.stockKg),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (atMax) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onRemove(line.product.id) },
                                modifier = Modifier.testTag("remove_cart_${line.product.id}")
                            ) {
                                Icon(Icons.Default.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateKg(line.product.id, line.quantityKg - 1.0) },
                                    modifier = Modifier.testTag("dec_kg_${line.product.id}")
                                ) {
                                    Icon(Icons.Default.Remove, "Decrease kg", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    formatKg(line.quantityKg),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono)
                                )
                                IconButton(
                                    onClick = { onUpdateKg(line.product.id, line.quantityKg + 1.0) },
                                    enabled = !atMax,
                                    modifier = Modifier.testTag("inc_kg_${line.product.id}")
                                ) {
                                    Icon(Icons.Default.Add, "Increase kg", modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(5.0, 10.0).forEach { delta ->
                                    AssistChip(
                                        onClick = { onUpdateKg(line.product.id, line.quantityKg + delta) },
                                        enabled = !atMax,
                                        label = { Text("+${delta.toInt()}kg") },
                                        modifier = Modifier.testTag("add_${delta.toInt()}kg_${line.product.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(if (strings.isSw) "2. Usafirishaji (Dar es Salaam & Mikoani)" else "2. Delivery Location & Details")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = fulfillment == "DELIVERY",
                                onClick = { fulfillment = "DELIVERY" },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("fulfillment_delivery_button")
                            ) { Text(strings.delivery) }
                            SegmentedButton(
                                selected = fulfillment == "COLLECTION",
                                onClick = { fulfillment = "COLLECTION" },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("fulfillment_collection_button")
                            ) { Text(strings.collection) }
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (strings.isSw) "Jina la Mteja / Biashara" else "Customer / Business Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(if (strings.isSw) "Simu (+255...)" else "Phone (+255...)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            isError = phone.length > 6 && !phoneValid,
                            supportingText = if (phone.length > 6 && !phoneValid) {
                                {
                                    Text(
                                        if (strings.isSw) "Tumia namba sahihi ya Tanzania (+255 6/7XXXXXXXX)."
                                        else "Enter a valid Tanzania number (+255 6/7XXXXXXXX)."
                                    )
                                }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (strings.isSw) "Chagua Eneo" else "Delivery Area",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                if (!isDar) {
                                    AssistChip(
                                        onClick = {
                                            region = "Dar es Salaam"
                                            district = "Ilala"
                                            selectedArea = TanzaniaData.areasForDarDistrict("Ilala").firstOrNull().orEmpty()
                                        },
                                        label = { Text("Dar es Salaam") },
                                        modifier = Modifier.testTag("quick_select_dar_button")
                                    )
                                }
                            }

                            TanzaniaLocationPicker(
                                region = region,
                                district = district,
                                onRegionChange = { newRegion ->
                                    region = newRegion
                                    selectedArea = if (newRegion == "Dar es Salaam") {
                                        TanzaniaData.areasForDarDistrict(
                                            TanzaniaData.districtsFor(newRegion).firstOrNull().orEmpty()
                                        ).firstOrNull().orEmpty()
                                    } else ""
                                },
                                onDistrictChange = { newDistrict ->
                                    district = newDistrict
                                    selectedArea = if (region == "Dar es Salaam") {
                                        TanzaniaData.areasForDarDistrict(newDistrict).firstOrNull().orEmpty()
                                    } else ""
                                },
                                isSw = strings.isSw
                            )

                            if (isDar) {
                                DarDistrictFeeSelector(
                                    selectedDistrict = district,
                                    selectedArea = selectedArea,
                                    isSw = strings.isSw,
                                    testTagPrefix = "checkout_dar_district",
                                    onSelectDistrict = { newDistrict ->
                                        district = newDistrict
                                        selectedArea = TanzaniaData.areasForDarDistrict(newDistrict).firstOrNull().orEmpty()
                                    }
                                )
                            }

                            if (darAreas.isNotEmpty()) {
                                Text(
                                    if (strings.isSw) "Maeneo ya $district (chagua eneo kupata gharama sahihi):"
                                    else "$district neighborhoods (optional zone adjustment):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    darAreas.forEach { area ->
                                        FilterChip(
                                            selected = selectedArea == area,
                                            onClick = { selectedArea = area },
                                            label = { Text(area) },
                                            modifier = Modifier.testTag("dar_area_${area.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = street,
                                onValueChange = { street = it },
                                label = { Text(if (strings.isSw) "Mtaa / Alama / Namba ya Nyumba" else "Street / Landmark / Plot No.") },
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_street_input")
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (strings.isSw) "Muda wa Usafirishaji" else "Preferred Delivery Window",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TanzaniaData.deliveryWindows.forEachIndexed { idx, pair ->
                                    FilterChip(
                                        selected = deliveryWindowIdx == idx,
                                        onClick = { deliveryWindowIdx = idx },
                                        label = { Text(if (strings.isSw) pair.second else pair.first) },
                                        modifier = Modifier.testTag("delivery_window_$idx")
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (strings.isSw) "Njia ya Malipo Unayopendelea" else "Preferred Payment Method",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = preferredPayment == method,
                                    onClick = { preferredPayment = method },
                                    label = { Text(if (strings.isSw) method.labelSw else method.labelEn) },
                                    modifier = Modifier.testTag("payment_pref_${method.name.lowercase()}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(if (strings.isSw) "Maelekezo ya Ziada" else "Order Notes (Optional)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_notes_input")
                        )
                    }
                }
            }

            item {
                SectionHeader(if (strings.isSw) "3. Muhtasari wa Oda (TZS)" else "3. Order Summary (TZS)")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        cart.forEach { line ->
                            val label = if (strings.isSw && line.product.nameSw.isNotBlank()) line.product.nameSw else line.product.name
                            SummaryRow(
                                "$label (${formatKg(line.quantityKg)})",
                                formatTzs(line.lineTotalTzs(wholesale))
                            )
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        SummaryRow(strings.subtotal + " (${formatKg(totalKg)})", formatTzs(subtotal))
                        SummaryRow(
                            label = if (fulfillment == "DELIVERY") {
                                val loc = listOf(selectedArea, district).filter { it.isNotBlank() }.joinToString(", ")
                                "${strings.deliveryFee} ($loc)"
                            } else {
                                strings.collection
                            },
                            value = formatTzs(deliveryFee)
                        )
                        if (fulfillment == "DELIVERY") {
                            SummaryRow(
                                label = if (strings.isSw) "Kanda / Muda wa kufika" else "Zone / ETA",
                                value = "${if (strings.isSw) feeQuote.zoneLabelSw else feeQuote.zoneLabelEn} • ${if (strings.isSw) feeQuote.etaSw else feeQuote.etaEn}"
                            )
                        }
                        if (fulfillment == "DELIVERY") {
                            SummaryRow(
                                label = if (strings.isSw) "Muda" else "Window",
                                value = deliveryWindowLabel
                            )
                        }
                        SummaryRow(
                            label = if (strings.isSw) "Malipo" else "Payment",
                            value = if (strings.isSw) preferredPayment.labelSw else preferredPayment.labelEn
                        )
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.total, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                formatTzs(grandTotal),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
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
                                val combinedStreet = buildString {
                                    if (fulfillment == "DELIVERY") {
                                        if (selectedArea.isNotBlank()) append(selectedArea)
                                        if (street.isNotBlank()) {
                                            if (isNotEmpty()) append(" — ")
                                            append(street.trim())
                                        }
                                    } else {
                                        append(if (strings.isSw) "Kuchukua dukani" else "Warehouse collection")
                                    }
                                }
                                val metaParts = buildList {
                                    add("Payment: ${preferredPayment.labelEn}")
                                    if (fulfillment == "DELIVERY") {
                                        add("Window: ${TanzaniaData.deliveryWindows[deliveryWindowIdx].first}")
                                    }
                                    if (notes.isNotBlank()) add(notes.trim())
                                }
                                onSubmitOrder(
                                    name,
                                    phone,
                                    category,
                                    fulfillment,
                                    region,
                                    district,
                                    combinedStreet,
                                    deliveryFee,
                                    metaParts.joinToString(" | ").take(500)
                                )
                            },
                            enabled = !busy && name.isNotBlank() && phoneValid && addressValid,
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
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
    }
}
