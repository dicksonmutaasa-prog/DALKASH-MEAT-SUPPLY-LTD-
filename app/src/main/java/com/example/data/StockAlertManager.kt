package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

enum class MeatSpecies(val labelEn: String, val labelSw: String) {
    ALL("All", "Zote"),
    BEEF("Beef", "Ng'ombe"),
    GOAT("Goat", "Mbuzi"),
    LAMB("Lamb", "Kondoo")
}

enum class StockHealth(val labelEn: String, val labelSw: String) {
    HEALTHY("In Stock", "Ipo Stoo"),
    LOW("Low Stock", "Stoo Ndogo"),
    OUT_OF_STOCK("Out of Stock", "Imeisha")
}

data class WarehouseStockSummary(
    val totalCount: Int,
    val healthyCount: Int,
    val lowCount: Int,
    val outOfStockCount: Int,
    val beefCount: Int,
    val goatCount: Int,
    val lambCount: Int,
    val alertProducts: List<MeatProduct>
) {
    val totalAlerts: Int get() = lowCount + outOfStockCount
}

object StockAlertEngine {

    fun classifySpecies(name: String, nameSw: String = "", category: String = ""): MeatSpecies {
        val text = "$name $nameSw $category".lowercase()
        return when {
            listOf("goat", "mbuzi", "chevon", "kid ").any { it in text } -> MeatSpecies.GOAT
            listOf("lamb", "kondoo", "mutton", "sheep").any { it in text } -> MeatSpecies.LAMB
            listOf(
                "beef", "ng'ombe", "ngombe", "carcass", "mzoga", "sirloin", "fillet",
                "topside", "round", "chuck", "brisket", "rib", "mbavu", "minced",
                "kusaga", "liver", "ini", "kidney", "figo", "heart", "moyo",
                "tripe", "utumbo", "tongue", "ulimi", "bone", "mifupa", "nundu",
                "mguu", "kongoro", "steak", "offal", "oxtail"
            ).any { it in text } -> MeatSpecies.BEEF
            else -> MeatSpecies.BEEF
        }
    }

    fun classifySpecies(product: MeatProduct): MeatSpecies =
        classifySpecies(product.name, product.nameSw, product.category)

    fun evaluateHealth(stockKg: Double, minStockKg: Double): StockHealth = when {
        stockKg <= 0.0 -> StockHealth.OUT_OF_STOCK
        minStockKg > 0.0 && stockKg <= minStockKg -> StockHealth.LOW
        else -> StockHealth.HEALTHY
    }

    fun evaluateHealth(product: MeatProduct): StockHealth =
        if (product.status == ProductStatus.OUT_OF_STOCK.name) StockHealth.OUT_OF_STOCK
        else evaluateHealth(product.stockKg, product.minStockKg)

    /**
     * Normalized fill ratio [0f..1f] for visual stock bars relative to a healthy buffer
     * of 3x the minimum stock threshold (at least 30 kg).
     */
    fun stockFillRatio(stockKg: Double, minStockKg: Double): Float {
        if (stockKg <= 0.0) return 0f
        val healthyTarget = (minStockKg * 3.0).coerceAtLeast(30.0)
        return (stockKg / healthyTarget).toFloat().coerceIn(0.04f, 1f)
    }

    fun summarizeWarehouse(products: List<MeatProduct>): WarehouseStockSummary {
        val active = products.filter { it.status != ProductStatus.INACTIVE.name }
        var healthy = 0
        var low = 0
        var out = 0
        var beef = 0
        var goat = 0
        var lamb = 0
        val alerts = mutableListOf<MeatProduct>()

        active.forEach { p ->
            when (classifySpecies(p)) {
                MeatSpecies.BEEF -> beef++
                MeatSpecies.GOAT -> goat++
                MeatSpecies.LAMB -> lamb++
                MeatSpecies.ALL -> Unit
            }
            when (evaluateHealth(p)) {
                StockHealth.HEALTHY -> healthy++
                StockHealth.LOW -> {
                    low++
                    alerts.add(p)
                }
                StockHealth.OUT_OF_STOCK -> {
                    out++
                    alerts.add(p)
                }
            }
        }

        val sortedAlerts = alerts.sortedWith(
            compareBy<MeatProduct> {
                if (evaluateHealth(it) == StockHealth.OUT_OF_STOCK) 0 else 1
            }.thenBy { stockFillRatio(it.stockKg, it.minStockKg) }
        )

        return WarehouseStockSummary(
            totalCount = active.size,
            healthyCount = healthy,
            lowCount = low,
            outOfStockCount = out,
            beefCount = beef,
            goatCount = goat,
            lambCount = lamb,
            alertProducts = sortedAlerts
        )
    }
}

object LowStockNotifier {
    const val CHANNEL_ID = "dalkash_low_stock_alerts"
    private const val NOTIFICATION_ID = 4102
    private const val PREFS_NAME = "dalkash_stock_alerts_prefs"
    private const val KEY_ENABLED = "push_alerts_enabled"
    private const val KEY_LAST_SIGNATURE = "last_alert_signature"

    fun isAlertsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Warehouse Low Stock Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when wholesale beef, goat, or lamb cuts drop below minimum warehouse stock levels."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Fires a local Android push notification when wholesale cuts are low or out of stock.
     * Automatically deduplicates identical alert states unless [force] is true.
     */
    @SuppressLint("MissingPermission")
    fun maybeNotifyLowStock(
        context: Context,
        products: List<MeatProduct>,
        isSw: Boolean,
        force: Boolean = false
    ): Boolean {
        if (!force && !isAlertsEnabled(context)) return false
        if (!hasNotificationPermission(context)) return false

        val summary = StockAlertEngine.summarizeWarehouse(products)
        if (summary.alertProducts.isEmpty()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_SIGNATURE)
                .apply()
            return false
        }

        val signature = summary.alertProducts.joinToString("|") {
            "${it.id}:${StockAlertEngine.evaluateHealth(it).name}:${it.stockKg.toInt()}"
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_LAST_SIGNATURE, null) == signature) {
            return false
        }

        ensureChannel(context)

        val title = if (isSw) {
            "Tahadhari ya Stoo: Bidhaa ${summary.totalAlerts} Ziko Chini"
        } else {
            "Warehouse Alert: ${summary.totalAlerts} Low / Out-of-Stock Cut(s)"
        }

        val lines = summary.alertProducts.take(6).map { p ->
            val species = StockAlertEngine.classifySpecies(p)
            val speciesLabel = if (isSw) species.labelSw else species.labelEn
            val health = StockAlertEngine.evaluateHealth(p)
            val statusWord = if (health == StockHealth.OUT_OF_STOCK) {
                if (isSw) "IMEISHA" else "OUT"
            } else {
                if (isSw) "CHINI" else "LOW"
            }
            "• [$speciesLabel] ${p.name}: ${formatKg(p.stockKg)} / min ${formatKg(p.minStockKg)} ($statusWord)"
        }
        val extra = (summary.alertProducts.size - 6).takeIf { it > 0 }?.let {
            if (isSw) "\n+ bidhaa $it nyingine" else "\n+ $it more cut(s)"
        }.orEmpty()
        val body = lines.joinToString("\n") + extra

        val shortText = if (isSw) {
            "Imeisha: ${summary.outOfStockCount} • Stoo Ndogo: ${summary.lowCount} (Ng'ombe, Mbuzi, Kondoo)"
        } else {
            "Out: ${summary.outOfStockCount} • Low: ${summary.lowCount} wholesale cuts need restocking"
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            prefs.edit().putString(KEY_LAST_SIGNATURE, signature).apply()
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
