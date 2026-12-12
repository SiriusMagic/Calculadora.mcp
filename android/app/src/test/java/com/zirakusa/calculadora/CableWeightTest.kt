package com.zirakusa.calculadora

import com.zirakusa.calculadora.data.CableStore
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.KnownCable
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.WeightUnit
import com.zirakusa.calculadora.ui.pro.CableWeightState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Profesiones › Electricidad › Metros de cable por peso: the formula, the calibration, the profiles and the history. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CableWeightTest {
    @Test fun metersFromWeight() {
        assertEquals(8.0, CableWeight.meters(8.0, 0.0, 1.0), 0.0)            // 8 lb of a 1 lb/m cable
        assertEquals(7.5, CableWeight.meters(8.0, 0.5, 1.0), 1e-12)          // minus the spool
        assertEquals("53,33", VoltageDrop.format(CableWeight.meters(8.0, 0.0, 0.15)))
    }

    @Test fun quickCalibration() {
        assertEquals(1.0, CableWeight.calibrate(1.0, 1.0), 0.0)               // 1 m weighs 1 lb
        assertEquals(0.125, CableWeight.calibrate(4.0, 0.5), 0.0)             // 4 m weigh 0.5 lb
    }

    @Test fun wrongValuesAreRefused() {
        assertEquals("TARE_ABOVE_WEIGHT", assertThrows(CalcError::class.java) { CableWeight.meters(5.0, 5.0, 1.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { CableWeight.meters(5.0, -1.0, 1.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { CableWeight.meters(5.0, 0.0, 0.0) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { CableWeight.calibrate(0.0, 1.0) }.code)
        assertEquals("TOO_BIG", assertThrows(CalcError::class.java) { CableWeight.meters(90_000.0, 0.0, 0.0001) }.code)
        assertEquals("INVALID_ARGUMENT", assertThrows(CalcError::class.java) { CableWeight.profile("x", "  ", "", 1.0, WeightUnit.LB) }.code)
    }

    @Test fun profilesFindReplaceAndSurviveSaving() {
        val a = CableProfile("a", "Incablable", "12 AWG", 1.0, WeightUnit.LB)
        val b = CableProfile("b", "Incablable", "10 AWG", 1.5, WeightUnit.KG)
        val list = CableWeight.upsert(listOf(a), b)
        assertEquals(b, CableWeight.find(list, "INCABLABLE", "10 awg")); assertEquals(b, CableWeight.find(list, "incablable", null))
        assertNull(CableWeight.find(list, "Otra", null))
        val replaced = CableWeight.upsert(list, a.copy(id = "z", perMeter = 2.0))
        assertEquals(2, replaced.size); assertEquals(2.0, replaced.first().perMeter, 0.0)
        assertEquals(replaced, CableStore.parseProfiles(CableStore.serializeProfiles(replaced)))
        assertEquals(emptyList<CableProfile>(), CableStore.parseProfiles("no es json"))
    }

    @Test fun catalogAndWeightFromMeters() {
        // Catalog is complete (8 entries, 2 brands, gauges 8-14).
        assertEquals(8, CableWeight.CATALOG.size)
        assertEquals(listOf("Incable", "Conelsa"), CableWeight.CATALOG_BRANDS)
        assertEquals(listOf(14, 12, 10, 8), CableWeight.CATALOG_GAUGES)

        // Known values from the note (100 m reference).
        val incable14 = CableWeight.findKnown("Incable", 14)!!
        assertEquals(9.50, incable14.per100m, 0.0)
        assertEquals(0.095, incable14.perMeter, 1e-9)
        val conelsa8 = CableWeight.findKnown("Conelsa", 8)!!
        assertEquals(19.50, conelsa8.per100m, 0.0)

        // Weight from meters: 100 m must equal per100m.
        assertEquals(9.50, CableWeight.weightFromMeters(incable14, 100.0), 1e-9)
        assertEquals(4.75, CableWeight.weightFromMeters(incable14, 50.0), 1e-9)
        assertEquals("0.95", VoltageDrop.format(CableWeight.weightFromMeters(incable14, 10.0), comma = false))

        // Case-insensitive lookup; unknown brand/gauge returns null.
        assertEquals(incable14, CableWeight.findKnown("INCABLE", 14))
        assertEquals(null, CableWeight.findKnown("Incable", 6))
        assertEquals(null, CableWeight.findKnown("Desconocida", 14))

        // Invalid meters rejected.
        assertEquals("INVALID_ARGUMENT", assertThrows(com.zirakusa.calculadora.engine.CalcError::class.java) {
            CableWeight.weightFromMeters(incable14, 0.0)
        }.code)
    }

    @Test fun converterKeepsBothSidesInStep() {
        // Catalog default: Incable N.° 14 = 9,5 lb per 100 m (0,095 lb/m).
        val s = CableWeightState(CableStore.Memory()) { 1_000 }
        s.onWeightTyped("9,5")
        assertEquals("100", s.metersShown)                                    // typed weight → metres, live
        s.onMetersTyped("50")
        assertEquals("4,75", s.weightShown)                                   // typed metres → weight, live
        s.tare = "1"
        assertEquals("5,75", s.weightShown)                                   // the tare is added back
        s.onWeightTyped("6")
        assertEquals("52,63", s.metersShown)                                  // (6 − 1) ÷ 0,095
        assertEquals(5.0, s.netWeight!!, 1e-9)                                // net: 6 − 1
    }

    @Test fun screenCalibratesSavesAndKeepsMeasurements() {
        val store = CableStore.Memory()
        val s = CableWeightState(store) { 1_000 }
        assertFalse(s.form)                                                   // the form lives in the «+» sheet, not on the screen
        s.newProfile(); assertTrue(s.form)                                    // the sheet opens it
        s.brand = "Incablable"; s.calibrate = true; s.sampleMeters = "2"; s.sampleWeight = "2"
        assertEquals(1.0, s.formPerMeter!!.getOrThrow(), 0.0)
        assertTrue(s.saveProfile()); assertFalse(s.form)
        assertEquals("Incablable", store.p.single().brand)
        assertNull(s.result)                                                  // no weight yet
        s.weight = "8"; s.tare = "0,5"
        assertEquals(7.5, s.result!!.getOrThrow(), 1e-12)
        val m = s.saveMeasurement()!!
        assertEquals(7.5, m.meters, 1e-12); assertEquals(0.5, m.tare, 0.0); assertEquals(1_000, m.at)
        assertEquals(listOf(m), CableStore.parseHistory(CableStore.serializeHistory(store.h)))
        s.tare = "9"; assertEquals("TARE_ABOVE_WEIGHT", (s.result!!.exceptionOrNull() as CalcError).code); assertNull(s.saveMeasurement())
        s.deleteMeasurement(m); assertTrue(store.h.isEmpty())
        s.deleteProfile(store.p.single().id); assertFalse(s.form); assertNull(s.selected)
    }
}
