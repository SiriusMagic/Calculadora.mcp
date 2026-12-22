package com.zirakusa.calculadora.engine

import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * How numbers are written on the screen for a language: the decimal separator, the thousands separator and from how many
 * digits a whole part is grouped ([minDigits]: Spanish leaves 1234 alone and writes 12.345).
 *
 * The calculator keeps what is typed in one internal form (decimal comma, no grouping: «1234,5»); [render] turns it into
 * what is drawn («1.234,5» in Spanish, «1,234.5» in English) with a map of positions, so the cursor and a tap on the
 * text land in the right place. [clean] does the opposite for pasted text. No Android here: tested on the JVM.
 */
data class NumberStyle(val decimal: Char, val grouping: Char, val minDigits: Int = 4) {

    /** [text] as drawn, and where each internal position (0..length) lands in it. */
    class Rendered(val text: String, private val shown: IntArray) {
        fun toShown(internal: Int) = shown[internal.coerceIn(0, shown.size - 1)]
        /** The internal position for a position in the drawn text (a tap): the last one drawn at or before it. */
        fun toInternal(drawn: Int): Int = shown.indices.lastOrNull { shown[it] <= drawn } ?: 0
    }

    /** Internal text («1234,5», «1,2E+21», «12×3456») as drawn, with grouped whole parts. */
    fun render(internal: String): Rendered {
        val out = StringBuilder()
        val map = IntArray(internal.length + 1)
        var i = 0
        while (i < internal.length) {
            val c = internal[i]
            if (c.isDigit()) {
                var end = i
                while (end < internal.length && internal[end].isDigit()) end++
                val before = internal.getOrNull(i - 1)
                val exponent = before == 'E' || ((before == '+' || before == '-' || before == '−') && internal.getOrNull(i - 2) == 'E')
                val grouped = before != ',' && !exponent && end - i >= minDigits
                for (k in i until end) {
                    if (grouped && k > i && (end - k) % 3 == 0) out.append(grouping)
                    map[k] = out.length
                    out.append(internal[k])
                }
                i = end
            } else {
                map[i] = out.length
                out.append(if (c == ',') decimal else c)
                i++
            }
        }
        map[internal.length] = out.length
        return Rendered(out.toString(), map)
    }

    /** An engine result («-1234.5», «1.2E+21») as drawn, grouped. */
    fun result(engine: String) = render(internal(engine)).text

    /** An internal number as plain text for other apps: the language's decimal separator, no grouping. */
    fun plain(internal: String) = internal.replace(',', decimal).replace('−', '-')

    /**
     * Pasted text to the internal form: spaces and thousands separators go away, the decimal separator becomes the comma,
     * and `* / -` become × ÷ −. When both «.» and «,» appear, the last one is the decimal separator; when only one does,
     * it is grouping if it repeats or if it is this language's grouping followed by exactly three digits.
     * Anything the keypad cannot type is dropped.
     */
    fun clean(pasted: String): String {
        var t = pasted.filterNot { it.isWhitespace() || it == '\u202F' || it == '\u00A0' || it == '\'' }
            .replace('*', '×').replace('/', '÷').replace('-', '−').replace('–', '−').replace(':', '÷')
        val dots = t.count { it == '.' }
        val commas = t.count { it == ',' }
        val decimalMark: Char? = when {
            dots > 0 && commas > 0 -> if (t.lastIndexOf('.') > t.lastIndexOf(',')) '.' else ','
            dots + commas == 0 -> null
            else -> {
                val mark = if (dots > 0) '.' else ','
                val at = t.indexOf(mark)
                val tail = t.drop(at + 1).takeWhile { it.isDigit() }
                val asGrouping = t.count { it == mark } > 1 ||
                    (mark == grouping && tail.length == 3 && at > 0 && t[at - 1].isDigit())
                if (asGrouping) null else mark
            }
        }
        t = t.map { c -> when (c) { '.', ',' -> if (c == decimalMark) ',' else ' '; else -> c } }.joinToString("").replace(" ", "")
        return t.filter { it.isDigit() || it in PASTABLE }.take(Calculator.MAX_LENGTH)
    }

    companion object {
        /** Spanish, the calculator's first language. */
        val ES = NumberStyle(',', '.', 5)
        private const val PASTABLE = ",+−×÷%^!√()πeE⁻¹sincotalg"

        /** The style of [locale] (Spanish groups from five digits, as its rules ask). */
        fun of(locale: Locale): NumberStyle {
            val symbols = DecimalFormatSymbols.getInstance(locale)
            return NumberStyle(symbols.decimalSeparator, symbols.groupingSeparator, if (locale.language == "es") 5 else 4)
        }

        /** Engine form («1234.5») to the internal one («1234,5»). */
        fun internal(engine: String) = engine.replace('.', ',').replace('-', '−')
    }
}
