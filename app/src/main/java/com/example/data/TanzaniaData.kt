package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TanzaniaData {
    val regionsAndDistricts: Map<String, List<String>> = linkedMapOf(
        "Dar es Salaam" to listOf("Ilala", "Kinondoni", "Temeke", "Ubungo", "Kigamboni"),
        "Pwani" to listOf("Kibaha", "Bagamoyo", "Kisarawe", "Mkuranga", "Rufiji", "Mafia", "Kibiti"),
        "Arusha" to listOf("Arusha City", "Arumeru", "Karatu", "Longido", "Monduli", "Ngorongoro"),
        "Dodoma" to listOf("Dodoma City", "Bahi", "Chamwino", "Chemba", "Kondoa", "Kongwa", "Mpwapwa"),
        "Mwanza" to listOf("Nyamagana", "Ilemela", "Kwimba", "Magu", "Misungwi", "Sengerema", "Ukerewe"),
        "Morogoro" to listOf("Morogoro Urban", "Gairo", "Kilombero", "Kilosa", "Malinyi", "Mvomero", "Ulanga"),
        "Tanga" to listOf("Tanga City", "Handeni", "Kilindi", "Korogwe", "Lushoto", "Mkinga", "Muheza", "Pangani"),
        "Kilimanjaro" to listOf("Moshi Urban", "Hai", "Mwanga", "Rombo", "Same", "Siha"),
        "Mbeya" to listOf("Mbeya City", "Busokelo", "Chunya", "Kyela", "Mbarali", "Rungwe"),
        "Iringa" to listOf("Iringa Urban", "Kilolo", "Mufindi", "Iringa Rural"),
        "Tabora" to listOf("Tabora Urban", "Igunga", "Kaliua", "Nzega", "Sikonge", "Urambo", "Uyui"),
        "Singida" to listOf("Singida Urban", "Ikungi", "Iramba", "Itigi", "Manyoni", "Mkalama"),
        "Zanzibar Urban/West" to listOf("Mjini", "Magharibi A", "Magharibi B"),
        "Lindi" to listOf("Lindi Urban", "Kilwa", "Liwale", "Nachingwea", "Ruangwa"),
        "Mtwara" to listOf("Mtwara Urban", "Masasi", "Nanyumbu", "Newala", "Tandahimba"),
        "Ruvuma" to listOf("Songea Urban", "Mbinga", "Namtumbo", "Nyasa", "Tunduru"),
        "Kigoma" to listOf("Kigoma-Ujiji", "Buhigwe", "Kakonko", "Kasulu", "Kibondo", "Uvinza"),
        "Kagera" to listOf("Bukoba Urban", "Biharamulo", "Karagwe", "Kyerwa", "Missenyi", "Muleba", "Ngara"),
        "Mara" to listOf("Musoma Urban", "Bunda", "Butiama", "Rorya", "Serengeti", "Tarime"),
        "Shinyanga" to listOf("Shinyanga Urban", "Kahama", "Kishapu", "Msalala", "Ushetu"),
        "Geita" to listOf("Geita", "Bukombe", "Chato", "Mbogwe", "Nyang'hwale"),
        "Simiyu" to listOf("Bariadi", "Busega", "Itilima", "Maswa", "Meatu"),
        "Manyara" to listOf("Babati Urban", "Hanang", "Kiteto", "Mbulu", "Simanjiro"),
        "Njombe" to listOf("Njombe Urban", "Ludewa", "Makete", "Wanging'ombe"),
        "Songwe" to listOf("Vwawa", "Ileje", "Momba", "Songwe"),
        "Katavi" to listOf("Mpanda", "Mlele", "Tanganyika"),
        "Rukwa" to listOf("Sumbawanga Urban", "Kalambo", "Nkasi")
    )

    val regions: List<String> = regionsAndDistricts.keys.toList()

    fun districtsFor(region: String): List<String> =
        regionsAndDistricts[region] ?: listOf("Ilala")

    val darAreasByDistrict: Map<String, List<String>> = linkedMapOf(
        "Ilala" to listOf(
            "Kariakoo", "Upanga", "Kisutu", "Posta", "Buguruni",
            "Vingunguti", "Tabata", "Segerea", "Kiwalani", "Ukonga", "Gongo la Mboto"
        ),
        "Kinondoni" to listOf(
            "Masaki", "Oysterbay", "Mikocheni", "Msasani", "Mwenge",
            "Kijitonyama", "Sinza", "Magomeni", "Kawe", "Mbezi Beach", "Kunduchi"
        ),
        "Temeke" to listOf(
            "Chang'ombe", "Kurasini", "Temeke Mwisho", "Tandika",
            "Mbagala", "Yombo Vituka", "Azimio", "Mtoni"
        ),
        "Ubungo" to listOf(
            "Ubungo", "Manzese", "Mabibo", "Makuburi",
            "Kimara", "Mbezi Luis", "Kibamba", "Goba"
        ),
        "Kigamboni" to listOf(
            "Kigamboni Ferry", "Mji Mwema", "Kijichi",
            "Kibada", "Gezaulole", "Vijibweni", "Somangila"
        )
    )

    private val darOuterAreas = setOf(
        "Gongo la Mboto", "Ukonga", "Kunduchi", "Mbezi Beach",
        "Mbagala", "Mbezi Luis", "Kibamba", "Goba", "Gezaulole", "Somangila"
    )

    private val darCoreAreas = setOf(
        "Kariakoo", "Upanga", "Kisutu", "Posta", "Buguruni",
        "Vingunguti", "Chang'ombe", "Kurasini", "Magomeni"
    )

    data class DarDistrictRate(
        val district: String,
        val baseFeeTzs: Long,
        val coreFeeTzs: Long,
        val outerFeeTzs: Long,
        val etaEn: String,
        val etaSw: String,
        val noteEn: String? = null,
        val noteSw: String? = null
    )

    data class DeliveryFeeQuote(
        val feeTzs: Long,
        val districtBaseFeeTzs: Long,
        val adjustmentTzs: Long,
        val zoneLabelEn: String,
        val zoneLabelSw: String,
        val etaEn: String,
        val etaSw: String
    )

    val darDistrictRates: List<DarDistrictRate> = listOf(
        DarDistrictRate(
            district = "Ilala",
            baseFeeTzs = 8_000L,
            coreFeeTzs = 7_000L,
            outerFeeTzs = 12_000L,
            etaEn = "30–60 min",
            etaSw = "Dakika 30–60"
        ),
        DarDistrictRate(
            district = "Kinondoni",
            baseFeeTzs = 10_000L,
            coreFeeTzs = 8_000L,
            outerFeeTzs = 14_000L,
            etaEn = "45–75 min",
            etaSw = "Dakika 45–75"
        ),
        DarDistrictRate(
            district = "Temeke",
            baseFeeTzs = 10_000L,
            coreFeeTzs = 8_000L,
            outerFeeTzs = 14_000L,
            etaEn = "45–75 min",
            etaSw = "Dakika 45–75"
        ),
        DarDistrictRate(
            district = "Ubungo",
            baseFeeTzs = 11_000L,
            coreFeeTzs = 11_000L,
            outerFeeTzs = 15_000L,
            etaEn = "50–80 min",
            etaSw = "Dakika 50–80"
        ),
        DarDistrictRate(
            district = "Kigamboni",
            baseFeeTzs = 15_000L,
            coreFeeTzs = 15_000L,
            outerFeeTzs = 18_000L,
            etaEn = "60–100 min",
            etaSw = "Dakika 60–100",
            noteEn = "Includes ferry / bridge crossing",
            noteSw = "Inajumuisha kivuko / daraja"
        )
    )

    private val darDistrictRatesByName: Map<String, DarDistrictRate> =
        darDistrictRates.associateBy { it.district.lowercase(Locale.US) }

    fun rateForDarDistrict(district: String): DarDistrictRate? =
        darDistrictRatesByName[district.trim().lowercase(Locale.US)]

    fun areasForDarDistrict(district: String): List<String> =
        darAreasByDistrict[district].orEmpty()

    fun deliveryFeeQuote(region: String, district: String, area: String? = null): DeliveryFeeQuote {
        if (!region.trim().equals("Dar es Salaam", ignoreCase = true)) {
            return DeliveryFeeQuote(
                feeTzs = 25_000L,
                districtBaseFeeTzs = 25_000L,
                adjustmentTzs = 0L,
                zoneLabelEn = "Upcountry / regional dispatch",
                zoneLabelSw = "Usafirishaji wa mikoani",
                etaEn = "Next day / coordinated",
                etaSw = "Kesho / kwa makubaliano"
            )
        }
        val rate = rateForDarDistrict(district) ?: DarDistrictRate(
            district = district.ifBlank { "Dar es Salaam" },
            baseFeeTzs = 10_000L,
            coreFeeTzs = 8_000L,
            outerFeeTzs = 14_000L,
            etaEn = "45–75 min",
            etaSw = "Dakika 45–75"
        )
        val cleanArea = area?.trim().orEmpty()
        return when {
            cleanArea.isNotEmpty() && cleanArea in darCoreAreas -> DeliveryFeeQuote(
                feeTzs = rate.coreFeeTzs,
                districtBaseFeeTzs = rate.baseFeeTzs,
                adjustmentTzs = rate.coreFeeTzs - rate.baseFeeTzs,
                zoneLabelEn = if (rate.coreFeeTzs < rate.baseFeeTzs) "Central zone discount" else "Standard district rate",
                zoneLabelSw = if (rate.coreFeeTzs < rate.baseFeeTzs) "Punguzo la eneo la kati" else "Bei ya kawaida ya wilaya",
                etaEn = rate.etaEn,
                etaSw = rate.etaSw
            )
            cleanArea.isNotEmpty() && cleanArea in darOuterAreas -> DeliveryFeeQuote(
                feeTzs = rate.outerFeeTzs,
                districtBaseFeeTzs = rate.baseFeeTzs,
                adjustmentTzs = rate.outerFeeTzs - rate.baseFeeTzs,
                zoneLabelEn = "Outer neighborhood surcharge",
                zoneLabelSw = "Nyongeza ya eneo la pembezoni",
                etaEn = rate.etaEn,
                etaSw = rate.etaSw
            )
            else -> DeliveryFeeQuote(
                feeTzs = rate.baseFeeTzs,
                districtBaseFeeTzs = rate.baseFeeTzs,
                adjustmentTzs = 0L,
                zoneLabelEn = rate.noteEn ?: "Standard ${rate.district} rate",
                zoneLabelSw = rate.noteSw ?: "Bei ya kawaida ${rate.district}",
                etaEn = rate.etaEn,
                etaSw = rate.etaSw
            )
        }
    }

    fun deliveryFeeTzs(region: String, district: String, area: String? = null): Long =
        deliveryFeeQuote(region, district, area).feeTzs

    val deliveryWindows: List<Pair<String, String>> = listOf(
        "Morning (07:00–10:00)" to "Asubuhi (07:00–10:00)",
        "Midday (10:00–13:00)" to "Mchana (10:00–13:00)",
        "Afternoon (13:00–17:00)" to "Alasiri (13:00–17:00)",
        "Next Day" to "Kesho"
    )

    fun normalizeTzPhone(input: String): String {
        val digits = input.filter { it.isDigit() }
        return when {
            digits.startsWith("255") && digits.length >= 12 -> "+${digits.take(12)}"
            digits.startsWith("0") && digits.length >= 10 -> "+255${digits.drop(1).take(9)}"
            digits.length == 9 && (digits.startsWith("6") || digits.startsWith("7")) -> "+255$digits"
            input.startsWith("+255") -> input.trim()
            else -> input.trim()
        }
    }

    fun isValidTzPhone(input: String): Boolean {
        val normalized = normalizeTzPhone(input)
        return Regex("^\\+255[67]\\d{8}$").matches(normalized)
    }
}

fun formatTzs(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return "TZS ${nf.format(amount)}"
}

fun formatKg(kg: Double): String {
    return if (kg % 1.0 == 0.0) {
        "${kg.toLong()} kg"
    } else {
        String.format(Locale.US, "%.1f kg", kg)
    }
}

fun formatDate(millis: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US).format(Date(millis))
}

data class AppStrings(val lang: String) {
    val isSw: Boolean get() = lang == "sw"

    val appBrand: String = "DALKASH MEAT SUPPLY"
    val tagline: String get() = if (isSw) "Usambazaji wa Nyama Bora • Dar es Salaam & Tanzania" else "Premium Beef & Meat Distribution • Dar es Salaam & Tanzania"
    val signInWithGoogle: String get() = if (isSw) "Ingia kwa Google" else "Sign in with Google"
    val signOut: String get() = if (isSw) "Toka" else "Sign Out"
    val switchLanguage: String get() = if (isSw) "EN" else "SW"

    // Navigation
    val navShop: String get() = if (isSw) "Duka" else "Shop"
    val navCart: String get() = if (isSw) "Kikapu" else "Cart"
    val navMyOrders: String get() = if (isSw) "Oda Zangu" else "My Orders"
    val navDashboard: String get() = if (isSw) "Dashibodi" else "Dashboard"
    val navProducts: String get() = if (isSw) "Bidhaa" else "Products"
    val navOrders: String get() = if (isSw) "Oda" else "Orders"
    val navStock: String get() = if (isSw) "Stoo" else "Stock"
    val navMore: String get() = if (isSw) "Zaidi" else "More"

    val customerPortal: String get() = if (isSw) "Lango la Mteja" else "Customer Portal"
    val adminPortal: String get() = if (isSw) "Usimamizi" else "Admin Suite"

    // Common
    val save: String get() = if (isSw) "Hifadhi" else "Save"
    val cancel: String get() = if (isSw) "Ghairi" else "Cancel"
    val close: String get() = if (isSw) "Funga" else "Close"
    val search: String get() = if (isSw) "Tafuta..." else "Search..."
    val add: String get() = if (isSw) "Ongeza" else "Add"
    val exportPdf: String get() = if (isSw) "Hamisha PDF" else "Export PDF"
    val exportExcel: String get() = if (isSw) "Hamisha Excel" else "Export Excel"
    val print: String get() = if (isSw) "Chapisha" else "Print"
    val shareWhatsapp: String get() = if (isSw) "Tuma WhatsApp" else "WhatsApp"
    val all: String get() = if (isSw) "Zote" else "All"
    val retail: String get() = if (isSw) "Rejareja" else "Retail"
    val wholesale: String get() = if (isSw) "Jumla" else "Wholesale"
    val delivery: String get() = if (isSw) "Usafirishaji" else "Delivery"
    val collection: String get() = if (isSw) "Kuchukua" else "Collection"
    val retry: String get() = if (isSw) "Jaribu Tena" else "Retry"
    val total: String get() = if (isSw) "Jumla" else "Total"
    val status: String get() = if (isSw) "Hali" else "Status"
    val date: String get() = if (isSw) "Tarehe" else "Date"
    val loading: String get() = if (isSw) "Inapakia..." else "Loading..."

    // Dashboard KPIs
    val dailySales: String get() = if (isSw) "Mauzo ya Leo" else "Daily Sales"
    val monthlySales: String get() = if (isSw) "Mauzo ya Mwezi" else "Monthly Sales"
    val annualSales: String get() = if (isSw) "Mauzo ya Mwaka" else "Annual Sales"
    val totalCustomers: String get() = if (isSw) "Wateja Wote" else "Customers"
    val totalOrders: String get() = if (isSw) "Oda Zote" else "Total Orders"
    val pendingOrders: String get() = if (isSw) "Oda Zinazosubiri" else "Pending"
    val completedOrders: String get() = if (isSw) "Zilizokamilika" else "Completed"
    val availableStock: String get() = if (isSw) "Stoo Iliyopo" else "Stock (kg)"
    val totalExpenses: String get() = if (isSw) "Gharama Zote" else "Expenses"
    val outstandingPayments: String get() = if (isSw) "Madeni" else "Outstanding"
    val grossProfit: String get() = if (isSw) "Faida Ghafi" else "Gross Profit"
    val netProfit: String get() = if (isSw) "Faida Halisi" else "Net Profit"

    // Ordering
    val addToCart: String get() = if (isSw) "Weka Kikapuni" else "Add to Cart"
    val placeOrder: String get() = if (isSw) "Tuma Oda" else "Submit Order"
    val cartEmpty: String get() = if (isSw) "Kikapu chako ni tupu" else "Your cart is empty"
    val browseMeatHint: String get() = if (isSw) "Chagua nyama safi na uweke kilo unazohitaji." else "Browse fresh meat cuts and enter your desired weight in kg."
    val deliveryFee: String get() = if (isSw) "Gharama ya Usafiri" else "Delivery Charge"
    val subtotal: String get() = if (isSw) "Jumla Ndogo" else "Subtotal"
    val paymentNote: String get() = if (isSw) "Malipo hayathibitishwi hadi yatakapohakikiwa na mtoa huduma au mhasibu." else "Payments remain pending verification until confirmed by the payment provider or accountant."
}
