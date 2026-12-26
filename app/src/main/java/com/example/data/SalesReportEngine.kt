package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SalesPeriod(
    val labelEn: String,
    val labelSw: String,
    val reportTitleEn: String,
    val reportTitleSw: String,
    val fileSlug: String
) {
    DAILY("Daily", "Siku", "Daily Sales Report", "Ripoti ya Mauzo ya Siku", "Daily_Sales_Report"),
    WEEKLY("Weekly", "Wiki", "Weekly Sales Report", "Ripoti ya Mauzo ya Wiki", "Weekly_Sales_Report"),
    MONTHLY("Monthly", "Mwezi", "Monthly Sales Report", "Ripoti ya Mauzo ya Mwezi", "Monthly_Sales_Report"),
    ANNUAL("Annual", "Mwaka", "Annual Sales Report", "Ripoti ya Mauzo ya Mwaka", "Annual_Sales_Report")
}

data class SalesRecordInput(
    val id: String,
    val orderNumber: String,
    val customerName: String,
    val region: String,
    val district: String,
    val priceTier: String,
    val totalKg: Double,
    val subtotalTzs: Long,
    val deliveryFeeTzs: Long,
    val totalTzs: Long,
    val status: String,
    val paymentStatus: String,
    val createdAtMs: Long
)

data class SalesPeriodSummary(
    val period: SalesPeriod,
    val rangeLabelEn: String,
    val rangeLabelSw: String,
    val orderCount: Int,
    val totalKg: Double,
    val subtotalTzs: Long,
    val deliveryFeesTzs: Long,
    val totalSalesTzs: Long,
    val wholesaleSalesTzs: Long,
    val retailSalesTzs: Long,
    val darDistrictTotals: List<Pair<String, Long>>,
    val records: List<SalesRecordInput>
) {
    val averageOrderTzs: Long
        get() = if (orderCount > 0) totalSalesTzs / orderCount else 0L
}

object SalesReportEngine {

    fun buildSummary(
        allRecords: List<SalesRecordInput>,
        period: SalesPeriod,
        nowMs: Long = System.currentTimeMillis()
    ): SalesPeriodSummary {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayStart = startOfDay(nowMs)
        val weekStart = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -6)
        }.timeInMillis

        val active = allRecords.filter {
            !it.status.equals(OrderStatus.CANCELLED.name, ignoreCase = true) && it.createdAtMs > 0L
        }

        val filtered = active.filter { record ->
            val recCal = Calendar.getInstance().apply { timeInMillis = record.createdAtMs }
            when (period) {
                SalesPeriod.DAILY ->
                    recCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                        recCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
                SalesPeriod.WEEKLY ->
                    record.createdAtMs in weekStart..endOfDay(nowMs)
                SalesPeriod.MONTHLY ->
                    recCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                        recCal.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
                SalesPeriod.ANNUAL ->
                    recCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
            }
        }.sortedByDescending { it.createdAtMs }

        val wholesaleTotal = filtered
            .filter { it.priceTier.equals("WHOLESALE", ignoreCase = true) }
            .sumOf { it.totalTzs }
        val retailTotal = filtered
            .filter { !it.priceTier.equals("WHOLESALE", ignoreCase = true) }
            .sumOf { it.totalTzs }

        val darBreakdown = filtered
            .filter { it.region.trim().equals("Dar es Salaam", ignoreCase = true) && it.district.isNotBlank() }
            .groupBy { it.district.trim() }
            .mapValues { (_, list) -> list.sumOf { it.totalTzs } }
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val dayFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
        val yearFmt = SimpleDateFormat("yyyy", Locale.US)

        val (rangeEn, rangeSw) = when (period) {
            SalesPeriod.DAILY -> {
                val d = dayFmt.format(Date(nowMs))
                "Today ($d)" to "Leo ($d)"
            }
            SalesPeriod.WEEKLY -> {
                val s = dayFmt.format(Date(weekStart))
                val e = dayFmt.format(Date(nowMs))
                "Last 7 days ($s – $e)" to "Siku 7 zilizopita ($s – $e)"
            }
            SalesPeriod.MONTHLY -> {
                val m = monthFmt.format(Date(nowMs))
                m to m
            }
            SalesPeriod.ANNUAL -> {
                val y = yearFmt.format(Date(nowMs))
                "Year $y" to "Mwaka $y"
            }
        }

        return SalesPeriodSummary(
            period = period,
            rangeLabelEn = rangeEn,
            rangeLabelSw = rangeSw,
            orderCount = filtered.size,
            totalKg = filtered.sumOf { it.totalKg },
            subtotalTzs = filtered.sumOf { it.subtotalTzs },
            deliveryFeesTzs = filtered.sumOf { it.deliveryFeeTzs },
            totalSalesTzs = filtered.sumOf { it.totalTzs },
            wholesaleSalesTzs = wholesaleTotal,
            retailSalesTzs = retailTotal,
            darDistrictTotals = darBreakdown,
            records = filtered
        )
    }

    fun exportHeaders(isSw: Boolean): List<String> =
        if (isSw) listOf("Oda #", "Mteja", "Aina", "Eneo", "Kilo", "Jumla (TZS)")
        else listOf("Order #", "Customer", "Tier", "Location", "Weight", "Total (TZS)")

    fun exportRows(summary: SalesPeriodSummary): List<List<String>> =
        summary.records.map { r ->
            listOf(
                r.orderNumber,
                r.customerName.ifBlank { "-" },
                r.priceTier.ifBlank { "RETAIL" },
                listOf(r.district, r.region).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "-" },
                formatKg(r.totalKg),
                formatTzs(r.totalTzs)
            )
        }

    fun exportTotals(summary: SalesPeriodSummary, isSw: Boolean): List<Pair<String, String>> =
        if (isSw) {
            listOf(
                "Idadi ya Oda" to summary.orderCount.toString(),
                "Jumla ya Kilo" to formatKg(summary.totalKg),
                "Mauzo ya Jumla" to formatTzs(summary.wholesaleSalesTzs),
                "Mauzo ya Rejareja" to formatTzs(summary.retailSalesTzs),
                "Gharama za Usafiri" to formatTzs(summary.deliveryFeesTzs),
                "JUMLA YA MAUZO" to formatTzs(summary.totalSalesTzs)
            )
        } else {
            listOf(
                "Orders" to summary.orderCount.toString(),
                "Total Weight" to formatKg(summary.totalKg),
                "Wholesale Sales" to formatTzs(summary.wholesaleSalesTzs),
                "Retail Sales" to formatTzs(summary.retailSalesTzs),
                "Delivery Fees" to formatTzs(summary.deliveryFeesTzs),
                "TOTAL SALES" to formatTzs(summary.totalSalesTzs)
            )
        }

    private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun endOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun MeatOrder.toSalesRecordInput(): SalesRecordInput = SalesRecordInput(
    id = id,
    orderNumber = orderNumber,
    customerName = customerName,
    region = region,
    district = district,
    priceTier = priceTier.ifBlank { "RETAIL" },
    totalKg = totalKg,
    subtotalTzs = subtotalTzs,
    deliveryFeeTzs = deliveryFeeTzs,
    totalTzs = totalTzs,
    status = status,
    paymentStatus = paymentStatus,
    createdAtMs = createdAt?.toDate()?.time ?: 0L
)
