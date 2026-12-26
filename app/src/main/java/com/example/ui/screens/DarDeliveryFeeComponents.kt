package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TanzaniaData
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusSuccess

/**
 * Interactive Dar es Salaam district selector showing exact TZS delivery fees
 * for Ilala, Kinondoni, Temeke, Ubungo, and Kigamboni, plus live quote breakdown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarDistrictFeeSelector(
    selectedDistrict: String,
    selectedArea: String,
    isSw: Boolean,
    testTagPrefix: String,
    onSelectDistrict: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val quote = TanzaniaData.deliveryFeeQuote("Dar es Salaam", selectedDistrict, selectedArea)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isSw) {
                "Chagua wilaya ya Dar es Salaam (bei ya usafiri):"
            } else {
                "Dar es Salaam district (delivery fee):"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TanzaniaData.darDistrictRates.forEach { rate ->
                val selected = selectedDistrict.equals(rate.district, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDistrict(rate.district) },
                    label = {
                        Text(
                            text = "${rate.district} • ${formatTzs(rate.baseFeeTzs)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = if (selected) JetBrainsMono else MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_${rate.district.lowercase()}")
                )
            }
        }

        DeliveryFeeBreakdownBanner(
            district = selectedDistrict,
            area = selectedArea,
            quote = quote,
            isSw = isSw,
            testTag = "${testTagPrefix}_fee_banner"
        )
    }
}

@Composable
fun DeliveryFeeBreakdownBanner(
    district: String,
    area: String,
    quote: TanzaniaData.DeliveryFeeQuote,
    isSw: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = listOf(area, district).filter { it.isNotBlank() }.joinToString(", "),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formatTzs(quote.feeTzs),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(if (isSw) "Bei ya wilaya: " else "District base: ")
                        append(formatTzs(quote.districtBaseFeeTzs))
                        if (quote.adjustmentTzs != 0L) {
                            append(" • ")
                            append(if (isSw) quote.zoneLabelSw else quote.zoneLabelEn)
                            append(" (")
                            append(if (quote.adjustmentTzs > 0L) "+" else "-")
                            append(formatTzs(kotlin.math.abs(quote.adjustmentTzs)))
                            append(")")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = StatusSuccess,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = (if (isSw) "Makadirio ya kufika: " else "Estimated arrival: ") +
                        (if (isSw) quote.etaSw else quote.etaEn) +
                        (if (quote.adjustmentTzs == 0L) " • ${if (isSw) quote.zoneLabelSw else quote.zoneLabelEn}" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Interactive rate table + neighborhood calculator for all 5 Dar es Salaam districts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarDistrictRateTableCard(
    selectedDistrict: String,
    selectedArea: String,
    isSw: Boolean,
    onSelectDistrict: (String) -> Unit,
    onSelectArea: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val areas = TanzaniaData.areasForDarDistrict(selectedDistrict)
    val quote = TanzaniaData.deliveryFeeQuote("Dar es Salaam", selectedDistrict, selectedArea)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isSw) {
                        "Gharama za Usafiri kwa Wilaya (Dar es Salaam)"
                    } else {
                        "Dar es Salaam District Delivery Rates"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (isSw) {
                    "Gusa wilaya kisha uchague eneo ili kuona gharama halisi ya usafiri katika TZS."
                } else {
                    "Tap any district and neighborhood below to calculate the exact delivery fee in TZS."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TanzaniaData.darDistrictRates.forEach { rate ->
                val isSelected = selectedDistrict.equals(rate.district, ignoreCase = true)
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDistrict(rate.district) }
                        .testTag("dar_rate_row_${rate.district.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rate.district,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(if (isSw) rate.etaSw else rate.etaEn)
                                    val note = if (isSw) rate.noteSw else rate.noteEn
                                    if (!note.isNullOrBlank()) {
                                        append(" • ")
                                        append(note)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatTzs(rate.baseFeeTzs),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            val rangeText = if (rate.coreFeeTzs == rate.outerFeeTzs) {
                                formatTzs(rate.baseFeeTzs)
                            } else {
                                "${formatTzs(rate.coreFeeTzs)} – ${formatTzs(rate.outerFeeTzs)}"
                            }
                            Text(
                                text = rangeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (areas.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp))
                Text(
                    text = if (isSw) "Maeneo ya $selectedDistrict:" else "$selectedDistrict neighborhoods:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    areas.forEach { area ->
                        FilterChip(
                            selected = selectedArea == area,
                            onClick = { onSelectArea(area) },
                            label = { Text(area) },
                            modifier = Modifier.testTag("dar_calc_area_${area.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            DeliveryFeeBreakdownBanner(
                district = selectedDistrict,
                area = selectedArea,
                quote = quote,
                isSw = isSw,
                testTag = "dar_rate_card_quote"
            )
        }
    }
}
