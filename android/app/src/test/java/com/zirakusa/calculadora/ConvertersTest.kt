package com.zirakusa.calculadora

import com.zirakusa.calculadora.data.UnitChoices
import com.zirakusa.calculadora.data.recentFirst
import com.zirakusa.calculadora.engine.Category
import com.zirakusa.calculadora.engine.NumberStyle
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.engine.Units
import com.zirakusa.calculadora.ui.convert.ConverterState
import com.zirakusa.calculadora.ui.convert.RatesView
import com.zirakusa.calculadora.ui.convert.flag
import com.zirakusa.calculadora.ui.convert.unitState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class) // org.json is Android's
@Config(sdk = [34])
class ConvertersTest {
    private fun units(category: Category, value: String, from: String, to: String) =
        Units.convert(BigDecimal(value), category.unit(from), category.unit(to)).stripTrailingZeros().toPlainString()

    @Test fun unitsConvertExactly() {
        assertEquals("1.609344", units(Category.LENGTH, "1", "mi", "km"))
        assertEquals("212", units(Category.TEMPERATURE, "100", "°C", "°F"))
        assertEquals("-40", units(Category.TEMPERATURE, "-40", "°F", "°C"))
        assertEquals("0", units(Category.TEMPERATURE, "273.15", "K", "°C"))
        assertEquals("1024", units(Category.DATA, "1", "GB", "MB"))
        assertEquals("100", units(Category.MASS, "1", "qq", "lb"))
    }

    private val sample = """{"result":"success","base_code":"USD","time_last_update_unix":1763596800,"rates":{"USD":1,"EUR":0.912101,
        "MXN":18.3,"GTQ":7.7,"COP":4000,"PEN":3.75,"ARS":1000,"BRL":5.4,"CLP":930,"BOB":6.9,"PYG":7800,"bad":-1,"X1":2}}"""

    @Test fun ratesComeFromTheProviderReplyAndConvertBothWays() {
        val rates = Rates.parse(sample)
        assertEquals("USD", rates.base)
        assertNull(rates.rates["bad"])                         // odd codes and values are dropped
        assertEquals("91.2101", rates.convert(BigDecimal(100), "USD", "EUR")!!.stripTrailingZeros().toPlainString())
        assertEquals("1000", rates.convert(BigDecimal(1), "USD", "ARS")!!.stripTrailingZeros().toPlainString())
        assertNull(rates.convert(BigDecimal.ONE, "USD", "ZZZ"))
        assertThrows(IllegalArgumentException::class.java) { Rates.parse("""{"result":"error","error-type":"quota"}""") }
    }

    @Test fun theActiveRowIsTypedAndTheOthersFollow() {
        val rates = Rates.parse(sample)
        val state = ConverterState(listOf("USD", "USD", "EUR"), 4) { a, f, t -> rates.convert(a, f, t) }
        state.clear(); listOf("1", "0", "0").forEach(state::type)
        assertEquals(listOf("100", "100", "91,2101"), (0..2).map(state::shown))
        state.activate(2)                                      // typing in EUR now
        state.back(); state.back()
        assertEquals("91,21", state.shown(2))
        assertEquals("99,9999", state.shown(0))
        state.pick(1, "ZZZ")
        assertEquals("—", state.shown(1))
        state.type(","); state.type(",")
        assertEquals("91,21", state.shown(2))                  // a second comma is ignored
        assertEquals("🇺🇸", flag("USD")); assertEquals("🇪🇺", flag("EUR")); assertEquals("💱", flag("XAU"))
    }

    /** Saved rates always show; without any, the first download shows its silhouette and a failure the error with a way out. */
    @Test fun whatTheCurrencyScreenShows() {
        assertEquals(RatesView.READY, RatesView.of(hasRates = true, failed = false))
        assertEquals(RatesView.READY, RatesView.of(hasRates = true, failed = true))
        assertEquals(RatesView.LOADING, RatesView.of(hasRates = false, failed = false))
        assertEquals(RatesView.FAILED, RatesView.of(hasRates = false, failed = true))
    }

    /** The units the other converter had and we lacked: dm, µm, a, dm², mm², yd², gal imp, cm³, dm³, in³, ft³, °R, °Re, tons. */
    @Test fun theNewUnitsAreExact() {
        assertEquals("10", units(Category.LENGTH, "1", "m", "dm"))
        assertEquals("1000", units(Category.LENGTH, "1", "mm", "µm"))
        assertEquals("100", units(Category.AREA, "1", "a", "m²"))
        assertEquals("100", units(Category.AREA, "1", "dm²", "cm²"))
        assertEquals("1000000", units(Category.AREA, "1", "m²", "mm²"))
        assertEquals("9", units(Category.AREA, "1", "yd²", "ft²"))
        assertEquals("4.54609", units(Category.VOLUME, "1", "gal imp", "L"))
        assertEquals("1", units(Category.VOLUME, "1", "dm³", "L"))
        assertEquals("1", units(Category.VOLUME, "1", "cm³", "mL"))
        assertEquals("1728", units(Category.VOLUME, "1", "ft³", "in³"))
        assertEquals("491.67", units(Category.TEMPERATURE, "0", "°C", "°R"))
        assertEquals("80", units(Category.TEMPERATURE, "100", "°C", "°Re"))
        assertEquals("0", units(Category.TEMPERATURE, "0", "°R", "K"))
        assertEquals("2000", units(Category.MASS, "1", "ton US", "lb"))
        assertEquals("2240", units(Category.MASS, "1", "ton UK", "lb"))
        assertEquals("-40", units(Category.TEMPERATURE, "-40", "°C", "°F"))
    }

    /** Converted values: 12 significant digits, half to even, and E notation beyond 10¹⁵ or below 10⁻⁶. */
    @Test fun unitResultsAreFormatted() {
        assertEquals("1609.344", Units.format(BigDecimal("1609.344")))
        assertEquals("0.333333333333", Units.format(BigDecimal.ONE.divide(BigDecimal(3), java.math.MathContext.DECIMAL128)))
        assertEquals("1E-9", Units.format(BigDecimal("0.000000001")))
        assertEquals("1.234567891E+16", Units.format(BigDecimal("12345678912345678")))
        assertEquals("-40", Units.format(BigDecimal("-40")))
        assertEquals("0", Units.format(BigDecimal.ZERO))
        assertEquals("0.000001", Units.format(BigDecimal("0.000001")))
    }

    /** Three rows, «±» for temperatures (−40 °C), the 15-digit warning, remembered units and paste. */
    @Test fun unitRowsSignsLimitsAndMemory() {
        val choices = UnitChoices.InMemory()
        val temp = unitState(Category.TEMPERATURE, choices)
        assertEquals(listOf("°C", "°F", "K"), temp.codes)
        temp.clear(); temp.type("4"); temp.type("0"); temp.type("±")
        assertEquals(listOf("−40", "−40", "233,15"), (0..2).map(temp::shown))
        temp.type("±"); assertEquals("40", temp.shown(0))
        temp.back(); temp.back(); temp.type("±"); temp.back()
        assertEquals("0", temp.shown(0))                          // «−» alone is zero
        val length = unitState(Category.LENGTH, choices)
        assertEquals(3, length.codes.size)
        length.type("±"); assertEquals("1", length.shown(0))      // no signs for lengths
        length.clear(); repeat(16) { length.type("9") }
        assertEquals(true, length.full); assertEquals("999.999.999.999.999", length.shown(0))
        length.type("1"); length.back(); assertEquals(false, length.full)
        choices.save("LENGTH", listOf("mi", "km", "ft"))
        assertEquals(listOf("mi", "km", "ft"), unitState(Category.LENGTH, choices).codes)
        choices.save("LENGTH", listOf("mi", "parsec", "ft"))       // a unit that no longer exists: back to the first three
        assertEquals(listOf("km", "m", "cm"), unitState(Category.LENGTH, choices).codes)
        val pasted = unitState(Category.TEMPERATURE, choices)
        assertEquals(true, pasted.paste("-12,5")); assertEquals("−12,5", pasted.shown(0))
        assertEquals(false, pasted.paste("abc"))
        assertEquals(listOf("EUR", "USD", "MXN"), recentFirst(listOf("USD", "EUR", "MXN"), "EUR"))
        assertEquals(6, recentFirst(listOf("A", "B", "C", "D", "E", "F"), "G").size)
    }

    /** Big amounts are grouped for the language; the built-in table converts before the first download. */
    @Test fun groupedAmountsAndFactoryRates() {
        val factory = Rates.FACTORY
        assertEquals(true, factory.factory)
        val state = ConverterState(listOf("USD", "MXN", "EUR"), 4, style = NumberStyle('.', ',')) { a, f, t -> factory.convert(a, f, t) }
        state.clear(); listOf("1", "0", "0", "0").forEach(state::type)
        assertEquals("1,000", state.shown(0)); assertEquals("19,200", state.shown(1)); assertEquals("880", state.shown(2))
        assertEquals("19200", state.value(1))
        assertEquals(true, factory.rates.size >= 30)
    }
}
