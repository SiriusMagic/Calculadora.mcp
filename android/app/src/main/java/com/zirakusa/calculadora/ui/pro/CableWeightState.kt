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

/** The two sides of the converter: the one typed last is the input, the other one is worked out from it. */
enum class Side { WEIGHT, METERS }

/** A cable selected from either saved profiles or the built-in catalog. */
sealed class CableSource {
    data class Saved(val profile: CableProfile) : CableSource()
    data class Catalog(val cable: KnownCable) : CableSource()

    val displayName: String get() = when (this) {
        is Saved -> profile.name
        is Catalog -> "${cable.brand} · N.° ${cable.gauge}"
    }
    val perMeter: Double get() = when (this) {
        is Saved -> profile.perMeter
        is Catalog -> cable.perMeter
    }
    val unitSymbol: String get() = when (this) {
        is Saved -> profile.unit.symbol
        is Catalog -> "lb"
    }
}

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

    /** The cable form, in the «+» sheet: false = closed; [editId] = the profile being edited (null for a new one). */
    var form by mutableStateOf(false)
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

    // ── Conversor peso ⇄ metros: both sides editable, the other one follows live ───────────
    /** The side typed last; the other side is worked out from it. */
    var lastTyped by mutableStateOf(Side.WEIGHT)

    /** The metres typed on the right side (used when it was typed last). */
    var directMeters by mutableStateOf("")

    /** Unified cable selection for the redesigned UI: saved profile or catalog entry. */
    private var _cableSource by mutableStateOf<CableSource?>(null)
    var cableSource: CableSource?
        get() = _cableSource
            ?: profiles.firstOrNull()?.let { CableSource.Saved(it) }
            ?: CableWeight.CATALOG.firstOrNull()?.let { CableSource.Catalog(it) }
        set(v) {
            _cableSource = v
            if (v is CableSource.Saved) selectedId = v.profile.id
        }

    /** perMeter from the unified selection; null when nothing is selected. */
    val sourcePerMeter: Double? get() = cableSource?.perMeter

    /** Unit symbol from the unified selection. */
    val sourceUnit: String get() = cableSource?.unitSymbol ?: "lb"

    /** The tare (spool weight): 0 when empty; null when it is not a number. */
    private val tareValue: Double? get() = if (tare.isBlank()) 0.0 else VoltageDrop.parse(tare)

    /** Metres of [weight] on the roll (the tare taken off); null when that is not possible. */
    private fun metersOf(weight: Double): Double? {
        val pm = sourcePerMeter ?: return null
        val t = tareValue ?: return null
        return calc { CableWeight.meters(weight, t, pm) }.getOrNull()
    }

    /** Gross weight for [meters] of cable (the tare added back); null when that is not possible. */
    private fun weightOf(meters: Double): Double? {
        val pm = sourcePerMeter ?: return null
        val t = tareValue ?: return null
        if (meters <= 0 || pm <= 0) return null
        return (meters * pm + t).takeIf { it <= CableWeight.MAX_WEIGHT }
    }

    /** The weight side as shown: what was typed, or worked out from the metres typed last. */
    val weightShown: String get() = if (lastTyped == Side.METERS)
        VoltageDrop.parse(directMeters)?.let(::weightOf)?.let { VoltageDrop.format(it) } ?: ""
    else weight

    /** The metres side as shown: what was typed, or worked out from the weight typed last. */
    val metersShown: String get() = if (lastTyped == Side.WEIGHT)
        VoltageDrop.parse(weight)?.let(::metersOf)?.let { VoltageDrop.format(it) } ?: ""
    else directMeters

    fun onWeightTyped(text: String) { weight = text; lastTyped = Side.WEIGHT }
    fun onMetersTyped(text: String) { directMeters = text; lastTyped = Side.METERS }

    /** The metres of the weight as shown (tare taken off), or why not; null while something is missing. */
    val metersResult: Result<Double>? get() {
        val pm = sourcePerMeter ?: return null
        val w = VoltageDrop.parse(weightShown) ?: return null
        val t = tareValue ?: return null
        return calc { CableWeight.meters(w, t, pm) }
    }

    /** Net weight (weight − tare) of the weight as shown; null when inputs are missing or invalid. */
    val netWeight: Double? get() {
        val w = VoltageDrop.parse(weightShown) ?: return null
        val t = tareValue ?: return null
        return if (t < w) w - t else null
    }

    /** Saves the current result (weight as shown, tare) using the unified source profile, if any. */
    fun saveMeasurementNew(): CableMeasurement? {
        val src = cableSource as? CableSource.Saved ?: return saveMeasurement()
        val p = src.profile
        val meters = metersResult?.getOrNull() ?: return null
        val m = CableMeasurement(now(), p.brand, p.model, VoltageDrop.parse(weightShown) ?: return null,
            tareValue ?: 0.0, p.unit, p.perMeter, meters)
        history = (listOf(m) + history).take(CableWeight.MAX_HISTORY).also(store::saveHistory)
        return m
    }

    private inline fun <T> calc(block: () -> T): Result<T> = try { Result.success(block()) } catch (e: CalcError) { Result.failure(e) }
}
