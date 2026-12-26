package com.example

import com.example.data.TanzaniaData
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
}
