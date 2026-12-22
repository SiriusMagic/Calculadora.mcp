package com.zirakusa.calculadora

import com.zirakusa.calculadora.data.CalcMemory
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.engine.Angle
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.NumberStyle
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // org.json is Android's
@Config(sdk = [34])
class CalculatorStateTest {
    private class Memory : HistoryStore {
        var saved = emptyList<Entry>()
        override fun read() = saved
        override fun write(entries: List<Entry>) { saved = entries }
    }

    private fun CalculatorState.type(vararg keys: Key) = keys.forEach(::press)

    @Test fun typingShowsALiveResultAndEqualsSavesIt() {
        val store = Memory()
        val state = CalculatorState(store) { 42 }
        state.type(Key.ONE, Key.TWO, Key.PLUS, Key.THREE, Key.DOT, Key.FIVE)
        assertEquals("12+3,5", state.expression)
        assertEquals("15,5", state.preview)
        state.press(Key.EQUALS)
        assertEquals("15,5", state.expression)
        assertEquals(listOf(Entry("12+3,5", "15.5", 42)), store.saved)
        state.press(Key.TWO)                      // a digit after «=» starts over
        assertEquals("2", state.expression)
    }

    @Test fun operatorsReplaceEachOtherAndKeysStaySensible() {
        val state = CalculatorState(Memory())
        state.type(Key.PLUS)                      // nothing to add to yet
        assertEquals("", state.expression)
        state.type(Key.ZERO, Key.ZERO, Key.SEVEN, Key.PLUS, Key.TIMES)
        assertEquals("7×", state.expression)
        state.type(Key.PARENS, Key.TWO, Key.PARENS, Key.DOT, Key.FIVE)       // «( )» lives in the scientific rows
        assertEquals("7×(2)×0,5", state.expression)
        state.type(Key.DOT)                       // a number has one comma at most
        assertEquals("7×(2)×0,5", state.expression)
        state.type(Key.BACK, Key.BACK, Key.BACK, Key.BACK)
        assertEquals("7×(2)", state.expression)
    }

    @Test fun scientificKeysAddWhatTheyMean() {
        val state = CalculatorState(Memory())
        state.press(Key.SCIENTIFIC)
        state.type(Key.TWO, Key.SIN, Key.THREE, Key.ZERO, Key.PARENS)
        assertEquals("2×sin(30)", state.expression)
        assertEquals("1", state.preview)
        state.press(Key.BACK)                                   // ⌫ removes «)», then the 0…
        state.type(Key.BACK, Key.BACK, Key.BACK)                // …the 3 and the whole «sin(»
        assertEquals("2×", state.expression)
        state.type(Key.PI, Key.SQUARE, Key.FACTORIAL)
        assertEquals("2×π^2!", state.expression)
        state.type(Key.CLEAR, Key.THREE, Key.POWER, Key.MINUS, Key.TWO)
        assertEquals("3^−2", state.expression)
    }

    @Test fun anAiTypesOnTheScreenWithTheCalculatorsSymbols() {
        val store = Memory()
        val state = CalculatorState(store) { 9 }
        assertEquals(null, state.typeFromAi("12.5*2-1", equals = false))
        assertEquals("12,5×2−1", state.expression)
        assertEquals("24", state.typeFromAi("12.5*2-1", equals = true))
        assertEquals(listOf(Entry("12,5×2−1", "24", 9)), store.saved)
    }

    @Test fun anAiTypingKeepsTheUnfinishedCalculation() {
        val store = Memory()
        val state = CalculatorState(store) { 3 }
        state.type(Key.SEVEN, Key.TIMES, Key.SIX)                 // not finished with «=»
        state.typeFromAi("2+2", equals = true)
        assertEquals(listOf("2+2", "7×6"), store.saved.map { it.expression })
        assertTrue(store.saved[1].auto); assertEquals("42", store.saved[1].result)
    }

    @Test fun anAiNeverReplacesADraftWithoutAResult() {
        val store = Memory()
        val state = CalculatorState(store) { 3 }
        state.type(Key.SEVEN, Key.TIMES)                           // «7×»: no result, cannot go to the history
        val refused = runCatching { state.typeFromAi("2+2", equals = true) }.exceptionOrNull() as CalcError
        assertEquals("DRAFT_ON_SCREEN", refused.code)
        assertEquals("7×", state.expression); assertTrue(store.saved.isEmpty())
        state.typeFromAi("7×", equals = false)                     // retyping the same draft is fine
        state.press(Key.CLEAR); state.type(Key.FIVE)               // a lone number is not a calculation
        assertEquals("4", state.typeFromAi("2+2", equals = true))
        val tooLong = runCatching { state.typeFromAi("1+".repeat(1500) + "1", equals = false) }.exceptionOrNull() as CalcError
        assertEquals("TOO_LONG", tooLong.code)
    }

    @Test fun anErrorIsShownUntilTheNextKeyAndNothingIsSaved() {
        val store = Memory()
        val state = CalculatorState(store)
        state.type(Key.FIVE, Key.DIVIDE, Key.ZERO, Key.EQUALS)
        assertEquals("DIVISION_BY_ZERO", state.error)
        assertEquals(emptyList<Entry>(), store.saved)
        state.press(Key.BACK)
        assertNull(state.error)
    }

    @Test fun historyKeepsTheNewestHundredAndCanBeReusedOrCleared() {
        val store = Memory()
        val state = CalculatorState(store)
        repeat(105) { state.type(Key.CLEAR, Key.ONE, Key.PLUS, Key.ONE, Key.EQUALS) }
        assertEquals(HistoryStore.MAX, store.saved.size)
        state.reuse(state.history.first())
        assertEquals("1+1", state.expression)
        assertEquals(store.saved, HistoryStore.parse(HistoryStore.serialize(store.saved)))
        assertEquals(emptyList<Entry>(), HistoryStore.parse("no es json"))
        state.clearHistory()
        assertEquals(emptyList<Entry>(), store.saved)
    }

    @Test fun aResultWithoutEqualsIsNeverLost() {
        val store = Memory()
        val state = CalculatorState(store) { 7 }
        state.type(Key.EIGHT, Key.TIMES, Key.EIGHT)          // 64 on screen, «=» never pressed
        state.press(Key.CLEAR)
        assertEquals(listOf(Entry("8×8", "64", 7, auto = true)), store.saved)
        state.press(Key.CLEAR)                               // nothing to keep: no duplicate
        state.type(Key.NINE); state.keepUnsaved()            // a lone number is not a calculation
        state.type(Key.PLUS, Key.ONE); state.keepUnsaved(); state.keepUnsaved()
        assertEquals(listOf("9+1", "8×8"), store.saved.map { it.expression })
        state.type(Key.EQUALS); state.press(Key.CLEAR)       // after «=» it is already saved once
        assertEquals(listOf("9+1", "9+1", "8×8"), store.saved.map { it.expression })
        assertEquals(listOf(false, true, true), store.saved.map { it.auto })
    }

    /** A tap inside the expression moves the cursor: keys go in there and ⌫ deletes what is before it. */
    @Test fun theCursorEditsInTheMiddle() {
        val state = CalculatorState(Memory())
        state.type(Key.ONE, Key.TWO, Key.PLUS, Key.THREE)
        state.moveCursor(2)                                     // 12|+3
        state.press(Key.FIVE)
        assertEquals("125+3", state.expression); assertEquals(3, state.cursor)
        state.press(Key.BACK); state.press(Key.BACK)
        assertEquals("1+3", state.expression); assertEquals(1, state.cursor)
        state.press(Key.TIMES)                                  // an operator in the middle
        assertEquals("1×+3", state.expression)
        state.press(Key.BACK)
        state.press(Key.DOT)                                    // one comma per number, counting what is after the cursor
        assertEquals("1,+3", state.expression)
        state.press(Key.DOT)
        assertEquals("1,+3", state.expression)
        state.moveCursor(99)
        assertEquals(4, state.cursor)
        state.type(Key.SCIENTIFIC, Key.SIN)
        assertEquals("1,+3×sin(", state.expression)
        state.moveCursor(7)                                     // inside «sin(»: snaps to its end
        assertEquals(9, state.cursor)
        state.step(-1)                                          // the left arrow skips the whole name
        assertEquals(5, state.cursor)
        state.step(1); assertEquals(9, state.cursor)
    }

    /** Holding ⌫ clears everything (and keeps an unsaved result, like AC); ⌫ after «=» clears the result. */
    @Test fun longBackClearsAll() {
        val store = Memory()
        val state = CalculatorState(store) { 3 }
        state.type(Key.SIX, Key.TIMES, Key.SEVEN)
        state.clearAll()
        assertEquals("", state.expression)
        assertEquals(listOf(Entry("6×7", "42", 3, auto = true)), store.saved)
        state.type(Key.TWO, Key.PLUS, Key.TWO, Key.EQUALS, Key.BACK)
        assertEquals("", state.expression)
    }

    /** inv turns five keys into their inverses; the angle key is remembered and recalculates what is on screen. */
    @Test fun inverseKeysAndTheAngleUnit() {
        val memory = CalcMemory.InMemory()
        val store = Memory()
        val state = CalculatorState(store, memory) { 5 }
        assertEquals("rad", state.label(Key.ANGLE))             // degrees now: the key offers radians
        state.press(Key.INV)
        assertEquals("sin⁻¹", state.label(Key.SIN)); assertEquals("eˣ", state.label(Key.LN)); assertEquals("10ˣ", state.label(Key.LOG))
        state.type(Key.SIN, Key.ONE, Key.PARENS)
        assertEquals("sin⁻¹(1)", state.expression)
        assertEquals("90", state.preview)
        state.press(Key.ANGLE)
        assertEquals(Angle.RAD, memory.angle); assertEquals("deg", state.label(Key.ANGLE))
        assertEquals("1,570796326795", state.preview)           // the same expression, now in radians
        state.press(Key.EQUALS)
        assertEquals("RAD", store.saved.first().angle)          // the history marks it
        state.type(Key.CLEAR, Key.LOG, Key.TWO, Key.PARENS)
        assertEquals("10^(2)", state.expression); assertEquals("100", state.preview)
        state.type(Key.EQUALS)
        assertEquals(null, store.saved.first().angle)           // no trigonometry, no mark
        state.press(Key.INV)
        assertEquals("sin", state.label(Key.SIN))
        assertEquals(Angle.RAD, CalculatorState(Memory(), memory = memory).angle)
    }

    /** What is on screen comes back after turning the phone or coming back later (the draft). */
    @Test fun theDraftSurvives() {
        val memory = CalcMemory.InMemory()
        CalculatorState(Memory(), memory = memory).type(Key.NINE, Key.MINUS, Key.FOUR)
        val again = CalculatorState(Memory(), memory = memory)
        assertEquals("9−4", again.expression); assertEquals(3, again.cursor)
        again.type(Key.EQUALS)
        val after = CalculatorState(Memory(), memory = memory)
        assertEquals("5", after.expression)
        after.press(Key.ONE)                                     // still a result: a digit starts over
        assertEquals("1", after.expression)
    }

    /** A history result goes in at the cursor; negative ones in parentheses; after «=» it replaces the result. */
    @Test fun aHistoryResultIsInsertedAtTheCursor() {
        val state = CalculatorState(Memory())
        val past = Entry("2×3", "6", 0); val negative = Entry("1−4", "-3", 0)
        state.insertResult(past)
        assertEquals("6", state.expression)
        state.press(Key.PLUS); state.insertResult(negative)
        assertEquals("6+(−3)", state.expression); assertEquals("3", state.preview)
        state.press(Key.EQUALS); state.insertResult(past)
        assertEquals("6", state.expression)
        state.insertResult(past)                                 // next to a number: multiplied
        assertEquals("6×6", state.expression)
    }

    /** «00», the explicit parentheses, paste and copy. */
    @Test fun doubleZeroParenthesesPasteAndCopy() {
        val state = CalculatorState(Memory())
        state.type(Key.DOUBLE_ZERO)
        assertEquals("0", state.expression)
        state.type(Key.ONE, Key.DOUBLE_ZERO, Key.TIMES, Key.LPAREN, Key.TWO, Key.PLUS, Key.ONE, Key.RPAREN, Key.RPAREN)
        assertEquals("100×(2+1)", state.expression)              // a second «)» has nothing to close
        assertEquals("300", state.copyText())
        state.press(Key.CLEAR)
        state.paste("1.234,5 + 2", NumberStyle.ES)
        assertEquals("1234,5+2", state.expression); assertEquals("1236,5", state.copyText())
        state.paste("#@&", NumberStyle.ES)                       // nothing typable: nothing changes
        assertEquals("1234,5+2", state.expression)
        state.press(Key.CLEAR); state.press(Key.FIVE)
        assertEquals("5", state.copyText())                       // no result: the expression
    }

    @Test fun theLengthLimitWarns() {
        val state = CalculatorState(Memory())
        state.paste("1+".repeat(1499) + "1", NumberStyle.ES)
        assertEquals(2999, state.expression.length)
        state.type(Key.PLUS, Key.TWO)
        assertEquals("TOO_LONG", state.notice)
        assertEquals(3000, state.expression.length)
    }
}
