package com.zirakusa.calculadora

import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.DropLevel
import com.zirakusa.calculadora.engine.Gauge
import com.zirakusa.calculadora.engine.Phase
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.ui.pro.ProTool
import com.zirakusa.calculadora.ui.pro.Profession
import com.zirakusa.calculadora.ui.pro.VoltageDropState
import com.zirakusa.calculadora.ui.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun powerFactorRaisesTheCurrent() {
        // 1500 W at 120 V with fp 0,85: 14,71 A, and the drop grows the same: 4,66 %.
        val r = VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12, Phase.SINGLE, 0.85)
        assertEquals("14,71", VoltageDrop.format(r.current))
        assertEquals("4,65", VoltageDrop.format(r.percent))
        assertEquals(DropLevel.MEDIUM, r.level)
        // fp 1 is the same as leaving it out.
        assertEquals(VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12).percent, VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12, Phase.SINGLE, 1.0).percent, 0.0)
        listOf(0.0, 0.05, 1.01, Double.NaN).forEach { pf ->
            assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12, Phase.SINGLE, pf) }.code)
        }
    }

    @Test fun theIdealCableOnlyAboveThreePercent() {
        // 12 AWG gives 3,96 % (medium): the ideal one is 10 AWG, safe at 2,48 %.
        val medium = VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG12)
        assertEquals(Gauge.AWG10, medium.better)
        assertEquals("2,48", VoltageDrop.format(medium.suggestedPercent!!))
        // Applying it: safe, nothing more to recommend.
        val applied = VoltageDrop.calculate(1500.0, 120.0, 30.0, medium.better!!)
        assertEquals(DropLevel.SAFE, applied.level); assertNull(applied.better)
        // Critical with 14 AWG at 50 m: the minimum safe copper is 4 AWG (6 AWG still gives 3,35 %).
        val critical = VoltageDrop.calculate(3000.0, 120.0, 50.0, Gauge.AWG14)
        assertEquals(Gauge.AWG4, critical.better)
        assertTrue(critical.suggestedPercent!! <= 3.0)
        // A thinner wire is never recommended, and when no copper gauge is enough there is nothing to apply.
        assertNull(VoltageDrop.calculate(1500.0, 120.0, 30.0, Gauge.AWG2).better)
        assertNull(VoltageDrop.calculate(100_000.0, 12.0, 100.0, Gauge.AWG14).better)
    }

    @Test fun everyProfessionToolHasARoute() {
        assertTrue(Profession.ELECTRICITY.tools.contains(ProTool.VOLTAGE_DROP))
        assertTrue(Profession.ELECTRONICS.tools.contains(ProTool.LED_RESISTOR))
        // Every tool belongs to exactly one trade.
        assertEquals(ProTool.entries.toList(), Profession.entries.flatMap { it.tools }.sorted())
        ProTool.entries.forEach { assertEquals(it, Route.proTool(Route.pro(it))) }
        assertNull(Route.proTool("pro/nothing")); assertNull(Route.proTool(Route.UNITS))
    }

    /** «Factor de potencia» out of 0,1–1 marks its own field (the error goes right under it); empty or off is not an error. */
    @Test fun aWrongPowerFactorMarksItsField() {
        val state = VoltageDropState()
        assertFalse(state.powerFactorWrong)                      // switch off
        state.switchPowerFactor(true); assertFalse(state.powerFactorWrong) // offers 0,85
        state.powerFactorText = "1,5"; assertTrue(state.powerFactorWrong)
        state.powerFactorText = "0,05"; assertTrue(state.powerFactorWrong)
        state.powerFactorText = ""; assertFalse(state.powerFactorWrong)   // nothing typed yet: no red
        state.powerFactorText = "1"; assertFalse(state.powerFactorWrong)
        state.powerFactorText = "2"; state.switchPowerFactor(false); assertFalse(state.powerFactorWrong)
    }
}
