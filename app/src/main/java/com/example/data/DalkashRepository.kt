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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DalkashRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentUserName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Dalkash User"

    private fun isBootstrapEmail(): Boolean =
        auth.currentUser?.isEmailVerified == true &&
            auth.currentUser?.email.equals("dicksonmutaasa@gmail.com", ignoreCase = true)

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, estimate) }
            .catch { err -> rethrowOrLog(err, OperationType.GET, "users/$uid", uid) }

    suspend fun ensureUserProfile(uid: String, preferredLang: String = "en"): Result<UserProfile> {
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUid()
            check(currentUid == uid) { "Authenticated user mismatch." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, estimate)!!
                Result.success(profile)
            } else {
                val user = auth.currentUser
                val email = user?.email ?: ""
                val fullName = (user?.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { "Dalkash Member" }).take(120)
                val role = if (isBootstrapEmail()) UserRole.SUPER_ADMIN.name else UserRole.CUSTOMER.name
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to fullName,
                    "email" to email.take(160),
                    "role" to role,
                    "customerCategory" to CustomerCategory.INDIVIDUAL.name,
                    "region" to "Dar es Salaam",
                    "district" to "Ilala",
                    "preferredLang" to preferredLang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                if (isBootstrapEmail()) {
                    try {
                        db.collection("admins").document(uid).set(
                            mapOf(
                                "userId" to uid,
                                "email" to email.take(160),
                                "grantedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (_: Exception) {
                        // Safe ignore if already exists
                    }
                }
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        fullName = fullName,
                        email = email,
                        role = role,
                        preferredLang = preferredLang,
                        createdAt = Timestamp.now(),
                        updatedAt = Timestamp.now()
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(uid: String, lang: String): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users/$uid") {
        val safeLang = if (lang == "sw") "sw" else "en"
        db.collection("users").document(uid).update(
            mapOf("preferredLang" to safeLang, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun updateMyProfile(
        uid: String,
        fullName: String,
        phone: String,
        businessName: String,
        category: CustomerCategory,
        region: String,
        district: String,
        streetAddress: String
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users/$uid") {
        require(fullName.isNotBlank()) { "Name is required." }
        val map = mutableMapOf<String, Any>(
            "fullName" to fullName.trim().take(120),
            "customerCategory" to category.name,
            "region" to region.trim().take(60),
            "district" to district.trim().take(60),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (phone.isNotBlank()) map["phone"] = TanzaniaData.normalizeTzPhone(phone).take(30)
        if (businessName.isNotBlank()) map["businessName"] = businessName.trim().take(120)
        if (streetAddress.isNotBlank()) map["streetAddress"] = streetAddress.trim().take(200)
        db.collection("users").document(uid).update(map).await()
    }

    fun observeProducts(): Flow<List<MeatProduct>> =
        db.collection("products")
            .whereEqualTo("catalogScope", "DALKASH")
            .snapshots()
            .map { snap ->
                snap.toObjects(MeatProduct::class.java, estimate)
                    .sortedWith(compareBy({ it.category }, { it.name }))
            }
            .catch { err -> rethrowOrLog(err, OperationType.LIST, "products", auth.currentUser?.uid) }

    fun observePriceHistory(): Flow<List<PriceHistory>> =
        db.collection("prices")
            .whereEqualTo("catalogScope", "DALKASH")
            .snapshots()
            .map { snap ->
                snap.toObjects(PriceHistory::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> rethrowOrLog(err, OperationType.LIST, "prices", auth.currentUser?.uid) }

    suspend fun addProduct(
        name: String,
        nameSw: String,
        category: String,
        description: String,
        imageKey: String,
        wholesalePriceTzs: Long,
        retailPriceTzs: Long,
        stockKg: Double,
        minStockKg: Double,
        demoFlag: Boolean = false
    ): Result<String> = runCatchingFirestore(OperationType.CREATE, "products") {
        val uid = requireUid()
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Product name is required." }
        require(wholesalePriceTzs >= 0 && retailPriceTzs >= 0) { "Prices must be non-negative." }
        require(stockKg >= 0 && minStockKg >= 0) { "Stock quantities must be non-negative." }
        val status = computeProductStatus(stockKg, minStockKg)

        val prodRef = db.collection("products").document()
        val invRef = db.collection("inventory").document(prodRef.id)
        val priceRef = db.collection("prices").document()
        val movRef = db.collection("stock_movements").document()
        val auditRef = db.collection("audit_logs").document()

        val batch = db.batch()
        val prodMap = mapOf(
            "catalogScope" to "DALKASH",
            "name" to trimmedName.take(120),
            "nameSw" to nameSw.trim().take(120),
            "category" to category.take(60),
            "description" to description.trim().take(600),
            "imageKey" to imageKey.take(60),
            "wholesalePriceTzs" to wholesalePriceTzs,
            "retailPriceTzs" to retailPriceTzs,
            "stockKg" to stockKg,
            "minStockKg" to minStockKg,
            "status" to status.name,
            "demoFlag" to demoFlag,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(prodRef, prodMap)
        batch.set(
            invRef,
            mapOf(
                "productId" to prodRef.id,
                "productName" to trimmedName.take(120),
                "openingKg" to stockKg,
                "receivedKg" to 0.0,
                "soldKg" to 0.0,
                "transferredKg" to 0.0,
                "adjustedKg" to 0.0,
                "damagedKg" to 0.0,
                "wastageKg" to 0.0,
                "closingKg" to stockKg,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            priceRef,
            mapOf(
                "catalogScope" to "DALKASH",
                "productId" to prodRef.id,
                "productName" to trimmedName.take(120),
                "previousWholesaleTzs" to wholesalePriceTzs,
                "previousRetailTzs" to retailPriceTzs,
                "wholesalePriceTzs" to wholesalePriceTzs,
                "retailPriceTzs" to retailPriceTzs,
                "reason" to "Initial catalog price",
                "changedByUid" to uid,
                "changedByName" to currentUserName().take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        if (stockKg > 0.0) {
            batch.set(
                movRef,
                mapOf(
                    "productId" to prodRef.id,
                    "productName" to trimmedName.take(120),
                    "type" to StockMovementType.OPENING.name,
                    "quantityKg" to stockKg,
                    "previousStockKg" to 0.0,
                    "newStockKg" to stockKg,
                    "notes" to if (demoFlag) "[DEMO] Opening catalog stock" else "Opening stock",
                    "recordedByUid" to uid,
                    "recordedByName" to currentUserName().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            auditRef,
            mapOf(
                "actorUid" to uid,
                "actorName" to currentUserName().take(120),
                "action" to "CREATE_PRODUCT",
                "entityType" to "product",
                "entityId" to prodRef.id,
                "summary" to "Added product $trimmedName ($category)".take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        prodRef.id
    }

    suspend fun updateProduct(
        product: MeatProduct,
        name: String,
        nameSw: String,
        category: String,
        description: String,
        imageKey: String,
        minStockKg: Double,
        activeStatus: ProductStatus? = null
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "products/${product.id}") {
        val uid = requireUid()
        require(product.id.isNotBlank())
        val status = activeStatus ?: computeProductStatus(product.stockKg, minStockKg)
        db.collection("products").document(product.id).update(
            mapOf(
                "name" to name.trim().take(120),
                "nameSw" to nameSw.trim().take(120),
                "category" to category.take(60),
                "description" to description.trim().take(600),
                "imageKey" to imageKey.take(60),
                "minStockKg" to minStockKg.coerceAtLeast(0.0),
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAudit(uid, "UPDATE_PRODUCT", "product", product.id, "Updated details for ${name.trim()}")
    }

    suspend fun updateProductPrices(
        product: MeatProduct,
        newWholesaleTzs: Long,
        newRetailTzs: Long,
        reason: String
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "products/${product.id}") {
        val uid = requireUid()
        require(newWholesaleTzs >= 0 && newRetailTzs >= 0) { "Prices must be non-negative." }
        val batch = db.batch()
        batch.update(
            db.collection("products").document(product.id),
            mapOf(
                "wholesalePriceTzs" to newWholesaleTzs,
                "retailPriceTzs" to newRetailTzs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val priceRef = db.collection("prices").document()
        batch.set(
            priceRef,
            mapOf(
                "catalogScope" to "DALKASH",
                "productId" to product.id,
                "productName" to product.name.take(120),
                "previousWholesaleTzs" to product.wholesalePriceTzs,
                "previousRetailTzs" to product.retailPriceTzs,
                "wholesalePriceTzs" to newWholesaleTzs,
                "retailPriceTzs" to newRetailTzs,
                "reason" to reason.trim().ifBlank { "Price list adjustment" }.take(250),
                "changedByUid" to uid,
                "changedByName" to currentUserName().take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        writeAudit(uid, "UPDATE_PRICE", "product", product.id, "${product.name}: W ${formatTzs(newWholesaleTzs)} / R ${formatTzs(newRetailTzs)}")
    }

    private data class CatalogSeedEntry(
        val nameEn: String,
        val nameSw: String,
        val category: String,
        val description: String,
        val imageKey: String,
        val wholesaleTzs: Long,
        val retailTzs: Long,
        val stockKg: Double,
        val minStockKg: Double
    )

    private val additionalFourProductSeeds = listOf(
        CatalogSeedEntry(
            nameEn = "Beef Intestine",
            nameSw = "Utumbo wa Ng'ombe",
            category = "Offal",
            description = "Freshly cleaned and inspected beef intestine (utumbo wa ng'ombe), ideal for traditional stews, restaurants, and daily butchery retail.",
            imageKey = "beef_intestine",
            wholesaleTzs = 7_000L,
            retailTzs = 9_000L,
            stockKg = 60.0,
            minStockKg = 15.0
        ),
        CatalogSeedEntry(
            nameEn = "NUNDU – Beef Nundu",
            nameSw = "Nundu ya Ng'ombe",
            category = "Beef Cuts",
            description = "Richly marbled beef hump fat deposit (nundu) prized for nyama choma, grilling, pilau, and slow-cooked dishes.",
            imageKey = "beef_nundu",
            wholesaleTzs = 11_000L,
            retailTzs = 13_500L,
            stockKg = 40.0,
            minStockKg = 10.0
        ),
        CatalogSeedEntry(
            nameEn = "Beef Leg",
            nameSw = "Mguu wa Ng'ombe",
            category = "Bones",
            description = "Cleanly cut beef leg (mguu wa ng'ombe) rich in marrow and collagen for kongoro, hearty soups, hotels, and catering.",
            imageKey = "beef_leg",
            wholesaleTzs = 6_500L,
            retailTzs = 8_500L,
            stockKg = 50.0,
            minStockKg = 12.0
        ),
        CatalogSeedEntry(
            nameEn = "Lamb Tail",
            nameSw = "Mkia wa Kondoo",
            category = "Other Meat Products",
            description = "Fresh trimmed lamb tail (mkia wa kondoo) prized for roasting, nyama choma basting, rice dishes, and specialty grilling.",
            imageKey = "lamb_tail",
            wholesaleTzs = 15_000L,
            retailTzs = 18_000L,
            stockKg = 25.0,
            minStockKg = 8.0
        )
    )

    suspend fun addAdditionalFourProducts(): Result<Int> = runCatchingFirestore(OperationType.CREATE, "products") {
        requireUid()
        val existingNames = db.collection("products").get().await()
            .documents
            .mapNotNull { it.getString("name")?.trim()?.lowercase() }
            .toSet()
        var created = 0
        for (seed in additionalFourProductSeeds) {
            if (seed.nameEn.lowercase() in existingNames) continue
            val res = addProduct(
                name = seed.nameEn,
                nameSw = seed.nameSw,
                category = seed.category,
                description = seed.description,
                imageKey = seed.imageKey,
                wholesalePriceTzs = seed.wholesaleTzs,
                retailPriceTzs = seed.retailTzs,
                stockKg = seed.stockKg,
                minStockKg = seed.minStockKg,
                demoFlag = false
            )
            if (res.isSuccess) created++
        }
        created
    }

    suspend fun loadDemoMeatCatalog(): Result<Int> = runCatchingFirestore(OperationType.CREATE, "products") {
        val items = listOf(
            Triple("Beef Carcass (Halves)", "Mzoga wa Ng'ombe (Nusu)", listOf("Beef Carcass", "brisket_ribs", "11800", "13000", "320", "80")),
            Triple("Beef Sirloin", "Nyama ya Sirloin", listOf("Steak Cuts", "steak", "16500", "19000", "95", "20")),
            Triple("Beef Fillet (Tenderloin)", "Fillet ya Ng'ombe", listOf("Steak Cuts", "steak", "21000", "24500", "45", "15")),
            Triple("Beef Brisket", "Brisket (Kifua)", listOf("Beef Cuts", "brisket_ribs", "13000", "15000", "110", "25")),
            Triple("Beef Short Ribs", "Mbavu za Ng'ombe", listOf("Beef Cuts", "brisket_ribs", "12500", "14500", "88", "20")),
            Triple("Beef Chuck & Topside", "Chuck & Topside", listOf("Beef Cuts", "steak", "13200", "15200", "120", "25")),
            Triple("Beef Round (Stewing)", "Nyama ya Round", listOf("Beef Cuts", "steak", "12800", "14800", "100", "20")),
            Triple("Minced Beef (Lean)", "Nyama ya Kusaga", listOf("Minced & Processed", "minced_offal", "13500", "15500", "75", "18")),
            Triple("Beef Liver", "Maini ya Ng'ombe", listOf("Offal", "minced_offal", "9500", "11500", "55", "15")),
            Triple("Beef Kidney & Heart", "Figo na Moyo", listOf("Offal", "minced_offal", "8500", "10500", "35", "10")),
            Triple("Beef Tripe & Tongue", "Matumbo na Ulimi", listOf("Offal", "minced_offal", "7500", "9500", "48", "12")),
            Triple("Beef Soup Bones", "Mifupa ya Supu", listOf("Bones", "minced_offal", "3500", "4500", "90", "25"))
        )
        var created = 0
        for ((nameEn, nameSw, meta) in items) {
            val res = addProduct(
                name = nameEn,
                nameSw = nameSw,
                category = meta[0],
                description = "[DEMO] Sample demonstration meat catalog entry — update stock & prices with your actual inventory.",
                imageKey = meta[1],
                wholesalePriceTzs = meta[2].toLong(),
                retailPriceTzs = meta[3].toLong(),
                stockKg = meta[4].toDouble(),
                minStockKg = meta[5].toDouble(),
                demoFlag = true
            )
            if (res.isSuccess) created++
        }
        for (seed in additionalFourProductSeeds) {
            val res = addProduct(
                name = seed.nameEn,
                nameSw = seed.nameSw,
                category = seed.category,
                description = seed.description,
                imageKey = seed.imageKey,
                wholesalePriceTzs = seed.wholesaleTzs,
                retailPriceTzs = seed.retailTzs,
                stockKg = seed.stockKg,
                minStockKg = seed.minStockKg,
                demoFlag = true
            )
            if (res.isSuccess) created++
        }
        created
    }

    fun observeOrders(uid: String, isStaff: Boolean): Flow<List<MeatOrder>> {
        val query = if (isStaff) {
            db.collection("orders")
        } else {
            db.collection("orders").whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MeatOrder::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { err -> rethrowOrLog(err, OperationType.LIST, "orders", uid) }
    }

    fun observeOrderItems(orderId: String, uid: String, isStaff: Boolean): Flow<List<OrderItem>> {
        val base = db.collection("orders").document(orderId).collection("items")
        val query = if (isStaff) base else base.whereEqualTo("userId", uid)
        return query.snapshots()
            .map { snap -> snap.toObjects(OrderItem::class.java, estimate) }
            .catch { err -> rethrowOrLog(err, OperationType.LIST, "orders/$orderId/items", uid) }
    }

    suspend fun getOrderItemsOnce(orderId: String, uid: String, isStaff: Boolean): List<OrderItem> {
        val base = db.collection("orders").document(orderId).collection("items")
        val query = if (isStaff) base else base.whereEqualTo("userId", uid)
        return try {
            query.get().await().toObjects(OrderItem::class.java, estimate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "orders/$orderId/items")
            emptyList()
        }
    }

    suspend fun submitOrder(
        customerName: String,
        customerPhone: String,
        customerCategory: CustomerCategory,
        fulfillmentType: String,
        region: String,
        district: String,
        streetAddress: String,
        deliveryFeeTzs: Long,
        priceTier: String,
        notes: String,
        cart: List<CartLine>,
        isStaffOnBehalf: Boolean = false
    ): Result<MeatOrder> = runCatchingFirestore(OperationType.CREATE, "orders") {
        val uid = requireUid()
        require(cart.isNotEmpty()) { "Cart is empty." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        val normPhone = TanzaniaData.normalizeTzPhone(customerPhone)
        require(normPhone.length >= 9) { "Valid Tanzania phone (+255...) is required." }
        val wholesale = priceTier == "WHOLESALE"

        // Validate live stock before creating order (prevent sales exceeding available stock)
        for (line in cart) {
            require(line.quantityKg > 0.0) { "Quantity for ${line.product.name} must be > 0 kg." }
            val liveProd = db.collection("products").document(line.product.id).get().await()
                .toObject(MeatProduct::class.java, estimate)
                ?: throw IllegalStateException("${line.product.name} is no longer available.")
            if (line.quantityKg > liveProd.stockKg + 0.001) {
                throw IllegalStateException(
                    "Insufficient stock for ${liveProd.name}: available ${formatKg(liveProd.stockKg)}, requested ${formatKg(line.quantityKg)}."
                )
            }
        }

        val subtotal = cart.sumOf { it.lineTotalTzs(wholesale) }
        val fee = if (fulfillmentType == "DELIVERY") deliveryFeeTzs.coerceAtLeast(0L) else 0L
        val total = subtotal + fee
        val totalKg = cart.sumOf { it.quantityKg }
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val suffix = ((System.currentTimeMillis() % 9000) + 1000).toString()
        val orderNumber = "DKM-$dateStamp-$suffix"

        val orderRef = db.collection("orders").document()
        val batch = db.batch()
        val orderMap = mutableMapOf<String, Any>(
            "orderNumber" to orderNumber,
            "userId" to uid,
            "customerName" to customerName.trim().take(120),
            "customerPhone" to normPhone.take(30),
            "customerCategory" to customerCategory.name,
            "fulfillmentType" to if (fulfillmentType == "COLLECTION") "COLLECTION" else "DELIVERY",
            "region" to region.trim().take(60),
            "district" to district.trim().take(60),
            "streetAddress" to streetAddress.trim().take(200),
            "deliveryFeeTzs" to fee,
            "subtotalTzs" to subtotal,
            "totalTzs" to total,
            "totalKg" to totalKg,
            "paidTzs" to 0L,
            "paymentStatus" to PaymentStatus.UNPAID.name,
            "status" to OrderStatus.PENDING.name,
            "priceTier" to if (wholesale) "WHOLESALE" else "RETAIL",
            "stockDeducted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (notes.isNotBlank()) orderMap["notes"] = notes.trim().take(500)
        batch.set(orderRef, orderMap)

        cart.forEach { line ->
            val itemRef = orderRef.collection("items").document()
            batch.set(
                itemRef,
                mapOf(
                    "orderId" to orderRef.id,
                    "userId" to uid,
                    "productId" to line.product.id,
                    "productName" to line.product.name.take(120),
                    "quantityKg" to line.quantityKg,
                    "pricePerKgTzs" to line.unitPriceTzs(wholesale),
                    "lineTotalTzs" to line.lineTotalTzs(wholesale),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val notifRef = db.collection("notifications").document()
        batch.set(
            notifRef,
            mapOf(
                "userId" to "ALL_STAFF",
                "title" to "New Order $orderNumber".take(140),
                "message" to "$customerName ordered ${formatKg(totalKg)} (${formatTzs(total)}) in $district, $region.".take(500),
                "type" to NotificationType.ORDER.name,
                "relatedId" to orderRef.id,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        writeAudit(uid, "CREATE_ORDER", "order", orderRef.id, "Submitted $orderNumber totaling ${formatTzs(total)}")

        MeatOrder(
            id = orderRef.id,
            orderNumber = orderNumber,
            userId = uid,
            customerName = customerName.trim(),
            customerPhone = normPhone,
            customerCategory = customerCategory.name,
            fulfillmentType = fulfillmentType,
            region = region,
            district = district,
            streetAddress = streetAddress,
            deliveryFeeTzs = fee,
            subtotalTzs = subtotal,
            totalTzs = total,
            totalKg = totalKg,
            paidTzs = 0L,
            paymentStatus = PaymentStatus.UNPAID.name,
            status = OrderStatus.PENDING.name,
            priceTier = if (wholesale) "WHOLESALE" else "RETAIL",
            notes = notes,
            stockDeducted = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    }

    suspend fun cancelOwnPendingOrder(order: MeatOrder): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "orders/${order.id}") {
            requireUid()
            require(order.status == OrderStatus.PENDING.name) { "Only pending orders can be cancelled." }
            db.collection("orders").document(order.id).update(
                mapOf("status" to OrderStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun advanceOrderStatus(
        order: MeatOrder,
        newStatus: OrderStatus
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "orders/${order.id}") {
        val uid = requireUid()
        val shouldDeduct = !order.stockDeducted && newStatus in listOf(
            OrderStatus.CONFIRMED,
            OrderStatus.PROCESSING,
            OrderStatus.READY_FOR_COLLECTION,
            OrderStatus.DISPATCHED,
            OrderStatus.DELIVERED
        )

        val orderItems = if (shouldDeduct) {
            db.collection("orders").document(order.id).collection("items").get().await()
                .toObjects(OrderItem::class.java, estimate)
        } else {
            emptyList()
        }

        if (shouldDeduct && orderItems.isNotEmpty()) {
            // Verify stock and deduct atomically inside a transaction
            db.runTransaction { txn ->
                val orderRef = db.collection("orders").document(order.id)
                val productSnaps = orderItems.associateWith { item ->
                    txn.get(db.collection("products").document(item.productId))
                }
                val invSnaps = orderItems.associateWith { item ->
                    txn.get(db.collection("inventory").document(item.productId))
                }

                // Check availability first before mutating anything
                for (item in orderItems) {
                    val pSnap = productSnaps[item]!!
                    val currStock = pSnap.getDouble("stockKg") ?: 0.0
                    if (currStock + 0.001 < item.quantityKg) {
                        throw IllegalStateException(
                            "Insufficient stock for ${item.productName}: ${formatKg(currStock)} available, ${formatKg(item.quantityKg)} needed."
                        )
                    }
                }

                for (item in orderItems) {
                    val pSnap = productSnaps[item]!!
                    val currStock = pSnap.getDouble("stockKg") ?: 0.0
                    val minStock = pSnap.getDouble("minStockKg") ?: 0.0
                    val nextStock = (currStock - item.quantityKg).coerceAtLeast(0.0)
                    val nextStatus = computeProductStatus(nextStock, minStock)
                    txn.update(
                        db.collection("products").document(item.productId),
                        mapOf(
                            "stockKg" to nextStock,
                            "status" to nextStatus.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val iSnap = invSnaps[item]
                    if (iSnap != null && iSnap.exists()) {
                        val soldPrev = iSnap.getDouble("soldKg") ?: 0.0
                        txn.update(
                            db.collection("inventory").document(item.productId),
                            mapOf(
                                "soldKg" to (soldPrev + item.quantityKg),
                                "closingKg" to nextStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    val movRef = db.collection("stock_movements").document()
                    txn.set(
                        movRef,
                        mapOf(
                            "productId" to item.productId,
                            "productName" to item.productName.take(120),
                            "type" to StockMovementType.SALE.name,
                            "quantityKg" to item.quantityKg,
                            "previousStockKg" to currStock,
                            "newStockKg" to nextStock,
                            "referenceOrderId" to order.id,
                            "notes" to "Auto-deducted for ${order.orderNumber}".take(400),
                            "recordedByUid" to uid,
                            "recordedByName" to currentUserName().take(120),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (nextStatus == ProductStatus.LOW_STOCK || nextStatus == ProductStatus.OUT_OF_STOCK) {
                        val alertRef = db.collection("notifications").document()
                        txn.set(
                            alertRef,
                            mapOf(
                                "userId" to "ALL_STAFF",
                                "title" to "Low Stock: ${item.productName}".take(140),
                                "message" to "${item.productName} is down to ${formatKg(nextStock)} (min ${formatKg(minStock)}).".take(500),
                                "type" to NotificationType.LOW_STOCK.name,
                                "relatedId" to item.productId,
                                "readFlag" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                txn.update(
                    orderRef,
                    mapOf(
                        "status" to newStatus.name,
                        "stockDeducted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        } else {
            db.collection("orders").document(order.id).update(
                mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

        // Notify customer
        db.collection("notifications").document().set(
            mapOf(
                "userId" to order.userId,
                "title" to "Order ${order.orderNumber}: ${newStatus.labelEn}".take(140),
                "message" to "Your order status is now ${newStatus.labelEn}.".take(500),
                "type" to if (newStatus == OrderStatus.DISPATCHED || newStatus == OrderStatus.DELIVERED) NotificationType.DELIVERY.name else NotificationType.ORDER.name,
                "relatedId" to order.id,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeAudit(uid, "UPDATE_ORDER_STATUS", "order", order.id, "${order.orderNumber} -> ${newStatus.name}")
    }

    internal suspend fun writeAudit(
        actorUid: String,
        action: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to currentUserName().take(120),
                    "action" to action.take(80),
                    "entityType" to entityType.take(60),
                    "entityId" to entityId.take(128),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort audit write
        }
    }

    internal fun computeProductStatus(stockKg: Double, minStockKg: Double): ProductStatus = when {
        stockKg <= 0.0 -> ProductStatus.OUT_OF_STOCK
        stockKg <= minStockKg -> ProductStatus.LOW_STOCK
        else -> ProductStatus.ACTIVE
    }

    internal inline fun <T> runCatchingFirestore(
        op: OperationType,
        path: String,
        block: () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    internal fun rethrowOrLog(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String?
    ): Nothing {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val ex = fsErr ?: (error as? Exception)
        if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }
}
