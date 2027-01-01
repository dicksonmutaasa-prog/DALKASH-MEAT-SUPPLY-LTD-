package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DalkashOpsRepository(
    private val core: DalkashRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val db: FirebaseFirestore get() = core.db
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentUserName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Dalkash Staff"

    // ---- Customers ----
    fun observeCustomers(uid: String, isStaff: Boolean): Flow<List<CustomerRecord>> {
        val query = if (isStaff) db.collection("customers")
        else db.collection("customers").whereEqualTo("userId", uid)
        return query.snapshots()
            .map { snap -> snap.toObjects(CustomerRecord::class.java, estimate).sortedBy { it.fullName } }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "customers", uid) }
    }

    suspend fun saveCustomer(
        fullName: String,
        businessName: String,
        phone: String,
        whatsapp: String,
        region: String,
        district: String,
        streetAddress: String,
        category: CustomerCategory
    ): Result<String> = core.runCatchingFirestore(OperationType.CREATE, "customers") {
        val uid = requireUid()
        require(fullName.isNotBlank()) { "Customer name is required." }
        val normPhone = TanzaniaData.normalizeTzPhone(phone)
        require(normPhone.length >= 9) { "Valid Tanzania phone (+255...) is required." }
        val ref = db.collection("customers").document()
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "fullName" to fullName.trim().take(120),
            "phone" to normPhone.take(30),
            "region" to region.trim().take(60),
            "district" to district.trim().take(60),
            "category" to category.name,
            "totalOrdersCount" to 0L,
            "totalSpentTzs" to 0L,
            "outstandingBalanceTzs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (businessName.isNotBlank()) map["businessName"] = businessName.trim().take(140)
        if (whatsapp.isNotBlank()) map["whatsapp"] = TanzaniaData.normalizeTzPhone(whatsapp).take(30)
        if (streetAddress.isNotBlank()) map["streetAddress"] = streetAddress.trim().take(200)
        ref.set(map).await()
        core.writeAudit(uid, "REGISTER_CUSTOMER", "customer", ref.id, "Registered ${fullName.trim()} (${category.labelEn})")
        ref.id
    }

    suspend fun updateCustomer(
        customer: CustomerRecord,
        fullName: String,
        businessName: String,
        phone: String,
        whatsapp: String,
        region: String,
        district: String,
        streetAddress: String,
        category: CustomerCategory
    ): Result<Unit> = core.runCatchingFirestore(OperationType.UPDATE, "customers/${customer.id}") {
        val uid = requireUid()
        require(customer.id.isNotBlank()) { "Customer ID is required." }
        require(fullName.isNotBlank()) { "Customer name is required." }
        val normPhone = TanzaniaData.normalizeTzPhone(phone)
        require(normPhone.length >= 6) { "Valid Tanzania phone (+255...) is required." }
        val normWa = if (whatsapp.isNotBlank()) TanzaniaData.normalizeTzPhone(whatsapp) else ""
        val updates = mapOf(
            "fullName" to fullName.trim().take(120),
            "businessName" to businessName.trim().take(140),
            "phone" to normPhone.take(30),
            "whatsapp" to normWa.take(30),
            "region" to region.trim().ifBlank { "Dar es Salaam" }.take(60),
            "district" to district.trim().ifBlank { "Ilala" }.take(60),
            "streetAddress" to streetAddress.trim().take(200),
            "category" to category.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("customers").document(customer.id).update(updates).await()
        core.writeAudit(uid, "UPDATE_CUSTOMER", "customer", customer.id, "Updated ${fullName.trim()} ($district, $region)")
    }

    suspend fun deleteCustomer(customer: CustomerRecord): Result<Unit> =
        core.runCatchingFirestore(OperationType.DELETE, "customers/${customer.id}") {
            val uid = requireUid()
            require(customer.id.isNotBlank()) { "Customer ID is required." }
            db.collection("customers").document(customer.id).delete().await()
            core.writeAudit(uid, "DELETE_CUSTOMER", "customer", customer.id, "Removed ${customer.fullName}")
        }

    // ---- Inventory & Stock Movements ----
    fun observeInventory(): Flow<List<InventoryRecord>> =
        db.collection("inventory").snapshots()
            .map { snap -> snap.toObjects(InventoryRecord::class.java, estimate).sortedBy { it.productName } }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "inventory", auth.currentUser?.uid) }

    fun observeStockMovements(): Flow<List<StockMovement>> =
        db.collection("stock_movements").snapshots()
            .map { snap ->
                snap.toObjects(StockMovement::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "stock_movements", auth.currentUser?.uid) }

    suspend fun recordStockMovement(
        product: MeatProduct,
        type: StockMovementType,
        quantityKg: Double,
        notes: String,
        adjustmentAdds: Boolean = true
    ): Result<Unit> = core.runCatchingFirestore(OperationType.WRITE, "stock_movements") {
        val uid = requireUid()
        require(quantityKg > 0.0) { "Quantity must be greater than 0 kg." }
        db.runTransaction { txn ->
            val pRef = db.collection("products").document(product.id)
            val iRef = db.collection("inventory").document(product.id)
            val pSnap = txn.get(pRef)
            val iSnap = txn.get(iRef)
            val currentStock = pSnap.getDouble("stockKg") ?: 0.0
            val minStock = pSnap.getDouble("minStockKg") ?: 0.0
            val isAdd = when (type) {
                StockMovementType.OPENING, StockMovementType.RECEIVED -> true
                StockMovementType.ADJUSTMENT -> adjustmentAdds
                else -> false
            }
            val nextStock = if (isAdd) currentStock + quantityKg else currentStock - quantityKg
            if (nextStock < -0.001) {
                throw IllegalStateException("Cannot reduce stock below 0 kg (available: ${formatKg(currentStock)}).")
            }
            val clampedStock = nextStock.coerceAtLeast(0.0)
            val nextStatus = core.computeProductStatus(clampedStock, minStock)

            txn.update(
                pRef,
                mapOf(
                    "stockKg" to clampedStock,
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (iSnap.exists()) {
                val field = when (type) {
                    StockMovementType.OPENING -> "openingKg"
                    StockMovementType.RECEIVED -> "receivedKg"
                    StockMovementType.SALE -> "soldKg"
                    StockMovementType.TRANSFER -> "transferredKg"
                    StockMovementType.ADJUSTMENT -> "adjustedKg"
                    StockMovementType.DAMAGED -> "damagedKg"
                    StockMovementType.WASTAGE -> "wastageKg"
                }
                val prevBucket = iSnap.getDouble(field) ?: 0.0
                val delta = if (type == StockMovementType.ADJUSTMENT && !adjustmentAdds) -quantityKg else quantityKg
                txn.update(
                    iRef,
                    mapOf(
                        field to (prevBucket + delta),
                        "closingKg" to clampedStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                txn.set(
                    iRef,
                    mapOf(
                        "productId" to product.id,
                        "productName" to product.name.take(120),
                        "openingKg" to if (type == StockMovementType.OPENING) quantityKg else currentStock,
                        "receivedKg" to if (type == StockMovementType.RECEIVED) quantityKg else 0.0,
                        "soldKg" to if (type == StockMovementType.SALE) quantityKg else 0.0,
                        "transferredKg" to if (type == StockMovementType.TRANSFER) quantityKg else 0.0,
                        "adjustedKg" to if (type == StockMovementType.ADJUSTMENT) quantityKg else 0.0,
                        "damagedKg" to if (type == StockMovementType.DAMAGED) quantityKg else 0.0,
                        "wastageKg" to if (type == StockMovementType.WASTAGE) quantityKg else 0.0,
                        "closingKg" to clampedStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            txn.set(
                db.collection("stock_movements").document(),
                mapOf(
                    "productId" to product.id,
                    "productName" to product.name.take(120),
                    "type" to type.name,
                    "quantityKg" to quantityKg,
                    "previousStockKg" to currentStock,
                    "newStockKg" to clampedStock,
                    "notes" to notes.trim().take(400),
                    "recordedByUid" to uid,
                    "recordedByName" to currentUserName().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (nextStatus == ProductStatus.LOW_STOCK || nextStatus == ProductStatus.OUT_OF_STOCK) {
                txn.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to "ALL_STAFF",
                        "title" to "Low Stock: ${product.name}".take(140),
                        "message" to "Current stock ${formatKg(clampedStock)} (minimum ${formatKg(minStock)}).".take(500),
                        "type" to NotificationType.LOW_STOCK.name,
                        "relatedId" to product.id,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
        core.writeAudit(uid, "STOCK_${type.name}", "product", product.id, "${product.name}: ${formatKg(quantityKg)}")
    }

    // ---- Payments (Strict Verification Workflow) ----
    fun observePayments(uid: String, isStaff: Boolean): Flow<List<PaymentRecord>> {
        val query = if (isStaff) db.collection("payments")
        else db.collection("payments").whereEqualTo("userId", uid)
        return query.snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "payments", uid) }
    }

    suspend fun submitPaymentForVerification(
        order: MeatOrder,
        method: PaymentMethod,
        reference: String,
        amountTzs: Long,
        notes: String
    ): Result<Unit> = core.runCatchingFirestore(OperationType.CREATE, "payments") {
        val uid = requireUid()
        require(amountTzs > 0L) { "Payment amount must be greater than zero." }
        require(reference.trim().isNotEmpty()) { "Payment reference / receipt number is required." }
        val projectedBalance = (order.totalTzs - order.paidTzs - amountTzs).coerceAtLeast(0L)
        val batch = db.batch()
        val pRef = db.collection("payments").document()
        val map = mutableMapOf<String, Any>(
            "userId" to order.userId,
            "orderId" to order.id,
            "orderNumber" to order.orderNumber,
            "customerName" to order.customerName.take(120),
            "method" to method.name,
            "reference" to reference.trim().take(100),
            "amountTzs" to amountTzs,
            "balanceAfterTzs" to projectedBalance,
            "status" to PaymentRecordStatus.PENDING_VERIFICATION.name,
            "recordedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (notes.isNotBlank()) map["notes"] = notes.trim().take(400)
        batch.set(pRef, map)

        if (order.paymentStatus == PaymentStatus.UNPAID.name &&
            order.status != OrderStatus.DELIVERED.name &&
            order.status != OrderStatus.CANCELLED.name
        ) {
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.set(
            db.collection("notifications").document(),
            mapOf(
                "userId" to "ALL_STAFF",
                "title" to "Payment Submitted: ${order.orderNumber}".take(140),
                "message" to "${formatTzs(amountTzs)} via ${method.labelEn} (Ref: ${reference.trim()}) awaits verification.".take(500),
                "type" to NotificationType.PAYMENT.name,
                "relatedId" to pRef.id,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        core.writeAudit(uid, "SUBMIT_PAYMENT", "payment", pRef.id, "Submitted ${formatTzs(amountTzs)} (${method.name}) pending verification")
    }

    suspend fun verifyPayment(
        payment: PaymentRecord,
        order: MeatOrder?,
        approved: Boolean,
        note: String
    ): Result<Unit> = core.runCatchingFirestore(OperationType.UPDATE, "payments/${payment.id}") {
        val uid = requireUid()
        val batch = db.batch()
        val newRecordStatus = if (approved) PaymentRecordStatus.CONFIRMED else PaymentRecordStatus.REJECTED
        val targetOrderTotal = order?.totalTzs ?: (payment.amountTzs + payment.balanceAfterTzs)
        val prevPaid = order?.paidTzs ?: 0L
        val updatedPaid = if (approved) (prevPaid + payment.amountTzs) else prevPaid
        val balanceAfter = (targetOrderTotal - updatedPaid).coerceAtLeast(0L)

        batch.update(
            db.collection("payments").document(payment.id),
            mapOf(
                "status" to newRecordStatus.name,
                "balanceAfterTzs" to balanceAfter,
                "confirmedByUid" to uid,
                "notes" to note.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (order != null) {
            val nextPaymentStatus = when {
                !approved -> if (prevPaid > 0L) PaymentStatus.PARTIAL else PaymentStatus.UNPAID
                updatedPaid >= order.totalTzs -> PaymentStatus.PAID
                else -> PaymentStatus.PARTIAL
            }
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "paidTzs" to updatedPaid,
                    "paymentStatus" to nextPaymentStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.set(
            db.collection("notifications").document(),
            mapOf(
                "userId" to payment.userId,
                "title" to "Payment ${if (approved) "Confirmed" else "Rejected"}: ${payment.orderNumber}".take(140),
                "message" to "${formatTzs(payment.amountTzs)} (Ref: ${payment.reference}) was ${if (approved) "verified and confirmed" else "rejected"}.".take(500),
                "type" to NotificationType.PAYMENT.name,
                "relatedId" to payment.id,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        core.writeAudit(uid, if (approved) "CONFIRM_PAYMENT" else "REJECT_PAYMENT", "payment", payment.id, "${payment.orderNumber}: ${formatTzs(payment.amountTzs)}")
    }

    // ---- Drivers, Vehicles & Deliveries ----
    fun observeDrivers(): Flow<List<DriverRecord>> =
        db.collection("drivers").snapshots()
            .map { snap -> snap.toObjects(DriverRecord::class.java, estimate).sortedBy { it.fullName } }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "drivers", auth.currentUser?.uid) }

    fun observeVehicles(): Flow<List<VehicleRecord>> =
        db.collection("vehicles").snapshots()
            .map { snap -> snap.toObjects(VehicleRecord::class.java, estimate).sortedBy { it.registrationNumber } }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "vehicles", auth.currentUser?.uid) }

    fun observeDeliveries(uid: String, isStaff: Boolean): Flow<List<DeliveryRecord>> {
        val query = if (isStaff) db.collection("deliveries")
        else db.collection("deliveries").whereEqualTo("userId", uid)
        return query.snapshots()
            .map { snap ->
                snap.toObjects(DeliveryRecord::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "deliveries", uid) }
    }

    suspend fun addDriver(fullName: String, phone: String, licenseNumber: String): Result<Unit> =
        core.runCatchingFirestore(OperationType.CREATE, "drivers") {
            val uid = requireUid()
            require(fullName.isNotBlank()) { "Driver name is required." }
            val map = mutableMapOf<String, Any>(
                "fullName" to fullName.trim().take(120),
                "phone" to TanzaniaData.normalizeTzPhone(phone).take(30),
                "status" to "AVAILABLE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (licenseNumber.isNotBlank()) map["licenseNumber"] = licenseNumber.trim().take(60)
            val ref = db.collection("drivers").document()
            ref.set(map).await()
            core.writeAudit(uid, "ADD_DRIVER", "driver", ref.id, "Added driver ${fullName.trim()}")
        }

    suspend fun addVehicle(registrationNumber: String, type: VehicleType, capacityKg: Double): Result<Unit> =
        core.runCatchingFirestore(OperationType.CREATE, "vehicles") {
            val uid = requireUid()
            require(registrationNumber.isNotBlank()) { "Vehicle registration is required." }
            val ref = db.collection("vehicles").document()
            ref.set(
                mapOf(
                    "registrationNumber" to registrationNumber.trim().uppercase().take(40),
                    "vehicleType" to type.name,
                    "capacityKg" to capacityKg.coerceAtLeast(10.0),
                    "status" to "AVAILABLE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            core.writeAudit(uid, "ADD_VEHICLE", "vehicle", ref.id, "Added vehicle ${registrationNumber.uppercase()}")
        }

    suspend fun assignOrderDelivery(
        order: MeatOrder,
        driver: DriverRecord,
        vehicle: VehicleRecord,
        chargeTzs: Long
    ): Result<Unit> = core.runCatchingFirestore(OperationType.CREATE, "deliveries") {
        val uid = requireUid()
        val batch = db.batch()
        val delRef = db.collection("deliveries").document()
        batch.set(
            delRef,
            mapOf(
                "orderId" to order.id,
                "orderNumber" to order.orderNumber,
                "userId" to order.userId,
                "driverId" to driver.id,
                "driverName" to driver.fullName.take(120),
                "driverPhone" to driver.phone.take(30),
                "vehicleId" to vehicle.id,
                "vehicleReg" to vehicle.registrationNumber.take(40),
                "vehicleType" to vehicle.vehicleType.take(40),
                "destinationRegion" to order.region.ifBlank { "Dar es Salaam" }.take(60),
                "destinationDistrict" to order.district.ifBlank { "Ilala" }.take(60),
                "destinationAddress" to order.streetAddress.take(200),
                "deliveryChargeTzs" to chargeTzs.coerceAtLeast(0L),
                "status" to DeliveryStatus.DISPATCHED.name,
                "dispatchedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "assignedDriverId" to driver.id,
                "assignedDriverName" to driver.fullName.take(120),
                "assignedVehicleReg" to vehicle.registrationNumber.take(40),
                "status" to OrderStatus.DISPATCHED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("notifications").document(),
            mapOf(
                "userId" to order.userId,
                "title" to "Order Dispatched: ${order.orderNumber}".take(140),
                "message" to "Driver ${driver.fullName} (${driver.phone}) is en route with vehicle ${vehicle.registrationNumber}.".take(500),
                "type" to NotificationType.DELIVERY.name,
                "relatedId" to delRef.id,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        core.writeAudit(uid, "DISPATCH_ORDER", "delivery", delRef.id, "${order.orderNumber} -> ${driver.fullName} (${vehicle.registrationNumber})")
    }

    suspend fun updateDeliveryProof(
        delivery: DeliveryRecord,
        status: DeliveryStatus,
        recipientName: String,
        proofNote: String
    ): Result<Unit> = core.runCatchingFirestore(OperationType.UPDATE, "deliveries/${delivery.id}") {
        val uid = requireUid()
        val batch = db.batch()
        val map = mutableMapOf<String, Any>(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (recipientName.isNotBlank()) map["recipientName"] = recipientName.trim().take(120)
        if (proofNote.isNotBlank()) map["proofOfDeliveryNote"] = proofNote.trim().take(500)
        if (status == DeliveryStatus.DELIVERED) {
            map["deliveredAt"] = FieldValue.serverTimestamp()
            batch.update(
                db.collection("orders").document(delivery.orderId),
                mapOf("status" to OrderStatus.DELIVERED.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to delivery.userId,
                    "title" to "Delivered: ${delivery.orderNumber}".take(140),
                    "message" to "Delivered to ${recipientName.ifBlank { "recipient" }}. Thank you for choosing Dalkash Meat Supply!".take(500),
                    "type" to NotificationType.DELIVERY.name,
                    "relatedId" to delivery.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.update(db.collection("deliveries").document(delivery.id), map)
        batch.commit().await()
        core.writeAudit(uid, "UPDATE_DELIVERY", "delivery", delivery.id, "${delivery.orderNumber} -> ${status.name}")
    }

    // ---- Expenses ----
    fun observeExpenses(): Flow<List<ExpenseRecord>> =
        db.collection("expenses").snapshots()
            .map { snap ->
                snap.toObjects(ExpenseRecord::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "expenses", auth.currentUser?.uid) }

    suspend fun recordExpense(
        category: ExpenseCategory,
        description: String,
        amountTzs: Long,
        vendorName: String,
        receiptRef: String
    ): Result<Unit> = core.runCatchingFirestore(OperationType.CREATE, "expenses") {
        val uid = requireUid()
        require(description.isNotBlank()) { "Description is required." }
        require(amountTzs > 0L) { "Amount must be greater than zero." }
        val ref = db.collection("expenses").document()
        val map = mutableMapOf<String, Any>(
            "category" to category.name,
            "description" to description.trim().take(300),
            "amountTzs" to amountTzs,
            "recordedByUid" to uid,
            "recordedByName" to currentUserName().take(120),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (vendorName.isNotBlank()) map["vendorName"] = vendorName.trim().take(120)
        if (receiptRef.isNotBlank()) map["receiptRef"] = receiptRef.trim().take(100)
        ref.set(map).await()
        core.writeAudit(uid, "RECORD_EXPENSE", "expense", ref.id, "${category.labelEn}: ${formatTzs(amountTzs)}")
    }

    // ---- Notifications ----
    fun observeMyNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications").whereEqualTo("userId", uid).snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "notifications", uid) }

    fun observeStaffNotifications(): Flow<List<AppNotification>> =
        db.collection("notifications").whereEqualTo("userId", "ALL_STAFF").snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "notifications", auth.currentUser?.uid) }

    suspend fun markNotificationRead(id: String): Result<Unit> =
        core.runCatchingFirestore(OperationType.UPDATE, "notifications/$id") {
            requireUid()
            db.collection("notifications").document(id).update(mapOf("readFlag" to true)).await()
        }

    // ---- Staff & Roles ----
    fun observeAllUsers(uid: String, isManager: Boolean): Flow<List<UserProfile>> {
        val query = if (isManager) db.collection("users")
        else db.collection("users").whereEqualTo("userId", uid)
        return query.snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, estimate).sortedBy { it.fullName } }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "users", uid) }
    }

    suspend fun updateUserRole(targetUser: UserProfile, newRole: UserRole): Result<Unit> =
        core.runCatchingFirestore(OperationType.UPDATE, "users/${targetUser.userId}") {
            val uid = requireUid()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUser.userId),
                mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (newRole == UserRole.SUPER_ADMIN || newRole == UserRole.BUSINESS_MANAGER) {
                batch.set(
                    db.collection("admins").document(targetUser.userId),
                    mapOf(
                        "userId" to targetUser.userId,
                        "email" to targetUser.email.take(160),
                        "grantedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            core.writeAudit(uid, "CHANGE_ROLE", "user", targetUser.userId, "${targetUser.email} -> ${newRole.name}")
        }

    // ---- Audit Logs & Reports ----
    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> core.rethrowOrLog(err, OperationType.LIST, "audit_logs", auth.currentUser?.uid) }

    suspend fun saveReportSnapshot(
        reportType: String,
        periodLabel: String,
        totalSalesTzs: Long,
        totalExpensesTzs: Long
    ): Result<Unit> = core.runCatchingFirestore(OperationType.CREATE, "reports") {
        val uid = requireUid()
        db.collection("reports").document().set(
            mapOf(
                "reportType" to reportType.take(80),
                "periodLabel" to periodLabel.take(80),
                "totalSalesTzs" to totalSalesTzs.coerceAtLeast(0L),
                "totalExpensesTzs" to totalExpensesTzs.coerceAtLeast(0L),
                "netProfitTzs" to (totalSalesTzs - totalExpensesTzs),
                "generatedByUid" to uid,
                "generatedByName" to currentUserName().take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
