package com.zirakusa.calculadora.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** A unit: how many base units one of it is (temperature uses [toBase]/[fromBase] instead). */
class Measure(val symbol: String, val factor: BigDecimal = BigDecimal.ONE,
    val toBase: ((BigDecimal) -> BigDecimal)? = null, val fromBase: ((BigDecimal) -> BigDecimal)? = null)

/** Conversion categories of the unit converter (the ruler button). Factors are exact where the definition is exact. */
enum class Category(val units: List<Measure>) {
    LENGTH(listOf(u("km", "1000"), u("m", "1"), u("cm", "0.01"), u("mm", "0.001"), u("dm", "0.1"), u("µm", "0.000001"), u("mi", "1609.344"),
        u("yd", "0.9144"), u("ft", "0.3048"), u("in", "0.0254"), u("nmi", "1852"))),
    MASS(listOf(u("t", "1000"), u("kg", "1"), u("g", "0.001"), u("mg", "0.000001"), u("lb", "0.45359237"), u("oz", "0.028349523125"),
        u("qq", "45.359237"), u("ton US", "907.18474"), u("ton UK", "1016.0469088"))),
    TEMPERATURE(listOf(Measure("°C", toBase = { it }, fromBase = { it }),
        Measure("°F", toBase = { (it - n("32")) * n("5") / n("9") }, fromBase = { it * n("9") / n("5") + n("32") }),
        Measure("K", toBase = { it - n("273.15") }, fromBase = { it + n("273.15") }),
        Measure("°R", toBase = { it * n("5") / n("9") - n("273.15") }, fromBase = { (it + n("273.15")) * n("9") / n("5") }),
        Measure("°Re", toBase = { it * n("5") / n("4") }, fromBase = { it * n("4") / n("5") }))),
    AREA(listOf(u("km²", "1000000"), u("ha", "10000"), u("m²", "1"), u("a", "100"), u("dm²", "0.01"), u("cm²", "0.0001"), u("mm²", "0.000001"),
        u("mi²", "2589988.110336"), u("acre", "4046.8564224"), u("yd²", "0.83612736"), u("ft²", "0.09290304"), u("in²", "0.00064516"))),
    VOLUME(listOf(u("m³", "1000"), u("L", "1"), u("mL", "0.001"), u("gal", "3.785411784"), u("gal imp", "4.54609"), u("dm³", "1"),
        u("cm³", "0.001"), u("ft³", "28.316846592"), u("in³", "0.016387064"), u("qt", "0.946352946"), u("cup", "0.2365882365"),
        u("fl oz", "0.0295735295625"))),
    SPEED(listOf(u("km/h", "1"), u("m/s", "3.6"), u("mph", "1.609344"), u("kn", "1.852"))),
    DATA(listOf(u("B", "1"), u("KB", "1024"), u("MB", "1048576"), u("GB", "1073741824"), u("TB", "1099511627776"), u("bit", "0.125"))),
    TIME(listOf(u("s", "1"), u("min", "60"), u("h", "3600"), u("d", "86400"), u("sem", "604800"), u("ms", "0.001")));

    fun unit(symbol: String) = units.first { it.symbol == symbol }
}

private val MC = MathContext(34, RoundingMode.HALF_EVEN)
private fun n(text: String) = BigDecimal(text)
private fun u(symbol: String, factor: String) = Measure(symbol, BigDecimal(factor))
private operator fun BigDecimal.div(other: BigDecimal): BigDecimal = divide(other, MC)

object Units {
    fun convert(value: BigDecimal, from: Measure, to: Measure): BigDecimal {
        val base = from.toBase?.invoke(value) ?: value.multiply(from.factor, MC)
        return to.fromBase?.invoke(base) ?: base.divide(to.factor, MC)
    }

    private val HUGE = BigDecimal("1E15")
    private val TINY = BigDecimal("1E-6")

    /**
     * A converted value for the screen, in engine form («1609.344», «-40», «1.234567891E+16»): 12 significant digits,
     * rounded half to even; at or above 10¹⁵ or below 10⁻⁶ (not zero) in scientific notation with up to 10 digits.
     */
    fun format(value: BigDecimal): String {
        if (value.signum() == 0) return "0"
        val abs = value.abs()
        if (abs >= HUGE || abs < TINY) {
            val s = value.round(MathContext(10, RoundingMode.HALF_EVEN)).stripTrailingZeros()
            val exponent = s.precision() - s.scale() - 1
            val mantissa = s.movePointLeft(exponent).stripTrailingZeros().toPlainString()
            return mantissa + "E" + (if (exponent >= 0) "+" else "-") + kotlin.math.abs(exponent)
        }
        val r = value.round(MathContext(12, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        return (if (r.scale() < 0) r.setScale(0) else r).toPlainString()
    }
}
