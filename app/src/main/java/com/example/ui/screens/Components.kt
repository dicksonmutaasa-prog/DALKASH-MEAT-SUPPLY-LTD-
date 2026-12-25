package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.OrderStatus
import com.example.data.PaymentRecordStatus
import com.example.data.PaymentStatus
import com.example.data.ProductStatus
import com.example.data.TanzaniaData
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

fun productDrawableRes(imageKey: String): Int = when (imageKey) {
    "steak" -> R.drawable.img_cut_steak
    "brisket_ribs" -> R.drawable.img_cut_brisket_ribs
    "minced_offal" -> R.drawable.img_cut_minced_offal
    "hero_beef" -> R.drawable.img_hero_beef
    "beef_intestine" -> R.drawable.img_beef_intestine
    "beef_nundu" -> R.drawable.img_beef_nundu
    "beef_leg" -> R.drawable.img_beef_leg
    "lamb_tail" -> R.drawable.img_lamb_tail
    else -> R.drawable.img_cut_steak
}

@Composable
fun ProductPhoto(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val resId = productDrawableRes(imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusPill(label: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusBadge(statusRaw: String, isSw: Boolean) {
    val st = OrderStatus.fromRaw(statusRaw)
    val (fg, bg) = when (st) {
        OrderStatus.PENDING -> StatusWarning to StatusWarningBg
        OrderStatus.CONFIRMED, OrderStatus.PROCESSING -> StatusInfo to StatusInfoBg
        OrderStatus.READY_FOR_COLLECTION, OrderStatus.DISPATCHED -> Color(0xFF6A2E9C) to Color(0xFFF3E8FD)
        OrderStatus.DELIVERED -> StatusSuccess to StatusSuccessBg
        OrderStatus.CANCELLED -> StatusDanger to StatusDangerBg
    }
    StatusPill(if (isSw) st.labelSw else st.labelEn, fg, bg)
}

@Composable
fun PaymentStatusBadge(statusRaw: String, isSw: Boolean) {
    val st = PaymentStatus.fromRaw(statusRaw)
    val (fg, bg) = when (st) {
        PaymentStatus.UNPAID -> StatusDanger to StatusDangerBg
        PaymentStatus.PENDING_VERIFICATION -> StatusWarning to StatusWarningBg
        PaymentStatus.PARTIAL -> StatusInfo to StatusInfoBg
        PaymentStatus.PAID -> StatusSuccess to StatusSuccessBg
    }
    StatusPill(if (isSw) st.labelSw else st.labelEn, fg, bg)
}

@Composable
fun PaymentRecordBadge(statusRaw: String, isSw: Boolean) {
    val st = PaymentRecordStatus.fromRaw(statusRaw)
    val (fg, bg) = when (st) {
        PaymentRecordStatus.PENDING_VERIFICATION -> StatusWarning to StatusWarningBg
        PaymentRecordStatus.CONFIRMED -> StatusSuccess to StatusSuccessBg
        PaymentRecordStatus.REJECTED -> StatusDanger to StatusDangerBg
    }
    StatusPill(if (isSw) st.labelSw else st.labelEn, fg, bg)
}

@Composable
fun ProductStatusBadge(statusRaw: String, isSw: Boolean) {
    val st = ProductStatus.fromRaw(statusRaw)
    val (fg, bg) = when (st) {
        ProductStatus.ACTIVE -> StatusSuccess to StatusSuccessBg
        ProductStatus.LOW_STOCK -> StatusWarning to StatusWarningBg
        ProductStatus.OUT_OF_STOCK, ProductStatus.INACTIVE -> StatusDanger to StatusDangerBg
    }
    StatusPill(if (isSw) st.labelSw else st.labelEn, fg, bg)
}

@Composable
fun EmptyStatePanel(
    title: String,
    message: String,
    icon: ImageVector = Icons.Default.Inventory2,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun RevenueBarChart(
    bars: List<Pair<String, Long>>,
    barColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 14f
            val barW = ((size.width - gap * (count + 1)) / count).coerceAtLeast(10f)
            val baselineY = size.height - 6f

            // Subtle guide line
            drawLine(
                color = Color(0x33888888),
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 2f
            )

            bars.forEachIndexed { i, (_, value) ->
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (ratio * (size.height - 18f)).coerceAtLeast(if (value > 0) 8f else 2f)
                val x = gap + i * (barW + gap)
                drawRoundRect(
                    color = if (value > 0) barColor else barColor.copy(alpha = 0.2f),
                    topLeft = Offset(x, baselineY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bars.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DropdownSelector(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(selected, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.ArrowDropDown, contentDescription = label)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}

@Composable
fun TanzaniaLocationPicker(
    region: String,
    district: String,
    onRegionChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    isSw: Boolean
) {
    val districts = remember(region) { TanzaniaData.districtsFor(region) }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DropdownSelector(
            label = if (isSw) "Mkoa" else "Region",
            selected = region,
            options = TanzaniaData.regions,
            onSelect = { newRegion ->
                onRegionChange(newRegion)
                val firstDist = TanzaniaData.districtsFor(newRegion).firstOrNull() ?: ""
                onDistrictChange(firstDist)
            },
            modifier = Modifier.weight(1f)
        )
        DropdownSelector(
            label = if (isSw) "Wilaya" else "District",
            selected = if (districts.contains(district)) district else districts.firstOrNull().orEmpty(),
            options = districts,
            onSelect = onDistrictChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SectionHeader(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}
