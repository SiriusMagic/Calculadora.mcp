package com.zirakusa.calculadora.ui.pro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zirakusa.calculadora.data.CableStore
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.KnownCable
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.WeightUnit

/**
 * Metros de cable por peso: the saved cables, the one picked, the roll's weight and tare (result live), the cable form
 * (direct weight per metre or «Calibración rápida») and the saved measurements.
 */
class CableWeightState(private val store: CableStore, private val now: () -> Long = System::currentTimeMillis) {
    var profiles by mutableStateOf(store.profiles())
        private set
    var history by mutableStateOf(store.history())
        private set
    var selectedId by mutableStateOf(profiles.firstOrNull()?.id)
    var weight by mutableStateOf("")
    var tare by mutableStateOf("")

    /** The cable form: null = closed; [editId] = the profile being edited (null for a new one). */
    var form by mutableStateOf(profiles.isEmpty())
    var editId by mutableStateOf<String?>(null)
    var brand by mutableStateOf("")
    var model by mutableStateOf("")
    var unit by mutableStateOf(WeightUnit.LB)
    var calibrate by mutableStateOf(false)
    var perMeter by mutableStateOf("")
    var sampleMeters by mutableStateOf("1")
    var sampleWeight by mutableStateOf("")

    val selected: CableProfile? get() = profiles.firstOrNull { it.id == selectedId }

    /** The metres on the roll, or why not; null while something is missing. */
    val result: Result<Double>? get() {
        val p = selected ?: return null
        val w = VoltageDrop.parse(weight) ?: return null
        val t = if (tare.isBlank()) 0.0 else VoltageDrop.parse(tare) ?: return null
        return calc { CableWeight.meters(w, t, p.perMeter) }
    }

    /** The form's weight per metre (typed or calibrated), or why not; null while something is missing. */
    val formPerMeter: Result<Double>? get() = if (calibrate) {
        val m = VoltageDrop.parse(sampleMeters); val w = VoltageDrop.parse(sampleWeight)
        if (m == null || w == null) null else calc { CableWeight.calibrate(m, w) }
    } else VoltageDrop.parse(perMeter)?.let { v -> calc { CableWeight.profile("", "x", "", v, unit).perMeter } }

    fun newProfile() { editId = null; brand = ""; model = ""; unit = WeightUnit.LB; calibrate = false; perMeter = ""; sampleWeight = ""; sampleMeters = "1"; form = true }

    fun edit(p: CableProfile) {
        editId = p.id; brand = p.brand; model = p.model; unit = p.unit; calibrate = false
        perMeter = VoltageDrop.format(p.perMeter, 6); sampleWeight = ""; sampleMeters = "1"; form = true
    }

    /** Saves the form; false when the brand or the weight per metre is missing or wrong. */
    fun saveProfile(): Boolean {
        val w = formPerMeter?.getOrNull() ?: return false
        val p = runCatching { CableWeight.profile(editId ?: "c" + now().toString(36), brand, model, w, unit) }.getOrNull() ?: return false
        profiles = CableWeight.upsert(profiles, p).also(store::saveProfiles)
        selectedId = p.id; form = false
        return true
    }

    fun deleteProfile(id: String) {
        profiles = profiles.filterNot { it.id == id }.also(store::saveProfiles)
        if (selectedId == id) selectedId = profiles.firstOrNull()?.id
        if (profiles.isEmpty()) newProfile()
    }

    /** Keeps the current result in the measurements' history; the saved one, or null if there is no result. */
    fun saveMeasurement(): CableMeasurement? {
        val p = selected ?: return null
        val meters = result?.getOrNull() ?: return null
        val m = CableMeasurement(now(), p.brand, p.model, VoltageDrop.parse(weight) ?: return null,
            if (tare.isBlank()) 0.0 else VoltageDrop.parse(tare) ?: 0.0, p.unit, p.perMeter, meters)
        history = (listOf(m) + history).take(CableWeight.MAX_HISTORY).also(store::saveHistory)
        return m
    }

    fun deleteMeasurement(m: CableMeasurement) { history = (history - m).also(store::saveHistory) }

    // ── Peso por metros (catalog) ──────────────────────────────────────────
    var weightBrand by mutableStateOf(CableWeight.CATALOG_BRANDS.first())
    var weightGauge by mutableStateOf(CableWeight.CATALOG_GAUGES.last())  // default: 14
    var weightMeters by mutableStateOf("")

    val weightKnown: KnownCable? get() = CableWeight.findKnown(weightBrand, weightGauge)
    val weightResult: Double? get() {
        val cable = weightKnown ?: return null
        val m = VoltageDrop.parse(weightMeters) ?: return null
        return runCatching { CableWeight.weightFromMeters(cable, m) }.getOrNull()
    }

    private inline fun <T> calc(block: () -> T): Result<T> = try { Result.success(block()) } catch (e: CalcError) { Result.failure(e) }
}
