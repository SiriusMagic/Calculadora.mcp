package com.zirakusa.calculadora.ui.convert

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zirakusa.calculadora.engine.NumberStyle
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Rows of amounts in different units (or currencies): the person types in the [active] row and every other row is that
 * amount converted. [convert] returns null when a pair cannot be converted (unknown currency). [signed]: the «±» key
 * can make the amount negative (temperatures). [format] writes a converted value in engine form (default: at most
 * [decimals] decimals); [style] groups thousands for the language.
 */
class ConverterState(codes: List<String>, private val decimals: Int, val signed: Boolean = false,
    var style: NumberStyle = NumberStyle.ES, private val format: ((BigDecimal) -> String)? = null,
    var convert: (BigDecimal, String, String) -> BigDecimal?) {
    var codes by mutableStateOf(codes); private set
    var active by mutableIntStateOf(0); private set
    /** What is typed, internal form («−12,5»). */
    var input by mutableStateOf("1"); private set
    /** True when the last digit was refused (15 at most): the screen says so until the next key. */
    var full by mutableStateOf(false); private set

    fun type(text: String) {
        full = false
        val negative = input.startsWith("−")
        val digits = input.removePrefix("−")
        val next = when {
            text == "±" -> { if (signed) input = if (negative) digits else "−$digits"; return }
            text == "," -> if (',' in digits) digits else "$digits,"
            digits == "0" -> text.trimStart('0').ifEmpty { "0" }
            digits.count { it.isDigit() } + text.length <= MAX_DIGITS -> digits + text
            else -> { full = true; digits }
        }
        input = if (negative) "−$next" else next
    }
    fun clear() { input = "0"; full = false }
    fun back() { full = false; input = input.dropLast(1).let { if (it.isEmpty() || it == "−") "0" else it } }
    /** Tapping a row makes it the one being typed, starting from what it showed. */
    fun activate(row: Int) { if (row != active) { input = value(row)?.takeIf { !it.contains('E') } ?: "0"; active = row; full = false } }
    fun pick(row: Int, code: String) { codes = codes.toMutableList().also { it[row] = code } }

    /** A pasted number goes into the active row (cleaned for the language; anything else is ignored). */
    fun paste(text: String): Boolean {
        val clean = style.clean(text).let { if (it.startsWith("−")) "−" + it.drop(1).filter { c -> c.isDigit() || c == ',' } else it.filter { c -> c.isDigit() || c == ',' } }
        val digits = clean.removePrefix("−")
        if (digits.isEmpty() || digits.count { it == ',' } > 1 || digits.count { it.isDigit() } > MAX_DIGITS) return false
        input = if (clean.startsWith("−") && signed) clean else digits.trimStart('0').ifEmpty { "0" }.let { if (it.startsWith(",")) "0$it" else it }
        full = false
        return true
    }

    /** What row [row] holds, internal form without grouping («1234,5»), or null when it cannot be converted. */
    fun value(row: Int): String? {
        if (row == active) return input
        val amount = BigDecimal(input.replace('−', '-').replace(',', '.').ifEmpty { "0" }.let { if (it.endsWith('.')) it + "0" else it })
        val value = convert(amount, codes[active], codes[row]) ?: return null
        val engine = format?.invoke(value) ?: value.setScale(decimals, RoundingMode.HALF_EVEN).stripTrailingZeros()
            .let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString()
        return NumberStyle.internal(if (engine == "-0") "0" else engine)
    }

    /** What row [row] shows: [value] with grouped thousands, or «—». */
    fun shown(row: Int): String = value(row)?.let { style.render(it).text } ?: "—"

    private companion object { const val MAX_DIGITS = 15 }
}
