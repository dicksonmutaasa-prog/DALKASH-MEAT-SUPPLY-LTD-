package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.AppStrings
import com.example.data.AuditLog
import com.example.data.CartLine
import com.example.data.CustomerCategory
import com.example.data.CustomerRecord
import com.example.data.DalkashOpsRepository
import com.example.data.DalkashRepository
import com.example.data.DeliveryRecord
import com.example.data.DeliveryStatus
import com.example.data.DriverRecord
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.InventoryRecord
import com.example.data.MeatOrder
import com.example.data.MeatProduct
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PriceHistory
import com.example.data.ProductStatus
import com.example.data.StockMovement
import com.example.data.StockMovementType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleRecord
import com.example.data.VehicleType
import com.example.data.extractFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PortalMode { CUSTOMER, ADMIN }

@OptIn(ExperimentalCoroutinesApi::class)
class DalkashViewModel(
    val coreRepo: DalkashRepository,
    val opsRepo: DalkashOpsRepository,
    val currentUserId: String
) : ViewModel() {

    private val _lang = MutableStateFlow("en")
    val lang: StateFlow<String> = _lang.asStateFlow()
    val strings: StateFlow<AppStrings> = _lang.map { AppStrings(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppStrings("en"))

    private val _portalMode = MutableStateFlow(PortalMode.CUSTOMER)
    val portalMode: StateFlow<PortalMode> = _portalMode.asStateFlow()

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    val cart: StateFlow<List<CartLine>> = _cart.asStateFlow()

    private val _priceTier = MutableStateFlow("RETAIL")
    val priceTier: StateFlow<String> = _priceTier.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _lastSubmittedOrder = MutableStateFlow<MeatOrder?>(null)
    val lastSubmittedOrder: StateFlow<MeatOrder?> = _lastSubmittedOrder.asStateFlow()

    private var portalInitialized = false

    val profile: StateFlow<UserProfile?> = coreRepo.observeMyProfile(currentUserId)
        .catch { err ->
            unwrapOrThrow(err)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val userRole: StateFlow<UserRole> = profile
        .map { UserRole.fromRaw(it?.role) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserRole.CUSTOMER)

    private val isStaffFlow: Flow<Boolean> = userRole.map { it.isStaffRole() }.distinctUntilChanged()
    private val isAdminFlow: Flow<Boolean> = userRole.map { it.isAdminRole() }.distinctUntilChanged()

    val productsState: StateFlow<UiState<List<MeatProduct>>> = coreRepo.observeProducts()
        .asUiState("Failed to load meat catalog")

    val priceHistoryState: StateFlow<UiState<List<PriceHistory>>> = coreRepo.observePriceHistory()
        .asUiState("Failed to load price history")

    val ordersState: StateFlow<UiState<List<MeatOrder>>> = isStaffFlow
        .flatMapLatest { staff -> coreRepo.observeOrders(currentUserId, staff) }
        .asUiState("Failed to load orders")

    val customersState: StateFlow<UiState<List<CustomerRecord>>> = isStaffFlow
        .flatMapLatest { staff -> opsRepo.observeCustomers(currentUserId, staff) }
        .asUiState("Failed to load customers")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> = isStaffFlow
        .flatMapLatest { staff -> opsRepo.observePayments(currentUserId, staff) }
        .asUiState("Failed to load payments")

    val deliveriesState: StateFlow<UiState<List<DeliveryRecord>>> = isStaffFlow
        .flatMapLatest { staff -> opsRepo.observeDeliveries(currentUserId, staff) }
        .asUiState("Failed to load deliveries")

    val inventoryState: StateFlow<UiState<List<InventoryRecord>>> = isStaffFlow
        .flatMapLatest { staff -> if (staff) opsRepo.observeInventory() else flowOf(emptyList()) }
        .asUiState("Failed to load inventory")

    val movementsState: StateFlow<UiState<List<StockMovement>>> = isStaffFlow
        .flatMapLatest { staff -> if (staff) opsRepo.observeStockMovements() else flowOf(emptyList()) }
        .asUiState("Failed to load stock movements")

    val driversState: StateFlow<UiState<List<DriverRecord>>> = isStaffFlow
        .flatMapLatest { staff -> if (staff) opsRepo.observeDrivers() else flowOf(emptyList()) }
        .asUiState("Failed to load drivers")

    val vehiclesState: StateFlow<UiState<List<VehicleRecord>>> = isStaffFlow
        .flatMapLatest { staff -> if (staff) opsRepo.observeVehicles() else flowOf(emptyList()) }
        .asUiState("Failed to load vehicles")

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> = isStaffFlow
        .flatMapLatest { staff -> if (staff) opsRepo.observeExpenses() else flowOf(emptyList()) }
        .asUiState("Failed to load expenses")

    val usersState: StateFlow<UiState<List<UserProfile>>> = isAdminFlow
        .flatMapLatest { mgr -> opsRepo.observeAllUsers(currentUserId, mgr) }
        .asUiState("Failed to load users")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = isAdminFlow
        .flatMapLatest { admin -> if (admin) opsRepo.observeAuditLogs() else flowOf(emptyList()) }
        .asUiState("Failed to load audit logs")

    val notifications: StateFlow<List<AppNotification>> = isStaffFlow
        .flatMapLatest { staff ->
            if (staff) {
                combine(
                    opsRepo.observeMyNotifications(currentUserId),
                    opsRepo.observeStaffNotifications()
                ) { mine, allStaff ->
                    (mine + allStaff).distinctBy { it.id }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            } else {
                opsRepo.observeMyNotifications(currentUserId)
            }
        }
        .catch { err ->
            unwrapOrThrow(err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            coreRepo.ensureUserProfile(currentUserId).onSuccess { p ->
                _lang.value = if (p.preferredLang == "sw") "sw" else "en"
                if (!portalInitialized) {
                    portalInitialized = true
                    if (UserRole.fromRaw(p.role).isStaffRole()) {
                        _portalMode.value = PortalMode.ADMIN
                    }
                }
            }.onFailure { err ->
                _toast.emit(extractFirestoreMessage(err, "Unable to sync user profile."))
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapOrThrow(error)
                emit(UiState.Error(extractFirestoreMessage(fsErr ?: error, fallbackError)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapOrThrow(error: Throwable): FirebaseFirestoreException? {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return fsErr
    }

    fun toggleLanguage() {
        val next = if (_lang.value == "en") "sw" else "en"
        _lang.value = next
        viewModelScope.launch { coreRepo.updateLanguage(currentUserId, next) }
    }

    fun setPortalMode(mode: PortalMode) {
        if (mode == PortalMode.ADMIN && !userRole.value.isStaffRole()) {
            _toast.tryEmit("Staff role required for Admin Suite.")
            return
        }
        _portalMode.value = mode
    }

    fun setPriceTier(tier: String) {
        _priceTier.value = if (tier == "WHOLESALE") "WHOLESALE" else "RETAIL"
    }

    fun clearLastOrder() {
        _lastSubmittedOrder.value = null
    }

    // ---- Cart ----
    fun addToCart(product: MeatProduct, kg: Double) {
        if (kg <= 0.0) {
            _toast.tryEmit("Enter a quantity greater than 0 kg.")
            return
        }
        if (kg > product.stockKg + 0.001) {
            _toast.tryEmit("Only ${com.example.data.formatKg(product.stockKg)} available for ${product.name}.")
            return
        }
        _cart.update { curr ->
            val idx = curr.indexOfFirst { it.product.id == product.id }
            if (idx >= 0) {
                val updatedKg = (curr[idx].quantityKg + kg).coerceAtMost(product.stockKg)
                curr.toMutableList().apply { set(idx, curr[idx].copy(quantityKg = updatedKg)) }
            } else {
                curr + CartLine(product, kg)
            }
        }
        _toast.tryEmit("Added ${com.example.data.formatKg(kg)} ${product.name} to cart")
    }

    fun updateCartQuantity(productId: String, kg: Double) {
        _cart.update { curr ->
            if (kg <= 0.0) curr.filterNot { it.product.id == productId }
            else curr.map {
                if (it.product.id == productId) it.copy(quantityKg = kg.coerceAtMost(it.product.stockKg)) else it
            }
        }
    }

    fun removeFromCart(productId: String) {
        _cart.update { it.filterNot { line -> line.product.id == productId } }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun reorderFromOrder(order: MeatOrder, onReadyToCart: () -> Unit) = launchBusy {
        val liveProducts = (productsState.value as? UiState.Success)?.data.orEmpty()
        val isSw = _lang.value == "sw"
        if (liveProducts.isEmpty()) {
            _toast.emit(
                if (isSw) "Bidhaa bado zinapakiwa. Tafadhali jaribu tena."
                else "Catalog is still loading. Please try again."
            )
            return@launchBusy
        }
        val orderItems = loadOrderItems(order)
        if (orderItems.isEmpty()) {
            _toast.emit(
                if (isSw) "Hakuna bidhaa zilizopatikana kwenye oda ${order.orderNumber}."
                else "No line items found for order ${order.orderNumber}."
            )
            return@launchBusy
        }

        val targetTier = if (order.priceTier.equals("WHOLESALE", ignoreCase = true)) "WHOLESALE" else "RETAIL"
        _priceTier.value = targetTier

        var addedCount = 0
        var cappedCount = 0
        var skippedCount = 0

        _cart.update { existing ->
            val updated = existing.toMutableList()
            orderItems.forEach { item ->
                val normName = item.productName.trim().lowercase()
                val match = liveProducts.firstOrNull { it.id == item.productId }
                    ?: liveProducts.firstOrNull {
                        it.name.trim().lowercase() == normName ||
                            it.nameSw.trim().lowercase() == normName
                    }
                if (match == null ||
                    match.status == ProductStatus.INACTIVE.name ||
                    match.stockKg <= 0.0
                ) {
                    skippedCount++
                    return@forEach
                }
                val wantedKg = item.quantityKg.coerceAtLeast(0.0)
                if (wantedKg <= 0.0) {
                    skippedCount++
                    return@forEach
                }
                val idx = updated.indexOfFirst { it.product.id == match.id }
                val baseKg = if (idx >= 0) updated[idx].quantityKg else 0.0
                val combinedKg = baseKg + wantedKg
                val finalKg = combinedKg.coerceAtMost(match.stockKg)
                if (finalKg < combinedKg - 0.001) cappedCount++
                if (finalKg <= 0.0) {
                    skippedCount++
                    return@forEach
                }
                if (idx >= 0) {
                    updated[idx] = updated[idx].copy(product = match, quantityKg = finalKg)
                } else {
                    updated.add(CartLine(match, finalKg))
                }
                addedCount++
            }
            updated
        }

        if (addedCount == 0) {
            _toast.emit(
                if (isSw) "Bidhaa za oda ${order.orderNumber} hazipo stoo kwa sasa."
                else "Items from ${order.orderNumber} are currently out of stock or unavailable."
            )
            return@launchBusy
        }

        val notes = buildList {
            if (cappedCount > 0) add(if (isSw) "$cappedCount zimepunguzwa kwa stoo" else "$cappedCount capped to stock")
            if (skippedCount > 0) add(if (isSw) "$skippedCount hazipo" else "$skippedCount unavailable")
        }.joinToString(", ")

        val msg = if (isSw) {
            "Bidhaa $addedCount kutoka ${order.orderNumber} zimewekwa kwenye kikapu" +
                if (notes.isNotBlank()) " ($notes)" else ""
        } else {
            "Added $addedCount item(s) from ${order.orderNumber} to cart" +
                if (notes.isNotBlank()) " ($notes)" else ""
        }
        _toast.emit(msg)
        onReadyToCart()
    }

    // ---- Actions ----
    fun submitOrder(
        customerName: String,
        customerPhone: String,
        category: CustomerCategory,
        fulfillmentType: String,
        region: String,
        district: String,
        streetAddress: String,
        deliveryFeeTzs: Long,
        notes: String
    ) = launchBusy {
        val currentCart = _cart.value
        coreRepo.submitOrder(
            customerName = customerName,
            customerPhone = customerPhone,
            customerCategory = category,
            fulfillmentType = fulfillmentType,
            region = region,
            district = district,
            streetAddress = streetAddress,
            deliveryFeeTzs = deliveryFeeTzs,
            priceTier = _priceTier.value,
            notes = notes,
            cart = currentCart
        ).onSuccess { created ->
            _cart.value = emptyList()
            _lastSubmittedOrder.value = created
            _toast.emit("Order ${created.orderNumber} submitted successfully!")
        }.onFailure { err ->
            _toast.emit(extractFirestoreMessage(err, "Failed to submit order."))
        }
    }

    suspend fun loadOrderItems(order: MeatOrder): List<OrderItem> =
        coreRepo.getOrderItemsOnce(order.id, currentUserId, userRole.value.isStaffRole())

    fun addProduct(
        name: String, nameSw: String, category: String, description: String, imageKey: String,
        wholesalePriceTzs: Long, retailPriceTzs: Long, stockKg: Double, minStockKg: Double
    ) = launchBusy {
        coreRepo.addProduct(name, nameSw, category, description, imageKey, wholesalePriceTzs, retailPriceTzs, stockKg, minStockKg)
            .onSuccess { _toast.emit("Product '$name' registered.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Could not add product.")) }
    }

    fun updateProduct(
        product: MeatProduct, name: String, nameSw: String, category: String,
        description: String, imageKey: String, minStockKg: Double, status: ProductStatus?
    ) = launchBusy {
        coreRepo.updateProduct(product, name, nameSw, category, description, imageKey, minStockKg, status)
            .onSuccess { _toast.emit("Product updated.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Update failed.")) }
    }

    fun updatePrices(product: MeatProduct, wholesale: Long, retail: Long, reason: String) = launchBusy {
        coreRepo.updateProductPrices(product, wholesale, retail, reason)
            .onSuccess { _toast.emit("Price updated & logged to history.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Price update failed.")) }
    }

    fun loadDemoCatalog() = launchBusy {
        coreRepo.loadDemoMeatCatalog()
            .onSuccess { count -> _toast.emit("Loaded $count [DEMO] meat products.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to load demo catalog.")) }
    }

    fun addAdditionalFourProducts() = launchBusy {
        coreRepo.addAdditionalFourProducts()
            .onSuccess { count ->
                if (count > 0) {
                    _toast.emit("Added $count new specialty products alongside existing catalogue.")
                } else {
                    _toast.emit("All 4 specialty products are already in the catalogue.")
                }
            }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to add additional products.")) }
    }

    fun updateOrderStatus(order: MeatOrder, newStatus: OrderStatus) = launchBusy {
        coreRepo.advanceOrderStatus(order, newStatus)
            .onSuccess { _toast.emit("${order.orderNumber} updated to ${newStatus.labelEn}.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Status update failed.")) }
    }

    fun cancelOrder(order: MeatOrder) = launchBusy {
        coreRepo.cancelOwnPendingOrder(order)
            .onSuccess { _toast.emit("Order ${order.orderNumber} cancelled.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Could not cancel order.")) }
    }

    fun recordStockMovement(
        product: MeatProduct, type: StockMovementType, kg: Double, notes: String, adjustmentAdds: Boolean = true
    ) = launchBusy {
        opsRepo.recordStockMovement(product, type, kg, notes, adjustmentAdds)
            .onSuccess { _toast.emit("Recorded ${type.labelEn} for ${product.name}.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Stock update failed.")) }
    }

    fun registerCustomer(
        name: String, business: String, phone: String, whatsapp: String,
        region: String, district: String, street: String, category: CustomerCategory
    ) = launchBusy {
        opsRepo.saveCustomer(name, business, phone, whatsapp, region, district, street, category)
            .onSuccess { _toast.emit("Customer '$name' saved.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to register customer.")) }
    }

    fun updateCustomer(
        customer: CustomerRecord,
        name: String, business: String, phone: String, whatsapp: String,
        region: String, district: String, street: String, category: CustomerCategory
    ) = launchBusy {
        opsRepo.updateCustomer(customer, name, business, phone, whatsapp, region, district, street, category)
            .onSuccess { _toast.emit("Customer '$name' updated.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to update customer.")) }
    }

    fun deleteCustomer(customer: CustomerRecord) = launchBusy {
        opsRepo.deleteCustomer(customer)
            .onSuccess { _toast.emit("Customer '${customer.fullName}' removed.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Only administrators can delete customers.")) }
    }

    fun submitPayment(order: MeatOrder, method: PaymentMethod, ref: String, amount: Long, notes: String) = launchBusy {
        opsRepo.submitPaymentForVerification(order, method, ref, amount, notes)
            .onSuccess { _toast.emit("Payment submitted (Pending Verification).") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Payment submission failed.")) }
    }

    fun verifyPayment(payment: PaymentRecord, order: MeatOrder?, approved: Boolean, note: String) = launchBusy {
        opsRepo.verifyPayment(payment, order, approved, note)
            .onSuccess { _toast.emit(if (approved) "Payment confirmed." else "Payment rejected.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Verification failed.")) }
    }

    fun addDriver(name: String, phone: String, license: String) = launchBusy {
        opsRepo.addDriver(name, phone, license)
            .onSuccess { _toast.emit("Driver '$name' registered.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to add driver.")) }
    }

    fun addVehicle(reg: String, type: VehicleType, capacityKg: Double) = launchBusy {
        opsRepo.addVehicle(reg, type, capacityKg)
            .onSuccess { _toast.emit("Vehicle '$reg' registered.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to add vehicle.")) }
    }

    fun assignDelivery(order: MeatOrder, driver: DriverRecord, vehicle: VehicleRecord, chargeTzs: Long) = launchBusy {
        opsRepo.assignOrderDelivery(order, driver, vehicle, chargeTzs)
            .onSuccess { _toast.emit("${order.orderNumber} dispatched with ${driver.fullName}.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Dispatch failed.")) }
    }

    fun updateDeliveryProof(delivery: DeliveryRecord, status: DeliveryStatus, recipient: String, note: String) = launchBusy {
        opsRepo.updateDeliveryProof(delivery, status, recipient, note)
            .onSuccess { _toast.emit("Delivery ${delivery.orderNumber} marked ${status.labelEn}.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Update failed.")) }
    }

    fun recordExpense(category: ExpenseCategory, desc: String, amount: Long, vendor: String, ref: String) = launchBusy {
        opsRepo.recordExpense(category, desc, amount, vendor, ref)
            .onSuccess { _toast.emit("Expense recorded.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Failed to record expense.")) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { opsRepo.markNotificationRead(id) }
    }

    fun updateUserRole(target: UserProfile, newRole: UserRole) = launchBusy {
        opsRepo.updateUserRole(target, newRole)
            .onSuccess { _toast.emit("Role updated for ${target.fullName}.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Role update failed.")) }
    }

    fun saveReportSnapshot(type: String, period: String, sales: Long, expenses: Long) = launchBusy {
        opsRepo.saveReportSnapshot(type, period, sales, expenses)
            .onSuccess { _toast.emit("Report snapshot saved to cloud.") }
            .onFailure { _toast.emit(extractFirestoreMessage(it, "Could not save snapshot.")) }
    }

    fun showMessage(msg: String) {
        _toast.tryEmit(msg)
    }

    private fun launchBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
    }
}
