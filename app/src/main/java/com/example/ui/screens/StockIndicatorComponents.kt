package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LowStockNotifier
import com.example.data.MeatProduct
import com.example.data.MeatSpecies
import com.example.data.StockAlertEngine
import com.example.data.StockHealth
import com.example.data.WarehouseStockSummary
import com.example.data.formatKg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimeGoldDark
import com.example.ui.theme.PrimeGoldLight
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun SpeciesPill(species: MeatSpecies, isSw: Boolean, modifier: Modifier = Modifier) {
    val (fg, bg) = when (species) {
        MeatSpecies.BEEF -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        MeatSpecies.GOAT -> PrimeGoldDark to PrimeGoldLight
        MeatSpecies.LAMB -> StatusSuccess to StatusSuccessBg
        MeatSpecies.ALL -> MaterialTheme.colorScheme.onSecondaryContainer to MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = (if (isSw) species.labelSw else species.labelEn).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StockHealthBadge(health: StockHealth, isSw: Boolean, modifier: Modifier = Modifier) {
    val (fg, bg) = when (health) {
        StockHealth.HEALTHY -> StatusSuccess to StatusSuccessBg
        StockHealth.LOW -> StatusWarning to StatusWarningBg
        StockHealth.OUT_OF_STOCK -> StatusDanger to StatusDangerBg
    }
    StatusPill(
        label = if (isSw) health.labelSw else health.labelEn,
        fg = fg,
        bg = bg,
        modifier = modifier
    )
}

@Composable
fun StockLevelBar(
    stockKg: Double,
    minStockKg: Double,
    isSw: Boolean,
    showSpecies: MeatSpecies? = null,
    modifier: Modifier = Modifier
) {
    val health = StockAlertEngine.evaluateHealth(stockKg, minStockKg)
    val ratio = StockAlertEngine.stockFillRatio(stockKg, minStockKg)
    val barColor: Color = when (health) {
        StockHealth.HEALTHY -> StatusSuccess
        StockHealth.LOW -> StatusWarning
        StockHealth.OUT_OF_STOCK -> StatusDanger
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                if (showSpecies != null && showSpecies != MeatSpecies.ALL) {
                    SpeciesPill(showSpecies, isSw)
                }
                StockHealthBadge(health, isSw)
            }
            Text(
                text = if (minStockKg > 0.0) {
                    "${formatKg(stockKg)} / min ${formatKg(minStockKg)}"
                } else {
                    formatKg(stockKg)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (health == StockHealth.HEALTHY) MaterialTheme.colorScheme.onSurfaceVariant else barColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
fun WarehouseLowStockBanner(
    summary: WarehouseStockSummary,
    products: List<MeatProduct>,
    selectedSpecies: MeatSpecies,
    isSw: Boolean,
    onSelectSpecies: (MeatSpecies) -> Unit,
    onNotifyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var alertsEnabled by remember { mutableStateOf(LowStockNotifier.isAlertsEnabled(context)) }
    var hasPermission by remember { mutableStateOf(LowStockNotifier.hasNotificationPermission(context)) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permissionDeniedNote = !granted
        if (granted) {
            LowStockNotifier.setAlertsEnabled(context, true)
            alertsEnabled = true
            val sent = LowStockNotifier.maybeNotifyLowStock(context, products, isSw, force = true)
            onNotifyResult(
                if (sent) {
                    if (isSw) "Tahadhari za stoo zimewashwa na kutumwa." else "Low-stock push alerts enabled & sent."
                } else {
                    if (isSw) "Tahadhari za stoo zimewashwa." else "Low-stock push alerts enabled."
                }
            )
        } else {
            LowStockNotifier.setAlertsEnabled(context, false)
            alertsEnabled = false
        }
    }

    val hasAlerts = summary.totalAlerts > 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = if (summary.outOfStockCount > 0) StatusDangerBg
                else if (summary.lowCount > 0) StatusWarningBg
                else StatusSuccessBg
            ),
            border = BorderStroke(
                width = 1.dp,
                color = (if (summary.outOfStockCount > 0) StatusDanger
                else if (summary.lowCount > 0) StatusWarning
                else StatusSuccess).copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (hasAlerts) Icons.Default.Warning
                            else if (alertsEnabled && hasPermission) Icons.Default.NotificationsActive
                            else Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = if (summary.outOfStockCount > 0) StatusDanger
                            else if (summary.lowCount > 0) StatusWarning
                            else StatusSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = if (hasAlerts) {
                                    if (isSw) "Tahadhari za Stoo (${summary.totalAlerts})"
                                    else "Warehouse Stock Alerts (${summary.totalAlerts})"
                                } else {
                                    if (isSw) "Stoo Yote Iko Vizuri" else "Warehouse Stock Healthy"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isSw) {
                                    "Nzuri: ${summary.healthyCount} • Ndogo: ${summary.lowCount} • Imeisha: ${summary.outOfStockCount}"
                                } else {
                                    "In Stock: ${summary.healthyCount} • Low: ${summary.lowCount} • Out: ${summary.outOfStockCount}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isSw) "Tahadhari" else "Alerts",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.width(6.dp))
                        Switch(
                            checked = alertsEnabled && hasPermission,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        LowStockNotifier.setAlertsEnabled(context, true)
                                        alertsEnabled = true
                                        permissionDeniedNote = false
                                    }
                                } else {
                                    LowStockNotifier.setAlertsEnabled(context, false)
                                    alertsEnabled = false
                                }
                            },
                            modifier = Modifier.testTag("low_stock_alerts_switch")
                        )
                    }
                }

                if (permissionDeniedNote) {
                    Text(
                        text = if (isSw) {
                            "Ruhusa ya arifa imekataliwa. Washa kwenye mipangilio ya simu ili kupokea tahadhari za stoo."
                        } else {
                            "Notification permission denied. Enable notifications in Android Settings to receive push alerts."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger
                    )
                }

                if (hasAlerts) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = LowStockNotifier.maybeNotifyLowStock(context, products, isSw, force = true)
                                onNotifyResult(
                                    if (sent) {
                                        if (isSw) "Arifa ya stoo ndogo imetumwa!" else "Low-stock push alert sent!"
                                    } else {
                                        if (isSw) "Hakuna arifa iliyotumwa." else "Could not send notification."
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_low_stock_alert_button")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSw) "Tuma Arifa ya Stoo Ndogo Sasa" else "Send Low-Stock Push Alert Now")
                    }
                }
            }
        }

        // Species filter chips: All / Beef / Goat / Lamb
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                MeatSpecies.ALL to summary.totalCount,
                MeatSpecies.BEEF to summary.beefCount,
                MeatSpecies.GOAT to summary.goatCount,
                MeatSpecies.LAMB to summary.lambCount
            ).forEach { (species, count) ->
                FilterChip(
                    selected = selectedSpecies == species,
                    onClick = { onSelectSpecies(species) },
                    label = {
                        Text("${if (isSw) species.labelSw else species.labelEn} ($count)")
                    },
                    modifier = Modifier.testTag("stock_species_filter_${species.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun LowStockCutAlertCard(
    product: MeatProduct,
    isSw: Boolean,
    onRestock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val species = StockAlertEngine.classifySpecies(product)
    val health = StockAlertEngine.evaluateHealth(product)
    val borderColor = if (health == StockHealth.OUT_OF_STOCK) StatusDanger else StatusWarning

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSw && product.nameSw.isNotBlank()) product.nameSw else product.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onRestock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (health == StockHealth.OUT_OF_STOCK) StatusDanger else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("restock_cut_button_${product.id}")
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSw) "Ongeza" else "Restock")
                }
            }
            StockLevelBar(
                stockKg = product.stockKg,
                minStockKg = product.minStockKg,
                isSw = isSw,
                showSpecies = species
            )
        }
    }
}
