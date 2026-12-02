package com.zirakusa.calculadora

import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.LedColor
import com.zirakusa.calculadora.engine.LedResistor
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.Wattage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Profesiones › Electrónica › Resistencia para LED: Ohm's law, the E24 value and the watts. */
class LedResistorTest {
    @Test fun redLedOnFiveVolts() {
        // (5 − 1,8) / 0,020 = 160 Ω, which is an E24 value: 20 mA, 0,064 W → 1/4 W.
        val r = LedResistor.calculate(5.0, LedColor.RED.volts, 20.0)
        assertEquals("160", VoltageDrop.format(r.exact)); assertEquals(160.0, r.standard, 0.0)
        assertEquals("20", VoltageDrop.format(r.currentMa)); assertEquals("0,064", VoltageDrop.format(r.watts, 3))
        assertEquals(Wattage.QUARTER, r.wattage)
        assertEquals("160 Ω", LedResistor.formatOhms(r.standard))
    }

    @Test fun whiteLedOnTwelveVoltsNeedsHalfAWatt() {
        // (12 − 3,2) / 0,020 = 440 Ω → nearest E24 is 430 Ω: 20,47 mA and 0,18 W (more than 0,125 W) → 1/2 W.
        val r = LedResistor.calculate(12.0, LedColor.WHITE_BLUE.volts, 20.0)
        assertEquals(440.0, r.exact, 1e-9); assertEquals(430.0, r.standard, 0.0)
        assertEquals("20,47", VoltageDrop.format(r.currentMa)); assertEquals("0,18", VoltageDrop.format(r.watts))
        assertEquals(Wattage.HALF, r.wattage)
    }

    @Test fun nearestStandardValues() {
        assertEquals(4700.0, LedResistor.nearestE24(4650.0), 0.0)
        assertEquals(1000.0, LedResistor.nearestE24(980.0), 0.0)       // crosses the decade up
        assertEquals(91.0, LedResistor.nearestE24(93.0), 0.0)
        assertEquals(75.0, LedResistor.nearestE24(75.0), 0.0)
        assertEquals(160.0, LedResistor.nearestE24(155.0), 0.0)         // a tie (150 or 160) goes to the bigger one
        assertEquals("4,7 kΩ", LedResistor.formatOhms(4700.0)); assertEquals("1 MΩ", LedResistor.formatOhms(1_000_000.0))
    }

    @Test fun ratingsWithTwiceTheMargin() {
        assertEquals(Wattage.QUARTER, Wattage.forPower(0.125)); assertEquals(Wattage.HALF, Wattage.forPower(0.126))
        assertEquals(Wattage.HALF, Wattage.forPower(0.25)); assertEquals(Wattage.ONE, Wattage.forPower(0.3))
        assertEquals(Wattage.BIGGER, Wattage.forPower(1.5))
        // 24 V, red, 100 mA: 222 Ω → 220 Ω, 2,2 W: a power resistor.
        assertEquals(Wattage.BIGGER, LedResistor.calculate(24.0, 1.8, 100.0).wattage)
    }

    @Test fun colourPresets() {
        assertEquals(1.8, LedColor.RED.volts, 0.0); assertEquals(2.1, LedColor.GREEN_YELLOW.volts, 0.0); assertEquals(3.2, LedColor.WHITE_BLUE.volts, 0.0)
        assertEquals(LedColor.GREEN_YELLOW, LedColor.of("Yellow")); assertEquals(LedColor.WHITE_BLUE, LedColor.of("blue"))
        assertNull(LedColor.of("ultraviolet"))
    }

    @Test fun badInputIsAnError() {
        assertEquals("LED_ABOVE_SUPPLY", assertThrows(CalcError::class.java) { LedResistor.calculate(3.3, 3.3, 20.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { LedResistor.calculate(5.0, 1.8, 0.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { LedResistor.calculate(-5.0, 1.8, 20.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { LedResistor.calculate(5.0, Double.NaN, 20.0) }.code)
        assertEquals("TOO_BIG", assertThrows(CalcError::class.java) { LedResistor.calculate(5000.0, 1.8, 20.0) }.code)
        assertEquals("TOO_BIG", assertThrows(CalcError::class.java) { LedResistor.calculate(5.0, 1.8, 5000.0) }.code)
    }
}
