package com.example

import com.example.data.MeatProduct
import com.example.data.MeatSpecies
import com.example.data.SalesPeriod
import com.example.data.SalesRecordInput
import com.example.data.SalesReportEngine
import com.example.data.StockAlertEngine
import com.example.data.StockHealth
import com.example.data.TanzaniaData
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun darDistrictBaseFees_matchAllFiveDistricts() {
    assertEquals(8_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Ilala"))
    assertEquals(10_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Kinondoni"))
    assertEquals(10_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Temeke"))
    assertEquals(11_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Ubungo"))
    assertEquals(15_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Kigamboni"))
  }

  @Test
  fun darDistrictZoneAdjustments_andUpcountryFees() {
    assertEquals(7_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Ilala", "Kariakoo"))
    assertEquals(12_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Ilala", "Gongo la Mboto"))
    assertEquals(14_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Kinondoni", "Kunduchi"))
    assertEquals(15_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Ubungo", "Goba"))
    assertEquals(18_000L, TanzaniaData.deliveryFeeTzs("Dar es Salaam", "Kigamboni", "Gezaulole"))
    assertEquals(25_000L, TanzaniaData.deliveryFeeTzs("Arusha", "Arusha City"))

    val kigamboniQuote = TanzaniaData.deliveryFeeQuote("Dar es Salaam", "Kigamboni", "Gezaulole")
    assertEquals(15_000L, kigamboniQuote.districtBaseFeeTzs)
    assertEquals(3_000L, kigamboniQuote.adjustmentTzs)
    assertEquals(18_000L, kigamboniQuote.feeTzs)
  }

  @Test
  fun salesReportEngine_aggregatesAllPeriodsAndExcludesCancelled() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.MAY, 20, 14, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun atDaysAgo(days: Int): Long = Calendar.getInstance().apply {
      timeInMillis = now
      add(Calendar.DAY_OF_YEAR, -days)
    }.timeInMillis

    val records = listOf(
      SalesRecordInput("1", "ORD-1", "Mama Asha", "Dar es Salaam", "Ilala", "RETAIL", 5.0, 50_000L, 8_000L, 58_000L, "DELIVERED", "PAID", now),
      SalesRecordInput("2", "ORD-2", "Hotel X", "Dar es Salaam", "Kinondoni", "WHOLESALE", 20.0, 200_000L, 10_000L, 210_000L, "CONFIRMED", "UNPAID", atDaysAgo(3)),
      SalesRecordInput("3", "ORD-3", "Butchery Y", "Dar es Salaam", "Temeke", "WHOLESALE", 10.0, 100_000L, 10_000L, 110_000L, "DELIVERED", "PAID", atDaysAgo(15)),
      SalesRecordInput("4", "ORD-4", "Client Z", "Arusha", "Arusha City", "RETAIL", 4.0, 40_000L, 25_000L, 65_000L, "DELIVERED", "PAID", atDaysAgo(60)),
      SalesRecordInput("5", "ORD-5", "Cancelled", "Dar es Salaam", "Ilala", "RETAIL", 2.0, 20_000L, 8_000L, 28_000L, "CANCELLED", "UNPAID", now)
    )

    val daily = SalesReportEngine.buildSummary(records, SalesPeriod.DAILY, now)
    assertEquals(1, daily.orderCount)
    assertEquals(58_000L, daily.totalSalesTzs)

    val weekly = SalesReportEngine.buildSummary(records, SalesPeriod.WEEKLY, now)
    assertEquals(2, weekly.orderCount)
    assertEquals(268_000L, weekly.totalSalesTzs)
    assertEquals(210_000L, weekly.wholesaleSalesTzs)
    assertEquals(58_000L, weekly.retailSalesTzs)

    val monthly = SalesReportEngine.buildSummary(records, SalesPeriod.MONTHLY, now)
    assertEquals(3, monthly.orderCount)
    assertEquals(378_000L, monthly.totalSalesTzs)
    assertEquals("Kinondoni", monthly.darDistrictTotals.first().first)

    val annual = SalesReportEngine.buildSummary(records, SalesPeriod.ANNUAL, now)
    assertEquals(4, annual.orderCount)
    assertEquals(443_000L, annual.totalSalesTzs)
  }

  @Test
  fun stockAlertEngine_classifiesSpeciesAndEvaluatesThresholds() {
    assertEquals(MeatSpecies.BEEF, StockAlertEngine.classifySpecies("Beef Fillet", "Fillet ya Ng'ombe", "Steak Cuts"))
    assertEquals(MeatSpecies.GOAT, StockAlertEngine.classifySpecies("Goat Ribs", "Mbavu za Mbuzi", "Goat Cuts"))
    assertEquals(MeatSpecies.LAMB, StockAlertEngine.classifySpecies("Lamb Tail", "Mkia wa Kondoo", "Other Meat Products"))

    assertEquals(StockHealth.OUT_OF_STOCK, StockAlertEngine.evaluateHealth(0.0, 20.0))
    assertEquals(StockHealth.LOW, StockAlertEngine.evaluateHealth(12.0, 20.0))
    assertEquals(StockHealth.HEALTHY, StockAlertEngine.evaluateHealth(50.0, 20.0))

    val products = listOf(
      MeatProduct(id = "p1", name = "Beef Sirloin", category = "Steak Cuts", stockKg = 60.0, minStockKg = 20.0),
      MeatProduct(id = "p2", name = "Goat Shoulder", category = "Goat Cuts", stockKg = 10.0, minStockKg = 20.0),
      MeatProduct(id = "p3", name = "Lamb Tail", category = "Lamb Cuts", stockKg = 0.0, minStockKg = 15.0)
    )
    val summary = StockAlertEngine.summarizeWarehouse(products)
    assertEquals(3, summary.totalCount)
    assertEquals(1, summary.healthyCount)
    assertEquals(1, summary.lowCount)
    assertEquals(1, summary.outOfStockCount)
    assertEquals(1, summary.beefCount)
    assertEquals(1, summary.goatCount)
    assertEquals(1, summary.lambCount)
    assertEquals("p3", summary.alertProducts.first().id)
  }
}
