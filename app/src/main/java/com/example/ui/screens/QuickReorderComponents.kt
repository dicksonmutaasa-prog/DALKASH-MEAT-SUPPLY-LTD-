package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MeatOrder
import com.example.data.OrderStatus
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimeGoldDark
import com.example.ui.theme.PrimeGoldLight
import org.json.JSONArray
import org.json.JSONObject

enum class ReorderFilter(val labelEn: String, val labelSw: String) {
    ALL("All", "Zote"),
    DAR("Dar es Salaam", "Dar es Salaam"),
    WHOLESALE("Wholesale", "Jumla"),
    RETAIL("Retail", "Rejareja")
}

fun isDarEsSalaamRegion(region: String): Boolean =
    region.trim().equals("Dar es Salaam", ignoreCase = true) ||
        region.trim().startsWith("Dar", ignoreCase = true)

data class GuestSavedOrderLine(
    val name: String,
    val kg: Double,
    val pricePerKg: Long
) {
    val lineTotal: Long get() = (kg * pricePerKg).toLong()
}

data class GuestSavedOrder(
    val id: String,
    val createdAtMs: Long,
    val priceTier: String,
    val customerName: String,
    val customerPhone: String,
    val fulfillmentType: String,
    val region: String,
    val district: String,
    val area: String,
    val street: String,
    val deliveryWindowIdx: Int,
    val preferredPayment: String,
    val deliveryFeeTzs: Long,
    val lines: List<GuestSavedOrderLine>
) {
    val totalKg: Double get() = lines.sumOf { it.kg }
    val subtotalTzs: Long get() = lines.sumOf { it.lineTotal }
    val totalTzs: Long get() = subtotalTzs + deliveryFeeTzs
    val isDar: Boolean get() = isDarEsSalaamRegion(region)

    fun locationSummary(isSw: Boolean): String =
        if (fulfillmentType == "COLLECTION") {
            if (isSw) "Kuchukua Ghala" else "Warehouse Collection"
        } else {
            listOf(area, district, region).filter { it.isNotBlank() }.joinToString(", ")
                .ifBlank { if (isSw) "Haijawekwa" else "Not set" }
        }
}

object GuestReorderStore {
    private const val PREFS_NAME = "dalkash_guest_reorder_prefs"
    private const val KEY_ORDERS = "saved_orders_v1"
    private const val MAX_ORDERS = 20

    fun loadAll(context: Context): List<GuestSavedOrder> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ORDERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val linesArr = obj.optJSONArray("lines") ?: JSONArray()
                    val lines = buildList {
                        for (j in 0 until linesArr.length()) {
                            val lo = linesArr.optJSONObject(j) ?: continue
                            val name = lo.optString("name").trim()
                            val kg = lo.optDouble("kg", 0.0)
                            val price = lo.optLong("pricePerKg", 0L)
                            if (name.isNotBlank() && kg > 0.0 && price > 0L) {
                                add(GuestSavedOrderLine(name = name, kg = kg, pricePerKg = price))
                            }
                        }
                    }
                    if (lines.isNotEmpty()) {
                        add(
                            GuestSavedOrder(
                                id = obj.optString("id"),
                                createdAtMs = obj.optLong("createdAtMs", 0L),
                                priceTier = obj.optString("priceTier", "RETAIL"),
                                customerName = obj.optString("customerName"),
                                customerPhone = obj.optString("customerPhone"),
                                fulfillmentType = obj.optString("fulfillmentType", "DELIVERY"),
                                region = obj.optString("region", "Dar es Salaam"),
                                district = obj.optString("district", "Ilala"),
                                area = obj.optString("area"),
                                street = obj.optString("street"),
                                deliveryWindowIdx = obj.optInt("deliveryWindowIdx", 0),
                                preferredPayment = obj.optString("preferredPayment", "MPESA"),
                                deliveryFeeTzs = obj.optLong("deliveryFeeTzs", 0L),
                                lines = lines
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, order: GuestSavedOrder): List<GuestSavedOrder> {
        val current = loadAll(context).toMutableList()
        // Deduplicate exact same line snapshot saved within a short moment
        val sig = orderSignature(order)
        current.removeAll { orderSignature(it) == sig }
        current.add(0, order)
        val trimmed = current.take(MAX_ORDERS)
        persist(context, trimmed)
        return trimmed
    }

    fun delete(context: Context, orderId: String): List<GuestSavedOrder> {
        val next = loadAll(context).filterNot { it.id == orderId }
        persist(context, next)
        return next
    }

    private fun orderSignature(o: GuestSavedOrder): String = buildString {
        append(o.priceTier).append('|')
        append(o.fulfillmentType).append('|')
        append(o.region).append('|')
        append(o.district).append('|')
        append(o.area).append('|')
        o.lines.forEach { append(it.name).append(':').append(it.kg).append(':').append(it.pricePerKg).append(';') }
    }

    private fun persist(context: Context, orders: List<GuestSavedOrder>) {
        val array = JSONArray()
        orders.forEach { order ->
            val obj = JSONObject()
                .put("id", order.id)
                .put("createdAtMs", order.createdAtMs)
                .put("priceTier", order.priceTier)
                .put("customerName", order.customerName)
                .put("customerPhone", order.customerPhone)
                .put("fulfillmentType", order.fulfillmentType)
                .put("region", order.region)
                .put("district", order.district)
                .put("area", order.area)
                .put("street", order.street)
                .put("deliveryWindowIdx", order.deliveryWindowIdx)
                .put("preferredPayment", order.preferredPayment)
                .put("deliveryFeeTzs", order.deliveryFeeTzs)
            val linesArr = JSONArray()
            order.lines.forEach { line ->
                linesArr.put(
                    JSONObject()
                        .put("name", line.name)
                        .put("kg", line.kg)
                        .put("pricePerKg", line.pricePerKg)
                )
            }
            obj.put("lines", linesArr)
            array.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDERS, array.toString())
            .apply()
    }
}

@Composable
fun QuickReorderSection(
    orders: List<MeatOrder>,
    isSw: Boolean,
    showFilters: Boolean,
    titleOverride: String? = null,
    onReorder: (MeatOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val eligibleOrders = remember(orders) {
        orders
            .filter { it.status != OrderStatus.CANCELLED.name }
            .sortedWith(
                compareByDescending<MeatOrder> { isDarEsSalaamRegion(it.region) }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
    }
    if (eligibleOrders.isEmpty()) return

    var activeFilter by remember { mutableStateOf(ReorderFilter.ALL) }
    val filteredOrders = remember(eligibleOrders, activeFilter) {
        when (activeFilter) {
            ReorderFilter.ALL -> eligibleOrders
            ReorderFilter.DAR -> eligibleOrders.filter { isDarEsSalaamRegion(it.region) }
            ReorderFilter.WHOLESALE -> eligibleOrders.filter { it.priceTier.equals("WHOLESALE", ignoreCase = true) }
            ReorderFilter.RETAIL -> eligibleOrders.filter { !it.priceTier.equals("WHOLESALE", ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = titleOverride ?: if (isSw) {
                    "Agiza Tena Haraka (Dar es Salaam)"
                } else {
                    "Quick Reorder History"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (showFilters) {
            ReorderFilterRow(
                selected = activeFilter,
                isSw = isSw,
                testTagPrefix = "reorder_filter",
                onSelect = { activeFilter = it }
            )
        }

        if (filteredOrders.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSw) {
                        "Hakuna oda za zamani kwa kichujio hiki."
                    } else {
                        "No previous orders match this filter yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(filteredOrders.take(10), key = { it.id }) { order ->
                    QuickReorderCard(
                        orderNumber = order.orderNumber,
                        isWholesale = order.priceTier.equals("WHOLESALE", ignoreCase = true),
                        isDar = isDarEsSalaamRegion(order.region),
                        locationText = listOf(order.streetAddress, order.district, order.region)
                            .filter { it.isNotBlank() }
                            .joinToString(", "),
                        totalKg = order.totalKg,
                        totalTzs = order.totalTzs,
                        timestampMs = order.createdAt?.toDate()?.time,
                        subtitleText = if (order.customerName.isNotBlank()) order.customerName else null,
                        isSw = isSw,
                        reorderTestTag = "quick_reorder_btn_${order.id}",
                        onReorder = { onReorder(order) },
                        onDelete = null
                    )
                }
            }
        }
    }
}

@Composable
fun GuestQuickReorderSection(
    savedOrders: List<GuestSavedOrder>,
    isSw: Boolean,
    showEmptyHint: Boolean,
    onReorder: (GuestSavedOrder) -> Unit,
    onDelete: (GuestSavedOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(ReorderFilter.ALL) }
    val sorted = remember(savedOrders) {
        savedOrders.sortedWith(
            compareByDescending<GuestSavedOrder> { it.isDar }
                .thenByDescending { it.createdAtMs }
        )
    }
    val filtered = remember(sorted, activeFilter) {
        when (activeFilter) {
            ReorderFilter.ALL -> sorted
            ReorderFilter.DAR -> sorted.filter { it.isDar }
            ReorderFilter.WHOLESALE -> sorted.filter { it.priceTier.equals("WHOLESALE", ignoreCase = true) }
            ReorderFilter.RETAIL -> sorted.filter { !it.priceTier.equals("WHOLESALE", ignoreCase = true) }
        }
    }

    if (sorted.isEmpty() && !showEmptyHint) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isSw) "Agiza Tena Haraka (Oda Zilizohifadhiwa)" else "Quick Reorder History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sorted.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_reorder_empty_hint")
            ) {
                Text(
                    text = if (isSw) {
                        "Bado hujahifadhi oda yoyote. Ongeza nyama kwenye kikapu chako na uhifadhi au tuma kwa WhatsApp ili kurudia kwa mguso mmoja (Jumla au Rejareja, Dar es Salaam)."
                    } else {
                        "No saved orders yet. Add cuts to your cart and save or share via WhatsApp to quickly reorder Dar es Salaam wholesale or retail deliveries in one tap."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            ReorderFilterRow(
                selected = activeFilter,
                isSw = isSw,
                testTagPrefix = "guest_reorder_filter",
                onSelect = { activeFilter = it }
            )

            if (filtered.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSw) {
                            "Hakuna oda zilizohifadhiwa kwa kichujio hiki."
                        } else {
                            "No saved orders match this filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(filtered, key = { it.id }) { order ->
                        val itemsPreview = order.lines.joinToString(", ") { "${it.name} ${formatKg(it.kg)}" }
                        QuickReorderCard(
                            orderNumber = "${order.lines.size} ${if (isSw) "bidhaa" else if (order.lines.size == 1) "cut" else "cuts"}",
                            isWholesale = order.priceTier.equals("WHOLESALE", ignoreCase = true),
                            isDar = order.isDar,
                            locationText = order.locationSummary(isSw),
                            totalKg = order.totalKg,
                            totalTzs = order.totalTzs,
                            timestampMs = order.createdAtMs.takeIf { it > 0L },
                            subtitleText = itemsPreview,
                            isSw = isSw,
                            reorderTestTag = "guest_reorder_btn_${order.id}",
                            onReorder = { onReorder(order) },
                            onDelete = { onDelete(order) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReorderFilterRow(
    selected: ReorderFilter,
    isSw: Boolean,
    testTagPrefix: String,
    onSelect: (ReorderFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReorderFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                label = { Text(if (isSw) filter.labelSw else filter.labelEn) },
                modifier = Modifier.testTag("${testTagPrefix}_${filter.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun QuickReorderCard(
    orderNumber: String,
    isWholesale: Boolean,
    isDar: Boolean,
    locationText: String,
    totalKg: Double,
    totalTzs: Long,
    timestampMs: Long?,
    subtitleText: String?,
    isSw: Boolean,
    reorderTestTag: String,
    onReorder: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        modifier = Modifier.width(276.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDar) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (isWholesale) PrimeGoldLight else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (isWholesale) {
                                if (isSw) "JUMLA" else "WHOLESALE"
                            } else {
                                if (isSw) "REJAREJA" else "RETAIL"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isWholesale) PrimeGoldDark else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (isDar) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "DAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = orderNumber,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!subtitleText.isNullOrBlank()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = locationText.ifBlank { if (isSw) "Dar es Salaam" else "Dar es Salaam" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatKg(totalKg)} • ${formatTzs(totalTzs)}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                if (timestampMs != null) {
                    Text(
                        text = formatDateTime(timestampMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onReorder,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(reorderTestTag)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSw) "Agiza Tena" else "Reorder",
                        maxLines = 1
                    )
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("${reorderTestTag}_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = if (isSw) "Futa oda iliyohifadhiwa" else "Delete saved order",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
