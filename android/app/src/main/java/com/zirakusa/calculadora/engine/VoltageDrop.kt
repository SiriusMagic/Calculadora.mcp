package com.zirakusa.calculadora.engine

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.sqrt

/** A copper wire gauge: its AWG, its cross-section and its resistance (Ω/km, NEC Chapter 9 Table 8, 75 °C, uncoated). */
enum class Gauge(val awg: Int, val mm2: String, val ohmsPerKm: Double) {
    AWG14(14, "2.08", 10.1), AWG12(12, "3.31", 6.33), AWG10(10, "5.26", 3.97), AWG8(8, "8.37", 2.51),
    AWG6(6, "13.3", 1.61), AWG4(4, "21.2", 1.01), AWG3(3, "26.7", 0.802), AWG2(2, "33.6", 0.636);

    companion object { fun of(awg: Int) = entries.firstOrNull { it.awg == awg } }
}

/** Single-phase (and direct current): the current goes and comes back, 2 wires. Three-phase: √3, balanced load. */
enum class Phase(val key: String, val factor: Double) {
    SINGLE("single", 2.0), THREE("three", sqrt(3.0));
    companion object { fun of(key: String?) = entries.firstOrNull { it.key == key } }
}

/** The traffic light: safe ≤ 3 %, medium ≤ 5 %, caution ≤ 8 %, critical above. */
enum class DropLevel(val key: String) {
    SAFE("safe"), MEDIUM("medium"), CAUTION("caution"), CRITICAL("critical");
    companion object {
        fun of(percent: Double) = when {
            percent <= 3.0 -> SAFE
            percent <= 5.0 -> MEDIUM
            percent <= 8.0 -> CAUTION
            else -> CRITICAL
        }
    }
}

/**
 * What the calculation gives. [suggested]: the thinnest gauge that keeps the drop at 3 % or less (null if none does).
 * [better]: the cable to recommend, only when the chosen one is above 3 % and a thicker one fixes it.
 */
data class DropResult(val current: Double, val drop: Double, val atLoad: Double, val percent: Double, val level: DropLevel,
    val gauge: Gauge, val phase: Phase, val suggested: Gauge?, val powerFactor: Double = 1.0, val suggestedPercent: Double? = null) {
    val better: Gauge? get() = suggested?.takeIf { level != DropLevel.SAFE && it.ordinal > gauge.ordinal }
}

/**
 * Electricidad › Caída de tensión. Pure: no Android, no eval. The distance is one way (the phase factor counts the way
 * back). I = P / (V · fp) (single) or P / (√3 · V · fp) (three), fp = power factor (1 = resistive load, the default);
 * ΔV = factor · L · I · R / 1000 (the cable's reactance is left out: a lower fp only raises the current, which is the
 * conservative side); voltage at the load = V − ΔV; ΔV % = ΔV / V · 100.
 */
object VoltageDrop {
    const val MAX_POWER = 1_000_000.0
    const val MAX_VOLTAGE = 1_000.0
    const val MAX_DISTANCE = 10_000.0
    /** The quick chips; any other voltage can be typed. */
    val VOLTAGES = listOf(110, 120, 220, 12, 24)
    /** The power factor accepted: from 0,1 to 1. */
    const val MIN_POWER_FACTOR = 0.1

    fun calculate(power: Double, voltage: Double, distance: Double, gauge: Gauge, phase: Phase = Phase.SINGLE,
        powerFactor: Double = 1.0): DropResult {
        check(power, MAX_POWER, "power"); check(voltage, MAX_VOLTAGE, "voltage"); check(distance, MAX_DISTANCE, "distance")
        if (!powerFactor.isFinite() || powerFactor < MIN_POWER_FACTOR || powerFactor > 1.0)
            throw CalcError("INVALID_ARGUMENT", "power_factor must be between 0.1 and 1.")
        val current = power / ((if (phase == Phase.THREE) sqrt(3.0) * voltage else voltage) * powerFactor)
        fun drop(g: Gauge) = phase.factor * distance * current * g.ohmsPerKm / 1000
        val drop = drop(gauge).coerceAtMost(voltage)
        val percent = drop / voltage * 100
        val suggested = Gauge.entries.firstOrNull { drop(it) / voltage * 100 <= 3.0 }
        return DropResult(current, drop, voltage - drop, percent, DropLevel.of(percent), gauge, phase, suggested, powerFactor,
            suggested?.let { drop(it) / voltage * 100 })
    }

    /** A number typed by a person ("1.500", "1500", "2,5"): null when it is not one. */
    fun parse(text: String): Double? {
        val t = text.trim().replace(" ", "")
        if (t.isEmpty() || t.length > 20) return null
        // Spanish style: «,» is the decimal mark; «.» groups thousands («1.500») unless it is a plain decimal («2.5»).
        val normal = when {
            t.contains(',') -> t.replace(".", "").replace(',', '.')
            Regex("^\\d{1,3}(\\.\\d{3})+$").matches(t) -> t.replace(".", "")
            else -> t
        }
        return normal.toBigDecimalOrNull()?.toDouble()?.takeIf { it.isFinite() }
    }

    /** Rounded for people: [decimals] places, no trailing zeros, «,» as decimal mark when [comma]. */
    fun format(value: Double, decimals: Int = 2, comma: Boolean = true): String {
        val text = BigDecimal(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            .let { if (it == "-0") "0" else it }
        return if (comma) text.replace('.', ',') else text
    }

    private fun check(value: Double, max: Double, name: String) {
        if (!value.isFinite() || value <= 0) throw CalcError("INVALID_ARGUMENT", "$name must be greater than 0.")
        if (value > max) throw CalcError("TOO_BIG", "$name must be at most ${format(max, 0, false)}.")
    }
}
