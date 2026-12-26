package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExportManager
import com.example.data.SalesPeriod
import com.example.data.SalesPeriodSummary
import com.example.data.SalesRecordInput
import com.example.data.SalesReportEngine
import com.example.data.formatDateTime
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimeGold
import com.example.ui.theme.PrimeGoldDark
import com.example.ui.theme.PrimeGoldLight

fun GuestSavedOrder.toSalesRecordInput(index: Int): SalesRecordInput = SalesRecordInput(
    id = id,
    orderNumber = "SAVED-${(index + 1).toString().padStart(3, '0')}",
    customerName = customerName.ifBlank { "Offline Customer" },
    region = region,
    district = district,
    priceTier = priceTier.ifBlank { "RETAIL" },
    totalKg = totalKg,
    subtotalTzs = subtotalTzs,
    deliveryFeeTzs = deliveryFeeTzs,
    totalTzs = totalTzs,
    status = "SAVED",
    paymentStatus = preferredPayment,
    createdAtMs = createdAtMs
)

@Composable
fun SalesReportDashboardCard(
    records: List<SalesRecordInput>,
    isSw: Boolean,
    sourceLabelEn: String,
    sourceLabelSw: String,
    testTagPrefix: String,
    onSaveSnapshot: ((SalesPeriodSummary) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(SalesPeriod.DAILY) }
    val summary = remember(records, selectedPeriod) {
        SalesReportEngine.buildSummary(records, selectedPeriod)
    }

    val periodTitle = if (isSw) selectedPeriod.reportTitleSw else selectedPeriod.reportTitleEn
    val rangeLabel = if (isSw) summary.rangeLabelSw else summary.rangeLabelEn

    fun buildSalesPdf() = ExportManager.generateBrandedPdf(
        context = context,
        fileName = "Dalkash_${selectedPeriod.fileSlug}.pdf",
        title = periodTitle.uppercase(),
        subtitle = rangeLabel,
        metaLines = listOf(
            (if (isSw) "Chanzo cha Data" else "Data Source") to (if (isSw) sourceLabelSw else sourceLabelEn),
            (if (isSw) "Kipindi" else "Period") to rangeLabel,
            (if (isSw) "Idadi ya Oda" else "Orders") to summary.orderCount.toString(),
            (if (isSw) "Jumla ya Kilo" else "Total Weight") to formatKg(summary.totalKg),
            (if (isSw) "Mauzo ya Jumla" else "Wholesale") to formatTzs(summary.wholesaleSalesTzs),
            (if (isSw) "Mauzo ya Rejareja" else "Retail") to formatTzs(summary.retailSalesTzs)
        ),
        headers = SalesReportEngine.exportHeaders(isSw),
        rows = SalesReportEngine.exportRows(summary).ifEmpty {
            listOf(
                listOf(
                    "-",
                    if (isSw) "Hakuna mauzo" else "No sales recorded",
                    "-",
                    "-",
                    "0 kg",
                    formatTzs(0L)
                )
            )
        },
        footerTotals = SalesReportEngine.exportTotals(summary, isSw)
    )

    fun shareExcel(ctx: Context) {
        val csv = ExportManager.generateExcelCsv(
            context = ctx,
            fileName = "Dalkash_${selectedPeriod.fileSlug}.csv",
            headers = SalesReportEngine.exportHeaders(isSw),
            rows = SalesReportEngine.exportRows(summary),
            summaryTotals = SalesReportEngine.exportTotals(summary, isSw)
        )
        ExportManager.shareFile(ctx, csv, "text/csv", "$periodTitle (Excel)")
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Assessment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = periodTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SalesPeriod.entries.forEachIndexed { idx, period ->
                    SegmentedButton(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        shape = SegmentedButtonDefaults.itemShape(idx, SalesPeriod.entries.size),
                        modifier = Modifier.testTag("${testTagPrefix}_period_${period.name.lowercase()}")
                    ) {
                        Text(
                            text = if (isSw) period.labelSw else period.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // KPI Grid (2x2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SalesKpiTile(
                    label = if (isSw) "Jumla ya Mauzo" else "Total Sales",
                    value = formatTzs(summary.totalSalesTzs),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                SalesKpiTile(
                    label = if (isSw) "Oda" else "Orders",
                    value = summary.orderCount.toString(),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SalesKpiTile(
                    label = if (isSw) "Jumla ya Kilo" else "Total Weight",
                    value = formatKg(summary.totalKg),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SalesKpiTile(
                    label = if (isSw) "Wastani / Oda" else "Avg Order",
                    value = formatTzs(summary.averageOrderTzs),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            // Wholesale vs Retail split
            if (summary.totalSalesTzs > 0L) {
                val wholesaleRatio = (summary.wholesaleSalesTzs.toFloat() / summary.totalSalesTzs.toFloat())
                    .coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${if (isSw) "Jumla" else "Wholesale"}: ${formatTzs(summary.wholesaleSalesTzs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = PrimeGoldDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${if (isSw) "Rejareja" else "Retail"}: ${formatTzs(summary.retailSalesTzs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        if (wholesaleRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(wholesaleRatio.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(PrimeGold)
                            )
                        }
                        if (wholesaleRatio < 1f) {
                            Box(
                                modifier = Modifier
                                    .weight((1f - wholesaleRatio).coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            // Dar es Salaam district breakdown
            if (summary.darDistrictTotals.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = if (isSw) "Mauzo kwa Wilaya (Dar es Salaam)" else "Dar es Salaam District Breakdown",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                val maxDistrict = summary.darDistrictTotals.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
                summary.darDistrictTotals.forEach { (district, amount) ->
                    val fraction = (amount.toFloat() / maxDistrict.toFloat()).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(district, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = formatTzs(amount),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            // Export buttons (PDF & Excel + Print + Optional Cloud Snapshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val file = buildSalesPdf()
                        ExportManager.shareFile(context, file, "application/pdf", periodTitle)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_export_pdf")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = { shareExcel(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_export_excel")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val file = buildSalesPdf()
                        ExportManager.printPdfFile(context, file, periodTitle)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_print_pdf")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSw) "Chapisha" else "Print")
                }
                if (onSaveSnapshot != null) {
                    OutlinedButton(
                        onClick = { onSaveSnapshot(summary) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_save_snapshot")
                    ) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSw) "Hifadhi" else "Save Snapshot")
                    }
                }
            }

            HorizontalDivider()

            // Matching rows preview
            if (summary.records.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_empty_state")
                ) {
                    Text(
                        text = if (isSw) {
                            "Hakuna mauzo yaliyorekodiwa kwa kipindi hiki ($rangeLabel)."
                        } else {
                            "No sales recorded for this period ($rangeLabel). Export buttons will generate a blank period summary."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Text(
                    text = if (isSw) {
                        "Muhtasari wa Oda (${summary.records.size})"
                    } else {
                        "Period Orders (${summary.records.size})"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                summary.records.take(6).forEach { rec ->
                    val isWholesale = rec.priceTier.equals("WHOLESALE", ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rec.orderNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Surface(
                                    color = if (isWholesale) PrimeGoldLight else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (isWholesale) (if (isSw) "JUMLA" else "WHSL") else (if (isSw) "REJ" else "RTL"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isWholesale) PrimeGoldDark else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = listOf(rec.customerName, rec.district, formatDateTime(rec.createdAtMs))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatTzs(rec.totalTzs),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formatKg(rec.totalKg),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (summary.records.size > 6) {
                    Text(
                        text = if (isSw) {
                            "+ oda ${summary.records.size - 6} zaidi kwenye faili la PDF / Excel"
                        } else {
                            "+ ${summary.records.size - 6} more orders included in PDF / Excel export"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SalesKpiTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
