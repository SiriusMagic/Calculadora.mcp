package com.zirakusa.calculadora

import com.zirakusa.calculadora.engine.Angle
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.Calculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CalculatorTest {
    private fun calc(text: String) = Calculator.format(Calculator.evaluate(text))
    private fun fails(text: String) = assertThrows(CalcError::class.java) { Calculator.evaluate(text) }.code

    @Test fun precedenceParenthesesAndSigns() {
        assertEquals("14", calc("2+3×4"))
        assertEquals("20", calc("(2+3)×4"))
        assertEquals("-6", calc("−(2+4)"))
        assertEquals("5", calc("2−−3"))
        assertEquals("2.5", calc("10÷4"))
        assertEquals("0.3", calc("0,1+0,2"))                 // exact decimals: not 0.30000000000000004
    }

    @Test fun percentLikeAPocketCalculator() {
        assertEquals("110", calc("100+10%"))
        assertEquals("90", calc("100−10%"))
        assertEquals("20", calc("200×10%"))
        assertEquals("0.5", calc("50%"))
        assertEquals("5", calc("50%×10"))
    }

    @Test fun repeatingDecimalsAreRoundedForTheScreen() {
        assertEquals("0.333333333333", calc("1÷3"))
        assertEquals("1", calc("1÷3×3"))
        assertEquals("100000000000000000000", calc("10000000000×10000000000"))
    }

    /** Every digit shown is a true one (checked against 60-digit arithmetic): √, π, e and powers used to be right only for 15. */
    @Test fun noFalseDigits() {
        assertEquals("1234567890123456789", calc("√1524157875323883675019051998750190521"))
        assertEquals("314159265358979323846.264338327950", Calculator.evaluate("π×10^20").setScale(12, java.math.RoundingMode.HALF_EVEN).toPlainString())
        assertEquals("2.718281692545", calc("1,0000001^10000000"))
        assertEquals("1.414213562373095048801688724209698", Calculator.evaluate("√2").toPlainString())
        assertEquals("1E+200", calc("√(10^400)")); assertEquals("8.4499002512E+413", calc("1,1^10000"))
        assertEquals("2", calc("√2×√2")); assertEquals("0", calc("√0")); assertEquals("0.00001", calc("√(0,0000000001)")); assertEquals("0.1", calc("√0,01"))
        for (n in listOf("3", "7", "10", "99999", "0.5", "0.00000000000000000003", "123456789012345678901234567890")) {
            val x = java.math.BigDecimal(n); val r = Calculator.evaluate("√$n")
            val off = r.multiply(r).subtract(x).abs().divide(x, java.math.MathContext(5))
            org.junit.Assert.assertTrue("$n $off", off < java.math.BigDecimal("1E-32"))
        }
    }

    @Test fun veryBigAndVerySmallPowers() {
        assertEquals("1", calc("1^999999999")); assertEquals("-1", calc("(−1)^999999999")); assertEquals("0", calc("0^5")); assertEquals("1", calc("0^0"))
        assertEquals("0", calc("0,5^999999999")); assertEquals("0", calc("10^(−999999999)")); assertEquals("0", calc("2^(−20000)"))
        assertEquals("TOO_BIG", fails("1,1^999999999")); assertEquals("TOO_BIG", fails("0,5^(−999999999)")); assertEquals("DIVISION_BY_ZERO", fails("0^(−20000)"))
        assertEquals("TOO_BIG", fails("${"9".repeat(400)}^30")); assertEquals("1", calc("${"9".repeat(400)}^0"))
        assertEquals("DOMAIN", fails("√(−4)"))
    }

    @Test fun scientificFunctionsInDegrees() {
        assertEquals("1024", calc("2^10"))
        assertEquals("-4", calc("−2^2"))                     // the power first, then the sign
        assertEquals("0.25", calc("2^−2"))
        assertEquals("120", calc("5!"))
        assertEquals("3", calc("√9"))
        assertEquals("0.5", calc("sin(30)"))
        assertEquals("0", calc("sin(180)"))                  // no 1.2E-16 dust
        assertEquals("1", calc("tan(45)"))
        assertEquals("2", calc("log(100)"))
        assertEquals("1", calc("ln(e)"))
        assertEquals("6.28318530718", calc("2×π"))
        assertEquals("1.414213562373", calc("2^0,5"))
        assertEquals("4.023872600771E+2567", calc("1000!"))
    }

    @Test fun badInputGivesACodeNeverACrash() {
        assertEquals("DOMAIN", fails("√(−4)"))
        assertEquals("DOMAIN", fails("ln(0)"))
        assertEquals("DOMAIN", fails("tan(90)"))
        assertEquals("DOMAIN", fails("2,5!"))
        assertEquals("TOO_BIG", fails("1001!"))
        assertEquals("TOO_BIG", fails("10^99999"))
        assertEquals("DOMAIN", fails("(−8)^0,5"))
        assertEquals("DIVISION_BY_ZERO", fails("5÷0"))
        assertEquals("DIVISION_BY_ZERO", fails("5÷(2−2)"))
        assertEquals("PARENTHESES", fails("(2+3"))
        assertEquals("INCOMPLETE", fails("2+"))
        assertEquals("SYNTAX", fails("2+3)"))
        assertEquals("SYNTAX", fails("1,2,3"))
        assertEquals("SYNTAX", fails("abc"))
        assertEquals("EMPTY", fails("  "))
        assertEquals("TOO_LONG", fails("1+".repeat(1600) + "1"))         // 3000 characters at most
        assertEquals("1500", calc("1+".repeat(1499) + "1"))
        assertEquals("TOO_DEEP", fails("(".repeat(60) + "1" + ")".repeat(60)))
        assertEquals("TOO_DEEP", fails("−".repeat(60) + "1"))
    }

    private fun rad(text: String) = Calculator.format(Calculator.evaluate(text, Angle.RAD))
    private fun deg(text: String) = Calculator.format(Calculator.evaluate(text, Angle.DEG))
    private fun failsRad(text: String) = assertThrows(CalcError::class.java) { Calculator.evaluate(text, Angle.RAD) }.code

    /** The same functions in radians: π/6, π/4 and π/2 land on exact values, and no 1E-16 dust is left. */
    @Test fun trigonometryInRadians() {
        assertEquals("0.5", rad("sin(π÷6)"))
        assertEquals("0", rad("sin(π)"))
        assertEquals("-1", rad("cos(π)"))
        assertEquals("0", rad("cos(π÷2)"))
        assertEquals("1", rad("tan(π÷4)"))
        assertEquals("0.841470984808", rad("sin(1)"))
        assertEquals("0.017452406437", deg("sin(1)"))           // the same key in degrees
        assertEquals("DOMAIN", failsRad("tan(π÷2)"))
        assertEquals("0.5", deg("sin(360000030)"))              // degrees are reduced modulo 360 exactly
        assertEquals("-0.5", deg("sin(−30)"))
        assertEquals("DOMAIN", fails("tan(270)"))
    }

    /** sin⁻¹ cos⁻¹ tan⁻¹ give the angle in the chosen unit; outside −1…1 they say DOMAIN. */
    @Test fun inverseTrigonometryInBothUnits() {
        assertEquals("30", deg("asin(0,5)"))
        assertEquals("30", deg("sin⁻¹(0,5)"))                   // as the key writes it
        assertEquals("60", deg("cos⁻¹(0,5)"))
        assertEquals("45", deg("tan⁻¹(1)"))
        assertEquals("180", deg("acos(−1)"))
        assertEquals("-90", deg("asin(−1)"))
        assertEquals("1.570796326795", rad("asin(1)"))          // π/2
        assertEquals("3.14159265359", rad("acos(−1)"))
        assertEquals("0.785398163397", rad("atan(1)"))
        assertEquals("30", deg("sin⁻¹(sin(30))"))
        assertEquals("1", rad("sin(sin⁻¹(1))"))
        assertEquals("DOMAIN", fails("asin(1,0001)"))
        assertEquals("DOMAIN", failsRad("acos(−2)"))
        assertEquals("90", deg("atan(10^20)"))
    }

    /** eˣ and 10ˣ (what inv makes of ln and log) are powers, and undo the logarithms. */
    @Test fun exponentialsUndoTheLogarithms() {
        assertEquals("7.389056098931", calc("e^(2)"))
        assertEquals("1000", calc("10^(3)"))
        assertEquals("3.162277660168", calc("10^(0,5)"))
        assertEquals("2", calc("ln(e^(2))"))
        assertEquals("0.5", calc("log(10^(0,5))"))
        assertEquals("1", calc("e^(0)"))
        assertEquals("0.367879441171", calc("e^(−1)"))
    }

    /** 0÷0 is undefined (not «division by zero»); a result in E notation can be typed on. */
    @Test fun undefinedAndExponentNotation() {
        assertEquals("UNDEFINED", fails("0÷0"))
        assertEquals("UNDEFINED", fails("(2−2)÷(3−3)"))
        assertEquals("DIVISION_BY_ZERO", fails("1÷0"))
        assertEquals("2.4E+21", calc("1,2E+21×2"))
        assertEquals("0.000012", calc("1,2E−5"))
        assertEquals("SYNTAX", fails("1,2E"))
    }
}
