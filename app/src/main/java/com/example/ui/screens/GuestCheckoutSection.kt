package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerDirectoryEntry
import com.example.data.ExportManager
import com.example.data.PaymentMethod
import com.example.data.TanzaniaData
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono

data class GuestOrderLine(
    val id: Long,
    val name: String,
    val kg: Double,
    val pricePerKg: Long
) {
    val lineTotal: Long get() = (kg * pricePerKg).toLong()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuestCheckoutSection(
    s: AppStrings,
    items: List<GuestOrderLine>,
    restoredOrder: GuestSavedOrder? = null,
    onConsumeRestoredOrder: () -> Unit = {},
    savedBuyers: List<CustomerDirectoryEntry> = emptyList(),
    selectedBuyer: CustomerDirectoryEntry? = null,
    onConsumeSelectedBuyer: () -> Unit = {},
    onOrderSaved: (GuestSavedOrder) -> Unit = {}
) {
    val context = LocalContext.current
    var priceTier by remember { mutableStateOf("RETAIL") }
    var fulfillment by remember { mutableStateOf("DELIVERY") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("+255") }
    var region by remember { mutableStateOf("Dar es Salaam") }
    var district by remember { mutableStateOf("Ilala") }
    var selectedArea by remember {
        mutableStateOf(TanzaniaData.areasForDarDistrict("Ilala").firstOrNull().orEmpty())
    }
    var street by remember { mutableStateOf("") }
    var deliveryWindowIdx by remember { mutableIntStateOf(0) }
    var preferredPayment by remember { mutableStateOf(PaymentMethod.MPESA) }
    var savedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(restoredOrder?.id) {
        val restored = restoredOrder ?: return@LaunchedEffect
        priceTier = if (restored.priceTier.equals("WHOLESALE", ignoreCase = true)) "WHOLESALE" else "RETAIL"
        fulfillment = restored.fulfillmentType
        customerName = restored.customerName
        customerPhone = restored.customerPhone.ifBlank { "+255" }
        region = restored.region.ifBlank { "Dar es Salaam" }
        district = restored.district.ifBlank { TanzaniaData.districtsFor(region).firstOrNull().orEmpty() }
        selectedArea = if (region == "Dar es Salaam") {
            restored.area.ifBlank { TanzaniaData.areasForDarDistrict(district).firstOrNull().orEmpty() }
        } else ""
        street = restored.street
        deliveryWindowIdx = restored.deliveryWindowIdx.coerceIn(0, TanzaniaData.deliveryWindows.lastIndex)
        preferredPayment = PaymentMethod.entries.firstOrNull { it.name == restored.preferredPayment } ?: PaymentMethod.MPESA
        savedNotice = false
        onConsumeRestoredOrder()
    }

    LaunchedEffect(selectedBuyer?.id) {
        val buyer = selectedBuyer ?: return@LaunchedEffect
        priceTier = if (buyer.isWholesale) "WHOLESALE" else "RETAIL"
        fulfillment = "DELIVERY"
        customerName = buyer.businessName.ifBlank { buyer.fullName }
        customerPhone = buyer.phone.ifBlank { "+255" }
        region = buyer.region.ifBlank { "Dar es Salaam" }
        district = buyer.district.ifBlank { TanzaniaData.districtsFor(region).firstOrNull().orEmpty() }
        selectedArea = if (region.equals("Dar es Salaam", ignoreCase = true)) {
            TanzaniaData.areasForDarDistrict(district).firstOrNull { buyer.streetAddress.contains(it, ignoreCase = true) }
                ?: TanzaniaData.areasForDarDistrict(district).firstOrNull().orEmpty()
        } else ""
        street = buyer.streetAddress
        savedNotice = false
        onConsumeSelectedBuyer()
    }

    val isDar = region == "Dar es Salaam"
    val darAreas = remember(region, district) {
        if (isDar) TanzaniaData.areasForDarDistrict(district) else emptyList()
    }
    val subtotal = items.sumOf { it.lineTotal }
    val totalKg = items.sumOf { it.kg }
    val feeQuote = remember(region, district, selectedArea) {
        TanzaniaData.deliveryFeeQuote(region, district, selectedArea)
    }
    val deliveryFee = if (fulfillment == "DELIVERY") feeQuote.feeTzs else 0L
    val grandTotal = subtotal + deliveryFee
    val phoneValid = TanzaniaData.isValidTzPhone(customerPhone)
    val deliveryWindowLabel = remember(deliveryWindowIdx, s.isSw) {
        val pair = TanzaniaData.deliveryWindows[deliveryWindowIdx]
        if (s.isSw) pair.second else pair.first
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (s.isSw) "Usafirishaji & Eneo (Dar es Salaam)" else "Delivery Area & Checkout Details",
                    style = MaterialTheme.typography.titleMedium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = priceTier == "RETAIL",
                        onClick = { priceTier = "RETAIL"; savedNotice = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("guest_tier_retail")
                    ) { Text(s.retail) }
                    SegmentedButton(
                        selected = priceTier == "WHOLESALE",
                        onClick = { priceTier = "WHOLESALE"; savedNotice = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("guest_tier_wholesale")
                    ) { Text(s.wholesale) }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = fulfillment == "DELIVERY",
                        onClick = { fulfillment = "DELIVERY" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("guest_fulfillment_delivery")
                    ) { Text(s.delivery) }
                    SegmentedButton(
                        selected = fulfillment == "COLLECTION",
                        onClick = { fulfillment = "COLLECTION" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("guest_fulfillment_collection")
                    ) { Text(s.collection) }
                }

                if (savedBuyers.isNotEmpty()) {
                    Text(
                        text = if (s.isSw) "Chagua mnunuzi aliyehifadhiwa:" else "Quick-fill from Buyer Directory:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        savedBuyers.take(6).forEach { buyer ->
                            FilterChip(
                                selected = customerPhone == buyer.phone && buyer.phone.isNotBlank(),
                                onClick = {
                                    priceTier = if (buyer.isWholesale) "WHOLESALE" else "RETAIL"
                                    fulfillment = "DELIVERY"
                                    customerName = buyer.businessName.ifBlank { buyer.fullName }
                                    customerPhone = buyer.phone.ifBlank { "+255" }
                                    region = buyer.region.ifBlank { "Dar es Salaam" }
                                    district = buyer.district.ifBlank { TanzaniaData.districtsFor(region).firstOrNull().orEmpty() }
                                    selectedArea = if (region.equals("Dar es Salaam", ignoreCase = true)) {
                                        TanzaniaData.areasForDarDistrict(district).firstOrNull { buyer.streetAddress.contains(it, ignoreCase = true) }
                                            ?: TanzaniaData.areasForDarDistrict(district).firstOrNull().orEmpty()
                                    } else ""
                                    street = buyer.streetAddress
                                    savedNotice = false
                                },
                                label = { Text("${buyer.businessName.ifBlank { buyer.fullName }} (${buyer.district})") },
                                modifier = Modifier.testTag("guest_checkout_buyer_${buyer.id}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text(if (s.isSw) "Jina la Mteja / Biashara" else "Customer / Business Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_checkout_name")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text(if (s.isSw) "Simu (+255...)" else "Phone (+255...)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = customerPhone.length > 6 && !phoneValid,
                    supportingText = if (customerPhone.length > 6 && !phoneValid) {
                        {
                            Text(
                                if (s.isSw) "Weka namba sahihi (+255 6/7XXXXXXXX)."
                                else "Enter a valid Tanzania number (+255 6/7XXXXXXXX)."
                            )
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_checkout_phone")
                )

                if (fulfillment == "DELIVERY") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (s.isSw) "Mkoa, Wilaya & Eneo" else "Region, District & Area",
                            style = MaterialTheme.typography.titleSmall
                        )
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
                        isSw = s.isSw
                    )
                    if (isDar) {
                        DarDistrictFeeSelector(
                            selectedDistrict = district,
                            selectedArea = selectedArea,
                            isSw = s.isSw,
                            testTagPrefix = "guest_dar_district",
                            onSelectDistrict = { newDistrict ->
                                district = newDistrict
                                selectedArea = TanzaniaData.areasForDarDistrict(newDistrict).firstOrNull().orEmpty()
                            }
                        )
                    }
                    if (darAreas.isNotEmpty()) {
                        Text(
                            if (s.isSw) "Maeneo ya $district (chagua eneo kupata gharama sahihi):"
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
                                    modifier = Modifier.testTag("guest_dar_area_${area.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = street,
                        onValueChange = { street = it },
                        label = { Text(if (s.isSw) "Mtaa / Alama" else "Street / Landmark") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_checkout_street")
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
                            if (s.isSw) "Muda wa Usafirishaji" else "Delivery Window",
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
                                label = { Text(if (s.isSw) pair.second else pair.first) },
                                modifier = Modifier.testTag("guest_window_$idx")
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
                        if (s.isSw) "Njia ya Malipo" else "Preferred Payment Method",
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
                            label = { Text(if (s.isSw) method.labelSw else method.labelEn) },
                            modifier = Modifier.testTag("guest_payment_${method.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (s.isSw) "Muhtasari wa Oda (TZS)" else "Order Summary (TZS)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                items.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${line.name} (${formatKg(line.kg)})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatTzs(line.lineTotal),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${s.subtotal} (${formatKg(totalKg)})", style = MaterialTheme.typography.bodyMedium)
                    Text(formatTzs(subtotal), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val feeLabel = if (fulfillment == "DELIVERY") {
                        val areaPart = listOf(selectedArea, district).filter { it.isNotBlank() }.joinToString(", ")
                        "${s.deliveryFee} ($areaPart)"
                    } else s.collection
                    Text(feeLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(formatTzs(deliveryFee), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
                }
                if (fulfillment == "DELIVERY") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (s.isSw) "Kanda / Muda wa kufika" else "Zone / ETA",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${if (s.isSw) feeQuote.zoneLabelSw else feeQuote.zoneLabelEn} • ${if (s.isSw) feeQuote.etaSw else feeQuote.etaEn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.total, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        formatTzs(grandTotal),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (s.isSw) {
                            "Bei za usafiri ni makadirio ya eneo. Gusa WhatsApp kutuma maombi ya oda yako moja kwa moja."
                        } else {
                            "Zone delivery fees are estimates in TZS. Share via WhatsApp to send this order request directly."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                fun buildSnapshot(): GuestSavedOrder = GuestSavedOrder(
                    id = "gs_${System.currentTimeMillis()}",
                    createdAtMs = System.currentTimeMillis(),
                    priceTier = priceTier,
                    customerName = customerName.trim(),
                    customerPhone = if (customerPhone.length > 5) TanzaniaData.normalizeTzPhone(customerPhone) else "+255",
                    fulfillmentType = fulfillment,
                    region = region,
                    district = district,
                    area = selectedArea,
                    street = street.trim(),
                    deliveryWindowIdx = deliveryWindowIdx,
                    preferredPayment = preferredPayment.name,
                    deliveryFeeTzs = deliveryFee,
                    lines = items.map { GuestSavedOrderLine(it.name, it.kg, it.pricePerKg) }
                )

                if (savedNotice) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("guest_saved_reorder_banner")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (s.isSw) "Imehifadhiwa kwenye Agiza Tena Haraka!" else "Saved to Quick Reorder History!",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onOrderSaved(buildSnapshot())
                        savedNotice = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("guest_save_quick_reorder")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (s.isSw) "Hifadhi kwa Agiza Tena" else "Save for Quick Reorder")
                }

                Button(
                    onClick = {
                        onOrderSaved(buildSnapshot())
                        savedNotice = true
                        val linesText = items.joinToString("\n") {
                            "- ${it.name}: ${formatKg(it.kg)} x ${formatTzs(it.pricePerKg)}/kg = ${formatTzs(it.lineTotal)}"
                        }
                        val locationText = if (fulfillment == "DELIVERY") {
                            listOf(selectedArea, street.trim(), district, region).filter { it.isNotBlank() }.joinToString(", ")
                        } else {
                            "Collection (Warehouse)"
                        }
                        val summary = buildString {
                            appendLine("DALKASH MEAT SUPPLY — ORDER ESTIMATE ($priceTier)")
                            if (customerName.isNotBlank()) appendLine("Customer: ${customerName.trim()}")
                            if (customerPhone.length > 5) appendLine("Phone: ${TanzaniaData.normalizeTzPhone(customerPhone)}")
                            appendLine("Fulfillment: $fulfillment")
                            appendLine("Location: $locationText")
                            if (fulfillment == "DELIVERY") appendLine("Window: $deliveryWindowLabel")
                            appendLine("Preferred Payment: ${preferredPayment.labelEn}")
                            appendLine()
                            appendLine(linesText)
                            appendLine()
                            appendLine("Subtotal (${formatKg(totalKg)}): ${formatTzs(subtotal)}")
                            if (fulfillment == "DELIVERY") {
                                appendLine("Delivery Fee ($district — ${feeQuote.zoneLabelEn}): ${formatTzs(deliveryFee)}")
                            } else {
                                appendLine("Delivery Fee: ${formatTzs(deliveryFee)}")
                            }
                            appendLine("TOTAL: ${formatTzs(grandTotal)}")
                        }
                        ExportManager.shareTextWhatsApp(context, summary)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_share_order_whatsapp")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (s.isSw) "Tuma Oda kwa WhatsApp" else "Share Order via WhatsApp")
                }
            }
        }
    }
}
