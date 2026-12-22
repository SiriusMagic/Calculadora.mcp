package com.zirakusa.calculadora.engine

/** The weight unit of a cable profile; [kg] = kilograms in one of this unit. [key]: for MCP and storage. */
enum class WeightUnit(val key: String, val symbol: String, val kg: Double) {
    LB("lb", "lb", 0.45359237), KG("kg", "kg", 1.0);
    companion object { fun of(key: String?) = entries.firstOrNull { it.key == key?.trim()?.lowercase() } }
}

/** A saved cable: brand and model/gauge with its linear weight ([perMeter] of [unit] in one metre). */
data class CableProfile(val id: String, val brand: String, val model: String, val perMeter: Double, val unit: WeightUnit) {
    /** «Incablable · 12 AWG», or just the brand. */
    val name: String get() = if (model.isBlank()) brand else "$brand · $model"
}

/** A known cable from the built-in catalog: [per100m] pounds per 100 metres. */
data class KnownCable(val brand: String, val gauge: Int, val per100m: Double) {
    val perMeter: Double get() = per100m / 100.0
    val label: String get() = "$brand N°$gauge"
}

/** One saved measurement: the cable, the roll's weight, the tare and the metres it gave. */
data class CableMeasurement(
    val at: Long, val brand: String, val model: String, val total: Double, val tare: Double, val unit: WeightUnit,
    val perMeter: Double, val meters: Double,
) {
    val name: String get() = if (model.isBlank()) brand else "$brand · $model"
}

/**
 * Profesiones › Electricidad › Metros de cable por peso. Pure: no Android, no eval.
 * metres = (total weight − tare) ÷ weight per metre; quick calibration: weight per metre = sample weight ÷ sample metres.
 */
object CableWeight {
    /** Built-in catalog: weight per 100 metres in pounds (from manufacturer data). */
    val CATALOG = listOf(
        KnownCable("Incable", 14, 9.50),
        KnownCable("Incable", 12, 8.00),
        KnownCable("Incable", 10, 12.50),
        KnownCable("Incable", 8,  21.00),
        KnownCable("Conelsa", 14, 5.00),
        KnownCable("Conelsa", 12, 7.50),
        KnownCable("Conelsa", 10, 12.00),
        KnownCable("Conelsa", 8,  19.50),
    )

    val CATALOG_BRANDS  get() = CATALOG.map { it.brand }.distinct()
    val CATALOG_GAUGES  get() = CATALOG.map { it.gauge }.distinct().sortedDescending()

    /** The catalog entry for [brand] and [gauge], or null. */
    fun findKnown(brand: String, gauge: Int): KnownCable? {
        val b = brand.trim().lowercase()
        return CATALOG.firstOrNull { it.brand.lowercase() == b && it.gauge == gauge }
    }

    /** Weight in pounds of [meters] metres of [cable]. */
    fun weightFromMeters(cable: KnownCable, meters: Double): Double {
        positive(meters, MAX_METERS, "meters")
        return cable.perMeter * meters
    }
    const val MAX_WEIGHT = 100_000.0
    const val MAX_METERS = 1_000_000.0
    const val NAME_MAX = 40
    const val MAX_PROFILES = 50
    const val MAX_HISTORY = 100

    /** The weight per metre from a known sample: [weight] of cable in [meters] metres. */
    fun calibrate(meters: Double, weight: Double): Double {
        positive(meters, MAX_METERS, "sample_m")
        positive(weight, MAX_WEIGHT, "sample_weight")
        return weight / meters
    }

    /** The metres left on the roll: ([total] − [tare]) ÷ [perMeter], all in the same unit. */
    fun meters(total: Double, tare: Double, perMeter: Double): Double {
        positive(total, MAX_WEIGHT, "weight")
        positive(perMeter, MAX_WEIGHT, "per_meter")
        if (!tare.isFinite() || tare < 0) throw CalcError("INVALID_ARGUMENT", "tare must be 0 or more.")
        if (tare >= total) throw CalcError("TARE_ABOVE_WEIGHT", "The tare must be less than the total weight.")
        val m = (total - tare) / perMeter
        if (m > MAX_METERS) throw CalcError("TOO_BIG", "More than 1000000 metres: check the weight per metre.")
        return m
    }

    /** A clean profile, or a [CalcError] with what is wrong. */
    fun profile(id: String, brand: String, model: String, perMeter: Double, unit: WeightUnit): CableProfile {
        val b = brand.trim().take(NAME_MAX)
        if (b.isEmpty()) throw CalcError("INVALID_ARGUMENT", "brand is required.")
        positive(perMeter, MAX_WEIGHT, "per_meter")
        return CableProfile(id, b, model.trim().take(NAME_MAX), perMeter, unit)
    }

    /** The profile called [brand] (and [model], if given), ignoring case. */
    fun find(profiles: List<CableProfile>, brand: String, model: String?): CableProfile? {
        val b = brand.trim().lowercase(); val m = model?.trim()?.lowercase().orEmpty()
        val same = profiles.filter { it.brand.lowercase() == b }
        return if (m.isEmpty()) same.firstOrNull() else same.firstOrNull { it.model.lowercase() == m }
    }

    /**
     * Adds [p] as a new entry, newest first, without replacing or pushing anything out (what the AI's
     * calc_cable_profile_save uses): an older cable with the same name stays, and a full list is refused with `FULL`.
     */
    fun add(profiles: List<CableProfile>, p: CableProfile): List<CableProfile> {
        if (profiles.size >= MAX_PROFILES) throw CalcError("FULL", "There are already $MAX_PROFILES saved cables: delete one in Metros de cable por peso first.")
        return listOf(p) + profiles
    }

    /** Adds [p] or replaces the one with the same brand and model (newest first). */
    fun upsert(profiles: List<CableProfile>, p: CableProfile): List<CableProfile> =
        (listOf(p) + profiles.filterNot { it.id == p.id || (it.brand.equals(p.brand, true) && it.model.equals(p.model, true)) }).take(MAX_PROFILES)

    private fun positive(value: Double, max: Double, name: String) {
        if (!value.isFinite() || value <= 0) throw CalcError("INVALID_ARGUMENT", "$name must be greater than 0.")
        if (value > max) throw CalcError("TOO_BIG", "$name must be at most ${VoltageDrop.format(max, 0, false)}.")
    }
}
