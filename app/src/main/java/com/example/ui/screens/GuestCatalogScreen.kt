package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.CustomerCategory
import com.example.data.CustomerDirectoryEngine
import com.example.data.CustomerDirectoryEntry
import com.example.data.LocalCustomerDirectoryStore
import com.example.data.PaymentMethod
import com.example.data.TanzaniaData
import com.example.data.formatKg
import com.example.data.formatTzs
import com.example.ui.theme.CrimsonPrimary

private data class MeatCatalogEntry(
    val id: String,
    val nameEn: String,
    val nameSw: String,
    val groupEn: String,
    val groupSw: String,
    val descEn: String,
    val descSw: String,
    val imageKey: String
)

private val dalkashCatalogGuide = listOf(
    MeatCatalogEntry("carcass", "Beef Carcass", "Mzoga wa Ng'ombe", "Whole & Quarters", "Mzima & Robo", "Whole, half, or quarter beef carcass for butcheries, hotels, and institutions.", "Mzoga mzima, nusu au robo kwa bucha, hoteli na taasisi.", "hero_beef"),
    MeatCatalogEntry("fillet", "Beef Fillet", "Fillet ya Ng'ombe", "Prime Cuts", "Vipande Bora", "Tender boneless loin cut suited for grilling, hotels, and fine dining.", "Nyama laini isiyo na mfupa inayofaa kwa kuchoma na hoteli.", "steak"),
    MeatCatalogEntry("sirloin", "Sirloin", "Sirloin", "Prime Cuts", "Vipande Bora", "Richly flavored steak cut ideal for roasting, pan-searing, and supermarkets.", "Kipande kitamu kwa kuchoma, kukaanga na maduka makubwa.", "steak"),
    MeatCatalogEntry("topside", "Topside", "Topside", "Beef Cuts", "Vipande vya Ng'ombe", "Lean hindquarter beef suited for stewing, slicing, and bulk catering.", "Nyama kavu ya paja inayofaa kwa mchuzi, vipande na upishi wa wingi.", "steak"),
    MeatCatalogEntry("round", "Round", "Round", "Beef Cuts", "Vipande vya Ng'ombe", "Versatile lean cut for daily butchery retail, roasts, and slow cooking.", "Nyama inayofaa kwa bucha za rejareja na kupika polepole.", "steak"),
    MeatCatalogEntry("chuck", "Chuck", "Chuck", "Beef Cuts", "Vipande vya Ng'ombe", "Flavorful shoulder cut well-suited for stews, curries, and minced meat.", "Kipande chenye ladha ya bega kinachofaa kwa mchuzi na nyama ya kusaga.", "brisket_ribs"),
    MeatCatalogEntry("brisket", "Brisket", "Brisket", "Ribs & Slow Cook", "Mbavu & Mchuzi", "Traditional brisket cut popular for slow cooking, nyama choma, and soups.", "Brisket inayopendwa kwa supu, kupika polepole na nyama choma.", "brisket_ribs"),
    MeatCatalogEntry("ribs", "Beef Ribs", "Mbavu za Ng'ombe", "Ribs & Slow Cook", "Mbavu & Mchuzi", "Meaty bone-in ribs for roasting, grilling, restaurants, and events.", "Mbavu zenye nyama nyingi kwa kuchoma, migahawa na sherehe.", "brisket_ribs"),
    MeatCatalogEntry("minced", "Minced Beef", "Nyama ya Kusaga", "Ground & Offal", "Kusaga & Matumbo", "Freshly ground beef prepared on order for homes, cafes, and caterers.", "Nyama safi iliyosagwa kwa oda za nyumbani, migahawa na upishi.", "minced_offal"),
    MeatCatalogEntry("liver", "Liver", "Ini", "Ground & Offal", "Kusaga & Matumbo", "Fresh inspected beef liver supplied whole or sliced in kg.", "Ini safi la ng'ombe lililokaguliwa, linapatikana kwa kilo.", "minced_offal"),
    MeatCatalogEntry("kidney", "Kidney", "Figo", "Ground & Offal", "Kusaga & Matumbo", "Cleaned beef kidney available for daily retail and restaurant orders.", "Figo safi ya ng'ombe kwa oda za rejareja na migahawa.", "minced_offal"),
    MeatCatalogEntry("heart", "Heart", "Moyo", "Ground & Offal", "Kusaga & Matumbo", "Nutrient-rich beef heart suited for stews, roasting, and trading.", "Moyo wa ng'ombe unaofaa kwa mchuzi, kuchoma na biashara.", "minced_offal"),
    MeatCatalogEntry("tripe", "Tripe", "Utumbo", "Ground & Offal", "Kusaga & Matumbo", "Thoroughly cleaned tripe prepared for traditional dishes and hotels.", "Utumbo uliosafishwa vizuri kwa mapishi ya asili na hoteli.", "minced_offal"),
    MeatCatalogEntry("tongue", "Tongue", "Ulimi", "Ground & Offal", "Kusaga & Matumbo", "Inspected beef tongue supplied fresh for hotels and home cooking.", "Ulimi wa ng'ombe uliokaguliwa kwa hoteli na matumizi ya nyumbani.", "minced_offal"),
    MeatCatalogEntry("bones", "Soup Bones", "Mifupa ya Supu", "Ribs & Slow Cook", "Mbavu & Mchuzi", "Fresh beef soup bones for broth, restaurants, and household orders.", "Mifupa safi ya supu kwa migahawa na matumizi ya nyumbani.", "brisket_ribs"),
    MeatCatalogEntry("beef_intestine", "Beef Intestine", "Utumbo wa Ng'ombe", "Ground & Offal", "Kusaga & Matumbo", "Freshly cleaned and inspected beef intestine (utumbo wa ng'ombe), ideal for traditional stews, restaurants, and daily butchery retail.", "Utumbo safi wa ng'ombe uliosafishwa na kukaguliwa, bora kwa mchuzi wa asili, migahawa na bucha.", "beef_intestine"),
    MeatCatalogEntry("beef_nundu", "NUNDU – Beef Nundu", "Nundu ya Ng'ombe", "Specialty Cuts", "Vipande Maalum", "Richly marbled beef hump fat deposit (nundu) prized for nyama choma, grilling, pilau, and slow-cooked dishes.", "Nundu ya ng'ombe yenye mafuta mazuri na ladha tele, bora kwa nyama choma, pilau na kupika polepole.", "beef_nundu"),
    MeatCatalogEntry("beef_leg", "Beef Leg", "Mguu wa Ng'ombe", "Specialty Cuts", "Vipande Maalum", "Cleanly cut beef leg (mguu wa ng'ombe) rich in marrow and collagen for kongoro, hearty soups, hotels, and catering.", "Mguu wa ng'ombe uliokatwa vizuri wenye uboho na ladha nzito kwa kongoro, supu na hoteli.", "beef_leg"),
    MeatCatalogEntry("lamb_tail", "Lamb Tail", "Mkia wa Kondoo", "Specialty Cuts", "Vipande Maalum", "Fresh trimmed lamb tail (mkia wa kondoo) prized for roasting, nyama choma basting, rice dishes, and specialty grilling.", "Mkia wa kondoo uliotengenezwa vizuri, bora kwa kuchoma, nyama choma, biriani na mapishi maalum.", "lamb_tail")
)

private data class EstimateItem(
    val id: Long,
    val name: String,
    val kg: Double,
    val pricePerKg: Long
) {
    val lineTotal: Long get() = (kg * pricePerKg).toLong()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestCatalogScreen(
    lang: String,
    onToggleLang: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val s = remember(lang) { AppStrings(lang) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCalcCut by remember { mutableStateOf(dalkashCatalogGuide.first()) }
    val estimateItems = remember { mutableStateListOf<EstimateItem>() }
    var nextItemId by remember { mutableStateOf(1L) }
    var savedOrders by remember { mutableStateOf(GuestReorderStore.loadAll(context)) }
    var pendingRestoreOrder by remember { mutableStateOf<GuestSavedOrder?>(null) }
    var savedBuyers by remember { mutableStateOf(LocalCustomerDirectoryStore.loadAll(context)) }
    var pendingSelectedBuyer by remember { mutableStateOf<CustomerDirectoryEntry?>(null) }

    fun restoreSavedOrder(order: GuestSavedOrder) {
        estimateItems.clear()
        order.lines.forEach { line ->
            estimateItems.add(EstimateItem(nextItemId++, line.name, line.kg, line.pricePerKg))
        }
        pendingRestoreOrder = order
        selectedTab = 1
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "DALKASH",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (s.isSw) "Mwongozo wa Bidhaa (Bila Kuingia)" else "Product & Order Guide (Offline)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("guest_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (s.isSw) "Rudi" else "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onToggleLang,
                        modifier = Modifier.testTag("guest_lang_toggle")
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (s.isSw) "EN" else "SW", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CrimsonPrimary,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null) },
                    label = { Text(if (s.isSw) "Bidhaa" else "Cuts") },
                    modifier = Modifier.testTag("guest_tab_cuts")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                    label = {
                        val base = if (s.isSw) "Kikapu" else "Cart"
                        Text(if (estimateItems.isEmpty()) base else "$base (${estimateItems.size})")
                    },
                    modifier = Modifier.testTag("guest_tab_calculator")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                    label = { Text(if (s.isSw) "Mikoa" else "Delivery") },
                    modifier = Modifier.testTag("guest_tab_delivery")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    label = { Text(if (s.isSw) "Malipo" else "Payments", maxLines = 1) },
                    modifier = Modifier.testTag("guest_tab_payments")
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                    label = { Text(if (s.isSw) "Ripoti" else "Reports", maxLines = 1) },
                    modifier = Modifier.testTag("guest_tab_reports")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                when (selectedTab) {
                    0 -> GuestCutsTab(
                        s = s,
                        savedOrders = savedOrders,
                        onReorder = ::restoreSavedOrder,
                        onDeleteSaved = { order ->
                            savedOrders = GuestReorderStore.delete(context, order.id)
                        },
                        onEstimateCut = { entry ->
                            selectedCalcCut = entry
                            selectedTab = 1
                        }
                    )
                    1 -> GuestCalculatorTab(
                        s = s,
                        selectedCut = selectedCalcCut,
                        onSelectCut = { selectedCalcCut = it },
                        items = estimateItems,
                        savedOrders = savedOrders,
                        restoredOrder = pendingRestoreOrder,
                        onConsumeRestoredOrder = { pendingRestoreOrder = null },
                        savedBuyers = savedBuyers,
                        selectedBuyer = pendingSelectedBuyer,
                        onConsumeSelectedBuyer = { pendingSelectedBuyer = null },
                        onOrderSaved = { order ->
                            savedOrders = GuestReorderStore.save(context, order)
                        },
                        onReorder = ::restoreSavedOrder,
                        onDeleteSaved = { order ->
                            savedOrders = GuestReorderStore.delete(context, order.id)
                        },
                        onAddItem = { name, kg, price ->
                            estimateItems.add(EstimateItem(nextItemId++, name, kg, price))
                        },
                        onRemoveItem = { id -> estimateItems.removeAll { it.id == id } },
                        onClearAll = { estimateItems.clear() }
                    )
                    2 -> GuestDeliveryTab(
                        s = s,
                        savedBuyers = savedBuyers,
                        onSaveBuyer = { entry ->
                            savedBuyers = LocalCustomerDirectoryStore.upsert(context, entry)
                        },
                        onDeleteBuyer = { id ->
                            savedBuyers = LocalCustomerDirectoryStore.delete(context, id)
                        },
                        onUseBuyerForOrder = { buyer ->
                            pendingSelectedBuyer = buyer
                            selectedTab = 1
                        }
                    )
                    3 -> GuestPaymentsInfoTab(s = s)
                    else -> GuestReportsTab(s = s, savedOrders = savedOrders)
                }
            }
        }
    }
}

@Composable
private fun GuestReportsTab(
    s: AppStrings,
    savedOrders: List<GuestSavedOrder>
) {
    val salesRecords = remember(savedOrders) {
        savedOrders.mapIndexed { idx, order -> order.toSalesRecordInput(idx) }
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (s.isSw) {
                        "Ripoti za siku, wiki, mwezi na mwaka zinatokana na oda ulizohifadhi au kutuma kwa WhatsApp kwenye simu hii. Unaweza kuzihamisha kama PDF au Excel."
                    } else {
                        "Daily, weekly, monthly, and annual sales reports are calculated from your saved/shared orders on this device, with instant PDF and Excel exports."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        item {
            SalesReportDashboardCard(
                records = salesRecords,
                isSw = s.isSw,
                sourceLabelEn = "Saved Device Orders (Offline)",
                sourceLabelSw = "Oda Zilizohifadhiwa Kwenye Simu",
                testTagPrefix = "guest_sales_report",
                onSaveSnapshot = null
            )
        }
    }
}

@Composable
private fun GuestCutsTab(
    s: AppStrings,
    savedOrders: List<GuestSavedOrder>,
    onReorder: (GuestSavedOrder) -> Unit,
    onDeleteSaved: (GuestSavedOrder) -> Unit,
    onEstimateCut: (MeatCatalogEntry) -> Unit
) {
    val groups = remember(s.isSw) {
        listOf(if (s.isSw) "Zote" else "All") + dalkashCatalogGuide.map {
            if (s.isSw) it.groupSw else it.groupEn
        }.distinct()
    }
    var selectedGroup by remember(s.isSw) { mutableStateOf(groups.first()) }
    val filtered = remember(selectedGroup, s.isSw) {
        if (selectedGroup == groups.first()) dalkashCatalogGuide
        else dalkashCatalogGuide.filter { (if (s.isSw) it.groupSw else it.groupEn) == selectedGroup }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (s.isSw) {
                        "Hii ni orodha ya aina za nyama zinazotolewa na Dalkash Meat Supply. Ingia kwenye akaunti iliyounganishwa na Firebase kuona bei za moja kwa moja, stoo ya sasa, na kutuma oda."
                    } else {
                        "Browse the meat cuts supplied by Dalkash Meat Supply. Live TZS pricing, available stock (kg), and online order submission require a Firebase-configured sign-in."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (savedOrders.isNotEmpty()) {
            item {
                GuestQuickReorderSection(
                    savedOrders = savedOrders,
                    isSw = s.isSw,
                    showEmptyHint = false,
                    onReorder = onReorder,
                    onDelete = onDeleteSaved
                )
            }
        }

        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                groups.forEach { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { selectedGroup = group },
                        label = { Text(group) },
                        modifier = Modifier.testTag("guest_filter_${group.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductPhoto(
                        imageKey = entry.imageKey,
                        contentDescription = if (s.isSw) entry.nameSw else entry.nameEn,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (s.isSw) entry.groupSw else entry.groupEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (s.isSw) entry.nameSw else entry.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (s.isSw) entry.descSw else entry.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        AssistChip(
                            onClick = { onEstimateCut(entry) },
                            label = {
                                Text(if (s.isSw) "Kokotoa Gharama (TZS)" else "Estimate Cost (TZS)")
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("estimate_cut_${entry.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestCalculatorTab(
    s: AppStrings,
    selectedCut: MeatCatalogEntry,
    onSelectCut: (MeatCatalogEntry) -> Unit,
    items: List<EstimateItem>,
    savedOrders: List<GuestSavedOrder>,
    restoredOrder: GuestSavedOrder?,
    onConsumeRestoredOrder: () -> Unit,
    savedBuyers: List<CustomerDirectoryEntry>,
    selectedBuyer: CustomerDirectoryEntry?,
    onConsumeSelectedBuyer: () -> Unit,
    onOrderSaved: (GuestSavedOrder) -> Unit,
    onReorder: (GuestSavedOrder) -> Unit,
    onDeleteSaved: (GuestSavedOrder) -> Unit,
    onAddItem: (String, Double, Long) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var kgText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GuestQuickReorderSection(
                savedOrders = savedOrders,
                isSw = s.isSw,
                showEmptyHint = true,
                onReorder = onReorder,
                onDelete = onDeleteSaved
            )
        }
        item {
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
                    Text(
                        text = if (s.isSw) "Kikokotoo cha Oda (TZS)" else "Order Cost Estimator (TZS)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (s.isSw) {
                            "Weka kilo na bei kwa kilo uliyokubaliana ili kukokotoa jumla ya oda bila mtandao."
                        } else {
                            "Enter your desired weight (kg) and your quoted price per kg to compute an accurate TZS estimate offline."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = if (s.isSw) selectedCut.nameSw else selectedCut.nameEn,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (s.isSw) "Aina ya Nyama" else "Meat Cut") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("calc_cut_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            dalkashCatalogGuide.forEach { entry ->
                                DropdownMenuItem(
                                    text = { Text(if (s.isSw) entry.nameSw else entry.nameEn) },
                                    onClick = {
                                        onSelectCut(entry)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kgText,
                            onValueChange = { kgText = it },
                            label = { Text(if (s.isSw) "Kilo (kg)" else "Quantity (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_kg_input")
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (s.isSw) "Bei / kg (TZS)" else "Price / kg (TZS)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_price_input")
                        )
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val kg = kgText.toDoubleOrNull()
                            val price = priceText.toLongOrNull()
                            when {
                                kg == null || kg <= 0.0 -> {
                                    errorText = if (s.isSw) "Weka kilo sahihi zaidi ya 0." else "Enter a valid quantity greater than 0 kg."
                                }
                                price == null || price <= 0L -> {
                                    errorText = if (s.isSw) "Weka bei kwa kilo (TZS)." else "Enter a quoted price per kg in TZS."
                                }
                                else -> {
                                    errorText = null
                                    onAddItem(if (s.isSw) selectedCut.nameSw else selectedCut.nameEn, kg, price)
                                    kgText = ""
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("calc_add_item_button")
                    ) {
                        Text(if (s.isSw) "Ongeza kwenye Hesabu" else "Add to Estimate")
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (s.isSw) "Orodha ya Hesabu" else "Estimate Summary",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("calc_clear_button")
                    ) {
                        Text(if (s.isSw) "Futa Zote" else "Clear All")
                    }
                }
            }

            items(items, key = { it.id }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRemoveItem(item.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${formatKg(item.kg)} × ${formatTzs(item.pricePerKg)}/kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatTzs(item.lineTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                GuestCheckoutSection(
                    s = s,
                    items = items.map { GuestOrderLine(it.id, it.name, it.kg, it.pricePerKg) },
                    restoredOrder = restoredOrder,
                    onConsumeRestoredOrder = onConsumeRestoredOrder,
                    savedBuyers = savedBuyers,
                    selectedBuyer = selectedBuyer,
                    onConsumeSelectedBuyer = onConsumeSelectedBuyer,
                    onOrderSaved = onOrderSaved
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GuestDeliveryTab(
    s: AppStrings,
    savedBuyers: List<CustomerDirectoryEntry>,
    onSaveBuyer: (CustomerDirectoryEntry) -> Unit,
    onDeleteBuyer: (String) -> Unit,
    onUseBuyerForOrder: (CustomerDirectoryEntry) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Buyer Directory, 1 = Rates & Coverage
    var expanded by remember { mutableStateOf(false) }
    var selectedRegion by remember { mutableStateOf("Dar es Salaam") }
    var selectedDarDistrict by remember { mutableStateOf("Ilala") }
    var selectedDarArea by remember {
        mutableStateOf(TanzaniaData.areasForDarDistrict("Ilala").firstOrNull().orEmpty())
    }
    var phoneInput by remember { mutableStateOf("") }
    val normalized = remember(phoneInput) { TanzaniaData.normalizeTzPhone(phoneInput) }
    val phoneValid = remember(phoneInput) { TanzaniaData.isValidTzPhone(phoneInput) }
    val districts = remember(selectedRegion) { TanzaniaData.districtsFor(selectedRegion) }

    var searchQuery by remember { mutableStateOf("") }
    var wholesaleOnly by remember { mutableStateOf(false) }
    var districtFilter by remember { mutableStateOf(CustomerDirectoryEngine.DISTRICT_ALL) }
    var categoryFilter by remember { mutableStateOf<CustomerCategory?>(null) }
    var showAddBuyer by remember { mutableStateOf(false) }
    var editingBuyer by remember { mutableStateOf<CustomerDirectoryEntry?>(null) }
    var deletingBuyer by remember { mutableStateOf<CustomerDirectoryEntry?>(null) }

    val summary = remember(savedBuyers) { CustomerDirectoryEngine.summarize(savedBuyers) }
    val filteredBuyers = remember(savedBuyers, searchQuery, wholesaleOnly, districtFilter, categoryFilter) {
        CustomerDirectoryEngine.filter(
            entries = savedBuyers,
            query = searchQuery,
            wholesaleOnly = wholesaleOnly,
            districtFilter = districtFilter,
            categoryFilter = categoryFilter
        )
    }
    val hasActiveFilters = searchQuery.isNotBlank() || wholesaleOnly ||
        districtFilter != CustomerDirectoryEngine.DISTRICT_ALL || categoryFilter != null

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("guest_delivery_subtab_buyers")
                ) {
                    val label = if (s.isSw) "Wateja" else "Buyers"
                    Text(if (savedBuyers.isEmpty()) label else "$label (${savedBuyers.size})", maxLines = 1)
                }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("guest_delivery_subtab_rates")
                ) {
                    Text(if (s.isSw) "Viwango & Mikoa" else "Rates & Map", maxLines = 1)
                }
            }
        }

        if (subTab == 0) {
            item {
                CustomerDirectoryHeaderCard(
                    summary = summary,
                    filteredEntries = filteredBuyers,
                    showOutstandingBalance = false,
                    isSw = s.isSw,
                    testTagPrefix = "guest_dir",
                    onAddClick = { showAddBuyer = true },
                    onDistrictShortcut = { d ->
                        districtFilter = if (districtFilter.equals(d, ignoreCase = true)) {
                            CustomerDirectoryEngine.DISTRICT_ALL
                        } else d
                    }
                )
            }
            item {
                CustomerDirectoryFilterBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    wholesaleOnly = wholesaleOnly,
                    onToggleWholesaleOnly = { wholesaleOnly = !wholesaleOnly },
                    districtFilter = districtFilter,
                    onDistrictFilterChange = { districtFilter = it },
                    categoryFilter = categoryFilter,
                    onCategoryFilterChange = { categoryFilter = it },
                    isSw = s.isSw,
                    testTagPrefix = "guest_dir"
                )
            }
            if (filteredBuyers.isEmpty()) {
                item {
                    BuyerDirectoryEmptyState(
                        hasActiveFilters = hasActiveFilters,
                        isSw = s.isSw,
                        onClearFilters = {
                            searchQuery = ""
                            wholesaleOnly = false
                            districtFilter = CustomerDirectoryEngine.DISTRICT_ALL
                            categoryFilter = null
                        },
                        onAddFirst = { showAddBuyer = true }
                    )
                }
            } else {
                items(filteredBuyers, key = { it.id }) { entry ->
                    BuyerDirectoryCard(
                        entry = entry,
                        isSw = s.isSw,
                        canEdit = true,
                        canDelete = true,
                        testTagPrefix = "guest_dir",
                        onEdit = { editingBuyer = entry },
                        onDelete = { deletingBuyer = entry },
                        onSelectForOrder = { onUseBuyerForOrder(entry) }
                    )
                }
            }
        } else {
            if (selectedRegion == "Dar es Salaam") {
                item {
                    DarDistrictRateTableCard(
                        selectedDistrict = selectedDarDistrict,
                        selectedArea = selectedDarArea,
                        isSw = s.isSw,
                        onSelectDistrict = { newDistrict ->
                            selectedDarDistrict = newDistrict
                            selectedDarArea = TanzaniaData.areasForDarDistrict(newDistrict).firstOrNull().orEmpty()
                        },
                        onSelectArea = { selectedDarArea = it }
                    )
                }
            }

        item {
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
                    Text(
                        text = if (s.isSw) "Mikoa & Wilaya za Usafirishaji" else "Tanzania Delivery Coverage",
                        style = MaterialTheme.typography.titleMedium
                    )
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedRegion,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (s.isSw) "Chagua Mkoa" else "Select Region") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("guest_region_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            TanzaniaData.regions.forEach { region ->
                                DropdownMenuItem(
                                    text = { Text(region) },
                                    onClick = {
                                        selectedRegion = region
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = if (s.isSw) "Wilaya zinazohudumiwa:" else "Covered districts:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        districts.forEach { district ->
                            val isDarRegion = selectedRegion == "Dar es Salaam"
                            val districtRate = if (isDarRegion) TanzaniaData.rateForDarDistrict(district) else null
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = if (isDarRegion) {
                                    Modifier.clickable {
                                        selectedDarDistrict = district
                                        selectedDarArea = TanzaniaData.areasForDarDistrict(district).firstOrNull().orEmpty()
                                    }
                                } else Modifier
                            ) {
                                Text(
                                    text = if (districtRate != null) {
                                        "$district • ${formatTzs(districtRate.baseFeeTzs)}"
                                    } else district,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    if (selectedRegion != "Dar es Salaam") {
                        Text(
                            text = if (s.isSw) {
                                "Gharama ya usafiri wa mikoani: ${formatTzs(TanzaniaData.deliveryFeeTzs(selectedRegion, districts.firstOrNull().orEmpty()))}"
                            } else {
                                "Estimated regional dispatch fee: ${formatTzs(TanzaniaData.deliveryFeeTzs(selectedRegion, districts.firstOrNull().orEmpty()))}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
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
                        text = if (s.isSw) "Hakiki Namba ya Simu (+255)" else "Tanzania Phone Formatter (+255)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text(if (s.isSw) "Mfano: 0712345678 au +255..." else "e.g. 0712345678 or +255...") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_phone_input")
                    )
                    if (phoneInput.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (phoneValid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (phoneValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (phoneValid) {
                                    (if (s.isSw) "Namba sahihi: " else "Valid Tanzania number: ") + normalized
                                } else {
                                    if (s.isSw) "Weka namba sahihi ya simu ya Tanzania (+255 6/7XXXXXXXX)." else "Enter a valid Tanzania mobile number (+255 6/7XXXXXXXX)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (phoneValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showAddBuyer) {
        AddEditBuyerDialog(
            strings = s,
            existing = null,
            onDismiss = { showAddBuyer = false }
        ) { name, biz, phone, wa, reg, dist, street, cat ->
            onSaveBuyer(
                CustomerDirectoryEntry(
                    id = "local_buyer_${System.currentTimeMillis()}",
                    fullName = name,
                    businessName = biz,
                    phone = phone,
                    whatsapp = wa,
                    region = reg,
                    district = dist,
                    streetAddress = street,
                    category = cat.name,
                    isCloudBacked = false
                )
            )
            showAddBuyer = false
        }
    }
    editingBuyer?.let { target ->
        AddEditBuyerDialog(
            strings = s,
            existing = target,
            onDismiss = { editingBuyer = null }
        ) { name, biz, phone, wa, reg, dist, street, cat ->
            onSaveBuyer(
                target.copy(
                    fullName = name,
                    businessName = biz,
                    phone = phone,
                    whatsapp = wa,
                    region = reg,
                    district = dist,
                    streetAddress = street,
                    category = cat.name
                )
            )
            editingBuyer = null
        }
    }
    deletingBuyer?.let { target ->
        ConfirmDeleteBuyerDialog(
            entry = target,
            isSw = s.isSw,
            onDismiss = { deletingBuyer = null },
            onConfirm = {
                onDeleteBuyer(target.id)
                deletingBuyer = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuestPaymentsInfoTab(s: AppStrings) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (s.isSw) "Njia za Malipo Zinazokubaliwa" else "Accepted Payment Methods",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (s.isSw) method.labelSw else method.labelEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = s.paymentNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (s.isSw) "Makundi ya Wateja" else "Customer Categories Served",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomerCategory.entries.forEach { category ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (s.isSw) category.labelSw else category.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            MobileMoneyTrackerSection(
                availableOrderRefs = emptyList(),
                isSw = s.isSw,
                testTagPrefix = "guest_mm_tracker"
            )
        }
    }
}
