package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MobileMoneyProvider
import com.example.data.MobileMoneyTrackerStore
import com.example.data.MobileMoneyTx
import com.example.data.MobileMoneyWebhookEngine
import com.example.data.TanzaniaData
import com.example.data.TxTrackStatus
import com.example.data.formatDateTime
import com.example.data.formatTzs
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
private fun providerColors(provider: MobileMoneyProvider): Pair<Color, Color> = when (provider) {
    MobileMoneyProvider.MPESA -> StatusSuccess to StatusSuccessBg
    MobileMoneyProvider.TIGO_PESA -> StatusInfo to StatusInfoBg
    MobileMoneyProvider.AIRTEL_MONEY -> StatusDanger to StatusDangerBg
}

@Composable
private fun txStatusColors(status: TxTrackStatus): Pair<Color, Color> = when (status) {
    TxTrackStatus.INITIATED -> StatusInfo to StatusInfoBg
    TxTrackStatus.PENDING_PIN -> StatusWarning to StatusWarningBg
    TxTrackStatus.CONFIRMED -> StatusSuccess to StatusSuccessBg
    TxTrackStatus.FAILED, TxTrackStatus.REVERSED -> StatusDanger to StatusDangerBg
    TxTrackStatus.TIMEOUT -> StatusWarning to StatusWarningBg
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileMoneyTrackerSection(
    availableOrderRefs: List<Pair<String, Long>> = emptyList(),
    isSw: Boolean,
    testTagPrefix: String = "mm_tracker",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var transactions by remember { mutableStateOf(MobileMoneyTrackerStore.loadAll(context)) }
    var filterProvider by remember { mutableStateOf<MobileMoneyProvider?>(null) }

    var selectedProvider by remember { mutableStateOf(MobileMoneyProvider.MPESA) }
    var orderNumber by remember(availableOrderRefs) {
        mutableStateOf(availableOrderRefs.firstOrNull()?.first ?: "DLK-TEST-001")
    }
    var phoneInput by remember { mutableStateOf("+255712345678") }
    var amountInput by remember(availableOrderRefs) {
        mutableStateOf((availableOrderRefs.firstOrNull()?.second ?: 50_000L).toString())
    }
    var formError by remember { mutableStateOf<String?>(null) }

    val phoneValid = TanzaniaData.isValidTzPhone(phoneInput)
    val amountValue = amountInput.toLongOrNull() ?: 0L
    val filteredTxs = remember(transactions, filterProvider) {
        if (filterProvider == null) transactions
        else transactions.filter { it.provider == filterProvider }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Explicit simulation notice banner
        Surface(
            color = StatusWarningBg,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_simulation_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = null,
                    tint = StatusWarning,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isSw) "HALI YA MAJARIBIO (SIMULATION MODE)" else "WEBHOOK SIMULATION MODE",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusWarning
                    )
                    Text(
                        text = if (isSw) {
                            "Inajaribu mtiririko wa arifa za M-Pesa, Tigo Pesa na Airtel Money ndani ya programu pekee. Hakuna pesa halisi zinazohamishwa."
                        } else {
                            "Tests M-Pesa, Tigo Pesa, and Airtel Money webhook callbacks locally. No real funds are moved and live Firestore orders are never auto-marked Paid."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Initiate simulated STK/USSD push card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isSw) "Anzisha Jaribio la Malipo ya Simu" else "Start Simulated Mobile Money Push",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MobileMoneyProvider.entries.forEach { prov ->
                        FilterChip(
                            selected = selectedProvider == prov,
                            onClick = { selectedProvider = prov },
                            label = { Text(prov.label) },
                            modifier = Modifier.testTag("${testTagPrefix}_select_${prov.name.lowercase()}")
                        )
                    }
                }

                if (availableOrderRefs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableOrderRefs.take(6).forEach { (ordNum, amt) ->
                            AssistChip(
                                onClick = {
                                    orderNumber = ordNum
                                    amountInput = amt.toString()
                                },
                                label = { Text("$ordNum (${formatTzs(amt)})", maxLines = 1) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = orderNumber,
                        onValueChange = { orderNumber = it },
                        label = { Text(if (isSw) "Oda #" else "Order #") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_order_input")
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter(Char::isDigit) },
                        label = { Text("TZS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_amount_input")
                    )
                }

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text(if (isSw) "Simu ya Malipo (+255...)" else "Payer Phone (+255...)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = phoneInput.length > 5 && !phoneValid,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_phone_input")
                )

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger
                    )
                }

                Button(
                    onClick = {
                        when {
                            !phoneValid -> formError = if (isSw) {
                                "Weka namba sahihi ya Tanzania (+255 6/7XXXXXXXX)."
                            } else {
                                "Enter a valid Tanzania phone number (+255 6/7XXXXXXXX)."
                            }
                            amountValue <= 0L -> formError = if (isSw) {
                                "Weka kiasi kikubwa zaidi ya 0 TZS."
                            } else {
                                "Enter an amount greater than 0 TZS."
                            }
                            else -> {
                                formError = null
                                val tx = MobileMoneyWebhookEngine.createTransaction(
                                    orderNumber = orderNumber,
                                    provider = selectedProvider,
                                    phoneTz = phoneInput,
                                    amountTzs = amountValue
                                )
                                transactions = MobileMoneyTrackerStore.upsert(context, tx)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTagPrefix}_initiate_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isSw) "Anzisha Push ya ${selectedProvider.label} (Jaribio)"
                        else "Simulate ${selectedProvider.label} Push"
                    )
                }
            }
        }

        // Filter row for tracked transactions
        if (transactions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterProvider == null,
                    onClick = { filterProvider = null },
                    label = { Text("${if (isSw) "Zote" else "All"} (${transactions.size})") },
                    modifier = Modifier.testTag("${testTagPrefix}_filter_all")
                )
                MobileMoneyProvider.entries.forEach { prov ->
                    val count = transactions.count { it.provider == prov }
                    FilterChip(
                        selected = filterProvider == prov,
                        onClick = { filterProvider = prov },
                        label = { Text("${prov.label} ($count)") },
                        modifier = Modifier.testTag("${testTagPrefix}_filter_${prov.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredTxs.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSw) {
                        "Hakuna miamala ya majaribio bado. Anzisha push ya M-Pesa, Tigo Pesa au Airtel Money hapo juu ili kufuatilia webhook."
                    } else {
                        "No tracked transactions yet. Start a simulated M-Pesa, Tigo Pesa, or Airtel Money push above to test webhook callbacks and status tracking."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            filteredTxs.forEach { tx ->
                MobileMoneyTxCard(
                    tx = tx,
                    isSw = isSw,
                    testTagPrefix = testTagPrefix,
                    onSimulateStatus = { status, replay ->
                        val updated = MobileMoneyWebhookEngine.applySimulatedWebhook(
                            tx = tx,
                            targetStatus = status,
                            replayLastEventId = replay
                        )
                        transactions = MobileMoneyTrackerStore.upsert(context, updated)
                    },
                    onDelete = {
                        transactions = MobileMoneyTrackerStore.delete(context, tx.id)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileMoneyTxCard(
    tx: MobileMoneyTx,
    isSw: Boolean,
    testTagPrefix: String,
    onSimulateStatus: (TxTrackStatus, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var expandedLogs by remember(tx.id) { mutableStateOf(false) }
    val (provFg, provBg) = providerColors(tx.provider)
    val (statFg, statBg) = txStatusColors(tx.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    StatusPill(label = tx.provider.label, fg = provFg, bg = provBg)
                    StatusPill(label = "SIM", fg = StatusWarning, bg = StatusWarningBg)
                }
                StatusPill(
                    label = if (isSw) tx.status.labelSw else tx.status.labelEn,
                    fg = statFg,
                    bg = statBg
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tx.orderNumber} • ${tx.reference}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tx.phoneTz} • ${formatDateTime(tx.updatedAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatTzs(tx.amountTzs),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 3-step visual tracker timeline
            val stageIdx = when (tx.status) {
                TxTrackStatus.INITIATED -> 0
                TxTrackStatus.PENDING_PIN -> 1
                TxTrackStatus.CONFIRMED -> 2
                TxTrackStatus.FAILED, TxTrackStatus.TIMEOUT, TxTrackStatus.REVERSED -> 2
            }
            val failedBranch = tx.status in listOf(TxTrackStatus.FAILED, TxTrackStatus.TIMEOUT, TxTrackStatus.REVERSED)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    if (isSw) "Imeanzishwa" else "Initiated",
                    if (isSw) "PIN" else "Awaiting PIN",
                    if (failedBranch) (if (isSw) tx.status.labelSw else tx.status.labelEn)
                    else (if (isSw) "Imethibitishwa" else "Confirmed")
                ).forEachIndexed { idx, label ->
                    val reached = idx <= stageIdx
                    val dotColor = when {
                        idx == 2 && failedBranch -> StatusDanger
                        reached && idx == 2 -> StatusSuccess
                        reached -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = if (isSw) "Jaribu Webhook Callback:" else "Simulate Webhook Callback:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tx.status == TxTrackStatus.INITIATED) {
                    OutlinedButton(
                        onClick = { onSimulateStatus(TxTrackStatus.PENDING_PIN, false) },
                        modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_pin_${tx.id}")
                    ) { Text(if (isSw) "Omba PIN" else "PIN Prompt") }
                }
                if (tx.status != TxTrackStatus.CONFIRMED && tx.status != TxTrackStatus.REVERSED) {
                    Button(
                        onClick = { onSimulateStatus(TxTrackStatus.CONFIRMED, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_confirm_${tx.id}")
                    ) { Text(if (isSw) "Thibitisha" else "Confirm Paid") }
                }
                if (!tx.status.isTerminal) {
                    OutlinedButton(
                        onClick = { onSimulateStatus(TxTrackStatus.FAILED, false) },
                        modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_fail_${tx.id}")
                    ) { Text(if (isSw) "Shindikana" else "Fail", color = StatusDanger) }
                    OutlinedButton(
                        onClick = { onSimulateStatus(TxTrackStatus.TIMEOUT, false) },
                        modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_timeout_${tx.id}")
                    ) { Text(if (isSw) "Muda Kwisha" else "Timeout") }
                }
                if (tx.status == TxTrackStatus.CONFIRMED) {
                    OutlinedButton(
                        onClick = { onSimulateStatus(TxTrackStatus.REVERSED, false) },
                        modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_reverse_${tx.id}")
                    ) { Text(if (isSw) "Rudisha" else "Reverse", color = StatusDanger) }
                }
                OutlinedButton(
                    onClick = { onSimulateStatus(tx.status, true) },
                    modifier = Modifier.height(48.dp).testTag("${testTagPrefix}_replay_${tx.id}")
                ) { Text(if (isSw) "Rudia (Idempotency)" else "Replay Dup") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expandedLogs = !expandedLogs },
                    modifier = Modifier.testTag("${testTagPrefix}_logs_toggle_${tx.id}")
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isSw) "Matukio ya Webhook (${tx.events.size})"
                        else "Webhook Log (${tx.events.size})"
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expandedLogs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("${testTagPrefix}_delete_${tx.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isSw) "Futa muamala" else "Delete transaction",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expandedLogs) {
                tx.events.reversed().forEach { ev ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HTTP ${ev.httpStatus} • ${ev.eventType}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (ev.isDuplicateIgnored) StatusWarning else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ev.isDuplicateIgnored) {
                                    StatusPill("DUPLICATE IGNORED", StatusWarning, StatusWarningBg)
                                }
                            }
                            Text(
                                text = ev.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "X-Dalkash-Signature: ${ev.signaturePreview}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ev.payloadJson,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
