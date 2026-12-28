package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val labelEn: String, val labelSw: String) {
    SUPER_ADMIN("Super Administrator", "Msimamizi Mkuu"),
    BUSINESS_MANAGER("Business Manager", "Meneja wa Biashara"),
    SALES_OFFICER("Sales Officer", "Afisa Mauzo"),
    STOREKEEPER("Storekeeper", "Mtunza Stoo"),
    ACCOUNTANT("Accountant", "Mhasibu"),
    DELIVERY_MANAGER("Delivery Manager", "Meneja Usafirishaji"),
    DRIVER("Driver", "Dereva"),
    CUSTOMER("Customer", "Mteja");

    fun isStaffRole(): Boolean = this != CUSTOMER
    fun isAdminRole(): Boolean = this == SUPER_ADMIN || this == BUSINESS_MANAGER
    fun canManageInventory(): Boolean = this in listOf(SUPER_ADMIN, BUSINESS_MANAGER, STOREKEEPER)
    fun canManagePayments(): Boolean = this in listOf(SUPER_ADMIN, BUSINESS_MANAGER, ACCOUNTANT, SALES_OFFICER)
    fun canManageDeliveries(): Boolean = this in listOf(SUPER_ADMIN, BUSINESS_MANAGER, DELIVERY_MANAGER, DRIVER)
    fun canManageOrders(): Boolean = this in listOf(SUPER_ADMIN, BUSINESS_MANAGER, SALES_OFFICER, STOREKEEPER, DELIVERY_MANAGER)

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class CustomerCategory(val labelEn: String, val labelSw: String) {
    BUTCHERY("Butchery", "Bucha"),
    HOTEL("Hotel", "Hoteli"),
    RESTAURANT("Restaurant", "Mgahawa"),
    SUPERMARKET("Supermarket", "Duka Kubwa"),
    MEAT_TRADER("Meat Trader", "Mfanyabiashara wa Nyama"),
    INDIVIDUAL("Individual", "Mteja Binafsi"),
    INSTITUTION("Institution", "Taasisi");

    companion object {
        fun fromRaw(raw: String?): CustomerCategory =
            entries.firstOrNull { it.name == raw } ?: INDIVIDUAL
    }
}

enum class ProductStatus(val labelEn: String, val labelSw: String) {
    ACTIVE("Available", "Inapatikana"),
    LOW_STOCK("Low Stock", "Stoo Ndogo"),
    OUT_OF_STOCK("Out of Stock", "Imeisha"),
    INACTIVE("Inactive", "Haipatikani");

    companion object {
        fun fromRaw(raw: String?): ProductStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderStatus(val labelEn: String, val labelSw: String) {
    PENDING("Pending", "Inasubiri"),
    CONFIRMED("Confirmed", "Imethibitishwa"),
    PROCESSING("Processing", "Inaandaliwa"),
    READY_FOR_COLLECTION("Ready for Collection", "Tayari Kuchukuliwa"),
    DISPATCHED("Dispatched", "Imetumwa"),
    DELIVERED("Delivered", "Imefikishwa"),
    CANCELLED("Cancelled", "Imeghairiwa");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val labelEn: String, val labelSw: String) {
    UNPAID("Unpaid", "Haijalipwa"),
    PENDING_VERIFICATION("Awaiting Verification", "Inasubiri Uthibitisho"),
    PARTIAL("Partial", "Nusu"),
    PAID("Paid", "Imelipwa");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class PaymentMethod(val labelEn: String, val labelSw: String) {
    CASH("Cash", "Taslimu"),
    MPESA("M-Pesa", "M-Pesa"),
    AIRTEL_MONEY("Airtel Money", "Airtel Money"),
    TIGO_PESA("Tigo Pesa", "Tigo Pesa"),
    HALOPESA("HaloPesa", "HaloPesa"),
    BANK_TRANSFER("Bank Transfer", "Benki");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentRecordStatus(val labelEn: String, val labelSw: String) {
    PENDING_VERIFICATION("Pending Verification", "Inasubiri Uthibitisho"),
    CONFIRMED("Confirmed", "Imethibitishwa"),
    REJECTED("Rejected", "Imekataliwa");

    companion object {
        fun fromRaw(raw: String?): PaymentRecordStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class StockMovementType(val labelEn: String, val labelSw: String, val increases: Boolean?) {
    OPENING("Opening Stock", "Stoo ya Kufungulia", true),
    RECEIVED("Meat Received", "Nyama Iliyopokelewa", true),
    SALE("Meat Sold", "Mauzo", false),
    TRANSFER("Stock Transfer", "Uhamisho wa Stoo", false),
    ADJUSTMENT("Adjustment", "Marekebisho", null),
    DAMAGED("Damaged / Condemned", "Iliyoharibika", false),
    WASTAGE("Wastage", "Upotevu", false);

    companion object {
        fun fromRaw(raw: String?): StockMovementType =
            entries.firstOrNull { it.name == raw } ?: ADJUSTMENT
    }
}

enum class ExpenseCategory(val labelEn: String, val labelSw: String) {
    MEAT_PURCHASE("Meat Purchasing", "Ununuzi wa Nyama"),
    TRANSPORT("Transportation", "Usafirishaji"),
    FUEL("Fuel", "Mafuta"),
    PACKAGING("Packaging", "Vifungashio"),
    PAYROLL("Employee Payments", "Mishahara"),
    ELECTRICITY("Electricity", "Umeme"),
    WATER("Water", "Maji"),
    OTHER("Other Operational", "Gharama Nyingine");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class VehicleType(val labelEn: String, val labelSw: String) {
    REFRIGERATED_VAN("Refrigerated Van", "Gari la Baridi"),
    PICKUP("Pickup", "Pikapu"),
    MOTORCYCLE("Motorcycle", "Pikipiki"),
    TRUCK("Truck", "Lori");

    companion object {
        fun fromRaw(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: PICKUP
    }
}

enum class DeliveryStatus(val labelEn: String, val labelSw: String) {
    ASSIGNED("Assigned", "Imepangiwa"),
    DISPATCHED("Dispatched", "Imetoka"),
    IN_TRANSIT("In Transit", "Njiani"),
    DELIVERED("Delivered", "Imefikishwa"),
    FAILED("Failed", "Imeshindikana");

    companion object {
        fun fromRaw(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: ASSIGNED
    }
}

enum class NotificationType(val labelEn: String) {
    ORDER("Order"),
    PAYMENT("Payment"),
    DELIVERY("Delivery"),
    LOW_STOCK("Low Stock"),
    DEBT("Outstanding Balance"),
    SYSTEM("System");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

val MEAT_CATEGORIES = listOf(
    "Beef Carcass",
    "Beef Cuts",
    "Steak Cuts",
    "Goat Cuts",
    "Lamb Cuts",
    "Minced & Processed",
    "Offal",
    "Bones",
    "Other Meat Products"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val businessName: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val customerCategory: String = CustomerCategory.INDIVIDUAL.name,
    val region: String = "Dar es Salaam",
    val district: String = "Ilala",
    val streetAddress: String = "",
    val preferredLang: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeatProduct(
    @DocumentId val id: String = "",
    val catalogScope: String = "DALKASH",
    val name: String = "",
    val nameSw: String = "",
    val category: String = "Beef Cuts",
    val description: String = "",
    val imageKey: String = "steak",
    val wholesalePriceTzs: Long = 0L,
    val retailPriceTzs: Long = 0L,
    val stockKg: Double = 0.0,
    val minStockKg: Double = 20.0,
    val status: String = ProductStatus.ACTIVE.name,
    val demoFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PriceHistory(
    @DocumentId val id: String = "",
    val catalogScope: String = "DALKASH",
    val productId: String = "",
    val productName: String = "",
    val previousWholesaleTzs: Long = 0L,
    val previousRetailTzs: Long = 0L,
    val wholesalePriceTzs: Long = 0L,
    val retailPriceTzs: Long = 0L,
    val reason: String = "",
    val changedByUid: String = "",
    val changedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val businessName: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val region: String = "Dar es Salaam",
    val district: String = "Ilala",
    val streetAddress: String = "",
    val category: String = CustomerCategory.INDIVIDUAL.name,
    val totalOrdersCount: Long = 0L,
    val totalSpentTzs: Long = 0L,
    val outstandingBalanceTzs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryRecord(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val openingKg: Double = 0.0,
    val receivedKg: Double = 0.0,
    val soldKg: Double = 0.0,
    val transferredKg: Double = 0.0,
    val adjustedKg: Double = 0.0,
    val damagedKg: Double = 0.0,
    val wastageKg: Double = 0.0,
    val closingKg: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val type: String = StockMovementType.RECEIVED.name,
    val quantityKg: Double = 0.0,
    val previousStockKg: Double = 0.0,
    val newStockKg: Double = 0.0,
    val referenceOrderId: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeatOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerCategory: String = CustomerCategory.INDIVIDUAL.name,
    val fulfillmentType: String = "DELIVERY",
    val region: String = "Dar es Salaam",
    val district: String = "Ilala",
    val streetAddress: String = "",
    val deliveryFeeTzs: Long = 0L,
    val subtotalTzs: Long = 0L,
    val totalTzs: Long = 0L,
    val totalKg: Double = 0.0,
    val paidTzs: Long = 0L,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val status: String = OrderStatus.PENDING.name,
    val priceTier: String = "RETAIL",
    val notes: String = "",
    val assignedDriverId: String = "",
    val assignedDriverName: String = "",
    val assignedVehicleReg: String = "",
    val stockDeducted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantityKg: Double = 0.0,
    val pricePerKgTzs: Long = 0L,
    val lineTotalTzs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val method: String = PaymentMethod.MPESA.name,
    val reference: String = "",
    val amountTzs: Long = 0L,
    val balanceAfterTzs: Long = 0L,
    val status: String = PaymentRecordStatus.PENDING_VERIFICATION.name,
    val notes: String = "",
    val recordedByUid: String = "",
    val confirmedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverRecord(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val licenseNumber: String = "",
    val status: String = "AVAILABLE",
    val assignedUserId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VehicleRecord(
    @DocumentId val id: String = "",
    val registrationNumber: String = "",
    val vehicleType: String = VehicleType.REFRIGERATED_VAN.name,
    val capacityKg: Double = 500.0,
    val status: String = "AVAILABLE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val vehicleId: String = "",
    val vehicleReg: String = "",
    val vehicleType: String = VehicleType.PICKUP.name,
    val destinationRegion: String = "Dar es Salaam",
    val destinationDistrict: String = "Ilala",
    val destinationAddress: String = "",
    val deliveryChargeTzs: Long = 0L,
    val status: String = DeliveryStatus.ASSIGNED.name,
    val proofOfDeliveryNote: String = "",
    val recipientName: String = "",
    val dispatchedAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val description: String = "",
    val amountTzs: Long = 0L,
    val vendorName: String = "",
    val receiptRef: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportSnapshot(
    @DocumentId val id: String = "",
    val reportType: String = "",
    val periodLabel: String = "",
    val totalSalesTzs: Long = 0L,
    val totalExpensesTzs: Long = 0L,
    val netProfitTzs: Long = 0L,
    val generatedByUid: String = "",
    val generatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = NotificationType.SYSTEM.name,
    val relatedId: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartLine(
    val product: MeatProduct,
    val quantityKg: Double
) {
    fun unitPriceTzs(wholesale: Boolean): Long =
        if (wholesale) product.wholesalePriceTzs else product.retailPriceTzs

    fun lineTotalTzs(wholesale: Boolean): Long =
        (unitPriceTzs(wholesale) * quantityKg).toLong()
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
