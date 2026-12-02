package com.zirakusa.calculadora

import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.DropLevel
import com.zirakusa.calculadora.engine.Gauge
import com.zirakusa.calculadora.engine.Phase
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.ui.pro.ProTool
import com.zirakusa.calculadora.ui.pro.Profession
import com.zirakusa.calculadora.ui.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Profesiones › Electricidad › Caída de tensión: the pure math and the traffic light. */
class VoltageDropTest {
    @Test fun singlePhaseTwelveAwg() {
        // 1500 W at 120 V: 12,5 A; 30 m of 12 AWG (6,33 Ω/km) there and back: 2 · 30 · 12,5 · 6,33 / 1000 = 4,7475 V.
        val r = VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12)
        assertEquals("12,5", VoltageDrop.format(r.current))
        assertEquals("4,75", VoltageDrop.format(r.drop))
        assertEquals("115,25", VoltageDrop.format(r.atLoad))
        assertEquals("3,96", VoltageDrop.format(r.percent))
        assertEquals(DropLevel.MEDIUM, r.level)
        assertEquals(Gauge.AWG10, r.suggested)                    // 10 AWG: 2,48 %
    }

    @Test fun theFourLevels() {
        assertEquals(DropLevel.SAFE, VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG10).level)
        assertEquals(DropLevel.CAUTION, VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG14).level)     // 6,31 %
        val critical = VoltageDrop.calculate(3000.0, 120.0, 50.0, Gauge.AWG14)                             // 21,04 %
        assertEquals(DropLevel.CRITICAL, critical.level)
        assertEquals("21,04", VoltageDrop.format(critical.percent))
        // The edges belong to the lower level: 3 % is safe, 5 % medium, 8 % caution.
        assertEquals(DropLevel.SAFE, DropLevel.of(3.0)); assertEquals(DropLevel.MEDIUM, DropLevel.of(3.01))
        assertEquals(DropLevel.MEDIUM, DropLevel.of(5.0)); assertEquals(DropLevel.CAUTION, DropLevel.of(8.0))
        assertEquals(DropLevel.CRITICAL, DropLevel.of(8.01))
    }

    @Test fun threePhaseAndLowVoltage() {
        val tri = VoltageDrop.calculate(10_000.0, 220.0, 50.0, Gauge.AWG8, Phase.THREE)
        assertEquals("26,24", VoltageDrop.format(tri.current))
        assertEquals("2,59", VoltageDrop.format(tri.percent))
        assertEquals(DropLevel.SAFE, tri.level)
        // 12 V: a long run loses everything; the load never gets a negative voltage, and no gauge saves it.
        val low = VoltageDrop.calculate(100_000.0, 12.0, 100.0, Gauge.AWG14)
        assertEquals("0", VoltageDrop.format(low.atLoad)); assertEquals("100", VoltageDrop.format(low.percent))
        assertNull(low.suggested)
    }

    @Test fun badInputIsAnError() {
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { VoltageDrop.calculate(0.0, 120.0, 10.0, Gauge.AWG12) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { VoltageDrop.calculate(100.0, -5.0, 10.0, Gauge.AWG12) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { VoltageDrop.calculate(100.0, 120.0, Double.NaN, Gauge.AWG12) }.code)
        assertEquals("TOO_BIG", assertThrows(CalcError::class.java) { VoltageDrop.calculate(100.0, 120.0, 20_000.0, Gauge.AWG12) }.code)
    }

    @Test fun numbersAsPeopleTypeThem() {
        assertEquals(1500.0, VoltageDrop.parse("1.500")!!, 0.0)
        assertEquals(2.5, VoltageDrop.parse("2,5")!!, 0.0)
        assertEquals(2.5, VoltageDrop.parse("2.5")!!, 0.0)
        assertEquals(1500.75, VoltageDrop.parse("1.500,75")!!, 0.0)
        assertNull(VoltageDrop.parse("")); assertNull(VoltageDrop.parse("abc")); assertNull(VoltageDrop.parse("1,2,3"))
    }

    @Test fun gaugesFrom14To2WithTheirMm2() {
        assertEquals(listOf(14, 12, 10, 8, 6, 4, 3, 2), Gauge.entries.map { it.awg })
        assertEquals("3.31", Gauge.of(12)!!.mm2)
        assertNull(Gauge.of(1))
        // Thicker wire, less resistance.
        assertTrue(Gauge.entries.zipWithNext().all { (a, b) -> a.ohmsPerKm > b.ohmsPerKm })
    }

    @Test fun everyProfessionToolHasARoute() {
        assertTrue(Profession.ELECTRICITY.tools.contains(ProTool.VOLTAGE_DROP))
        ProTool.entries.forEach { assertEquals(it, Route.proTool(Route.pro(it))) }
        assertNull(Route.proTool("pro/nothing")); assertNull(Route.proTool(Route.UNITS))
    }
}
