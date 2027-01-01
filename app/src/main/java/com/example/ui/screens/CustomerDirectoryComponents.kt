package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerCategory
import com.example.data.CustomerDirectoryEngine
import com.example.data.CustomerDirectoryEntry
import com.example.data.CustomerDirectorySummary
import com.example.data.ExportManager
import com.example.data.TanzaniaData
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

private fun dialBuyer(context: Context, phone: String) {
    val digits = CustomerDirectoryEngine.dialDigits(phone)
    if (digits.length < 6) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
    runCatching { context.startActivity(intent) }
}

private fun whatsappBuyer(context: Context, entry: CustomerDirectoryEntry, isSw: Boolean) {
    val greeting = if (isSw) {
        "Habari ${entry.businessName.ifBlank { entry.fullName }}, hapa ni DALKASH MEAT SUPPLY. Tunawasiliana kuhusu oda na usafirishaji wa nyama kwenda ${entry.district}, ${entry.region}."
    } else {
        "Hello ${entry.businessName.ifBlank { entry.fullName }}, this is DALKASH MEAT SUPPLY reaching out regarding meat supply and delivery to ${entry.district}, ${entry.region}."
    }
    runCatching {
        ExportManager.shareTextWhatsApp(context, greeting, entry.preferredWhatsappNumber)
    }
}

private fun exportDirectoryPdf(
    context: Context,
    entries: List<CustomerDirectoryEntry>,
    summary: CustomerDirectorySummary,
    isSw: Boolean
) {
    val pdf = ExportManager.generateBrandedPdf(
        context = context,
        fileName = "Dalkash_Customer_Directory.pdf",
        title = if (isSw) "ORODHA YA WATEJA WA JUMLA & REJAREJA" else "CUSTOMER & WHOLESALE BUYER DIRECTORY",
        subtitle = if (isSw) "Dar es Salaam & Tanzania • Wateja ${entries.size}" else "Dar es Salaam & Tanzania • ${entries.size} Buyers Listed",
        metaLines = listOf(
            "Total Buyers" to summary.totalCount.toString(),
            "Wholesale Accounts" to summary.wholesaleCount.toString(),
            "Dar es Salaam" to summary.darCount.toString()
        ),
        headers = listOf("Business / Name", "Category", "Phone / WA", "Dar / Address"),
        rows = entries.map { e ->
            listOf(
                e.businessName.ifBlank { e.fullName },
                e.parsedCategory.labelEn,
                e.phone,
                e.formattedAddress
            )
        },
        footerTotals = buildList {
            add("Listed Buyers" to entries.size.toString())
            add("Wholesale Buyers" to entries.count { it.isWholesale }.toString())
            if (entries.any { it.outstandingBalanceTzs > 0L }) {
                add("Total Outstanding" to formatTzs(entries.sumOf { it.outstandingBalanceTzs }))
            }
        }
    )
    ExportManager.shareFile(context, pdf, "application/pdf", "Customer Directory PDF")
}

private fun exportDirectoryExcel(
    context: Context,
    entries: List<CustomerDirectoryEntry>,
    summary: CustomerDirectorySummary
) {
    val csv = ExportManager.generateExcelCsv(
        context = context,
        fileName = "Dalkash_Customer_Directory.csv",
        headers = listOf(
            "Business Name",
            "Contact Person",
            "Category",
            "Tier",
            "Phone",
            "WhatsApp",
            "Region",
            "District",
            "Street / Landmark",
            "Est. Delivery Fee (TZS)",
            "Orders",
            "Outstanding (TZS)"
        ),
        rows = entries.map { e ->
            listOf(
                e.businessName,
                e.fullName,
                e.parsedCategory.labelEn,
                if (e.isWholesale) "Wholesale" else "Retail",
                e.phone,
                e.whatsapp,
                e.region,
                e.district,
                e.streetAddress,
                e.deliveryQuote.feeTzs.toString(),
                e.totalOrdersCount.toString(),
                e.outstandingBalanceTzs.toString()
            )
        },
        summaryTotals = listOf(
            "Total Buyers" to summary.totalCount.toString(),
            "Wholesale Buyers" to summary.wholesaleCount.toString(),
            "Dar es Salaam Buyers" to summary.darCount.toString(),
            "Total Outstanding (TZS)" to summary.totalOutstandingTzs.toString()
        )
    )
    ExportManager.shareFile(context, csv, "text/csv", "Customer Directory Excel/CSV")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerDirectoryHeaderCard(
    summary: CustomerDirectorySummary,
    filteredEntries: List<CustomerDirectoryEntry>,
    showOutstandingBalance: Boolean,
    isSw: Boolean,
    testTagPrefix: String,
    onAddClick: (() -> Unit)? = null,
    onDistrictShortcut: (String) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isSw) "Orodha ya Wanunuzi wa Jumla" else "Wholesale Buyer Directory",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSw) {
                            "Mawasiliano na anwani za usafirishaji Dar es Salaam"
                        } else {
                            "Contacts & Dar es Salaam delivery addresses"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onAddClick != null) {
                    Button(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("${testTagPrefix}_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSw) "Ongeza" else "Add")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DirectoryMetricTile(
                    label = if (isSw) "Wote" else "Total",
                    value = summary.totalCount.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                DirectoryMetricTile(
                    label = if (isSw) "Jumla" else "Wholesale",
                    value = summary.wholesaleCount.toString(),
                    accent = StatusInfo,
                    modifier = Modifier.weight(1f)
                )
                DirectoryMetricTile(
                    label = "Dar",
                    value = summary.darCount.toString(),
                    accent = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showOutstandingBalance && summary.totalOutstandingTzs > 0L) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSw) "Jumla ya Madeni" else "Total Outstanding Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatTzs(summary.totalOutstandingTzs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = StatusDanger
                        )
                    }
                }
            }

            // Dar es Salaam district breakdown pills
            if (summary.darCount > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomerDirectoryEngine.darDistrictNames.forEach { district ->
                        val count = summary.darDistrictCounts[district] ?: 0
                        if (count > 0) {
                            AssistChip(
                                onClick = { onDistrictShortcut(district) },
                                label = { Text("$district ($count)", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                modifier = Modifier.testTag("${testTagPrefix}_stat_${district.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredEntries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportDirectoryPdf(context, filteredEntries, summary, isSw) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_export_pdf")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSw) "Orodha PDF" else "Export PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { exportDirectoryExcel(context, filteredEntries, summary) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_export_csv")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSw) "Excel/CSV" else "Export Excel", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryMetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerDirectoryFilterBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    wholesaleOnly: Boolean,
    onToggleWholesaleOnly: () -> Unit,
    districtFilter: String,
    onDistrictFilterChange: (String) -> Unit,
    categoryFilter: CustomerCategory?,
    onCategoryFilterChange: (CustomerCategory?) -> Unit,
    isSw: Boolean,
    testTagPrefix: String
) {
    var showCategories by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    if (isSw) "Tafuta jina, biashara, simu, mtaa..."
                    else "Search name, business, +255, street..."
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = if (isSw) "Futa" else "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_search")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = wholesaleOnly,
                    onClick = onToggleWholesaleOnly,
                    label = { Text(if (isSw) "Jumla Tu" else "Wholesale Only") },
                    leadingIcon = {
                        Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_filter_wholesale")
                )
            }
            item {
                FilterChip(
                    selected = districtFilter == CustomerDirectoryEngine.DISTRICT_ALL,
                    onClick = { onDistrictFilterChange(CustomerDirectoryEngine.DISTRICT_ALL) },
                    label = { Text(if (isSw) "Wilaya Zote" else "All Districts") },
                    modifier = Modifier.testTag("${testTagPrefix}_district_all")
                )
            }
            items(CustomerDirectoryEngine.darDistrictNames) { district ->
                FilterChip(
                    selected = districtFilter.equals(district, ignoreCase = true),
                    onClick = {
                        onDistrictFilterChange(
                            if (districtFilter.equals(district, ignoreCase = true)) {
                                CustomerDirectoryEngine.DISTRICT_ALL
                            } else district
                        )
                    },
                    label = { Text(district) },
                    modifier = Modifier.testTag("${testTagPrefix}_district_${district.lowercase()}")
                )
            }
            item {
                FilterChip(
                    selected = districtFilter == CustomerDirectoryEngine.DISTRICT_OTHER,
                    onClick = {
                        onDistrictFilterChange(
                            if (districtFilter == CustomerDirectoryEngine.DISTRICT_OTHER) {
                                CustomerDirectoryEngine.DISTRICT_ALL
                            } else CustomerDirectoryEngine.DISTRICT_OTHER
                        )
                    },
                    label = { Text(if (isSw) "Mikoa Mingine" else "Other Regions") },
                    modifier = Modifier.testTag("${testTagPrefix}_district_other")
                )
            }
            item {
                FilterChip(
                    selected = showCategories || categoryFilter != null,
                    onClick = { showCategories = !showCategories },
                    label = {
                        val catLbl = categoryFilter?.let { if (isSw) it.labelSw else it.labelEn }
                        Text(catLbl ?: if (isSw) "Aina ya Mteja" else "Category")
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_filter_category_toggle")
                )
            }
        }

        AnimatedVisibility(visible = showCategories) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { onCategoryFilterChange(null) },
                    label = { Text(if (isSw) "Zote" else "All Types") }
                )
                CustomerCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = {
                            onCategoryFilterChange(if (categoryFilter == cat) null else cat)
                        },
                        label = { Text(if (isSw) cat.labelSw else cat.labelEn) }
                    )
                }
            }
        }
    }
}

@Composable
fun BuyerDirectoryCard(
    entry: CustomerDirectoryEntry,
    isSw: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    testTagPrefix: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatementPdf: (() -> Unit)? = null,
    onSelectForOrder: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cat = entry.parsedCategory
    val quote = entry.deliveryQuote

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card_${entry.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: monogram avatar + business/contact + category & tier badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (entry.isWholesale) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry.initials,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (entry.isWholesale) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.businessName.ifBlank { entry.fullName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.businessName.isNotBlank() && entry.fullName.isNotBlank()) {
                        Text(
                            text = if (isSw) "Mhusika: ${entry.fullName}" else "Contact: ${entry.fullName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        StatusPill(
                            label = if (isSw) cat.labelSw else cat.labelEn,
                            fg = MaterialTheme.colorScheme.primary,
                            bg = MaterialTheme.colorScheme.primaryContainer
                        )
                        StatusPill(
                            label = if (entry.isWholesale) {
                                if (isSw) "Jumla" else "Wholesale"
                            } else {
                                if (isSw) "Rejareja" else "Retail"
                            },
                            fg = if (entry.isWholesale) StatusInfo else StatusSuccess,
                            bg = if (entry.isWholesale) StatusInfoBg else StatusSuccessBg
                        )
                    }
                }
            }

            // Contact numbers & direct call/WhatsApp buttons
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.phone,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        if (entry.whatsapp.isNotBlank() && entry.whatsapp != entry.phone) {
                            Text(
                                text = "WA: ${entry.whatsapp}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { dialBuyer(context, entry.phone) },
                        modifier = Modifier.testTag("${testTagPrefix}_call_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.Call,
                            contentDescription = if (isSw) "Piga simu" else "Call buyer",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { whatsappBuyer(context, entry, isSw) },
                        modifier = Modifier.testTag("${testTagPrefix}_wa_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.Chat,
                            contentDescription = if (isSw) "Tuma WhatsApp" else "Message on WhatsApp",
                            tint = StatusSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Dar es Salaam delivery address & estimated fee
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.formattedAddress.ifBlank { "${entry.district}, ${entry.region}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${formatTzs(quote.feeTzs)} • ${if (isSw) quote.etaSw else quote.etaEn}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entry.isCloudBacked && (entry.totalOrdersCount > 0L || entry.outstandingBalanceTzs > 0L)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isSw) "Oda: ${entry.totalOrdersCount}" else "Orders: ${entry.totalOrdersCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isSw) "Deni: ${formatTzs(entry.outstandingBalanceTzs)}" else "Balance: ${formatTzs(entry.outstandingBalanceTzs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (entry.outstandingBalanceTzs > 0L) StatusDanger else StatusSuccess
                    )
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onSelectForOrder != null) {
                    Button(
                        onClick = onSelectForOrder,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_use_${entry.id}")
                    ) {
                        Text(if (isSw) "Tumia Kwenye Oda" else "Use for Order", maxLines = 1)
                    }
                } else if (onStatementPdf != null) {
                    OutlinedButton(
                        onClick = onStatementPdf,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_statement_${entry.id}")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSw) "Taarifa" else "Statement", maxLines = 1)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                if (canEdit) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("${testTagPrefix}_edit_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = if (isSw) "Hariri mteja" else "Edit buyer",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("${testTagPrefix}_delete_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = if (isSw) "Futa mteja" else "Delete buyer",
                            tint = StatusDanger,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditBuyerDialog(
    strings: AppStrings,
    existing: CustomerDirectoryEntry? = null,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        businessName: String,
        phone: String,
        whatsapp: String,
        region: String,
        district: String,
        streetAddress: String,
        category: CustomerCategory
    ) -> Unit
) {
    val isSw = strings.isSw
    val isEditing = existing != null
    var name by remember(existing?.id) { mutableStateOf(existing?.fullName.orEmpty()) }
    var biz by remember(existing?.id) { mutableStateOf(existing?.businessName.orEmpty()) }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone?.ifBlank { "+255" } ?: "+255") }
    var wa by remember(existing?.id) { mutableStateOf(existing?.whatsapp?.ifBlank { "+255" } ?: "+255") }
    var region by remember(existing?.id) { mutableStateOf(existing?.region?.ifBlank { "Dar es Salaam" } ?: "Dar es Salaam") }
    var district by remember(existing?.id) { mutableStateOf(existing?.district?.ifBlank { "Ilala" } ?: "Ilala") }
    var street by remember(existing?.id) { mutableStateOf(existing?.streetAddress.orEmpty()) }
    var cat by remember(existing?.id) {
        mutableStateOf(existing?.parsedCategory ?: CustomerCategory.BUTCHERY)
    }

    val isDar = region.equals("Dar es Salaam", ignoreCase = true)
    val darAreas = remember(region, district) {
        if (isDar) TanzaniaData.areasForDarDistrict(district) else emptyList()
    }
    val phoneValid = remember(phone) { TanzaniaData.isValidTzPhone(phone) }
    val normalizedPhone = remember(phone) { TanzaniaData.normalizeTzPhone(phone) }
    val canSave = name.isNotBlank() && normalizedPhone.filter { it.isDigit() }.length >= 9

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isEditing && isSw -> "Hariri Mteja / Mnunuzi"
                    isEditing -> "Edit Buyer Details"
                    isSw -> "Sajili Mnunuzi wa Jumla"
                    else -> "Add Wholesale Buyer"
                }
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = biz,
                        onValueChange = { biz = it },
                        label = { Text(if (isSw) "Jina la Biashara / Bucha / Hoteli" else "Business / Butchery / Hotel Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buyer_dialog_business")
                    )
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isSw) "Jina la Mhusika *" else "Contact Person Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buyer_dialog_name")
                    )
                }
                item {
                    DropdownSelector(
                        label = if (isSw) "Aina ya Mteja" else "Buyer Category",
                        selected = if (isSw) cat.labelSw else cat.labelEn,
                        options = CustomerCategory.entries.map { if (isSw) it.labelSw else it.labelEn },
                        onSelect = { lbl ->
                            cat = CustomerCategory.entries.firstOrNull {
                                it.labelEn == lbl || it.labelSw == lbl
                            } ?: CustomerCategory.BUTCHERY
                        }
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (isSw) "Namba ya Simu (+255...) *" else "Phone Number (+255...) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        isError = phone.length > 6 && !phoneValid,
                        supportingText = {
                            if (phone.length > 6) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (phoneValid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (phoneValid) StatusSuccess else StatusDanger,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (phoneValid) normalizedPhone
                                        else if (isSw) "Weka +255 6/7XXXXXXXX" else "Enter +255 6/7XXXXXXXX"
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buyer_dialog_phone")
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = wa,
                            onValueChange = { wa = it },
                            label = { Text("WhatsApp (+255...)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("buyer_dialog_whatsapp")
                        )
                        AssistChip(
                            onClick = { wa = phone },
                            label = { Text(if (isSw) "Sawa na namba ya simu" else "Same as phone") },
                            modifier = Modifier.testTag("buyer_dialog_wa_same")
                        )
                    }
                }
                item {
                    TanzaniaLocationPicker(
                        region = region,
                        district = district,
                        onRegionChange = { region = it },
                        onDistrictChange = { district = it },
                        isSw = isSw
                    )
                }
                if (isDar) {
                    item {
                        DarDistrictFeeSelector(
                            selectedDistrict = district,
                            selectedArea = darAreas.firstOrNull { street.contains(it, ignoreCase = true) }.orEmpty(),
                            isSw = isSw,
                            testTagPrefix = "buyer_dialog_dar",
                            onSelectDistrict = { district = it }
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isSw) "Chagua eneo la $district:" else "Quick neighborhood pick ($district):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                darAreas.forEach { area ->
                                    FilterChip(
                                        selected = street.contains(area, ignoreCase = true),
                                        onClick = {
                                            street = if (street.isBlank()) area else if (!street.contains(area, ignoreCase = true)) "$area, $street" else street
                                        },
                                        label = { Text(area) }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = street,
                        onValueChange = { street = it },
                        label = { Text(if (isSw) "Mtaa / Alama / Namba ya Duka" else "Street / Landmark / Plot No.") },
                        placeholder = {
                            Text(if (isSw) "mfano: Kariakoo, Mtaa wa Swahili karibu na soko" else "e.g. Kariakoo, Swahili St near market")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buyer_dialog_street")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanWa = if (wa.trim() == "+255" || wa.isBlank()) "" else wa.trim()
                    onSave(name, biz, phone, cleanWa, region, district, street, cat)
                },
                enabled = canSave,
                modifier = Modifier.testTag("buyer_dialog_save")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ConfirmDeleteBuyerDialog(
    entry: CustomerDirectoryEntry,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSw) "Futa Mteja?" else "Remove Buyer?") },
        text = {
            Text(
                if (isSw) "Unataka kumwondoa ${entry.businessName.ifBlank { entry.fullName }} kutoka kwenye orodha?"
                else "Remove ${entry.businessName.ifBlank { entry.fullName }} from the customer directory?"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                modifier = Modifier.testTag("buyer_delete_confirm")
            ) {
                Text(if (isSw) "Futa" else "Remove")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isSw) "Ghairi" else "Cancel")
            }
        }
    )
}

@Composable
fun BuyerDirectoryEmptyState(
    hasActiveFilters: Boolean,
    isSw: Boolean,
    onClearFilters: () -> Unit,
    onAddFirst: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (hasActiveFilters) {
                    if (isSw) "Hakuna wanunuzi wanaolingana" else "No matching buyers found"
                } else {
                    if (isSw) "Orodha ya wateja bado haina majina" else "No buyers saved yet"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (hasActiveFilters) {
                    if (isSw) "Badilisha utafutaji au chaguo la wilaya kuona wanunuzi wengine."
                    else "Clear search or district filters to view all saved buyers."
                } else {
                    if (isSw) "Hifadhi bucha, hoteli, migahawa, maduka makubwa, na anwani zao za Dar es Salaam."
                    else "Save butcheries, hotels, restaurants, supermarkets, phone numbers, and Dar es Salaam delivery addresses."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            if (hasActiveFilters) {
                OutlinedButton(onClick = onClearFilters) {
                    Text(if (isSw) "Ondoa Vichujio" else "Clear Filters")
                }
            } else {
                Button(onClick = onAddFirst) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSw) "Sajili Mnunuzi wa Kwanza" else "Add First Buyer")
                }
            }
        }
    }
}
