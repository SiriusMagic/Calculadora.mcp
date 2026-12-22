package com.zirakusa.calculadora

import com.zirakusa.calculadora.engine.NumberStyle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Thousands grouping and separators by language, the cursor's position map, and pasted text. */
class NumberStyleTest {
    private val es = NumberStyle.ES
    private val en = NumberStyle('.', ',')

    @Test fun groupsWholePartsOnlyAndFollowsTheLanguage() {
        assertEquals("1234", es.render("1234").text)                     // Spanish groups from five digits
        assertEquals("12.345,678", es.render("12345,678").text)
        assertEquals("1.234.567×89−1.000.000", es.render("1234567×89−1000000").text)
        assertEquals("0,1234567", es.render("0,1234567").text)           // decimals are never grouped
        assertEquals("1,234.5", en.render("1234,5").text)
        assertEquals("1,2E+21", es.render("1,2E+21").text)               // nor exponents
        assertEquals("1,2E+12345", es.render("1,2E+12345").text)
        assertEquals("sin(30)+12.000", es.render("sin(30)+12000").text)
        assertEquals("−1.234.567,5", es.result("-1234567.5"))
        assertEquals("1,234,567.5", en.result("1234567.5"))
    }

    @Test fun theCursorMapGoesBothWays() {
        val r = es.render("12345+6")                                      // «12.345+6»
        assertEquals(0, r.toShown(0)); assertEquals(3, r.toShown(2)); assertEquals(8, r.toShown(7))
        assertEquals(2, r.toInternal(3)); assertEquals(1, r.toInternal(2)) // a tap right after the dot lands before the 3
        assertEquals(7, r.toInternal(99))
        assertEquals(0, es.render("").toShown(0))
    }

    @Test fun pastedTextBecomesTheInternalForm() {
        assertEquals("1234,5", es.clean("1.234,5"))
        assertEquals("1234,5", es.clean("1,234.5"))                       // both marks: the last one is decimal
        assertEquals("3,14", es.clean("3.14"))                            // one dot not followed by 3 digits: decimal
        assertEquals("1234", es.clean("1.234"))                           // Spanish grouping + three digits
        assertEquals("1,234", en.clean("1.234"))                          // in English that is a decimal point
        assertEquals("1234567", es.clean("1.234.567"))
        assertEquals("12×3−4÷2", es.clean(" 12 * 3 - 4 / 2 "))
        assertEquals("1000", es.clean("1 000"))
        assertEquals("25", es.clean("€ 25 #"))
        assertEquals(3000, es.clean("9".repeat(5000)).length)
    }

    @Test fun stylesComeFromTheLocale() {
        val spanish = NumberStyle.of(Locale.forLanguageTag("es-ES"))
        assertEquals(',', spanish.decimal); assertEquals(5, spanish.minDigits)
        val english = NumberStyle.of(Locale.US)
        assertEquals('.', english.decimal); assertEquals(',', english.grouping); assertEquals(4, english.minDigits)
        assertEquals("1,234", english.render("1234").text)
        assertEquals("1234.5", english.plain("1234,5"))
        assertEquals("-3,5", es.plain("−3,5"))
    }
}
