package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.R
import com.example.data.AppNotification
import com.example.data.DalkashOpsRepository
import com.example.data.DalkashRepository
import com.example.data.formatDateTime
import com.example.data.signOut
import com.example.ui.state.DalkashViewModel
import com.example.ui.state.PortalMode
import com.example.ui.theme.CrimsonPrimary
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(val icon: ImageVector) {
    SHOP(Icons.Default.Storefront),
    CART(Icons.Default.ShoppingCart),
    MY_ORDERS(Icons.Default.ReceiptLong),
    DASHBOARD(Icons.Default.Dashboard),
    PRODUCTS(Icons.Default.Inventory2),
    ORDERS(Icons.Default.ReceiptLong),
    STOCK_EXP(Icons.Default.Warehouse),
    MORE(Icons.Default.MoreHoriz),
    CUSTOMERS_PAY(Icons.Default.Groups),
    DELIVERIES(Icons.Default.LocalShipping),
    REPORTS_STAFF(Icons.Default.Analytics)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(currentUserId: String) {
    val vm: DalkashViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val core = DalkashRepository(db)
                val ops = DalkashOpsRepository(core)
                DalkashViewModel(core, ops, currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val strings by vm.strings.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val role by vm.userRole.collectAsStateWithLifecycle()
    val portalMode by vm.portalMode.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val priceTier by vm.priceTier.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lastOrder by vm.lastSubmittedOrder.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()

    val productsState by vm.productsState.collectAsStateWithLifecycle()
    val priceHistoryState by vm.priceHistoryState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val customersState by vm.customersState.collectAsStateWithLifecycle()
    val paymentsState by vm.paymentsState.collectAsStateWithLifecycle()
    val deliveriesState by vm.deliveriesState.collectAsStateWithLifecycle()
    val inventoryState by vm.inventoryState.collectAsStateWithLifecycle()
    val movementsState by vm.movementsState.collectAsStateWithLifecycle()
    val driversState by vm.driversState.collectAsStateWithLifecycle()
    val vehiclesState by vm.vehiclesState.collectAsStateWithLifecycle()
    val expensesState by vm.expensesState.collectAsStateWithLifecycle()
    val usersState by vm.usersState.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(productsState, role, strings.isSw) {
        if (role.isStaffRole()) {
            val liveProducts = (productsState as? com.example.data.UiState.Success)?.data.orEmpty()
            if (liveProducts.isNotEmpty()) {
                com.example.data.LowStockNotifier.maybeNotifyLowStock(
                    context = context,
                    products = liveProducts,
                    isSw = strings.isSw,
                    force = false
                )
            }
        }
    }

    var activeTab by remember(portalMode) {
        mutableStateOf(if (portalMode == PortalMode.ADMIN) AppTab.DASHBOARD else AppTab.SHOP)
    }
    var showNotifications by remember { mutableStateOf(false) }

    val homeTab = if (portalMode == PortalMode.ADMIN) AppTab.DASHBOARD else AppTab.SHOP
    BackHandler(enabled = activeTab != homeTab) {
        activeTab = when (activeTab) {
            AppTab.CUSTOMERS_PAY, AppTab.DELIVERIES, AppTab.REPORTS_STAFF -> AppTab.MORE
            else -> homeTab
        }
    }

    val navItems = if (portalMode == PortalMode.ADMIN) {
        listOf(
            AppTab.DASHBOARD to strings.navDashboard,
            AppTab.PRODUCTS to strings.navProducts,
            AppTab.ORDERS to strings.navOrders,
            AppTab.STOCK_EXP to strings.navStock,
            AppTab.MORE to strings.navMore
        )
    } else {
        listOf(
            AppTab.SHOP to strings.navShop,
            AppTab.CART to strings.navCart,
            AppTab.MY_ORDERS to strings.navMyOrders
        )
    }

    val unreadCount = notifications.count { !it.readFlag }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CrimsonPrimary,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Column {
                                Text(
                                    "DALKASH MEAT",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (portalMode == PortalMode.ADMIN) role.labelEn else strings.customerPortal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        },
                        actions = {
                            if (role.isStaffRole()) {
                                IconButton(
                                    onClick = {
                                        vm.setPortalMode(if (portalMode == PortalMode.ADMIN) PortalMode.CUSTOMER else PortalMode.ADMIN)
                                    },
                                    modifier = Modifier.testTag("switch_portal_button")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Portal")
                                }
                            }
                            TextButton(
                                onClick = { vm.toggleLanguage() },
                                modifier = Modifier.testTag("language_toggle_button")
                            ) {
                                Icon(Icons.Default.Language, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.switchLanguage, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { showNotifications = true },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(badge = { if (unreadCount > 0) Badge { Text(unreadCount.coerceAtMost(99).toString()) } }) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                }
                            }
                            IconButton(
                                onClick = { signOut(credentialManager, scope) },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut)
                            }
                        }
                    )
                    if (busy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        navItems.forEach { (tab, label) ->
                            val selected = activeTab == tab || (tab == AppTab.MORE && activeTab in listOf(AppTab.CUSTOMERS_PAY, AppTab.DELIVERIES, AppTab.REPORTS_STAFF))
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == AppTab.CART && cart.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text(cart.size.toString()) } }) {
                                            Icon(tab.icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.height(8.dp))
                        navItems.forEach { (tab, label) ->
                            val selected = activeTab == tab || (tab == AppTab.MORE && activeTab in listOf(AppTab.CUSTOMERS_PAY, AppTab.DELIVERIES, AppTab.REPORTS_STAFF))
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == AppTab.CART && cart.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text(cart.size.toString()) } }) {
                                            Icon(tab.icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        AppTab.SHOP -> CustomerShopScreen(
                            productsState = productsState,
                            priceTier = priceTier,
                            isStaff = role.isStaffRole(),
                            strings = strings,
                            onPriceTierChange = vm::setPriceTier,
                            onAddToCart = vm::addToCart,
                            onLoadDemoCatalog = vm::loadDemoCatalog,
                            ordersState = ordersState,
                            onReorder = { order -> vm.reorderFromOrder(order) { activeTab = AppTab.CART } }
                        )
                        AppTab.CART -> CustomerCartScreen(
                            cart = cart,
                            priceTier = priceTier,
                            profile = profile,
                            busy = busy,
                            lastOrder = lastOrder,
                            strings = strings,
                            onUpdateKg = vm::updateCartQuantity,
                            onRemove = vm::removeFromCart,
                            onSubmitOrder = vm::submitOrder,
                            onClearLastOrder = vm::clearLastOrder,
                            onGoToOrders = { activeTab = AppTab.MY_ORDERS },
                            onBrowseShop = { activeTab = AppTab.SHOP }
                        )
                        AppTab.MY_ORDERS -> CustomerOrdersScreen(
                            ordersState = ordersState,
                            strings = strings,
                            onLoadItems = vm::loadOrderItems,
                            onSubmitPaymentRef = vm::submitPayment,
                            onCancelOrder = vm::cancelOrder,
                            onReorder = { order -> vm.reorderFromOrder(order) { activeTab = AppTab.CART } }
                        )
                        AppTab.DASHBOARD -> AdminDashboardScreen(
                            productsState = productsState,
                            ordersState = ordersState,
                            customersState = customersState,
                            expensesState = expensesState,
                            strings = strings,
                            onNavigateProducts = { activeTab = AppTab.PRODUCTS },
                            onNavigateOrders = { activeTab = AppTab.ORDERS },
                            onLoadDemoCatalog = vm::loadDemoCatalog
                        )
                        AppTab.PRODUCTS -> ProductsPricesScreen(
                            productsState = productsState,
                            priceHistoryState = priceHistoryState,
                            strings = strings,
                            onAddProduct = vm::addProduct,
                            onUpdateProduct = vm::updateProduct,
                            onUpdatePrices = vm::updatePrices,
                            onLoadDemoCatalog = vm::loadDemoCatalog,
                            onAddAdditionalFour = vm::addAdditionalFourProducts
                        )
                        AppTab.ORDERS -> OrdersManagementScreen(
                            ordersState = ordersState,
                            driversState = driversState,
                            vehiclesState = vehiclesState,
                            strings = strings,
                            onLoadItems = vm::loadOrderItems,
                            onUpdateStatus = vm::updateOrderStatus,
                            onAssignDelivery = vm::assignDelivery
                        )
                        AppTab.STOCK_EXP -> InventoryExpensesScreen(
                            productsState = productsState,
                            inventoryState = inventoryState,
                            movementsState = movementsState,
                            expensesState = expensesState,
                            ordersState = ordersState,
                            strings = strings,
                            onRecordMovement = vm::recordStockMovement,
                            onRecordExpense = vm::recordExpense,
                            onShowMessage = vm::showMessage
                        )
                        AppTab.MORE -> AdminMoreHubScreen(
                            strings = strings,
                            profileName = profile?.fullName.orEmpty(),
                            roleLabel = if (strings.isSw) role.labelSw else role.labelEn,
                            onOpenCustomersPayments = { activeTab = AppTab.CUSTOMERS_PAY },
                            onOpenDeliveries = { activeTab = AppTab.DELIVERIES },
                            onOpenReportsStaff = { activeTab = AppTab.REPORTS_STAFF },
                            onSwitchToCustomerShop = { vm.setPortalMode(PortalMode.CUSTOMER) }
                        )
                        AppTab.CUSTOMERS_PAY -> CustomersPaymentsScreen(
                            customersState = customersState,
                            paymentsState = paymentsState,
                            ordersState = ordersState,
                            currentRole = role,
                            strings = strings,
                            onRegisterCustomer = vm::registerCustomer,
                            onUpdateCustomer = vm::updateCustomer,
                            onDeleteCustomer = vm::deleteCustomer,
                            onRecordPayment = vm::submitPayment,
                            onVerifyPayment = vm::verifyPayment
                        )
                        AppTab.DELIVERIES -> DeliveriesFleetScreen(
                            deliveriesState = deliveriesState,
                            driversState = driversState,
                            vehiclesState = vehiclesState,
                            strings = strings,
                            onAddDriver = vm::addDriver,
                            onAddVehicle = vm::addVehicle,
                            onUpdateDeliveryProof = vm::updateDeliveryProof
                        )
                        AppTab.REPORTS_STAFF -> ReportsStaffScreen(
                            productsState = productsState,
                            ordersState = ordersState,
                            customersState = customersState,
                            paymentsState = paymentsState,
                            deliveriesState = deliveriesState,
                            expensesState = expensesState,
                            usersState = usersState,
                            auditLogsState = auditLogsState,
                            currentRole = role,
                            strings = strings,
                            onUpdateUserRole = vm::updateUserRole,
                            onSaveReportSnapshot = vm::saveReportSnapshot
                        )
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onMarkRead = vm::markNotificationRead,
            onDismiss = { showNotifications = false }
        )
    }
}

@Composable
private fun AdminMoreHubScreen(
    strings: com.example.data.AppStrings,
    profileName: String,
    roleLabel: String,
    onOpenCustomersPayments: () -> Unit,
    onOpenDeliveries: () -> Unit,
    onOpenReportsStaff: () -> Unit,
    onSwitchToCustomerShop: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(if (strings.isSw) "Moduli za Usimamizi" else "Operations & Administration")
            Text("$profileName • $roleLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            HubCard(
                icon = Icons.Default.Groups,
                title = if (strings.isSw) "Wateja & Malipo" else "Customers & Payments",
                subtitle = "Directory, statements, M-Pesa/Airtel/Tigo/HaloPesa/Bank/Cash verification",
                onClick = onOpenCustomersPayments
            )
        }
        item {
            HubCard(
                icon = Icons.Default.LocalShipping,
                title = if (strings.isSw) "Usafirishaji & Magari" else "Deliveries, Drivers & Vehicles",
                subtitle = "Dispatch assignments, fleet registry, proof of delivery",
                onClick = onOpenDeliveries
            )
        }
        item {
            HubCard(
                icon = Icons.Default.Analytics,
                title = if (strings.isSw) "Ripoti, Wafanyakazi & Ukaguzi" else "Reports, Exports, Staff & Audit",
                subtitle = "11 PDF/Excel reports, full CSV backup, RBAC roles, audit logs",
                onClick = onOpenReportsStaff
            )
        }
        item {
            HubCard(
                icon = Icons.Default.Storefront,
                title = if (strings.isSw) "Fungua Lango la Mteja" else "Open Customer Ordering Portal",
                subtitle = "Preview the catalog and submit orders directly",
                onClick = onSwitchToCustomerShop
            )
        }
    }
}

@Composable
private fun HubCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notifications (${notifications.size})") },
        text = {
            if (notifications.isEmpty()) {
                Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications.take(25), key = { it.id }) { n ->
                        Surface(
                            color = if (n.readFlag) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().clickable { if (!n.readFlag) onMarkRead(n.id) }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.message, style = MaterialTheme.typography.bodySmall)
                                n.createdAt?.toDate()?.time?.let {
                                    Text(formatDateTime(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
