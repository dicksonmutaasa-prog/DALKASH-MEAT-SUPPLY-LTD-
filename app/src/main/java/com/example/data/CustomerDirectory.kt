package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

fun CustomerCategory.isWholesaleAccount(): Boolean = this != CustomerCategory.INDIVIDUAL

data class CustomerDirectoryEntry(
    val id: String,
    val fullName: String,
    val businessName: String,
    val phone: String,
    val whatsapp: String,
    val region: String,
    val district: String,
    val streetAddress: String,
    val category: String,
    val totalOrdersCount: Long = 0L,
    val totalSpentTzs: Long = 0L,
    val outstandingBalanceTzs: Long = 0L,
    val isCloudBacked: Boolean = false
) {
    val parsedCategory: CustomerCategory get() = CustomerCategory.fromRaw(category)
    val isWholesale: Boolean get() = parsedCategory.isWholesaleAccount()
    val isDarEsSalaam: Boolean get() = region.trim().equals("Dar es Salaam", ignoreCase = true)

    val initials: String
        get() {
            val source = businessName.ifBlank { fullName }.trim()
            val parts = source.split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
                parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
                else -> "DK"
            }
        }

    val formattedAddress: String
        get() = listOf(streetAddress.trim(), district.trim(), region.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")

    val preferredWhatsappNumber: String
        get() = whatsapp.trim().ifBlank { phone.trim() }

    val deliveryQuote: TanzaniaData.DeliveryFeeQuote
        get() {
            val matchedArea = if (isDarEsSalaam) {
                TanzaniaData.areasForDarDistrict(district).firstOrNull { area ->
                    streetAddress.contains(area, ignoreCase = true)
                }
            } else null
            return TanzaniaData.deliveryFeeQuote(region, district, matchedArea)
        }
}

fun CustomerRecord.toDirectoryEntry(): CustomerDirectoryEntry = CustomerDirectoryEntry(
    id = id,
    fullName = fullName,
    businessName = businessName,
    phone = phone,
    whatsapp = whatsapp,
    region = region,
    district = district,
    streetAddress = streetAddress,
    category = category,
    totalOrdersCount = totalOrdersCount,
    totalSpentTzs = totalSpentTzs,
    outstandingBalanceTzs = outstandingBalanceTzs,
    isCloudBacked = true
)

data class CustomerDirectorySummary(
    val totalCount: Int,
    val wholesaleCount: Int,
    val darCount: Int,
    val totalOutstandingTzs: Long,
    val darDistrictCounts: Map<String, Int>,
    val otherRegionCount: Int
)

object CustomerDirectoryEngine {
    const val DISTRICT_ALL = "ALL"
    const val DISTRICT_OTHER = "OTHER"

    val darDistrictNames: List<String> = TanzaniaData.darDistrictRates.map { it.district }

    fun filter(
        entries: List<CustomerDirectoryEntry>,
        query: String,
        wholesaleOnly: Boolean,
        districtFilter: String,
        categoryFilter: CustomerCategory?
    ): List<CustomerDirectoryEntry> {
        val q = query.trim().lowercase(Locale.US)
        val qDigits = query.filter { it.isDigit() }
        return entries.filter { entry ->
            if (wholesaleOnly && !entry.isWholesale) return@filter false
            if (categoryFilter != null && entry.parsedCategory != categoryFilter) return@filter false
            when (districtFilter) {
                DISTRICT_ALL -> Unit
                DISTRICT_OTHER -> if (entry.isDarEsSalaam && darDistrictNames.any { it.equals(entry.district, ignoreCase = true) }) {
                    return@filter false
                }
                else -> {
                    if (!entry.isDarEsSalaam || !entry.district.trim().equals(districtFilter, ignoreCase = true)) {
                        return@filter false
                    }
                }
            }
            if (q.isEmpty()) return@filter true
            val textMatch = listOf(
                entry.fullName,
                entry.businessName,
                entry.phone,
                entry.whatsapp,
                entry.region,
                entry.district,
                entry.streetAddress,
                entry.parsedCategory.labelEn,
                entry.parsedCategory.labelSw
            ).any { it.lowercase(Locale.US).contains(q) }
            val phoneMatch = qDigits.length >= 3 && (
                entry.phone.filter { it.isDigit() }.contains(qDigits) ||
                    entry.whatsapp.filter { it.isDigit() }.contains(qDigits)
                )
            textMatch || phoneMatch
        }.sortedWith(
            compareByDescending<CustomerDirectoryEntry> { it.isWholesale }
                .thenByDescending { it.isDarEsSalaam }
                .thenBy { it.businessName.ifBlank { it.fullName }.lowercase(Locale.US) }
        )
    }

    fun summarize(entries: List<CustomerDirectoryEntry>): CustomerDirectorySummary {
        val districtCounts = linkedMapOf<String, Int>()
        darDistrictNames.forEach { districtCounts[it] = 0 }
        var otherCount = 0
        var wholesaleCount = 0
        var darCount = 0
        var outstanding = 0L

        for (entry in entries) {
            if (entry.isWholesale) wholesaleCount++
            if (entry.isDarEsSalaam) {
                darCount++
                val matched = darDistrictNames.firstOrNull { it.equals(entry.district.trim(), ignoreCase = true) }
                if (matched != null) {
                    districtCounts[matched] = (districtCounts[matched] ?: 0) + 1
                } else {
                    otherCount++
                }
            } else {
                otherCount++
            }
            outstanding += entry.outstandingBalanceTzs.coerceAtLeast(0L)
        }

        return CustomerDirectorySummary(
            totalCount = entries.size,
            wholesaleCount = wholesaleCount,
            darCount = darCount,
            totalOutstandingTzs = outstanding,
            darDistrictCounts = districtCounts,
            otherRegionCount = otherCount
        )
    }

    fun dialDigits(phone: String): String {
        val normalized = TanzaniaData.normalizeTzPhone(phone)
        return normalized.filter { it.isDigit() || it == '+' }
    }
}

object LocalCustomerDirectoryStore {
    private const val PREFS_NAME = "dalkash_customer_dir_prefs"
    private const val KEY_BUYERS = "local_buyers_v1"
    private const val MAX_BUYERS = 100

    fun loadAll(context: Context): List<CustomerDirectoryEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUYERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        CustomerDirectoryEntry(
                            id = o.optString("id"),
                            fullName = o.optString("fullName"),
                            businessName = o.optString("businessName"),
                            phone = o.optString("phone"),
                            whatsapp = o.optString("whatsapp"),
                            region = o.optString("region", "Dar es Salaam"),
                            district = o.optString("district", "Ilala"),
                            streetAddress = o.optString("streetAddress"),
                            category = o.optString("category", CustomerCategory.BUTCHERY.name),
                            isCloudBacked = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsert(context: Context, entry: CustomerDirectoryEntry): List<CustomerDirectoryEntry> {
        val cleanId = entry.id.ifBlank { "local_buyer_${System.currentTimeMillis()}" }
        val normalized = entry.copy(
            id = cleanId,
            fullName = entry.fullName.trim(),
            businessName = entry.businessName.trim(),
            phone = TanzaniaData.normalizeTzPhone(entry.phone),
            whatsapp = if (entry.whatsapp.isNotBlank()) TanzaniaData.normalizeTzPhone(entry.whatsapp) else "",
            region = entry.region.trim().ifBlank { "Dar es Salaam" },
            district = entry.district.trim().ifBlank { "Ilala" },
            streetAddress = entry.streetAddress.trim(),
            isCloudBacked = false
        )
        val next = loadAll(context).toMutableList()
        next.removeAll { it.id == cleanId }
        next.add(0, normalized)
        val trimmed = next.take(MAX_BUYERS)
        persist(context, trimmed)
        return trimmed
    }

    fun delete(context: Context, id: String): List<CustomerDirectoryEntry> {
        val next = loadAll(context).filterNot { it.id == id }
        persist(context, next)
        return next
    }

    private fun persist(context: Context, entries: List<CustomerDirectoryEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("fullName", e.fullName)
                    .put("businessName", e.businessName)
                    .put("phone", e.phone)
                    .put("whatsapp", e.whatsapp)
                    .put("region", e.region)
                    .put("district", e.district)
                    .put("streetAddress", e.streetAddress)
                    .put("category", e.category)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUYERS, arr.toString())
            .apply()
    }
}
