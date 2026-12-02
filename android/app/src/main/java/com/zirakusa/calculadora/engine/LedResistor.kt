package com.zirakusa.calculadora.engine

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** The LED colour presets, with a typical forward voltage. */
enum class LedColor(val key: String, val volts: Double) {
    RED("red", 1.8), GREEN_YELLOW("green_yellow", 2.1), WHITE_BLUE("white_blue", 3.2);
    companion object {
        /** Also the single colours people say: green, yellow, white, blue. */
        fun of(key: String?) = when (key?.trim()?.lowercase()) {
            "red" -> RED; "green", "yellow", "green_yellow" -> GREEN_YELLOW; "white", "blue", "white_blue" -> WHITE_BLUE
            else -> null
        }
    }
}

/** The resistor to buy: a power rating with twice the margin over what it burns. [BIGGER]: more than 2 W. [key]: for MCP. */
enum class Wattage(val key: String, val label: String, val watts: Double) {
    QUARTER("1/4", "¼ W", 0.25), HALF("1/2", "½ W", 0.5), ONE("1", "1 W", 1.0), TWO("2", "2 W", 2.0), BIGGER("more", "", Double.POSITIVE_INFINITY);
    companion object { fun forPower(watts: Double) = entries.first { watts * 2 <= it.watts } }
}

/**
 * What the calculation gives: the exact resistance, the nearest E24 value, and with that standard resistor the real
 * current, the power it burns and the rating to buy.
 */
data class LedResult(val exact: Double, val standard: Double, val currentMa: Double, val watts: Double, val wattage: Wattage)

/**
 * Electrónica › Resistencia para LED (Ley de Ohm). Pure: no Android, no eval.
 * R = (V fuente − V LED) / I; with the standard R: I = (V fuente − V LED) / R and P = I² · R.
 */
object LedResistor {
    /** The quick supply chips; any other voltage can be typed. */
    val SUPPLIES = listOf(3.3, 5.0, 12.0, 24.0)
    const val DEFAULT_MA = 20.0
    const val MAX_SUPPLY = 1_000.0
    const val MAX_MA = 1_000.0

    /** The E24 series (5 %), one decade; the resistors sold everywhere. */
    val E24 = listOf(10, 11, 12, 13, 15, 16, 18, 20, 22, 24, 27, 30, 33, 36, 39, 43, 47, 51, 56, 62, 68, 75, 82, 91)

    fun calculate(supply: Double, led: Double, currentMa: Double): LedResult {
        if (!supply.isFinite() || supply <= 0) throw CalcError("INVALID_ARGUMENT", "supply_v must be greater than 0.")
        if (!led.isFinite() || led <= 0) throw CalcError("INVALID_ARGUMENT", "led_v must be greater than 0.")
        if (!currentMa.isFinite() || currentMa <= 0) throw CalcError("INVALID_ARGUMENT", "current_ma must be greater than 0.")
        if (supply > MAX_SUPPLY) throw CalcError("TOO_BIG", "supply_v must be at most 1000.")
        if (currentMa > MAX_MA) throw CalcError("TOO_BIG", "current_ma must be at most 1000.")
        if (led >= supply) throw CalcError("LED_ABOVE_SUPPLY", "The LED voltage must be lower than the supply voltage.")
        val volts = supply - led
        val exact = volts / (currentMa / 1000)
        val standard = nearestE24(exact)
        val amps = volts / standard
        val watts = amps * amps * standard
        return LedResult(exact, standard, amps * 1000, watts, Wattage.forPower(watts))
    }

    /** The E24 value closest to [ohms] (a tie goes to the bigger one, the safe side for the LED). */
    fun nearestE24(ohms: Double): Double {
        val decade = 10.0.pow(floor(log10(ohms)) - 1)
        val candidates = (E24.map { it * decade } + E24.map { it * decade * 10 } + E24.last() * decade / 10)
        return candidates.minWith(compareBy<Double> { abs(it - ohms) }.thenByDescending { it }).let { round(it) }
    }

    /** «160 Ω», «4,7 kΩ», «1 MΩ». */
    fun formatOhms(ohms: Double, comma: Boolean = true): String = when {
        ohms >= 1_000_000 -> VoltageDrop.format(ohms / 1_000_000, 2, comma) + " MΩ"
        ohms >= 1_000 -> VoltageDrop.format(ohms / 1_000, 2, comma) + " kΩ"
        else -> VoltageDrop.format(ohms, 2, comma) + " Ω"
    }

    /** Removes the floating-point dust of decade × value (e.g. 4.7000000001). */
    private fun round(value: Double) = java.math.BigDecimal(value).round(java.math.MathContext(6)).toDouble()
}
