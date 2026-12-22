package com.zirakusa.calculadora.ui

import android.view.KeyEvent

/**
 * A hardware keyboard on the calculator: digits, + − × ÷ (also * and /), «.» or «,», %, ( ), ^, !, «e», Intro or «=»
 * for the result, ⌫ to delete, Esc to clear; the arrows move the cursor ([CalculatorState.step]).
 */
object Keyboard {
    /**
     * One key event on the calculator screen (seen before the keys on screen, so Intro never «taps» a focused key).
     * True when it was the calculator's; shortcuts with Ctrl, Alt or Meta are left alone.
     */
    fun handle(event: KeyEvent, state: CalculatorState): Boolean {
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return false
        val arrow = when (event.keyCode) { KeyEvent.KEYCODE_DPAD_LEFT -> -1; KeyEvent.KEYCODE_DPAD_RIGHT -> 1; else -> 0 }
        if (arrow != 0) { if (event.action == KeyEvent.ACTION_DOWN) state.step(arrow); return true }
        val key = key(event.keyCode, event.unicodeChar.toChar()) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN) state.press(key)
        return true
    }

    fun key(keyCode: Int, char: Char): Key? = when (keyCode) {
        KeyEvent.KEYCODE_DEL -> Key.BACK
        KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_CLEAR -> Key.CLEAR
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_NUMPAD_EQUALS -> Key.EQUALS
        KeyEvent.KEYCODE_NUMPAD_ADD, KeyEvent.KEYCODE_PLUS -> Key.PLUS
        KeyEvent.KEYCODE_NUMPAD_SUBTRACT -> Key.MINUS
        KeyEvent.KEYCODE_NUMPAD_MULTIPLY -> Key.TIMES
        KeyEvent.KEYCODE_NUMPAD_DIVIDE -> Key.DIVIDE
        KeyEvent.KEYCODE_NUMPAD_DOT, KeyEvent.KEYCODE_NUMPAD_COMMA -> Key.DOT
        in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> DIGITS[keyCode - KeyEvent.KEYCODE_NUMPAD_0]
        else -> when (char) {
            in '0'..'9' -> DIGITS[char - '0']
            '+' -> Key.PLUS
            '-', '−' -> Key.MINUS
            '*', 'x', 'X', '×' -> Key.TIMES
            '/', '÷', ':' -> Key.DIVIDE
            '.', ',' -> Key.DOT
            '%' -> Key.PERCENT
            '(' -> Key.LPAREN
            ')' -> Key.RPAREN
            '^' -> Key.POWER
            '!' -> Key.FACTORIAL
            '=' -> Key.EQUALS
            'e' -> Key.E
            else -> null
        }
    }

    private val DIGITS = listOf(Key.ZERO, Key.ONE, Key.TWO, Key.THREE, Key.FOUR, Key.FIVE, Key.SIX, Key.SEVEN, Key.EIGHT, Key.NINE)
}
