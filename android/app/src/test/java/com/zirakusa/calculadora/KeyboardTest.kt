package com.zirakusa.calculadora

import android.view.KeyEvent
import com.zirakusa.calculadora.ui.Key
import com.zirakusa.calculadora.ui.Keyboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.ui.CalculatorState

/** A hardware keyboard: characters and the special keys become calculator keys. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KeyboardTest {
    private object NoHistory : HistoryStore { override fun read() = emptyList<Entry>(); override fun write(entries: List<Entry>) {} }

    /** Real key events typed on a calculator: digits, the plus (with shift), the arrows and Intro. */
    @Test fun eventsTypeOnTheCalculator() {
        val state = CalculatorState(NoHistory)
        fun hit(code: Int, meta: Int = 0) = listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)
            .map { Keyboard.handle(KeyEvent(0, 0, it, code, 0, meta), state) }.all { it }
        assertEquals(true, hit(KeyEvent.KEYCODE_1)); hit(KeyEvent.KEYCODE_2)
        hit(KeyEvent.KEYCODE_NUMPAD_ADD); hit(KeyEvent.KEYCODE_3)
        assertEquals("12+3", state.expression)
        hit(KeyEvent.KEYCODE_DPAD_LEFT); hit(KeyEvent.KEYCODE_DPAD_LEFT); hit(KeyEvent.KEYCODE_DEL)
        assertEquals("1+3", state.expression)
        assertEquals(false, hit(KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON))  // Ctrl+C is not ours
        hit(KeyEvent.KEYCODE_ENTER)
        assertEquals("4", state.expression)
    }

    @Test fun keysMapToTheCalculator() {
        assertEquals(Key.SEVEN, Keyboard.key(KeyEvent.KEYCODE_7, '7'))
        assertEquals(Key.TIMES, Keyboard.key(KeyEvent.KEYCODE_STAR, '*'))
        assertEquals(Key.DIVIDE, Keyboard.key(KeyEvent.KEYCODE_SLASH, '/'))
        assertEquals(Key.DOT, Keyboard.key(KeyEvent.KEYCODE_PERIOD, '.'))
        assertEquals(Key.DOT, Keyboard.key(KeyEvent.KEYCODE_COMMA, ','))
        assertEquals(Key.EQUALS, Keyboard.key(KeyEvent.KEYCODE_ENTER, '\n'))
        assertEquals(Key.EQUALS, Keyboard.key(KeyEvent.KEYCODE_EQUALS, '='))
        assertEquals(Key.BACK, Keyboard.key(KeyEvent.KEYCODE_DEL, '\u0000'))
        assertEquals(Key.CLEAR, Keyboard.key(KeyEvent.KEYCODE_ESCAPE, '\u0000'))
        assertEquals(Key.LPAREN, Keyboard.key(KeyEvent.KEYCODE_9, '('))
        assertNull(Keyboard.key(KeyEvent.KEYCODE_Q, 'q'))
    }
}
